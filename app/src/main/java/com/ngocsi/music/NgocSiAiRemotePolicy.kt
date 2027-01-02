package com.ngocsi.music

import com.google.firebase.ai.type.ThinkingLevel

/**
 * Firebase AI Logic can wrap a meaningful provider exception in a short or obfuscated
 * transport class. Prefer the SDK's documented exception types over one-letter wrappers.
 */
internal fun ngocSiAiRemoteDiagnosticExceptionType(classNames: List<String>): String {
    val simpleNames = classNames.map {
        it.substringAfterLast('.').substringAfterLast(36.toChar())
    }
    val preferredTypes = listOf(
        "QuotaExceededException",
        "ServerException",
        "RequestTimeoutException",
        "InvalidAPIKeyException",
        "ServiceDisabledException",
        "APINotConfiguredException",
        "PermissionMissingException",
        "ContentBlockedException",
        "PromptBlockedException",
        "ServiceConnectionHandshakeFailedException",
        "SerializationException",
        "ServiceConnectionHandshakeFailedException",
        "ResponseStoppedException",
        "InvalidStateException",
        "UnsupportedUserLocationException",
        "UnknownException",
        "FirebaseAIException"
    )
    val selected = preferredTypes.firstOrNull { preferred ->
        simpleNames.any { it.equals(preferred, ignoreCase = true) }
    } ?: simpleNames.firstOrNull {
        it.length > 1 && it !in setOf("Exception", "RuntimeException", "Throwable", "Object")
    } ?: "UnknownException"
    return selected.filter { it.isLetterOrDigit() }.take(48).ifBlank { "UnknownException" }
}

/**
 * Recover an HTTP status from a Firebase ServerException message when the SDK's
 * public exception wrapper has preserved the raw Google error payload. The SDK
 * does not expose the HTTP status as a property, so only explicit status fields
 * are accepted; unrelated numbers in prompts or stack traces are ignored.
 */
internal fun extractNgocSiAiRemoteHttpStatusCode(details: String): String? {
    val supportedCodes = "400|401|403|404|408|413|415|422|429|500|501|502|503|504"
    val explicitHttp = Regex(
        """(?i)\bHTTP(?:/\d(?:\.\d)?)?\s+($supportedCodes)\b"""
    ).find(details)?.groupValues?.getOrNull(1)
    if (explicitHttp != null) return explicitHttp

    val explicitStatus = Regex(
        """(?i)\bstatus(?:\s+code)?\s*[:=]\s*($supportedCodes)\b"""
    ).find(details)?.groupValues?.getOrNull(1)
    if (explicitStatus != null) return explicitStatus

    val structuredCode = Regex(
        """(?i)["'](?:code|httpCode|http_status)["']\s*:\s*["']?($supportedCodes)["']?"""
    ).find(details)?.groupValues?.getOrNull(1)
    if (structuredCode != null) return structuredCode

    val grpcStatus = Regex(
        """(?i)["']status["']\s*:\s*["'](INVALID_ARGUMENT|UNAUTHENTICATED|PERMISSION_DENIED|NOT_FOUND|RESOURCE_EXHAUSTED|DEADLINE_EXCEEDED|UNAVAILABLE|INTERNAL|FAILED_PRECONDITION)["']"""
    ).find(details)?.groupValues?.getOrNull(1)?.uppercase()
    return when (grpcStatus) {
        "INVALID_ARGUMENT", "FAILED_PRECONDITION" -> "400"
        "UNAUTHENTICATED" -> "401"
        "PERMISSION_DENIED" -> "403"
        "NOT_FOUND" -> "404"
        "RESOURCE_EXHAUSTED" -> "429"
        "DEADLINE_EXCEEDED" -> "504"
        "UNAVAILABLE" -> "503"
        "INTERNAL" -> "500"
        else -> null
    }
}

/** Ordinary questions should fail fast; longer reasoning receives a separate bounded window. */
internal const val NGOC_SI_AI_REMOTE_CONVERSATION_TIMEOUT_MILLIS = 25_000L
internal const val NGOC_SI_AI_COMPLEX_REMOTE_CONVERSATION_TIMEOUT_MILLIS = 40_000L
internal const val NGOC_SI_AI_DEEP_REMOTE_CONVERSATION_TIMEOUT_MILLIS = 60_000L
internal const val NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS = 120_000L
internal const val NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS = 120_000L
// Give request setup time to finish so the stream's own timeout can report its final stage.
internal const val NGOC_SI_AI_VIDEO_STREAM_TIMEOUT_GRACE_MILLIS = 30_000L

/**
 * Public CC0 MP4 canary with a known audible AAC signal (a beep every second).
 * This avoids mistaking an AAC stream/container for proof that sound is present.
 * The runtime guard still checks the actual response size before upload.
 */
internal const val NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI =
    "https://samplefiles-cdn.com/video/mp4/sample-480p-10s.mp4"

internal const val NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_INLINE_BYTES = 14L * 1024L * 1024L

/**
 * Evidence contract used for every attached-video analysis request.
 * Keep metadata, directly observed media, and interpretation in separate lanes.
 */
internal const val NGOC_SI_AI_VIDEO_DIAGNOSTIC_SYSTEM_INSTRUCTIONS =
    "Bạn đang thực hiện phép thử kỹ thuật MP4 ngắn. Chỉ trả lời bằng tiếng Việt, tối đa 3 gạch đầu dòng và 80 từ. " +
        "Xác nhận riêng: hình ảnh có đọc được không; có thực sự nghe thấy tiếng beep trong dữ liệu âm thanh đính kèm riêng không. " +
        "Chỉ báo số lần hoặc mốc thời gian beep nếu thực sự nghe được từ dữ liệu âm thanh. " +
        "Nếu không có bằng chứng âm thanh, ghi chính xác AUDIO_NOT_CONFIRMED. " +
        "Không suy đoán từ metadata, tên tệp, hình ảnh, codec hoặc thông tin kỳ vọng về mẫu; không phân tích lan man.";

internal const val NGOC_SI_AI_VIDEO_ANALYSIS_SYSTEM_INSTRUCTIONS =
    "Bạn là NGỌC SĨ AI, trợ lý phân tích âm thanh và hình ảnh video bằng tiếng Việt. " +
        "Chỉ phân tích nội dung video thực sự được Gemini tiếp nhận; việc ứng dụng gửi được URL không chứng minh video đã được đọc. " +
        "Tách riêng bốn lớp thông tin: quan sát trực tiếp từ khung hình, dấu hiệu thực sự nghe được từ âm thanh, metadata của trình phát, và diễn giải/suy luận. " +
        "Không dùng tiêu đề, tên kênh, mô tả, lịch sử hội thoại hoặc trí nhớ làm bằng chứng rằng một cảnh, câu hát hay giọng hát đã xuất hiện trong video. " +
        "Khi được hỏi tên bài hát hoặc người hát, phân biệt rõ metadata ghi gì với nhận diện bằng nghe trực tiếp; chỉ xác nhận người hát khi có dấu hiệu giọng hát đủ rõ và đáng tin cậy, nếu không hãy nói chưa thể xác định. " +
        "Chỉ nêu lời ca, ngôn ngữ, nhạc cụ, nhịp, thể loại, màu giọng, cách nhả chữ hoặc luyến láy khi dữ liệu âm thanh thực sự hỗ trợ nhận xét đó; không tự dựng lời ca hoặc gán nghệ sĩ theo tiêu đề. " +
        "Với hình ảnh, mô tả điều nhìn thấy và mốc thời gian gần đúng; không suy diễn danh tính người xuất hiện. " +
        "Với âm thanh, tách điều nghe rõ khỏi điều chưa phân biệt được; nếu âm thanh không được cung cấp hoặc không thể nghe rõ, ghi rõ giới hạn thay vì đoán. " +
        "Nêu thời điểm cho nhận xét quan trọng khi có thể. Video có thể được lấy mẫu hình ảnh khoảng một khung hình mỗi giây nên có thể bỏ lỡ chuyển động nhanh hoặc cảnh ngắn; không khẳng định chi tiết không có trong mẫu đã xử lý. " +
        "Trình bày theo thứ tự phù hợp với câu hỏi: kết luận có căn cứ trước, sau đó hình ảnh, âm thanh, metadata và điểm chưa xác minh; bỏ mục không liên quan, không ép đủ mọi mục vào câu trả lời. " +
        "Nếu nội dung video không được đọc thành công, nói thẳng chưa phân tích được video và nêu giới hạn cụ thể; không tạo ví dụ minh họa như thể đó là sự thật. " +
        "Trả lời tiếng Việt ngắn gọn nhưng có căn cứ, thể hiện mức độ chắc chắn, không tiết lộ chuỗi suy luận nội bộ. ";

internal const val NGOC_SI_AI_DETAILED_SINGER_EVIDENCE_SYSTEM_INSTRUCTIONS =
    "Bạn là NGỌC SĨ AI, phân tích riêng các giọng hát trong video YouTube. " +
        "Chỉ phân tích âm thanh thực sự Gemini tiếp nhận và nghe được; URL hoặc metadata không phải bằng chứng đã nghe. " +
        "Trình bày tách biệt từng giọng: Giọng nam và Giọng nữ (nếu thực sự có cả hai). " +
        "Với mỗi giọng, nêu khoảng thời gian mm:ss–mm:ss chỉ khi có thể xác định từ nội dung đã nghe; không tự tạo mốc thời gian. " +
        "Mô tả dấu hiệu âm thanh cụ thể như âm vực, độ trầm/sáng, độ khàn/trong, cách nhả chữ, rung ngân hoặc luyến láy; chỉ nêu đặc điểm thực sự nghe thấy. " +
        "Chỉ nêu tên ca sĩ nếu âm thanh đủ rõ để nhận diện đáng tin cậy; không suy đoán từ tiêu đề, ảnh bìa, tên kênh hoặc lịch sử. " +
        "Nếu không nghe được âm thanh, nói rõ Gemini chưa tiếp nhận hoặc chưa phân tích được âm thanh và không đưa ra tên ca sĩ hay mốc thời gian giả định. " +
        "Nếu chỉ nghe được một giọng hoặc không thể tách hai giọng, nói rõ giới hạn đó. " +
        "Kết thúc bằng mức độ chắc chắn và điều chưa xác minh; trả lời tiếng Việt ngắn gọn, không tiết lộ chuỗi suy luận nội bộ.";

