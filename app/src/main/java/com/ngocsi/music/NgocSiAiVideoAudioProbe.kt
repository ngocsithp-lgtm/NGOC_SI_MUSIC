package com.ngocsi.music

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal enum class NgocSiAiVideoAudioProbeStatus {
    DECODED,
    NO_AUDIO_TRACK,
    UNSUPPORTED_PCM_FORMAT,
    AUDIO_TOO_LARGE,
    DECODE_FAILED
}

internal data class NgocSiAiVideoAudioProbeResult(
    val status: NgocSiAiVideoAudioProbeStatus,
    val codec: String? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val durationMs: Long? = null,
    val decodedPcmBytes: Int = 0,
    val wavBytes: ByteArray? = null,
    val failureType: String? = null
)

/**
 * Extracts and decodes the first audio track from a short local MP4 into a
 * standards-compliant 16-bit PCM WAV file. This gives Gemini an explicit audio
 * part instead of relying only on audio embedded inside the video container.
 *
 * The caller must run this blocking Android media operation on Dispatchers.IO.
 */
internal fun decodeNgocSiAiVideoAudioTrackToWav(
    videoBytes: ByteArray,
    cacheDirectory: File,
    maxDecodedPcmBytes: Int = MAX_DECODED_PCM_BYTES
): NgocSiAiVideoAudioProbeResult {
    if (videoBytes.isEmpty()) {
        return NgocSiAiVideoAudioProbeResult(
            status = NgocSiAiVideoAudioProbeStatus.DECODE_FAILED,
            failureType = "EmptyVideo"
        )
    }

    var sourceFile: File? = null
    var extractor: MediaExtractor? = null
    var decoder: MediaCodec? = null
    var decoderStarted = false
    var outputStream: ByteArrayOutputStream? = null
    var selectedCodec: String? = null
    var durationMs: Long? = null
    var outputSampleRate = 0
    var outputChannels = 0
    var outputPcmEncoding = AudioFormat.ENCODING_PCM_16BIT

    try {
        if (!cacheDirectory.exists() && !cacheDirectory.mkdirs()) {
            throw IllegalStateException("CacheDirectoryUnavailable")
        }
        sourceFile = File.createTempFile("ngocsi-video-audio-", ".mp4", cacheDirectory)
        sourceFile.writeBytes(videoBytes)

        extractor = MediaExtractor()
        extractor.setDataSource(sourceFile.absolutePath)

        var audioTrackIndex = -1
        var audioFormat: MediaFormat? = null
        for (trackIndex in 0 until extractor.trackCount) {
            val candidate = extractor.getTrackFormat(trackIndex)
            val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                audioTrackIndex = trackIndex
                audioFormat = candidate
                break
            }
        }

        if (audioTrackIndex < 0 || audioFormat == null) {
            return NgocSiAiVideoAudioProbeResult(
                status = NgocSiAiVideoAudioProbeStatus.NO_AUDIO_TRACK
            )
        }

        selectedCodec = audioFormat.getString(MediaFormat.KEY_MIME)
        if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
            durationMs = audioFormat.getLong(MediaFormat.KEY_DURATION) / 1_000L
        }
        outputSampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        outputChannels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        extractor.selectTrack(audioTrackIndex)

        decoder = MediaCodec.createDecoderByType(selectedCodec!!)
        decoder.configure(audioFormat, null, null, 0)
        decoder.start()
        decoderStarted = true
        outputStream = ByteArrayOutputStream()
        val bufferInfo = MediaCodec.BufferInfo()
        var inputEnded = false
        var outputEnded = false
        val startedAt = SystemClock.elapsedRealtime()

        while (!outputEnded) {
            if (SystemClock.elapsedRealtime() - startedAt > MAX_DECODE_DURATION_MS) {
                throw IllegalStateException("AudioDecodeTimedOut")
            }

            if (!inputEnded) {
                val inputIndex = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                if (inputIndex >= 0) {
                    val inputBuffer = decoder.getInputBuffer(inputIndex)
                        ?: throw IllegalStateException("MissingDecoderInputBuffer")
                    inputBuffer.clear()
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(
                            inputIndex,
                            0,
                            0,
                            0L,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        inputEnded = true
                    } else {
                        if (sampleSize > inputBuffer.capacity()) {
                            throw IllegalStateException("AudioSampleExceedsCodecBuffer")
                        }
                        val presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                        decoder.queueInputBuffer(
                            inputIndex,
                            0,
                            sampleSize,
                            presentationTimeUs,
                            0
                        )
                        extractor.advance()
                    }
                }
            }

            val outputIndex = decoder.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
            when {
                outputIndex >= 0 -> {
                    if (bufferInfo.size > 0) {
                        val outputBuffer = decoder.getOutputBuffer(outputIndex)
                            ?: throw IllegalStateException("MissingDecoderOutputBuffer")
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val decodedChunk = ByteArray(bufferInfo.size)
                        outputBuffer.get(decodedChunk)
                        val normalizedPcm = convertDecodedPcmTo16Bit(
                            decodedChunk,
                            outputPcmEncoding
                        ) ?: return NgocSiAiVideoAudioProbeResult(
                            status = NgocSiAiVideoAudioProbeStatus.UNSUPPORTED_PCM_FORMAT,
                            codec = selectedCodec,
                            sampleRateHz = outputSampleRate,
                            channelCount = outputChannels,
                            durationMs = durationMs
                        )
                        if (outputStream.size().toLong() + normalizedPcm.size > maxDecodedPcmBytes) {
                            return NgocSiAiVideoAudioProbeResult(
                                status = NgocSiAiVideoAudioProbeStatus.AUDIO_TOO_LARGE,
                                codec = selectedCodec,
                                sampleRateHz = outputSampleRate,
                                channelCount = outputChannels,
                                durationMs = durationMs,
                                decodedPcmBytes = outputStream.size()
                            )
                        }
                        outputStream.write(normalizedPcm)
                    }
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputEnded = true
                    }
                    decoder.releaseOutputBuffer(outputIndex, false)
                }

                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val decodedFormat = decoder.outputFormat
                    if (decodedFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        outputSampleRate = decodedFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (decodedFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        outputChannels = decodedFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    if (decodedFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        outputPcmEncoding = decodedFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    }
                }

                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER ||
                    outputIndex == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
            }
        }

        val pcmBytes = outputStream.toByteArray()
        if (pcmBytes.isEmpty() || outputSampleRate <= 0 || outputChannels <= 0) {
            throw IllegalStateException("DecodedAudioWasEmpty")
        }
        val wavBytes = buildNgocSiPcm16Wav(pcmBytes, outputSampleRate, outputChannels)
            ?: throw IllegalStateException("InvalidDecodedPcmFormat")

        return NgocSiAiVideoAudioProbeResult(
            status = NgocSiAiVideoAudioProbeStatus.DECODED,
            codec = selectedCodec,
            sampleRateHz = outputSampleRate,
            channelCount = outputChannels,
            durationMs = durationMs,
            decodedPcmBytes = pcmBytes.size,
            wavBytes = wavBytes
        )
    } catch (error: Exception) {
        return NgocSiAiVideoAudioProbeResult(
            status = NgocSiAiVideoAudioProbeStatus.DECODE_FAILED,
            codec = selectedCodec,
            sampleRateHz = outputSampleRate.takeIf { it > 0 },
            channelCount = outputChannels.takeIf { it > 0 },
            durationMs = durationMs,
            decodedPcmBytes = outputStream?.size() ?: 0,
            failureType = error.javaClass.simpleName.take(48)
        )
    } finally {
        if (decoderStarted) {
            runCatching { decoder?.stop() }
        }
        runCatching { decoder?.release() }
        runCatching { extractor?.release() }
        runCatching { sourceFile?.delete() }
    }
}

