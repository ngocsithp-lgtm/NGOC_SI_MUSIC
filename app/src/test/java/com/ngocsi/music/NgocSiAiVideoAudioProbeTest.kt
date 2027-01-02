package com.ngocsi.music

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NgocSiAiVideoAudioProbeTest {
    @Test
    fun pcmIsWrappedInLittleEndianPcm16Wav() {
        val pcm = byteArrayOf(0x01, 0x00, 0x02, 0x00)
        val wav = buildNgocSiPcm16Wav(pcm, sampleRateHz = 44_100, channelCount = 2)

        assertNotNull(wav)
        val bytes = requireNotNull(wav)
        assertEquals(48, bytes.size)
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(bytes, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))

        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(40, header.getInt(4))
        assertEquals(1, header.getShort(20).toInt())
        assertEquals(2, header.getShort(22).toInt())
        assertEquals(44_100, header.getInt(24))
        assertEquals(176_400, header.getInt(28))
        assertEquals(4, header.getInt(40))
    }

    @Test
    fun wavBuilderTrimsIncompleteInterleavedFrames() {
        val pcm = byteArrayOf(1, 0, 2, 0, 99)
        val wav = requireNotNull(buildNgocSiPcm16Wav(pcm, 48_000, 2))

        assertEquals(48, wav.size)
        assertEquals(4, ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).getInt(40))
        assertEquals(1.toByte(), wav[44])
        assertEquals(2.toByte(), wav[46])
    }

    @Test
    fun wavBuilderRejectsInvalidAudioFormat() {
        assertNull(buildNgocSiPcm16Wav(byteArrayOf(1, 2), 0, 1))
        assertNull(buildNgocSiPcm16Wav(byteArrayOf(1, 2), 44_100, 0))
        assertNull(buildNgocSiPcm16Wav(byteArrayOf(1, 2), 44_100, 2))
        assertNull(buildNgocSiPcm16Wav(byteArrayOf(), 44_100, 1))
    }

    @Test
    fun probeStatusSeparatesTrackDiscoveryFromSuccessfulDecode() {
        assertTrue(NgocSiAiVideoAudioProbeStatus.DECODED != NgocSiAiVideoAudioProbeStatus.NO_AUDIO_TRACK)
        assertTrue(NgocSiAiVideoAudioProbeStatus.DECODE_FAILED != NgocSiAiVideoAudioProbeStatus.AUDIO_TOO_LARGE)
        assertFalse(NgocSiAiVideoAudioProbeStatus.NO_AUDIO_TRACK == NgocSiAiVideoAudioProbeStatus.DECODE_FAILED)
    }
}