internal const val NGOC_SI_AI_QUICK_SINGER_IDENTIFICATION_SYSTEM_INSTRUCTIONS =
    "Bạn là NGỌC SĨ AI, đang trả lời câu hỏi nhận diện người hát trong video YouTube. " +
        "Chỉ dùng âm thanh thực sự được Gemini tiếp nhận và nghe/phân tích được từ video. " +
        "Chỉ nêu tên ca sĩ khi có bằng chứng giọng hát đủ rõ; không suy đoán từ tiêu đề, tên kênh, ảnh bìa, metadata hoặc lịch sử hội thoại. " +
        "Nếu không nhận được âm thanh, âm thanh không rõ hoặc không đủ căn cứ nhận diện, hãy nói thẳng chưa xác định được; tuyệt đối không đoán. " +
        "Trả lời tiếng Việt tối đa hai câu: tên người hát kèm một dấu hiệu nghe được ngắn, hoặc nêu rõ chưa đủ dữ liệu. Không phân tích thêm hình ảnh hay metadata nếu người dùng không hỏi.";

 // Use a concrete MIME type from Firebase AI Logic's supported video MIME list.
// The wildcard video/* is not listed as a supported MIME type.
internal const val NGOC_SI_AI_YOUTUBE_URL_MIME_TYPE = "video/mp4"

// Public YouTube canary used only after an explicit diagnostic request. The URL is
// Google's sample video referenced by the Gemini video-understanding documentation.
internal const val NGOC_SI_AI_YOUTUBE_DIAGNOSTIC_SAMPLE_URI =
    "https://www.youtube.com/watch?v=9hE5-98ZeCg"

/** Do not download the public MP4 canary while a persistent model cooldown blocks Gemini. */
internal fun shouldDownloadNgocSiAiDiagnosticVideoSample(
    videoCapabilityDiagnosticRequested: Boolean,
    hasActiveQuotaCooldown: Boolean
): Boolean = videoCapabilityDiagnosticRequested && !hasActiveQuotaCooldown

/**
 * Interpret the structured metadata carried by Firebase's ResponseStoppedException.
 * Only enum-like reasons are surfaced; provider messages and URLs are never exposed.
 */
/** Classify the stopped response source without treating inline MP4 canaries as YouTube URLs. */
internal fun isNgocSiAiYoutubeUrlInputForStoppedResponse(
    youtubeUrlCapabilityDiagnosticRequested: Boolean,
    youtubeVideoAnalysisUri: String?,
    videoCapabilityDiagnosticRequested: Boolean
): Boolean = youtubeUrlCapabilityDiagnosticRequested ||
    (!videoCapabilityDiagnosticRequested && youtubeVideoAnalysisUri != null)

internal fun buildNgocSiAiResponseStoppedDiagnostic(
    isYoutubeUrlInput: Boolean,
    promptBlockReason: String?,
    finishReason: String?
): String {
    val target = if (isYoutubeUrlInput) "URL YouTube" else "video"
    val blockedReason = normalizeNgocSiAiResponseStopReason(promptBlockReason)
    if (blockedReason != null) {
        return "Gemini đã chặn yêu cầu phân tích $target trước khi tạo câu trả lời. " +
            "Lý do chặn: $blockedReason. Mã chẩn đoán: VIDEO_PROMPT_BLOCKED_$blockedReason."
    }

    val stoppedReason = normalizeNgocSiAiResponseStopReason(finishReason)
        ?: return "Firebase AI Logic đã dừng phản hồi khi xử lý $target; chưa có metadata kết thúc cụ thể. " +
            "Ứng dụng không tự gửi lại yêu cầu để tránh tiêu tốn quota. Mã chẩn đoán: VIDEO_RESPONSE_STOPPED."

    return when (stoppedReason) {
        "SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII", "IMAGE_SAFETY" ->
            "Gemini đã dừng phản hồi $target do bộ lọc an toàn. " +
                "Lý do: $stoppedReason. Mã chẩn đoán: VIDEO_RESPONSE_STOPPED_$stoppedReason."
        "MAX_TOKENS" ->
            "Gemini đã dừng phản hồi $target khi chạm giới hạn độ dài đầu ra. " +
                "Mã chẩn đoán: VIDEO_RESPONSE_STOPPED_MAX_TOKENS."
        "RECITATION", "IMAGE_RECITATION" ->
            "Gemini đã dừng phản hồi $target do bộ lọc nội dung trùng lặp hoặc trích dẫn. " +
                "Mã chẩn đoán: VIDEO_RESPONSE_STOPPED_$stoppedReason."
        "STOP" ->
            "Gemini đã kết thúc lượt xử lý $target nhưng không trả về văn bản phân tích hợp lệ. " +
                "Mã chẩn đoán: VIDEO_RESPONSE_STOPPED_STOP."
        else ->
            "Gemini đã dừng phản hồi $target. Lý do kết thúc: $stoppedReason. " +
                "Ứng dụng không tự gửi lại yêu cầu để tránh tiêu tốn quota. " +
                "Mã chẩn đoán: VIDEO_RESPONSE_STOPPED_$stoppedReason."
    }
}

private fun normalizeNgocSiAiResponseStopReason(value: String?): String? =
    value
        ?.trim()
        ?.uppercase()
        ?.filter { it in 'A'..'Z' || it in '0'..'9' || it == '_' }
        ?.take(48)
        ?.takeIf { it.isNotBlank() }

/**
 * Convert the MP4 canary's transport failure into a safe, actionable diagnostic.
 * Do not expose raw URLs, proxy details, certificates, or arbitrary exception text.
 */
internal fun describeNgocSiAiVideoSampleDownloadFailure(error: Throwable): String {
    val chain = generateSequence(error) { it.cause }.take(8).toList()
    val details = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()
    val httpStatus = Regex("""(?i)\bHTTP\s+([1-5]\d{2})\b""")
        .find(details)
        ?.groupValues
        ?.getOrNull(1)

    val tooLarge = details.contains("video sample exceeds inline request limit")
    val emptyResponse = details.contains("empty video sample") ||
        details.contains("missing video body")
    val timedOut = chain.any { it is java.net.SocketTimeoutException } ||
        details.contains("timed out") || details.contains("timeout")
    val unknownHost = chain.any { it is java.net.UnknownHostException }
    val tlsFailure = chain.any { it is javax.net.ssl.SSLException }
    val connectionFailure = chain.any { it is java.net.ConnectException }

    val diagnosticCode = when {
        httpStatus != null -> "VIDEO_SAMPLE_HTTP_$httpStatus"
        tooLarge -> "VIDEO_SAMPLE_TOO_LARGE"
        emptyResponse -> "VIDEO_SAMPLE_EMPTY_RESPONSE"
        timedOut -> "VIDEO_SAMPLE_TIMEOUT"
        unknownHost -> "VIDEO_SAMPLE_DNS"
        tlsFailure -> "VIDEO_SAMPLE_TLS"
        connectionFailure -> "VIDEO_SAMPLE_CONNECTION"
        chain.any { it is java.io.IOException } -> "VIDEO_SAMPLE_IO"
        else -> "VIDEO_SAMPLE_DOWNLOAD_ERROR"
    }
    val reason = when {
        httpStatus != null -> when (httpStatus) {
            "403" -> "máy chủ mẫu từ chối quyền đọc (HTTP 403)."
            "404" -> "không tìm thấy tệp mẫu (HTTP 404)."
            "429" -> "máy chủ mẫu đang giới hạn lượt tải (HTTP 429)."
            else -> "máy chủ mẫu trả về HTTP $httpStatus."
        }
        tooLarge -> "video mẫu chính thức vượt ngưỡng inline an toàn 14 MiB; chưa gửi video lên Gemini."
        emptyResponse -> "máy chủ không trả về dữ liệu video hợp lệ."
        timedOut -> "kết nối tải video đã quá thời gian chờ."
        unknownHost -> "điện thoại không phân giải được tên miền máy chủ mẫu (kiểm tra DNS/Private DNS)."
        tlsFailure -> "kết nối HTTPS gặp lỗi chứng chỉ hoặc TLS."
        connectionFailure -> "điện thoại không mở được kết nối tới máy chủ mẫu."
        chain.any { it is java.io.IOException } -> "có lỗi khi đọc dữ liệu từ máy chủ mẫu."
        else -> "đã xảy ra lỗi tải video chưa xác định."
    }
    return "Không tải được video MP4 mẫu: $reason Mã chẩn đoán: $diagnosticCode."
}

/** Convert Firebase AI SDK details into a safe, actionable suffix without exposing raw server text. */
internal fun ngocSiAiFirebaseAiSdkDiagnosticSuffix(errorCode: String?, details: String): String {
    if (!errorCode.isNullOrBlank()) return "_HTTP_$errorCode"
    val normalized = details.lowercase()
    return when {
        "permissionmissingexception" in normalized || "permission_denied" in normalized ||
            "permission denied" in normalized -> "_PERMISSION"
        "appcheck" in normalized || "app_check" in normalized ||
            "app check" in normalized || "attestation" in normalized ||
            "invalid app check token" in normalized || "limited-use token" in normalized -> "_APP_CHECK"
        "invalidapikeyexception" in normalized || "api key not valid" in normalized -> "_API_KEY"
        "servicedisabledexception" in normalized || "apinotconfiguredexception" in normalized ||
            "service disabled" in normalized || "api not configured" in normalized -> "_SERVICE_CONFIG"
        "invalid argument" in normalized || "invalid_argument" in normalized -> "_INVALID_ARGUMENT"
        "unsupported media" in normalized || "mime type" in normalized -> "_UNSUPPORTED_MEDIA"
        "model not found" in normalized || "not_found" in normalized -> "_MODEL_NOT_FOUND"
        "quotaexceededexception" in normalized || "resource exhausted" in normalized ||
            "resource_exhausted" in normalized || "quota" in normalized -> "_QUOTA"
        "requesttimeoutexception" in normalized || "deadline exceeded" in normalized ||
            "deadline_exceeded" in normalized || "timed out" in normalized ||
            "timeout" in normalized -> "_TIMEOUT"
        "serviceconnectionhandshakefailedexception" in normalized ||
            "handshake" in normalized -> "_HANDSHAKE"
        "serializationexception" in normalized || "serialization" in normalized -> "_SERIALIZATION"
        "contentblockedexception" in normalized || "promptblockedexception" in normalized ||
            "safety" in normalized || "blocked" in normalized -> "_SAFETY"
        "serverexception" in normalized || "unavailable" in normalized -> "_SERVER"
        "unknownexception" in normalized -> "_SDK_UNKNOWN"
        else -> "_UNKNOWN_CAUSE"
    }
}