/** Builds a WAV container around interleaved signed 16-bit little-endian PCM. */
internal fun buildNgocSiPcm16Wav(
    pcmBytes: ByteArray,
    sampleRateHz: Int,
    channelCount: Int
): ByteArray? {
    if (pcmBytes.isEmpty() || sampleRateHz <= 0 || channelCount !in 1..8) return null
    val blockAlign = channelCount * 2
    val usablePcmSize = pcmBytes.size - (pcmBytes.size % blockAlign)
    if (usablePcmSize <= 0 || usablePcmSize > Int.MAX_VALUE - 44) return null

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(36 + usablePcmSize)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16)
    header.putShort(1.toShort())
    header.putShort(channelCount.toShort())
    header.putInt(sampleRateHz)
    header.putInt(sampleRateHz * blockAlign)
    header.putShort(blockAlign.toShort())
    header.putShort(16.toShort())
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(usablePcmSize)

    val wav = ByteArray(44 + usablePcmSize)
    System.arraycopy(header.array(), 0, wav, 0, 44)
    System.arraycopy(pcmBytes, 0, wav, 44, usablePcmSize)
    return wav
}

private fun convertDecodedPcmTo16Bit(
    source: ByteArray,
    encoding: Int
): ByteArray? {
    return when (encoding) {
        AudioFormat.ENCODING_PCM_16BIT -> source.copyOf(source.size - (source.size % 2))
        AudioFormat.ENCODING_PCM_FLOAT -> {
            val sampleCount = source.size / 4
            val input = ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN)
            val output = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            repeat(sampleCount) {
                val value = input.float.coerceIn(-1.0f, 1.0f)
                val sample = (value * if (value < 0f) 32768f else 32767f).toInt()
                output.putShort(sample.toShort())
            }
            output.array()
        }
        AudioFormat.ENCODING_PCM_8BIT -> {
            val output = ByteBuffer.allocate(source.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            source.forEach { sample ->
                val signed = (sample.toInt() and 0xff) - 128
                output.putShort((signed shl 8).toShort())
            }
            output.array()
        }
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
            val sampleCount = source.size / 3
            val output = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (index in 0 until sampleCount) {
                val offset = index * 3
                var value = (source[offset].toInt() and 0xff) or
                    ((source[offset + 1].toInt() and 0xff) shl 8) or
                    ((source[offset + 2].toInt() and 0xff) shl 16)
                if ((value and 0x800000) != 0) value = value or -0x1000000
                output.putShort((value shr 8).toShort())
            }
            output.array()
        }
        AudioFormat.ENCODING_PCM_32BIT -> {
            val sampleCount = source.size / 4
            val input = ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN)
            val output = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            repeat(sampleCount) { output.putShort((input.int shr 16).toShort()) }
            output.array()
        }
        else -> null
    }
}

private const val CODEC_TIMEOUT_US = 10_000L
private const val MAX_DECODE_DURATION_MS = 25_000L
private const val MAX_DECODED_PCM_BYTES = 4 * 1024 * 1024