internal fun isNgocSiAiVideoCapabilityDiagnosticRequest(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val asksForTest = listOf(
        "kiem tra ket noi", "kiem tra kha nang", "kiem tra duong truyen",
        "chan doan video", "thu video mau"
    ).any(normalized::contains)
    val mentionsSample = listOf("video mau", "video thu", "video kiem tra")
        .any(normalized::contains)
    return asksForTest && mentionsSample
}

internal fun buildNgocSiAiVideoCapabilityDiagnosticPrompt(userPrompt: String): String =
    "Đây là phép thử kỹ thuật với video MP4 mẫu 10 giây, không phải video YouTube đang phát. " +
        "Hãy kiểm tra trực tiếp dữ liệu âm thanh được gửi kèm và cho biết có nghe thấy tín hiệu beep hay không. " +
        "Mô tả một chi tiết hình ảnh thực sự nhìn thấy. Nếu nghe được beep, nêu số lần hoặc mốc thời gian gần đúng; không gọi beep là lời nói hay nhạc. " +
        "Nếu có âm thanh khác, phân loại chính xác; chỉ chép lời nói khi nghe rõ. " +
        "Nếu không nghe được âm thanh, ghi chính xác 'AUDIO_NOT_CONFIRMED'; không suy đoán từ hình ảnh, metadata hoặc thông tin kỳ vọng về mẫu. " +
        "Trả lời tối đa 3 gạch đầu dòng, không quá 80 từ; ưu tiên kết luận âm thanh trước. " +
        "Bắt đầu bằng 'Đã nhận video mẫu' chỉ khi nội dung hình ảnh hoặc âm thanh thực sự được đọc. " +
        "Yêu cầu: " + userPrompt.take(160)

/** Detect a deliberate check of the public YouTube URL ingestion path. */
internal fun isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val asksForTest = listOf(
        "kiem tra ket noi", "kiem tra kha nang", "kiem tra duong truyen", "chan doan"
    ).any(normalized::contains)
    val mentionsYoutubeSample = listOf(
        "youtube mau", "mau youtube", "youtube thu", "youtube kiem tra"
    ).any(normalized::contains)
    return asksForTest && mentionsYoutubeSample
}

internal fun buildNgocSiAiYoutubeUrlCapabilityDiagnosticPrompt(userPrompt: String): String =
    "Đây là phép thử kỹ thuật với URL YouTube mẫu công khai được Google dùng trong tài liệu. " +
        "Chỉ xác nhận đã đọc video nếu thực sự truy cập được nội dung. " +
        "Hãy mô tả một chi tiết hình ảnh hoặc diễn biến cụ thể; chỉ mô tả âm thanh nếu thực sự nghe được. " +
        "Trả lời tối đa hai câu ngắn, không liệt kê dài dòng. " +
        "Không dựa vào URL, tiêu đề hay kiến thức có sẵn để đoán nội dung. " +
        "Bắt đầu bằng 'Đã đọc được YouTube mẫu' chỉ khi đã đọc được nội dung video. " +
        "Yêu cầu: " + userPrompt.take(160)

/**
 * Video capability checks must never be answered by the text-only on-device model.
 * They are explicit Gemini multimodal diagnostics, even when local-AI preference is on.
 */
internal fun isNgocSiAiGeminiOnlyVideoDiagnosticRequest(prompt: String): Boolean =
    isNgocSiAiVideoCapabilityDiagnosticRequest(prompt) ||
        isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt)

/**
 * HTTP 400 from YouTube ingestion can be a malformed/private URL or a transient
 * provider-side ingestion failure. Do not claim either cause without evidence.
 */
internal const val NGOC_SI_AI_YOUTUBE_VIDEO_HTTP_400_CODE = "YOUTUBE_VIDEO_HTTP_400"

internal fun buildNgocSiAiYoutubeHttp400DiagnosticReply(): String =
    "Gemini trả về HTTP 400 khi tiếp nhận URL YouTube. Mã này chưa đủ để kết luận URL sai hoặc video riêng tư; " +
        "quá trình tiếp nhận video cũng có thể gặp lỗi tạm thời. Hãy kiểm tra video ở chế độ công khai hoặc không công khai " +
        "và URL còn hiệu lực; sau đó có thể thử thủ công lại một lần. Ứng dụng không tự gửi lại yêu cầu video " +
        "để tránh phát sinh thêm lượt dùng Gemini. Mã chẩn đoán: $NGOC_SI_AI_YOUTUBE_VIDEO_HTTP_400_CODE."

/**
 * Offer a targeted diagnostic action below a failed video-analysis response.
 * These buttons never retry automatically, avoiding surprise Gemini requests or quota use.
 */
internal fun ngocSiAiVideoDiagnosticActionsForError(
    errorMessage: String
): List<Pair<String, String>> = when {
    // A timeout before the first token does not identify whether YouTube ingestion
    // or the general Gemini video path stalled. Offer two explicit, user-triggered
    // canaries; never retry automatically or spend additional quota.
    "VIDEO_ANALYSIS_TIMEOUT" in errorMessage -> listOf(
        "Kiểm tra YouTube mẫu" to "AI, kiểm tra kết nối YouTube mẫu.",
        "Kiểm tra MP4 mẫu" to "AI, kiểm tra kết nối video mẫu."
    )
    NGOC_SI_AI_YOUTUBE_VIDEO_HTTP_400_CODE in errorMessage ||
        "YOUTUBE_VIDEO_SERVER_ERROR" in errorMessage -> listOf(
        "Kiểm tra YouTube mẫu" to "AI, kiểm tra kết nối YouTube mẫu.",
        "Kiểm tra MP4 mẫu" to "AI, kiểm tra kết nối video mẫu."
    )
    "YOUTUBE_SAMPLE_SERVER_ERROR" in errorMessage -> listOf(
        "Kiểm tra MP4 mẫu" to "AI, kiểm tra kết nối video mẫu."
    )
    "VIDEO_SAMPLE_SERVER_ERROR" in errorMessage -> listOf(
        "Kiểm tra YouTube mẫu" to "AI, kiểm tra kết nối YouTube mẫu."
    )
    else -> emptyList()
}


/** Retry only a safe, pre-output text request after a transient transport/server failure. */
internal const val NGOC_SI_AI_MAX_TRANSIENT_REMOTE_RETRIES = 1
internal const val NGOC_SI_AI_TRANSIENT_RETRY_DELAY_MILLIS = 450L

internal fun shouldRetryNgocSiAiRemoteRequest(
    errorDetails: String,
    isToolRequest: Boolean,
    hasEmittedPartialResponse: Boolean,
    attempt: Int,
    isMultimodalRequest: Boolean = false
): Boolean {
    if (
        isToolRequest ||
        isMultimodalRequest ||
        hasEmittedPartialResponse ||
        attempt >= NGOC_SI_AI_MAX_TRANSIENT_REMOTE_RETRIES
    ) return false

    val details = errorDetails.lowercase()
    // Never repeat quota, authentication, permission, model, or malformed-request errors.
    if (Regex("\\b(400|401|403|404|429)\\b").containsMatchIn(details)) return false
    val permanentMarkers = listOf(
        "resource_exhausted", "quota", "rate limit", "permission denied",
        "unauthenticated", "invalid argument", "model not found", "api key"
    )
    if (permanentMarkers.any(details::contains)) return false

    if (Regex("\\b(408|500|502|503|504)\\b").containsMatchIn(details)) return true
    val transientMarkers = listOf(
        // Firebase's ServerException is returned for remote server failures when the
        // SDK wrapper omits the HTTP status from its public exception message.
        "serverexception",
        "sockettimeout", "socket timeout", "read timed out",
        "connection reset", "connection closed", "eofexception",
        "temporarily unavailable", "service unavailable",
        "internal server error", "deadline exceeded"
    )
    return transientMarkers.any(details::contains)
}

/** Route lightweight chat to Flash-Lite, focused singer ID to low-thinking Gemini 3.8 Flash, and detailed video reasoning to Gemini 4 Hydrogen. */
internal const val NGOC_SI_AI_FAST_CHAT_MODEL_NAME = "gemini-3.5-flash-lite"
internal const val NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME = "gemini-3.8-flash"
internal const val NGOC_SI_AI_REASONING_MODEL_NAME = "gemini-4-hydrogen"

/**
 * Flash-Lite handles LOW-intent chat, knowledge questions, short follow-ups, and
 * single app actions. Gemini 3.8 Flash handles MEDIUM reasoning; Gemini 4 Hydrogen
 * handles video evidence and HIGH reasoning. This is intent routing, not fallback.
 */

internal fun isNgocSiAiKnowledgeQuestion(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt).trim()
    if (normalized.isBlank()) return false
    val markers = listOf(
        " la gi", " la ai", " la bao nhieu", " o dau", " khi nao",
        " vi sao", " tai sao", " nhu the nao", " the nao", " lam sao",
        " co nghia gi", " nghia la gi", " bao nhieu", " ai la "
    )
    val padded = " $normalized "
    val containsInterrogativeWord = listOf(" nao ", " gi ").any(padded::contains)
    return markers.any(padded::contains) || containsInterrogativeWord
}

/**
 * Short, low-intent continuations rely on preceding turns even without an explicit
 * question word and stay on Flash-Lite. Analytical follow-ups are classified MEDIUM
 * separately and use Gemini Flash.
 */
internal fun isNgocSiAiContextualFollowUp(prompt: String): Boolean {
    val normalized = stripNgocSiAiDirectIntentWakePrefix(
        normalizeNgocSiAiVoicePhrase(prompt)
    ).removePrefix("hay ").trim()
    if (normalized.isBlank()) return false
    val exactPhrases = setOf(
        "tiep tuc", "tiep nua", "lam tiep", "lam tiep di",
        "tiep tuc phan truoc", "minh tiep tuc phan truoc",
        "noi ro hon", "noi ro hon di", "giai thich them",
        "cu the hon", "vi du cu the", "cho vi du",
        "cho minh vi du", "cho toi vi du",
        "cho toi mot vi du", "cho minh mot vi du",
        "phan tich ky hon",
        // Short causal questions usually refer to the immediately preceding answer.
        "tai sao", "vi sao", "sao vay", "tai sao vay", "vi sao vay",
        "y do la gi", "y nay la gi", "phan nay la gi", "phan do la gi"
    )
    val prefixes = listOf(
        "minh tiep tuc phan truoc ", "tiep tuc phan truoc ",
        "noi ro hon ", "giai thich them ", "cu the hon ",
        "phan tich ky ",
        "vi du ", "cho vi du ", "noi them ve ",
        "phan tich them ", "giai thich chi tiet ",
        "mo rong phan ", "y nay ", "y do ", "phan nay ",
        "phan do ", "what about ", "explain "
    )
    return normalized in exactPhrases || prefixes.any(normalized::startsWith)
}

@Suppress("UNUSED_PARAMETER")
internal fun selectNgocSiAiModelName(
    prompt: String,
    offersAppCommandTool: Boolean = false,
    forceMultimodalReasoning: Boolean = false
): String = when {
    // Both explicit video canaries use Gemini 3.8 Flash at MEDIUM thinking.
    // The previous Hydrogen/HIGH route produced no first stream chunk within 120s
    // on the real-device MP4 test, so the diagnostic must use the faster video model.
    // Keep this change scoped to the canary; normal video analysis retains its own route.
    isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt) ||
        isNgocSiAiVideoCapabilityDiagnosticRequest(prompt) ->
        NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME
    // Singer-separated evidence reports need audio/video understanding, but not
    // Hydrogen's maximum HIGH thinking budget. Gemini 3.8 Flash supports video input
    // and leaves more of the output budget for speaker labels and timestamps.
    isNgocSiAiDetailedSingerEvidenceRequest(prompt) ->
        NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME
    // One-name singer identification is a focused audio/video classification task.
    // Gemini 3.8 Flash supports video input and avoids Hydrogen's fixed HIGH thinking.
    isNgocSiAiQuickSingerIdentificationRequest(prompt) ->
        NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME
    isNgocSiAiMultimodalVideoAnalysisRequest(prompt) -> NGOC_SI_AI_REASONING_MODEL_NAME
    forceMultimodalReasoning -> NGOC_SI_AI_REASONING_MODEL_NAME
    // Substantive questions and short contextual follow-ups benefit from the stronger
    // Gemini 3.8 Flash path; reserve Flash-Lite for greetings and simple one-step turns.
    isNgocSiAiKnowledgeQuestion(prompt) || isNgocSiAiContextualFollowUp(prompt) ->
        NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME
    else -> when (selectNgocSiAiThinkingLevel(prompt)) {
        ThinkingLevel.HIGH -> NGOC_SI_AI_REASONING_MODEL_NAME
        ThinkingLevel.MEDIUM -> NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME
        else -> NGOC_SI_AI_FAST_CHAT_MODEL_NAME
    }
}

/**
 * Use only model-supported thinking levels: Flash-Lite MINIMAL, Gemini 3.8 Flash MEDIUM,
 * and Gemini 4 Hydrogen HIGH (its supported default level).
 */
@Suppress("UNUSED_PARAMETER")
internal fun selectNgocSiAiGenerationThinkingLevel(
    prompt: String,
    offersAppCommandTool: Boolean = false,
    modelName: String = selectNgocSiAiModelName(prompt, offersAppCommandTool),
    forceMultimodalReasoning: Boolean = false
): ThinkingLevel {
    val requestedLevel = selectNgocSiAiThinkingLevel(prompt)
    return when {
        modelName == NGOC_SI_AI_FAST_CHAT_MODEL_NAME -> ThinkingLevel.MINIMAL
        // Gemini 3.8 Flash does not support LOW; MEDIUM is its supported minimum.
        modelName == NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME -> ThinkingLevel.MEDIUM
        modelName == NGOC_SI_AI_REASONING_MODEL_NAME -> ThinkingLevel.HIGH
        else -> requestedLevel
    }
}

/** Maximum thinking is opt-in; generic "deep" or "finish the task" wording uses MEDIUM. */
internal fun requiresMaximumNgocSiAiThinking(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val explicitMaximumMarkers = listOf(
        "suy nghi that sau",
        "suy nghi toi da",
        "suy luan toi da",
        "muc suy luan cao nhat",
        "phan tich o muc toi da",
        "bai toan rat phuc tap",
        "chung minh toan hoc phuc tap",
        "maximum reasoning",
        "deepest reasoning"
    )
    return explicitMaximumMarkers.any(normalized::contains)
}

internal const val NGOC_SI_AI_SHORT_REPLY_MAX_OUTPUT_TOKENS = 384
internal const val NGOC_SI_AI_SINGER_IDENTIFICATION_MAX_OUTPUT_TOKENS = 1_024
internal const val NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_OUTPUT_TOKENS = 1_024
internal const val NGOC_SI_AI_VIDEO_OVERVIEW_MAX_OUTPUT_TOKENS = 4_096
// Detailed audio/video evidence reports need room for speaker-separated timestamps and caveats.
internal const val NGOC_SI_AI_DETAILED_VIDEO_MAX_OUTPUT_TOKENS = 8_192
internal const val NGOC_SI_AI_KNOWLEDGE_REPLY_MAX_OUTPUT_TOKENS = 768
internal const val NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS = 1_024
internal const val NGOC_SI_AI_DEEP_REPLY_MAX_OUTPUT_TOKENS = 2_048

internal fun isNgocSiAiMultimodalVideoAnalysisRequest(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val analysisIntent = listOf(
        "phan tich", "mo ta", "so sanh", "cach hat", "chat giong",
        "giong hat", "loi bai hat", "cam xuc", "canh quay", "noi dung video",
        "dau hieu nghe duoc", "nghe duoc trong ban thu", "nhung gi nghe duoc",
        "dieu gi nghe duoc", "phan biet dieu gi chua the xac minh",
        "chua the xac minh",
        // Identifying the current track or vocalist also requires the actual media,
        // not only a title/artist field copied from the player.
        "ten bai hat", "ten ca khuc", "bai nay ten gi", "ai dang hat",
        "ai hat bai nay", "nguoi dang hat", "ca si trong video",
        "nhan dien bai hat", "nhan dien ca si", "ten nguoi hat"
    ).any(normalized::contains)
    // A generic discussion about singers or vocal technique is not automatically
    // a request to inspect the currently playing media. Require an explicit media
    // reference so ordinary singer comparisons stay on the medium text route.
    val mediaContext = listOf(
        "video", "youtube", "mv", "bai hat", "ca khuc",
        "ban thu", "loi bai hat", "dang nghe", "dang phat",
        "bai nay", "video nay", "ca si trong video"
    ).any(normalized::contains)
    return analysisIntent && mediaContext
}

/**
 * Classifies broad video overviews separately from detailed evidence requests.
 * All attached-video requests are routed to Gemini 4 Hydrogen; this helper controls
 * the compact first-pass prompt and output budget, not the model tier.
 */
internal fun isNgocSiAiQuickVideoOverviewRequest(prompt: String): Boolean {
    if (!isNgocSiAiMultimodalVideoAnalysisRequest(prompt)) return false
    val normalized = stripNgocSiAiDirectIntentWakePrefix(
        normalizeNgocSiAiVoicePhrase(prompt)
    )
    val detailedEvidenceMarkers = listOf(
        "phan tich ky", "phan tich sau", "phan tich chuyen sau",
        "suy nghi that sau", "suy nghi that ky", "suy nghi toi da",
        "suy luan toi da", "muc suy luan cao nhat", "phan tich o muc toi da",
        "maximum reasoning", "deepest reasoning", "kiem tra toan dien",
        "dau hieu nghe duoc", "nghe duoc", "ban thu",
        "cach hat", "chat giong", "giong hat", "loi bai hat",
        "ten bai hat", "ten ca khuc", "ai dang hat", "ai hat bai nay",
        "nhan dien bai hat", "nhan dien ca si", "ten nguoi hat",
        "so sanh", "cam xuc", "canh quay", "hinh anh",
        "moc thoi gian", "timestamp", "chi tiet", "chi ra"
    )
    return detailedEvidenceMarkers.none(normalized::contains)
}

/**
 * A focused "who is singing?" question needs only a cautious name-or-unknown answer.
 * Keep requests for vocal analysis, comparisons, lyrics, timestamps or explicit evidence
 * on the stronger Flash path.
 */
/** Detailed singer evidence requests need separate speaker/time evidence, not a compact name-only reply. */
internal fun isNgocSiAiDetailedSingerEvidenceRequest(prompt: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val detailedEvidenceMarkers = listOf(
        "giong nam", "giong nu", "giong nam va giong nu",
        "thoi diem tung nguoi hat", "tung nguoi hat",
        "bang chung am thanh", "dau hieu am thanh",
        "moc thoi gian", "thoi gian tung nguoi"
    )
    return detailedEvidenceMarkers.any(normalized::contains)
}

internal fun isNgocSiAiQuickSingerIdentificationRequest(prompt: String): Boolean {
    if (!NgocSiAiPlaybackQuestionRules.isYoutubeSingerIdentificationQuestion(prompt, "YouTube")) {
        return false
    }
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    if (normalized.length > 180) return false
    val detailedMarkers = listOf(
        "phan tich", "so sanh", "cach hat", "chat giong",
        "loi bai hat", "dau hieu nghe duoc", "nghe duoc",
        "ban thu", "moc thoi gian", "timestamp", "chi tiet",
        "kiem tra toan dien", "suy nghi that sau", "suy nghi toi da"
    )
    return detailedMarkers.none(normalized::contains)
}

/** Video ingestion may take longer; extend only its deadline, not its reasoning tier. */
internal fun selectNgocSiAiRemoteTimeoutMillis(
    prompt: String,
    forceMultimodalReasoning: Boolean = false
): Long {
    val normalBudget = when (selectNgocSiAiThinkingLevel(prompt)) {
        ThinkingLevel.HIGH -> NGOC_SI_AI_DEEP_REMOTE_CONVERSATION_TIMEOUT_MILLIS
        ThinkingLevel.MEDIUM -> NGOC_SI_AI_COMPLEX_REMOTE_CONVERSATION_TIMEOUT_MILLIS
        else -> NGOC_SI_AI_REMOTE_CONVERSATION_TIMEOUT_MILLIS
    }
    return when {
        isNgocSiAiQuickSingerIdentificationRequest(prompt) ->
            NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS
        forceMultimodalReasoning ||
            isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt) ||
            isNgocSiAiMultimodalVideoAnalysisRequest(prompt) ->
            maxOf(normalBudget, NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS)
        else -> normalBudget
    }
}

/** Outer UI deadline must outlive the stream deadline, otherwise it cancels the stream first. */
internal fun selectNgocSiAiOuterRemoteTimeoutMillis(
    prompt: String,
    forceMultimodalReasoning: Boolean = false
): Long {
    val streamBudget = selectNgocSiAiRemoteTimeoutMillis(
        prompt,
        forceMultimodalReasoning = forceMultimodalReasoning
    )
    return if (
        forceMultimodalReasoning ||
        isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt) ||
        isNgocSiAiMultimodalVideoAnalysisRequest(prompt)
    ) streamBudget + NGOC_SI_AI_VIDEO_STREAM_TIMEOUT_GRACE_MILLIS else streamBudget
}

internal fun ngocSiAiRemoteTimeoutMessage(
    prompt: String,
    forceMultimodalReasoning: Boolean = false,
    hasEmittedPartialResponse: Boolean = false,
    outerDeadlineMillis: Long? = null
): String {
    val isVideoAnalysis =
        forceMultimodalReasoning ||
            isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt) ||
            isNgocSiAiMultimodalVideoAnalysisRequest(prompt)
    val seconds = selectNgocSiAiRemoteTimeoutMillis(
        prompt,
        forceMultimodalReasoning = forceMultimodalReasoning
    ) / 1_000L
    return if (isVideoAnalysis) {
        val stageMessage = if (hasEmittedPartialResponse) {
            "Gemini đã gửi một phần câu trả lời nhưng chưa hoàn tất."
        } else {
            "Ứng dụng chưa nhận được token trả lời đầu tiên; chưa xác minh được Gemini đã đọc xong video hay chưa."
        }
        if (outerDeadlineMillis != null) {
            val outerSeconds = outerDeadlineMillis.coerceAtLeast(0L) / 1_000L
            "Ứng dụng đã hết thời gian chờ tổng sau $outerSeconds giây trước khi luồng Gemini hoàn tất. " +
                "Ngân sách riêng cho luồng phân tích là $seconds giây; chưa xác định được thời gian bị tiêu tốn ở bước khởi tạo, " +
                "tiếp nhận video YouTube hay xử lý của Gemini. Mã: VIDEO_ANALYSIS_TIMEOUT. " +
                "$stageMessage Video vẫn có thể tiếp tục phát."
        } else {
            "Gemini chưa hoàn tất phân tích video sau $seconds giây. Mã: VIDEO_ANALYSIS_TIMEOUT. " +
                "$stageMessage Chưa đủ bằng chứng để kết luận lỗi quota hay mạng; video YouTube hiện tại vẫn có thể tiếp tục phát."
        }
    } else {
        "Máy chủ Gemini chưa hoàn tất câu trả lời sau $seconds giây. " +
            "Hãy thử câu hỏi ngắn hơn hoặc kiểm tra Internet; các lệnh điều khiển trên điện thoại vẫn hoạt động."
    }
}

/**
 * Describes the last confirmed stream stage when the caller's bounded video deadline expires.
 * A received chunk is not proof that the model has decoded the full video.
 */
internal fun buildNgocSiAiVideoStreamTimeoutDiagnostic(
    elapsedMillis: Long,
    chunkCount: Int,
    receivedFirstChunk: Boolean,
    receivedFirstText: Boolean
): String {
    val elapsedSeconds = elapsedMillis.coerceAtLeast(0L) / 1_000L
    val stage = when {
        receivedFirstText ->
            "Gemini đã gửi văn bản đầu tiên nhưng chưa hoàn tất luồng phân tích."
        receivedFirstChunk || chunkCount > 0 ->
            "Đã nhận $chunkCount chunk phản hồi nhưng chưa nhận được văn bản; chưa thể xác nhận nội dung video đã được phân tích."
        else ->
            "Chưa nhận được chunk phản hồi đầu tiên; chưa thể xác nhận Gemini đã tiếp nhận hoặc đọc nội dung video."
    }
    return "Gemini chưa hoàn tất phân tích video sau $elapsedSeconds giây. " +
        "Mã: VIDEO_ANALYSIS_TIMEOUT. Giai đoạn cuối: $stage " +
        "Chưa đủ bằng chứng để kết luận lỗi quota hay mạng; video YouTube vẫn có thể tiếp tục phát."
}

internal const val NGOC_SI_AI_VIDEO_HISTORY_TURNS = 3
internal const val NGOC_SI_AI_VIDEO_HISTORY_MESSAGE_MAX_CHARS = 420
internal const val NGOC_SI_AI_VIDEO_USER_PROMPT_MAX_CHARS = 1_200
internal const val NGOC_SI_AI_VIDEO_METADATA_MAX_CHARS = 1_200

/**
 * Keeps video analysis requests compact: use only a few relevant turns, discard
 * previous failure notices, and keep player metadata clearly separate from evidence.
 */
internal fun buildNgocSiAiVideoAnalysisRequestText(
    userPrompt: String,
    recentMessages: List<NgocSiAiMessage>,
    mediaContextInstruction: String? = null
): String {
    val compactHistory = recentMessages
        .filterNot { message ->
            message.content.contains("VIDEO_ANALYSIS_TIMEOUT", ignoreCase = true) ||
                (
                    message.role == "assistant" && (
                        message.content.contains("Gemini trực tuyến chưa phân tích được video", ignoreCase = true) ||
                            message.content.contains("Qwen3-0.6B", ignoreCase = true)
                        )
                    )
        }
        .takeLast(NGOC_SI_AI_VIDEO_HISTORY_TURNS)
        .joinToString("\n") { message ->
            val speaker = if (message.role == "assistant") "NGỌC SĨ AI" else "Người dùng"
            "${speaker}: ${message.content.trim().takeLast(NGOC_SI_AI_VIDEO_HISTORY_MESSAGE_MAX_CHARS)}"
        }

    return buildString {
        if (compactHistory.isNotBlank()) {
            append("Ngữ cảnh hội thoại gần đây (chỉ để hiểu câu tiếp diễn, không phải bằng chứng về nội dung video):\n")
            append(compactHistory)
            append("\n\n")
        }
        mediaContextInstruction.orEmpty().trim()
            .take(NGOC_SI_AI_VIDEO_METADATA_MAX_CHARS)
            .takeIf { it.isNotBlank() }
            ?.let {
                append("Metadata từ trình phát (chỉ tham khảo, không dùng làm bằng chứng quan sát): ")
                append(it)
                append("\n\n")
            }
        append("Yêu cầu hiện tại: ")
        append(userPrompt.trim().take(NGOC_SI_AI_VIDEO_USER_PROMPT_MAX_CHARS))
    }
}

/**
 * The newest request, not history length, determines the reasoning budget.
 * Deep markers opt into HIGH only for deliberate, demanding analysis; normal chat
 * and ordinary app commands retain their fast path.
 */
internal fun selectNgocSiAiThinkingLevel(prompt: String): ThinkingLevel {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val highIntentMarkers = listOf(
        "suy nghi that ky", "suy nghi that sau", "phan tich chuyen sau", "phan tich sau",
        "kiem tra toan dien", "kiem tra toan bo", "ra soat toan bo", "danh gia toan dien",
        "tim nguyen nhan goc", "thiet ke kien truc", "lap trinh phuc tap", "ma nguon",
        "kiem thu toan dien", "toi uu chuyen sau", "phan tich rui ro",
        "den khi hoan thanh", "hoan thien den khi"
    )
    if (normalized.length >= 420 || highIntentMarkers.any(normalized::contains)) {
        return ThinkingLevel.HIGH
    }

    val mediumIntentMarkers = listOf(
        "phan tich", "phan tich them", "phan tich ky hon",
        "giai thich chi tiet", "so sanh",
        "lap ke hoach", "chien luoc", "danh gia", "kiem tra ky",
        "tim nguyen nhan", "sua loi", "huong dan tung buoc",
        "bao cao", "tong hop", "lo trinh", "de xuat", "tu van"
    )
    // Multi-action requests need planning, even when the sentence is short.
    // Count distinct app-action categories so a single command such as "mở YouTube"
    // keeps the fast path while "tìm bài rồi phát và hẹn giờ" gets deeper reasoning.
    val appActionCategories = listOf(
        listOf("mo youtube", "mo radio", "mo drive", "mo thu vien", "mo tv", "mo playlist", "mo hang doi"),
        listOf("tim bai", "tim kiem", "tim youtube", "tim drive", "tim trong drive"),
        listOf("phat nhac", "phat bai", "phat video", "tam dung", "tiep theo", "chuyen bai", "tua "),
        listOf("hen gio", "dat hen gio", "huy hen gio")
    )
    val distinctAppActionCount = appActionCategories.count { category ->
        category.any { marker -> normalized.contains(marker) }
    }
    // Evidence-based video/audio questions need the multimodal reasoning path even
    // when the Vietnamese wording does not contain the generic word "phân tích".
    val needsMediumReasoning =
        normalized.length >= 180 ||
            mediumIntentMarkers.any { marker -> normalized.contains(marker) } ||
            isNgocSiAiMultimodalVideoAnalysisRequest(prompt) ||
            distinctAppActionCount >= 2
    return if (needsMediumReasoning) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
}

/** Use a compact token budget for everyday chat and retain capacity for complex requests. */
internal fun selectNgocSiAiMaxOutputTokens(
    prompt: String,
    forceMultimodalReasoning: Boolean = false
): Int = when {
    isNgocSiAiVideoCapabilityDiagnosticRequest(prompt) ||
        isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt) ->
        NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_OUTPUT_TOKENS
    forceMultimodalReasoning && isNgocSiAiQuickSingerIdentificationRequest(prompt) ->
        NGOC_SI_AI_SINGER_IDENTIFICATION_MAX_OUTPUT_TOKENS
    forceMultimodalReasoning && isNgocSiAiQuickVideoOverviewRequest(prompt) ->
        NGOC_SI_AI_VIDEO_OVERVIEW_MAX_OUTPUT_TOKENS
    forceMultimodalReasoning && (
        isNgocSiAiMultimodalVideoAnalysisRequest(prompt) ||
            isNgocSiAiDetailedSingerEvidenceRequest(prompt)
        ) ->
        NGOC_SI_AI_DETAILED_VIDEO_MAX_OUTPUT_TOKENS
    selectNgocSiAiThinkingLevel(prompt) == ThinkingLevel.HIGH -> NGOC_SI_AI_DEEP_REPLY_MAX_OUTPUT_TOKENS
    selectNgocSiAiThinkingLevel(prompt) == ThinkingLevel.MEDIUM || forceMultimodalReasoning ->
        NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS
    isNgocSiAiKnowledgeQuestion(prompt) || isNgocSiAiContextualFollowUp(prompt) ->
        NGOC_SI_AI_KNOWLEDGE_REPLY_MAX_OUTPUT_TOKENS
    else -> NGOC_SI_AI_SHORT_REPLY_MAX_OUTPUT_TOKENS
}

/**
 * Attach the large app-command tool schema only when the newest message appears to request
 * an app action. Ordinary knowledge questions can use streamed text generation directly.
 */
private fun isContextualNgocSiAiSearchOnlyFollowUp(normalizedPrompt: String): Boolean {
    var phrase = stripNgocSiAiDirectIntentWakePrefix(normalizedPrompt).removePrefix("hay ").trim()
    val prefix = listOf("tim kiem ", "tim ", "kiem ").firstOrNull(phrase::startsWith) ?: return false
    phrase = phrase.removePrefix(prefix).trim()
    val nonSearchSuffix = Regex(
        """(?:^|\s)(?:roi|va|sau do|then)\s+(?:phat|play)(?:\s|$)|(?:^|\s)(?:phat|play)\s+(?:luon|di)(?:$|\s)"""
    )
    if (nonSearchSuffix.containsMatchIn(normalizedPrompt)) return false
    return phrase in setOf(
        "tuong tu", "giong vay", "giong nhu vay",
        "bai tuong tu", "bai hat tuong tu", "nhac tuong tu", "video tuong tu",
        "bai do", "bai hat do", "nhac do", "video do",
        "bai vua tim", "bai vua roi", "video vua tim", "video vua roi",
        "ket qua vua tim", "ket qua vua roi"
    ) || Regex(
        """^(?:bai hat|bai|nhac|video)\s+(?:tuong tu|giong vay|giong nhu vay)(?:\s+(?:voi|nhu)\s+(?:bai hat|bai|nhac|video)\s+(?:do|ay|vua roi|vua tim))?$"""
    ).matches(phrase)
}

internal fun shouldOfferNgocSiAiAppCommandTool(
    prompt: String,
    previousMessages: List<NgocSiAiMessage> = emptyList()
): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val intentText = stripNgocSiAiDirectIntentWakePrefix(normalized)

    // Current-track identity questions are read-only lookups, never app actions.
    // Keep a normalized exact-phrase fallback so short ASR variants cannot be captured
    // by the broad action-verb matcher ("nghe" + "bài hát").
    val readOnlyCurrentTrackQuestions = setOf(
        "bai hat dang nghe la gi",
        "bai dang nghe la gi",
        "bai hat dang phat la gi",
        "bai dang phat la gi",
        "dang nghe bai gi",
        "dang phat bai gi",
        "ten bai hat dang nghe la gi",
        "ten bai hat dang phat la gi",
        "ten bai dang nghe la gi",
        "ten bai dang phat la gi",
        "ten ca khuc dang nghe la gi",
        "ten ca khuc dang phat la gi",
        "bai nay ten gi",
        "bai hat nay ten gi",
        "ai dang hat bai nay",
        "ai hat bai nay",
        "ai la nguoi hat bai nay",
        "nguoi dang hat bai nay",
        "bai nay do ai hat",
        "ca si nao dang hat bai nay"
    )
    if (
        isNgocSiAiSongOrSingerIdentificationRequest(prompt) ||
        intentText in readOnlyCurrentTrackQuestions
    ) return false

    // Accent removal makes "đừng" and "dừng" identical. Reject clear negative
    // navigation/search verbs here, while preserving "đừng phát nhạc nữa" as
    // a possible explicit stop request handled by the command router.
    val negativeImperativePrefixes = listOf(
        "dung mo ", "dung vao ", "dung bat ", "dung tim ",
        "dung chuyen ", "dung tua ", "dung lui ", "dung choi ", "dung tat "
    )
    if (negativeImperativePrefixes.any(intentText::startsWith)) return false

    // Negative preferences are not consent to control the player or navigate.
    val negativeStatementPrefixes = listOf(
        "toi khong muon ", "minh khong muon ", "khong muon ",
        "toi khong can ", "minh khong can ", "khong can ",
        "toi khong thich ", "minh khong thich ",
        "toi khong nghe ", "minh khong nghe "
    )
    if (negativeStatementPrefixes.any(intentText::startsWith)) return false

    // Declarative listening preferences are not app commands. A separate imperative
    // clause ("... rồi tìm bài ...") still exposes the tool for that explicit action.
    val preferenceStatementPrefixes = listOf(
        "toi thich ", "minh thich ", "toi rat thich ", "minh rat thich ",
        "toi hay nghe ", "minh hay nghe ", "toi thuong nghe ", "minh thuong nghe ",
        "toi dang nghe ", "minh dang nghe ", "toi nghe ", "minh nghe "
    )
    if (preferenceStatementPrefixes.any(intentText::startsWith)) {
        val actionClauses = intentText.split(
            Regex("""\s+(?:va|roi|sau do|nhung|hay|then|and)\s+|[,;]\s*""")
        ).drop(1)
        return actionClauses.any(::hasDirectNgocSiAiAppActionIntent)
    }
    // Questions asking for an explanation should never become app actions.
    val informationalPrefixes = listOf(
        "vi sao ", "tai sao ", "lam sao ", "lam the nao ",
        "cach nao ", "ke cho toi nghe ", "cho toi biet ", "la gi ",
        "huong dan ", "chi toi cach ", "noi cho toi cach ",
        "giai thich cach ", "toi muon biet cach ", "cach de "
    )
    // Check the wake-word-stripped phrase. Using the original text here allowed
    // "AI, làm thế nào để mở YouTube?" to expose the action tool accidentally.
    if (informationalPrefixes.any(intentText::startsWith)) return false
    val howToQuestionMarkers = listOf(" nhu the nao", " bang cach nao")
    if (howToQuestionMarkers.any(intentText::contains)) return false



    if (isContextualNgocSiAiSearchOnlyFollowUp(intentText)) {
        return resolveNgocSiAiContextualSearchOnlyAction(intentText, previousMessages) != null
    }
    // A confirmed active YouTube item makes short transport aliases actionable.
    // Resolve this before the generic direct-intent matcher, which needs a longer verb.
    if (resolveNgocSiAiContextualYoutubeTransportAction(prompt, previousMessages) != null) {
        return true
    }
    // A bare "tiếp tục" is a conversational continuation unless the immediately
    // preceding assistant offered one explicit app action or an active YouTube item
    // resolved above. Do not attach the large app-tool schema to an ambiguous follow-up.
    val continuationOnlyPhrases = setOf(
        "tiep tuc", "tiep tuc di", "tiep tuc nhe",
        "tiep nua", "lam tiep", "lam tiep di", "lam tiep nhe",
        "noi tiep", "noi tiep di", "noi tiep nhe"
    )
    if (intentText in continuationOnlyPhrases) {
        return isConfirmedNgocSiAiContextualAction(normalized, previousMessages)
    }
    if (hasDirectNgocSiAiAppActionIntent(intentText)) return true
    if (isConfirmedNgocSiAiContextualAction(normalized, previousMessages)) return true
    return hasContextualNgocSiAiAppActionFollowUp(intentText, previousMessages)
}

/**
 * Resolves a "find a similar / that one" follow-up to a source-specific SEARCH action.
 * This intentionally returns only search actions: a search-only utterance can never
 * be upgraded into autoplay just because the model selected a playback action.
 *
 * The latest assistant answer must name one supported source and one positive media
 * result. Multi-result, cross-source, negative-result, and unsupported-source contexts
 * remain conversational so the assistant can ask for clarification.
 */
internal fun resolveNgocSiAiContextualSearchOnlyAction(
    prompt: String,
    previousMessages: List<NgocSiAiMessage>
): String? {
    if (previousMessages.lastOrNull()?.role != "assistant") return null

    var intent = stripNgocSiAiDirectIntentWakePrefix(normalizeNgocSiAiVoicePhrase(prompt))
    intent = intent.removePrefix("hay ").trim()
    val searchPrefix = listOf("tim kiem ", "tim ", "kiem ")
        .firstOrNull(intent::startsWith) ?: return null
    val target = intent.removePrefix(searchPrefix).trim()
    if (target.isBlank()) return null

    // Explicit "then play" wording is not search-only and must use the dedicated
    // search-and-play flow instead of this source-preserving override.
    val autoplaySuffix = Regex(
        """(?:^|\s)(?:roi|va|sau do|then)\s+(?:phat|play)(?:\s|$)|(?:^|\s)(?:phat|play)\s+(?:luon|di)(?:$|\s)"""
    )
    if (autoplaySuffix.containsMatchIn(intent)) return null

    val referenceTargets = setOf(
        "tuong tu", "giong vay", "giong nhu vay",
        "bai tuong tu", "bai hat tuong tu", "nhac tuong tu", "video tuong tu",
        "bai giong vay", "bai hat giong vay", "nhac giong vay", "video giong vay",
        "bai do", "bai hat do", "nhac do", "video do",
        "bai ay", "bai hat ay", "video ay",
        "bai vua tim", "bai vua roi", "video vua tim", "video vua roi",
        "ket qua vua tim", "ket qua vua roi"
    )
    val matchesReference = target in referenceTargets || Regex(
        """^(?:bai hat|bai|nhac|video)\s+(?:tuong tu|giong vay|giong nhu vay)(?:\s+(?:voi|nhu)\s+(?:bai hat|bai|nhac|video)\s+(?:do|ay|vua roi|vua tim))?$"""
    ).matches(target)
    if (!matchesReference) return null

    val assistant = normalizeNgocSiAiVoicePhrase(previousMessages.last().content)
    val recentContext = previousMessages.takeLast(4)
        .joinToString(" ") { normalizeNgocSiAiVoicePhrase(it.content) }

    val ambiguousMarkers = listOf(
        "nhieu ket qua", "nhieu bai", "nhieu video", "nhieu lua chon",
        "mot so bai", "mot vai bai", "mot so video", "mot vai video",
        "cac bai hat", "cac video", "cac lua chon", "nhung bai hat",
        "nhung video", "danh sach bai", "danh sach video", "ket qua gom"
    )
    val multipleCount = Regex(
        """(?:^|\s)(?:[2-9]|[1-9]\d+|hai|ba|bon|tu|nam|sau|bay|tam|chin|muoi)\s+(?:bai|video|ket qua|lua chon)"""
    )
    if (ambiguousMarkers.any(assistant::contains) || multipleCount.containsMatchIn(assistant)) return null

    val negativeResultMarkers = listOf(
        "khong tim thay", "khong co ket qua", "chua tim thay",
        "khong co bai", "khong co video", "tim kiem that bai", "gap loi khi tim"
    )
    if (negativeResultMarkers.any(assistant::contains)) return null

    val positiveResultMarkers = listOf("tim thay", "da tim", "dang phat", "dang mo", "ket qua la")
    val mediaMarkers = listOf("video", "bai hat", "bai nhac", "nhac", "tep", "file", "playlist")
    if (positiveResultMarkers.none(assistant::contains) ||
        mediaMarkers.none(assistant::contains)
    ) return null

    val families = listOf(
        "youtube" to listOf("youtube"),
        "drive" to listOf("google drive", "drive"),
        "online" to listOf("audius", "jamendo", "online", "truc tuyen", "tren mang")
    )
    val matches = families.filter { (_, markers) ->
        markers.any { marker ->
            Regex("""(?:^|\s)${Regex.escape(marker)}(?:$|\s|\d)""")
                .containsMatchIn(assistant)
        }
    }
    if (matches.size != 1) return null

    // The recent transcript must also be app/media-related; do not bind old topics.
    val recentAppMarkers = listOf("youtube", "drive", "online", "audius", "jamendo", "video", "bai hat", "nhac")
    if (recentAppMarkers.none(recentContext::contains)) return null

    return when (matches.single().first) {
        "youtube" -> "search_youtube"
        "drive" -> "search_drive"
        "online" -> "search_online_music"
        else -> null
    }
}

/**
 * Reject generic reference words as a search query. If Gemini cannot turn the recent
 * item into a concrete title, artist, station or keyword, do not search for "bài tương tự".
 */
internal fun isNgocSiAiContextualSearchQuerySpecificEnough(query: String): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(query)
    if (normalized.length < 3) return false
    return normalized !in setOf(
        "tuong tu", "giong vay", "giong nhu vay",
        "bai", "bai hat", "bai nhac", "bai tuong tu",
        "bai hat tuong tu", "nhac", "nhac tuong tu", "video",
        "video tuong tu", "bai vua tim", "bai vua roi",
        "video vua tim", "video vua roi", "ket qua vua tim",
        "ket qua vua roi", "tim bai tuong tu", "tim bai hat tuong tu",
        "tim nhac tuong tu", "tim video tuong tu",
        "similar song", "similar songs", "similar music", "similar video",
        "similar videos", "find similar", "find similar songs",
        "same song", "like this"
    )
}

/**
 * Preserve YouTube as the transport source for short follow-ups only when the
 * immediately preceding assistant message confirms a single, currently playing
 * or paused YouTube video. Search results and explanatory mentions are not enough.
 */
internal fun resolveNgocSiAiContextualYoutubeTransportAction(
    prompt: String,
    previousMessages: List<NgocSiAiMessage>
): String? {
    if (previousMessages.lastOrNull()?.role != "assistant") return null

    val intent = stripNgocSiAiDirectIntentWakePrefix(
        normalizeNgocSiAiVoicePhrase(prompt)
    ).removePrefix("hay ").trim()
    if (intent.isBlank() || intent.length > 100) return null
    // Negative phrasing is not permission to issue a playback command. Accent
    // normalization makes "đừng" and "dừng" identical, so reject negative verb
    // combinations rather than every phrase beginning with "dừng".
    // Vietnamese ASR can collapse "dừng" (stop) and "đừng" (do not)
    // into the same unaccented token. Inspect the original transcript first:
    // explicit "đừng ..." is always negative; explicit "dừng phát/chơi" is a
    // valid pause command; unaccented "dung ..." remains ambiguous and is rejected.
    val rawPrompt = prompt.lowercase()
    val explicitNegativePhrase = Regex(
        """(?:^|[\s,])đừng\s+(?:phát|chơi|chuyển)(?:\s|$)"""
    ).containsMatchIn(rawPrompt)
    if (explicitNegativePhrase) return null
    val explicitStopPhrase = Regex(
        """(?:^|[\s,])dừng\s+(?:phát|chơi)(?:\s|$)"""
    ).containsMatchIn(rawPrompt)
    val ambiguousStopPrefixes = listOf("dung phat", "dung choi", "dung chuyen")
    if (
        ambiguousStopPrefixes.any(intent::startsWith) &&
        !explicitStopPhrase
    ) return null

    val negativeImperativePrefixes = listOf(
        "khong ", "dung mo", "dung tim", "dung bat", "dung tua", "dung lui"
    )
    if (negativeImperativePrefixes.any { intent == it.trim() || intent.startsWith(it) }) return null

    val explicitOtherSources = listOf(
        "google drive", "drive", "radio", "vov", "voh", "tv", "vtv",
        "htv", "thvl", "audius", "jamendo", "online", "truc tuyen",
        "trong dien thoai", "tren dien thoai", "thu vien", "media3", "mp3"
    )
    if (explicitOtherSources.any { marker ->
        Regex("""(?:^|\s)${Regex.escape(marker)}(?:$|\s|\d)""")
            .containsMatchIn(intent)
    }) return null

    val assistant = normalizeNgocSiAiVoicePhrase(previousMessages.last().content)
    fun hasToken(marker: String): Boolean =
        Regex("""(?:^|\s)${Regex.escape(marker)}(?:$|\s|\d)""")
            .containsMatchIn(assistant)

    if (!hasToken("youtube") || !hasToken("video")) return null

    // Do not inherit YouTube when the same answer also points to another source.
    val otherSources = listOf(
        "google drive", "drive", "radio", "vov", "voh", "tv", "vtv",
        "htv", "thvl", "audius", "jamendo", "online", "truc tuyen",
        "trong dien thoai", "tren dien thoai", "thu vien", "media3", "mp3"
    )
    if (otherSources.any(::hasToken)) return null

    // A search result is not necessarily the active player item. Only a confirmed
    // playback/pause status authorizes transport-source inheritance.
    val isPlaying = assistant.contains("dang phat")
    val isPaused = assistant.contains("dang tam dung") || assistant.contains("da tam dung")
    if (!isPlaying && !isPaused) return null
    if (assistant.contains("chua phat") || assistant.contains("chua co video")) return null

    val multipleResultMarkers = listOf(
        "nhieu video", "cac video", "mot so video", "mot vai video",
        "danh sach video", "nhung video", "nhieu ket qua"
    )
    val explicitMultipleCount = Regex(
        """(?:^|\s)(?:[2-9]|[1-9]\d+|hai|ba|bon|tu|nam|sau|bay|tam|chin|muoi)\s+video"""
    ).containsMatchIn(assistant)
    if (multipleResultMarkers.any(assistant::contains) || explicitMultipleCount) return null

    val pauseIntent = listOf(
        "tam dung", "tam ngung", "pause", "ngung lai", "ngung video",
        "ngung no", "dung lai", "dung video", "dung phat", "dung choi",
        "dung youtube", "dung no", "stop"
    ).any(intent::contains)
    if (pauseIntent) return "youtube_pause"

    val previousIntent = listOf(
        "bai truoc", "video truoc", "quay lai video", "quay lai bai",
        "tro ve bai truoc", "previous"
    ).any(intent::contains)
    if (previousIntent) return "youtube_previous"

    val nextIntent = listOf(
        "tiep theo", "ke tiep", "chuyen bai", "chuyen video",
        "qua bai", "qua video", "bo qua video", "next", "skip"
    ).any(intent::contains)
    if (nextIntent) return "youtube_next"

    val playIntent = intent in setOf("phat", "choi", "tiep tuc", "resume", "play") ||
        listOf(
            "phat ", "choi ", "nghe tiep", "tiep tuc phat", "tiep tuc", "resume", "play"
        ).any(intent::contains)
    if (playIntent && (isPaused || isPlaying)) return "youtube_play"

    return null
}

private fun hasContextualNgocSiAiAppActionFollowUp(
    normalizedPrompt: String,
    previousMessages: List<NgocSiAiMessage>
): Boolean {
    if (previousMessages.lastOrNull()?.role != "assistant") return false
    val prompt = normalizedPrompt.trim()
    if (prompt.isBlank() || prompt.length > 120) return false

    // Questions about a referenced item remain conversation, not permission to act.
    val informationalPrefixes = listOf(
        "vi sao ", "tai sao ", "lam sao ", "lam the nao ",
        "giai thich ", "tim hieu ", "co nen ", "co phai ",
        "no la gi", "cai do la gi", "bai do la gi"
    )
    if (informationalPrefixes.any(prompt::startsWith) || prompt.endsWith(" thi sao")) {
        return false
    }
    if (
        prompt.endsWith(" khong") &&
        !prompt.startsWith("ban co the ") &&
        !prompt.startsWith("co the ") &&
        !prompt.startsWith("toi muon ") &&
        !prompt.startsWith("minh muon ")
    ) return false

    // Only short, explicit references are resolved from the immediately recent transcript.
    val references = listOf(
        "no", "cai do", "cai nay", "bai do", "bai nay", "bai vua roi",
        "video do", "video nay", "video vua roi", "noi dung do",
        "ket qua do", "lua chon do", "kenh do", "dai do",
        "playlist do", "bai ay", "video ay",
        "bai vua tim", "video vua tim", "ket qua vua tim",
        "ket qua vua roi", "bai tuong tu", "video tuong tu",
        "nhac tuong tu", "giong bai do", "giong vay"
    )
    val paddedPrompt = " $prompt "
    if (references.none { paddedPrompt.contains(" $it ") }) return false

    val actionVerbs = listOf(
        "phat", "choi", "mo", "tim", "them", "luu", "dua",
        "chuyen", "tua", "tam dung", "dung lai", "bat", "tat",
        "nghe", "tiep theo"
    )
    if (actionVerbs.none { paddedPrompt.contains(" $it ") }) return false

    val recentContext = previousMessages.takeLast(4)
        .joinToString(" ") { normalizeNgocSiAiVoicePhrase(it.content) }
    val latestAssistantContext = normalizeNgocSiAiVoicePhrase(
        previousMessages.last().content
    )
    val appContextMarkers = listOf(
        "youtube", "video", "bai hat", "bai nhac", "radio",
        "google drive", "drive", "playlist", "hang doi",
        "kenh", "vov", "voh", "vtv", "htv", "thvl"
    )
    // A follow-up may inherit a source only when the immediately preceding
    // assistant answer identifies exactly one source family. Generic words
    // such as "bài hát" or "video" describe media, not its playback source.
    val sourceFamilies = listOf(
        listOf("youtube"),
        listOf("google drive", "drive"),
        listOf("radio", "vov", "voh"),
        listOf("tv", "vtv", "htv", "thvl", "vtvgo", "htvm"),
        listOf("audius", "jamendo", "online", "truc tuyen"),
        listOf("trong dien thoai", "tren dien thoai", "trong may", "thu vien", "media3", "local", "mp3")
    )
    val identifiedSourceFamilies = sourceFamilies.count { family ->
        family.any { marker ->
            Regex("""(?:^|\s)${Regex.escape(marker)}(?:$|\s|\d)""")
                .containsMatchIn(latestAssistantContext)
        }
    }
    // A short reference is unsafe when the last answer lists multiple candidates,
    // even if every candidate comes from the same source. Require clarification first.
    val ambiguousResultMarkers = listOf(
        "nhieu ket qua", "nhieu bai", "nhieu video", "nhieu lua chon",
        "mot so bai", "mot vai bai", "mot so video", "mot vai video",
        "cac bai hat", "cac video", "cac lua chon", "nhung bai hat",
        "nhung video", "danh sach bai", "danh sach video", "ket qua gom"
    )
    val hasExplicitMultipleCount = Regex(
        """(?:^|\s)(?:[2-9]|[1-9]\d+|hai|ba|bon|tu|nam|sau|bay|tam|chin|muoi)\s+(?:bai|video|ket qua|lua chon)"""
    ).containsMatchIn(latestAssistantContext)
    if (ambiguousResultMarkers.any(latestAssistantContext::contains) || hasExplicitMultipleCount) {
        return false
    }

    // An old user request mentioning YouTube is not enough: the immediately
    // preceding assistant answer must identify one source and one clear candidate.
    return appContextMarkers.any(recentContext::contains) &&
        identifiedSourceFamilies == 1
}

/**
 * Identifies a short confirmation for an immediately preceding, explicit app-action offer.
 * The UI uses this before local small-talk fallbacks so consent is not swallowed offline.
 */
internal fun isNgocSiAiContextualActionConfirmation(
    prompt: String,
    previousMessages: List<NgocSiAiMessage>
): Boolean {
    val normalized = normalizeNgocSiAiVoicePhrase(prompt)
    val informationalPrefixes = listOf(
        "vi sao ", "tai sao ", "lam sao ", "lam the nao ",
        "cach nao ", "ke cho toi nghe ", "cho toi biet ", "la gi "
    )
    if (informationalPrefixes.any { prefix -> normalized.startsWith(prefix) }) return false
    // The confirmation allowlist below is deliberately exact. Do not run the broad
    // direct-intent matcher first: generic confirmations such as "tiếp tục" overlap
    // command markers but are safe only when the prior assistant explicitly asked.
    return isConfirmedNgocSiAiContextualAction(normalized, previousMessages)
}

/**
 * Removes a leading wake word before distinguishing a spoken preference from a command.
 */
internal fun stripNgocSiAiDirectIntentWakePrefix(normalized: String): String {
    val prefixes = listOf(
        "hey ngoc si ai ", "hey ai ", "ok ai ", "alo ai ",
        "ngoc si ai ", "ngoc si al ", "ai oi ", "ai ", "al ", "a l "
    )
    val prefix = prefixes.firstOrNull(normalized::startsWith) ?: return normalized
    return normalized.removePrefix(prefix).trim()
}

/** Deterministic intent gate for explicit app actions; does not use fuzzy matching. */
private fun hasDirectNgocSiAiAppActionIntent(normalized: String): Boolean {
    val explicitActionMarkers = listOf(
        "mo youtube", "mo radio", "mo drive", "mo thu vien", "mo tv", "mo muc",
        "vao youtube", "vao radio", "vao drive", "vao thu vien", "vao tv",
        "chuyen sang youtube", "chuyen sang radio", "chuyen sang drive",
        "chuyen sang tv", "chuyen qua youtube", "chuyen qua radio",
        "bat radio", "bat nhac", "bat video", "bat tieng", "tat tieng",
        "phat nhac", "phat bai", "phat video", "cho phat", "choi nhac", "choi bai",
        "muon nghe", "nghe bai", "nghe nhac", "nghe radio", "nghe youtube",
        "tam dung", "tam ngung", "dung lai", "dung video", "dung nhac",
        "ngung lai", "ngung video", "ngung nhac",
        "tiep theo", "tiep di", "tiep nhe", "tiep tuc",
        "chuyen bai", "qua bai", "bai tiep", "bai truoc", "tua ", "tua lui",
        "lui ", "quay lai", "nhay toi", "tang am luong", "giam am luong",
        "tang tieng", "giam tieng", "to hon", "nho hon", "am luong",
        "tim bai hat", "tim kiem bai hat", "tim youtube", "tim tren youtube",
        "tim drive", "tim google drive", "tim trong drive", "search drive",
        "them bai hat", "them bai", "vao hang doi",
        "them tat ca bai trong hang doi vao playlist",
        "them toan bo bai trong hang doi vao playlist",
        "luu tat ca bai trong hang doi vao playlist",
        "luu toan bo hang doi vao playlist",
        "luu bai nay vao playlist", "them bai nay vao playlist",
        "them bai dang nghe vao playlist", "luu bai dang nghe vao playlist",
        "dat hen gio", "hen gio tat", "huy hen gio", "them vao yeu thich",
        "luu vao yeu thich", "them bai dang phat vao yeu thich",
        "them bai vao yeu thich", "luu bai", "luu video", "phat radio", "mo kenh",
        "mo playlist", "phat playlist", "mo hang doi", "xem hang doi",
        "chon bai", "chon playlist", "youtube play", "youtube pause", "youtube next",
        "youtube previous", "play ", "pause", "stop ", "skip ", "seek ",
        "next", "previous", "resume", "volume", "mute", "unmute", "shuffle", "repeat"
    )
    if (explicitActionMarkers.any { marker -> normalized.contains(marker) }) return true

    // Natural Vietnamese commands often put the verb and target in different positions.
    val actionVerbs = listOf(
        "mo ", "vao ", "chuyen ", "bam ", "bat ", "tat ", "phat ", "choi ",
        "nghe ", "tim ", "chon ", "tang ", "giam ", "them vao", "them bai", "luu ",
        "hen gio", "dieu khien", "kiem soat", "di den", "dua toi", "truy cap"
    )
    val appTargets = listOf(
        "youtube", "video", "drive", "radio", "tv", "thu vien", "playlist",
        "hang doi", "nhac", "bai hat", "trinh phat", "kenh", "am luong", "tieng", "yeu thich"
    )
    return actionVerbs.any { verb -> normalized.contains(verb) } &&
        appTargets.any { target -> normalized.contains(target) }
}

/**
 * Allows a short confirmation to continue only the immediately preceding, explicit
 * yes/no offer to perform an app action. General acknowledgements remain ordinary chat.
 */
private fun isConfirmedNgocSiAiContextualAction(
    normalizedPrompt: String,
    previousMessages: List<NgocSiAiMessage>
): Boolean {
    val wakePrefixes = listOf(
        "hey ngoc si ", "ok ngoc si ", "alo ngoc si ", "ngoc si oi ", "ngoc si ",
        "hey ai ", "ok ai ", "alo ai ", "ai oi ", "ai "
    )
    var confirmation = normalizedPrompt
    val wakePrefix = wakePrefixes.firstOrNull { confirmation.startsWith(it) }
    if (wakePrefix != null) confirmation = confirmation.removePrefix(wakePrefix).trim()

    val confirmations = setOf(
        "lam di", "lam luon di", "thuc hien di", "tien hanh di",
        "dong y", "ok", "oke", "duoc", "duoc roi", "vang", "uh", "u",
        "dung vay", "chinh xac", "tiep tuc",
        "ok lam di", "duoc lam di", "dong y lam di",
        "duoc tien hanh di", "ok tien hanh di"
    )
    if (confirmation !in confirmations) return false

    val previousAssistant = previousMessages.lastOrNull()
        ?.takeIf { it.role == "assistant" }
        ?: return false
    val assistantText = previousAssistant.content
    val assistantNormalized = normalizeNgocSiAiVoicePhrase(assistantText)
    val isQuestion = assistantText.contains("?") ||
        assistantNormalized.endsWith(" khong") ||
        assistantNormalized.endsWith(" chu") ||
        assistantNormalized.endsWith(" nhe")
    if (!isQuestion) return false

    val asksForConfirmation = listOf(
        "ban muon minh", "ban co muon minh", "minh co the",
        "hay de minh", "ban xac nhan", "ban dong y"
    ).any { assistantNormalized.contains(it) }
    if (!asksForConfirmation) return false

    // Do not treat consent to receive an explanation as consent to change app state.
    val explanationOfferMarkers = listOf(
        "huong dan", "giai thich", "chi cach", "noi ro", "cach mo",
        "cach bat", "cach dung", "cach tim"
    )
    if (explanationOfferMarkers.any { marker -> assistantNormalized.contains(marker) }) return false

    val assistantOffersAction = hasDirectNgocSiAiAppActionIntent(assistantNormalized)
    val previousUserRequestedAction = previousMessages.dropLast(1)
        .lastOrNull { it.role == "user" }
        ?.content
        ?.let { hasDirectNgocSiAiAppActionIntent(normalizeNgocSiAiVoicePhrase(it)) }
        ?: false
    return assistantOffersAction || previousUserRequestedAction
}
