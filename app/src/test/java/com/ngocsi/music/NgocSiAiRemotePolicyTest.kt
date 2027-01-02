package com.ngocsi.music

import com.google.firebase.ai.type.ThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NgocSiAiRemotePolicyTest {
    @Test
    fun remoteDiagnosticClassifierPreservesConcreteFirebaseSdkException() {
        assertEquals(
            "PermissionMissingException",
            ngocSiAiRemoteDiagnosticExceptionType(
                listOf(
                    "com.google.firebase.ai.type.PermissionMissingException",
                    "com.google.firebase.ai.type.FirebaseAIException",
                    "java.lang.RuntimeException"
                )
            )
        )
        assertEquals(
            "UnknownException",
            ngocSiAiRemoteDiagnosticExceptionType(
                listOf(
                    "com.google.firebase.ai.type.UnknownException",
                    "com.google.firebase.ai.type.FirebaseAIException",
                    "java.lang.RuntimeException"
                )
            )
        )
        assertEquals(
            "FirebaseAIException",
            ngocSiAiRemoteDiagnosticExceptionType(
                listOf("com.google.firebase.ai.type.FirebaseAIException")
            )
        )
        assertEquals(
            "ResponseStoppedException",
            ngocSiAiRemoteDiagnosticExceptionType(
                listOf(
                    "com.google.firebase.ai.type.ResponseStoppedException",
                    "com.google.firebase.ai.type.FirebaseAIException"
                )
            )
        )
    }

    @Test
    fun videoAnalysisSystemInstructionSeparatesDirectEvidenceFromMetadataAndInference() {
        val instruction = NGOC_SI_AI_VIDEO_ANALYSIS_SYSTEM_INSTRUCTIONS
        assertTrue(instruction.contains("Tách riêng bốn lớp thông tin"))
        assertTrue(instruction.contains("metadata của trình phát"))
        assertTrue(instruction.contains("chỉ xác nhận người hát khi có dấu hiệu giọng hát đủ rõ"))
        assertTrue(instruction.contains("không tự dựng lời ca"))
        assertTrue(instruction.contains("khoảng một khung hình mỗi giây"))
        assertTrue(instruction.contains("chưa phân tích được video"))
    }

    @Test
    fun quickSingerIdentificationUsesCompactAudioEvidenceInstructions() {
        val instruction = NGOC_SI_AI_QUICK_SINGER_IDENTIFICATION_SYSTEM_INSTRUCTIONS
        assertTrue(instruction.contains("Chỉ dùng âm thanh thực sự"))
        assertTrue(instruction.contains("không suy đoán từ tiêu đề"))
        assertTrue(instruction.contains("tối đa hai câu"))
        assertTrue(instruction.contains("chưa xác định được"))
        assertTrue(isNgocSiAiQuickSingerIdentificationRequest("cho tôi biết ai đang hát"))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName("cho tôi biết ai đang hát", forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(
                "cho tôi biết ai đang hát",
                modelName = NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            1_024,
            selectNgocSiAiMaxOutputTokens("cho tôi biết ai đang hát", forceMultimodalReasoning = true)
        )
    }

    @Test
    fun currentSongTitleAndSingerQuestionsRequireMultimodalVideoEvidence() {
        val titlePrompt = "AI, tên bài hát đang nghe là gì?"
        val singerPrompt = "AI, ai đang hát bài này?"

        listOf(titlePrompt, singerPrompt).forEach { prompt ->
            assertTrue(isNgocSiAiMultimodalVideoAnalysisRequest(prompt))
            assertFalse(isNgocSiAiQuickVideoOverviewRequest(prompt))
        }

        assertFalse(isNgocSiAiQuickSingerIdentificationRequest(titlePrompt))
        assertEquals(
            NGOC_SI_AI_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(titlePrompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(titlePrompt, forceMultimodalReasoning = true)
        )

        assertTrue(isNgocSiAiQuickSingerIdentificationRequest(singerPrompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(singerPrompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(
                singerPrompt,
                modelName = NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            NGOC_SI_AI_SINGER_IDENTIFICATION_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(singerPrompt, forceMultimodalReasoning = true)
        )

        // Match the exact short wording shown in the user's YouTube chat screenshot.
        // Include the user's longer natural-language wording with an explicit request for audible clues.
        val audibleCluesPrompt =
            "Cho tôi biết ai đang hát và nêu dấu hiệu âm thanh để xác định."
        assertTrue(isNgocSiAiQuickSingerIdentificationRequest(audibleCluesPrompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(audibleCluesPrompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(audibleCluesPrompt, forceMultimodalReasoning = true)
        )

        val screenshotPrompt = "cho tôi biết ai đang hát"
        assertTrue(isNgocSiAiQuickSingerIdentificationRequest(screenshotPrompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(screenshotPrompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(
                screenshotPrompt,
                modelName = NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            1_024,
            selectNgocSiAiMaxOutputTokens(screenshotPrompt, forceMultimodalReasoning = true)
        )
        assertEquals(120_000L, NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS)
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS
        )
        assertEquals(
            NGOC_SI_AI_SINGER_IDENTIFICATION_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(singerPrompt, forceMultimodalReasoning = true)
        )
        assertTrue(
            ngocSiAiRemoteTimeoutMessage(
                singerPrompt,
                forceMultimodalReasoning = true
            ).contains("120 giây")
        )

        assertFalse(
            isNgocSiAiMultimodalVideoAnalysisRequest("Ai là ca sĩ Tuấn Vũ?")
        )
    }

    @Test
    fun detailedSingerAndVocalEvidenceRequestsUseGemini4Hydrogen() {
        val prompts = listOf(
            "AI, phân tích kỹ chất giọng của người đang hát trong video này.",
            "AI, so sánh cách hát và chỉ ra dấu hiệu nghe được trong bản thu."
        )
        prompts.forEach { prompt ->
            assertFalse(isNgocSiAiQuickSingerIdentificationRequest(prompt))
            assertEquals(
                NGOC_SI_AI_REASONING_MODEL_NAME,
                selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
            )
            assertEquals(
                NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
                selectNgocSiAiRemoteTimeoutMillis(prompt, forceMultimodalReasoning = true)
            )
        }
    }

    @Test
    fun detailedSingerEvidenceInstructionsRequireRealAudioAndNonInventedTimestamps() {
        val instruction = NGOC_SI_AI_DETAILED_SINGER_EVIDENCE_SYSTEM_INSTRUCTIONS
        assertTrue(instruction.contains("Giọng nam và Giọng nữ"))
        assertTrue(instruction.contains("không tự tạo mốc thời gian"))
        assertTrue(instruction.contains("Chỉ nêu tên ca sĩ nếu âm thanh đủ rõ"))
        assertTrue(instruction.contains("không đưa ra tên ca sĩ hay mốc thời gian giả định"))
        assertTrue(
            isNgocSiAiDetailedSingerEvidenceRequest(
                "AI, hãy phân tích riêng giọng nam và giọng nữ, cho biết thời điểm từng người hát và bằng chứng âm thanh."
            )
        )
    }

    @Test
    fun separateMaleFemaleSingerEvidenceGetsExpandedVideoOutputBudget() {
        val prompt =
            "AI, hãy phân tích riêng giọng nam và giọng nữ, cho biết thời điểm từng người hát và bằng chứng âm thanh."

        assertTrue(isNgocSiAiDetailedSingerEvidenceRequest(prompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(
                prompt,
                modelName = NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            NGOC_SI_AI_DETAILED_VIDEO_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(8_192, NGOC_SI_AI_DETAILED_VIDEO_MAX_OUTPUT_TOKENS)

        // A short, name-only singer question keeps its compact response budget.
        val shortSingerPrompt = "AI, cho tôi biết ai đang hát."
        assertTrue(isNgocSiAiQuickSingerIdentificationRequest(shortSingerPrompt))
        assertEquals(
            NGOC_SI_AI_SINGER_IDENTIFICATION_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(shortSingerPrompt, forceMultimodalReasoning = true)
        )
    }

    @Test
    fun extractsOnlyExplicitHttpOrGoogleRpcStatusesFromServerErrors() {
        assertEquals(
            "503",
            extractNgocSiAiRemoteHttpStatusCode("""{"error":{"code":503,"status":"UNAVAILABLE","message":"temporarily unavailable"}}""")
        )
        assertEquals(
            "403",
            extractNgocSiAiRemoteHttpStatusCode("""{"error":{"status":"PERMISSION_DENIED","message":"access denied"}}""")
        )
        assertEquals(
            "429",
            extractNgocSiAiRemoteHttpStatusCode("""{"error":{"status":"RESOURCE_EXHAUSTED","message":"request limit"}}""")
        )
        assertEquals("400", extractNgocSiAiRemoteHttpStatusCode("HTTP 400 invalid argument"))
        assertNull(
            extractNgocSiAiRemoteHttpStatusCode("video is 120 seconds; model generation uses 3.5")
        )
    }

    @Test
    fun ordinaryQuestionsUseAResponsiveSharedDeadline() {
        assertEquals(25_000L, NGOC_SI_AI_REMOTE_CONVERSATION_TIMEOUT_MILLIS)
        assertEquals(25_000L, selectNgocSiAiRemoteTimeoutMillis("Bạn có khỏe không?"))
        assertTrue(ngocSiAiRemoteTimeoutMessage("Bạn có khỏe không?").contains("25 giây"))
    }

    @Test
    fun complexQuestionsGetASeparateBoundedDeadline() {
        val prompt = "Hãy phân tích kỹ, tìm nguyên nhân và lập kế hoạch nâng cấp AI từng bước."
        assertEquals(40_000L, NGOC_SI_AI_COMPLEX_REMOTE_CONVERSATION_TIMEOUT_MILLIS)
        assertEquals(40_000L, selectNgocSiAiRemoteTimeoutMillis(prompt))
        assertTrue(ngocSiAiRemoteTimeoutMessage(prompt).contains("40 giây"))
    }

    @Test
    fun shortEverydayQuestionsUseLowLatencyThinking() {
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel("Xin chào, bạn khỏe không?"))
    }

    @Test
    fun shortFollowUpsStayLowThinkingRegardlessOfPreviousContext() {
        val prompts = listOf("Tại sao?", "Vì sao?", "Sao vậy?", "Ý đó là gì?")
        prompts.forEach { prompt ->
            assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(prompt))
            assertTrue("$prompt should reuse the recent conversation", isNgocSiAiContextualFollowUp(prompt))
        }
    }

    @Test
    fun simpleUpgradeAndOptimizationRequestsUseTheLowLatencyPath() {
        val prompts = listOf(
            "AI xử lý chậm quá, bạn có thể nâng cấp cho tốt hơn không?",
            "Nâng cấp AI",
            "Tối ưu AI"
        )
        prompts.forEach { prompt ->
            assertEquals("$prompt should use low-latency thinking", ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(prompt))
            assertEquals(25_000L, selectNgocSiAiRemoteTimeoutMillis(prompt))
        }
    }


    @Test
    fun mediumReasoningUsesGeminiFlashWithSupportedMediumThinking() {
        val prompt = "Hãy phân tích kỹ, tìm nguyên nhân và lập kế hoạch nâng cấp AI từng bước."
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(prompt)
        )
        assertEquals(NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(prompt))
    }



    @Test
    fun youtubeVideoAnalysisGetsMoreTimeWithoutEscalatingEverydayReasoning() {
        val prompt = "AI, phân tích kỹ video YouTube này và chỉ ra các đoạn cảm xúc thay đổi."

        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(prompt)
        )
        assertTrue(isNgocSiAiMultimodalVideoAnalysisRequest(prompt))
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(prompt)
        )
    }

    @Test
    fun broadCurrentYoutubeVideoOverviewUsesGemini4HydrogenForTheFirstPass() {
        val prompts = listOf(
            "AI, phân tích video đang phát.",
            "AI, phân tích video ca nhạc đang phát."
        )
        prompts.forEach { prompt ->
            assertTrue(isNgocSiAiMultimodalVideoAnalysisRequest(prompt))
            assertTrue(isNgocSiAiQuickVideoOverviewRequest(prompt))
            assertEquals(
                NGOC_SI_AI_REASONING_MODEL_NAME,
                selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
            )
            assertEquals(
                ThinkingLevel.HIGH,
                selectNgocSiAiGenerationThinkingLevel(
                    prompt,
                    modelName = NGOC_SI_AI_REASONING_MODEL_NAME,
                    forceMultimodalReasoning = true
                )
            )
            assertEquals(
                NGOC_SI_AI_VIDEO_OVERVIEW_MAX_OUTPUT_TOKENS,
                selectNgocSiAiMaxOutputTokens(prompt, forceMultimodalReasoning = true)
            )
            assertEquals(4_096, NGOC_SI_AI_VIDEO_OVERVIEW_MAX_OUTPUT_TOKENS)
            assertEquals(
                NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
                selectNgocSiAiRemoteTimeoutMillis(prompt, forceMultimodalReasoning = true)
            )
        }
    }

    @Test
    fun detailedAndAudibleVideoRequestsStayOnGemini4Hydrogen() {
        val prompts = listOf(
            "AI, chỉ ra những dấu hiệu nghe được trong bản thu.",
            "AI, phân tích kỹ video đang phát.",
            "AI, so sánh cách hát của ca sĩ trong video."
        )
        prompts.forEach { prompt ->
            assertTrue(isNgocSiAiMultimodalVideoAnalysisRequest(prompt))
            assertFalse(isNgocSiAiQuickVideoOverviewRequest(prompt))
            assertEquals(
                NGOC_SI_AI_REASONING_MODEL_NAME,
                selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
            )
            assertEquals(
                ThinkingLevel.HIGH,
                selectNgocSiAiGenerationThinkingLevel(
                    prompt,
                    modelName = NGOC_SI_AI_REASONING_MODEL_NAME,
                    forceMultimodalReasoning = true
                )
            )
        }

        val maximumPrompt = "AI, phân tích video đang phát và suy nghĩ thật sâu."
        assertFalse(isNgocSiAiQuickVideoOverviewRequest(maximumPrompt))
        assertEquals(
            NGOC_SI_AI_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(maximumPrompt, forceMultimodalReasoning = true)
        )
        assertTrue(requiresMaximumNgocSiAiThinking(maximumPrompt))
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(
                maximumPrompt,
                modelName = NGOC_SI_AI_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
    }

    @Test
    fun audibleEvidenceAndUnverifiedAnalysisGetsGemini4HydrogenAndMultimodalBudget() {
        val prompt =
            "AI, chỉ ra những dấu hiệu nghe được trong bản thu và phân biệt điều gì chưa thể xác minh."

        assertTrue(isNgocSiAiMultimodalVideoAnalysisRequest(prompt))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(prompt))
        assertEquals(
            NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt)
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(prompt)
        )
        assertTrue(ngocSiAiRemoteTimeoutMessage(prompt).contains("VIDEO_ANALYSIS_TIMEOUT"))
    }

    @Test
    fun shortFollowUpsUseStrongerFlashUnlessMultimodalVideoRoutingOverrides() {
        val prompt = "Tiếp tục"

        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(
            NGOC_SI_AI_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(
                prompt,
                modelName = NGOC_SI_AI_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(prompt, forceMultimodalReasoning = true)
        )
    }


    @Test
    fun videoAnalysisGetsDedicatedTwoMinuteDeadlineAndSpecificTimeoutDiagnostic() {
        val prompt = "AI, phân tích video đang phát."
        assertEquals(120_000L, NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS)
        assertEquals(120_000L, selectNgocSiAiRemoteTimeoutMillis(prompt))
        assertEquals(
            120_000L,
            selectNgocSiAiRemoteTimeoutMillis("Tiếp tục", forceMultimodalReasoning = true)
        )
        val timeoutMessage = ngocSiAiRemoteTimeoutMessage(
            "Tiếp tục",
            forceMultimodalReasoning = true
        )
        assertTrue(timeoutMessage.contains("120 giây"))
        assertTrue(timeoutMessage.contains("VIDEO_ANALYSIS_TIMEOUT"))
        assertTrue(timeoutMessage.contains("chưa nhận được token trả lời đầu tiên"))
        val partialTimeoutMessage = ngocSiAiRemoteTimeoutMessage(
            prompt,
            forceMultimodalReasoning = true,
            hasEmittedPartialResponse = true
        )
        assertTrue(partialTimeoutMessage.contains("đã gửi một phần câu trả lời"))
    }


    @Test
    fun videoPromptUsesOnlyCompactRecentContextAndDropsPreviousFailureNotices() {
        val messages = listOf(
            NgocSiAiMessage("user", "Phân tích video."),
            NgocSiAiMessage("assistant", "Video có cảnh quay sân khấu và nhạc Bolero."),
            NgocSiAiMessage("user", "Gemini trực tuyến chưa phân tích được video. Mã: VIDEO_ANALYSIS_TIMEOUT."),
            NgocSiAiMessage("assistant", "Qwen3-0.6B chỉ xử lý văn bản; chưa thể phân tích."),
            NgocSiAiMessage("user", "AI, phân tích video đang phát.")
        )
        val requestText = buildNgocSiAiVideoAnalysisRequestText(
            userPrompt = "AI, phân tích video đang phát.",
            recentMessages = messages,
            mediaContextInstruction = "Tiêu đề video: Bolero Live"
        )
        assertTrue(requestText.contains("Video có cảnh quay sân khấu"))
        assertTrue(requestText.contains("AI, phân tích video đang phát."))
        assertTrue(requestText.contains("Bolero Live"))
        assertFalse(requestText.contains("VIDEO_ANALYSIS_TIMEOUT"))
        assertFalse(requestText.contains("Qwen3-0.6B"))
        assertTrue(requestText.contains("không phải bằng chứng về nội dung video"))
    }

    @Test
    fun youtubeUrlInputUsesSupportedVideoMimeAndKeepsSampleMp4Separate() {
        assertEquals("video/mp4", NGOC_SI_AI_YOUTUBE_URL_MIME_TYPE)
        assertTrue(NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI.endsWith(".mp4"))
        assertFalse(NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI.contains("youtube.com"))
    }

    @Test
    fun explicitVideoCapabilityDiagnosticUsesOnlyThePublicSampleUrl() {
        assertEquals(
            "https://samplefiles-cdn.com/video/mp4/sample-480p-10s.mp4",
            NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI
        )
        assertTrue(isNgocSiAiVideoCapabilityDiagnosticRequest("AI, kiểm tra kết nối video mẫu."))
        assertTrue(isNgocSiAiVideoCapabilityDiagnosticRequest("Kiểm tra khả năng phân tích video mẫu"))
        assertFalse(isNgocSiAiVideoCapabilityDiagnosticRequest("AI, phân tích video đang phát."))
        assertFalse(isNgocSiAiVideoCapabilityDiagnosticRequest("AI, kiểm tra kết nối Internet."))

        val samplePrompt = buildNgocSiAiVideoCapabilityDiagnosticPrompt("Kiểm tra video mẫu")
        assertTrue(samplePrompt.contains("video MP4 mẫu"))
        assertTrue(samplePrompt.contains("Đã nhận video mẫu"))
        assertTrue(samplePrompt.contains("AUDIO_NOT_CONFIRMED"))
        assertTrue(samplePrompt.contains("dữ liệu âm thanh được gửi kèm"))
        assertFalse(samplePrompt.contains("Mẫu được công bố có tiếng beep"))
        assertTrue(samplePrompt.contains("không gọi beep là lời nói hay nhạc"))
        assertTrue(samplePrompt.contains("tối đa 3 gạch đầu dòng"))
        assertTrue(NGOC_SI_AI_VIDEO_DIAGNOSTIC_SYSTEM_INSTRUCTIONS.contains("AUDIO_NOT_CONFIRMED"))
        assertTrue(NGOC_SI_AI_VIDEO_DIAGNOSTIC_SYSTEM_INSTRUCTIONS.contains("80 từ"))
    }

    @Test
    fun publicYoutubeUrlCanaryIsSeparateFromTheInlineMp4Diagnostic() {
        val prompt = "AI, kiểm tra kết nối YouTube mẫu."
        assertEquals(
            "https://www.youtube.com/watch?v=9hE5-98ZeCg",
            NGOC_SI_AI_YOUTUBE_DIAGNOSTIC_SAMPLE_URI
        )
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
        )
        assertTrue(isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest(prompt))
        assertFalse(isNgocSiAiVideoCapabilityDiagnosticRequest(prompt))
        assertFalse(
            isNgocSiAiYoutubeUrlCapabilityDiagnosticRequest("AI, phân tích video đang phát.")
        )
        val requestText = buildNgocSiAiYoutubeUrlCapabilityDiagnosticPrompt(prompt)
        assertEquals(1_024, NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_OUTPUT_TOKENS)
        assertTrue(requestText.contains("Trả lời tối đa hai câu ngắn"))
        assertTrue(requestText.contains("URL YouTube mẫu công khai"))
        assertTrue(requestText.contains("Đã đọc được YouTube mẫu"))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(
                prompt,
                modelName = NGOC_SI_AI_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_ANALYSIS_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt, forceMultimodalReasoning = true)
        )
    }

    @Test
    fun videoDiagnosticsAlwaysRequireGeminiEvenWhenOnDeviceAiIsPreferred() {
        assertTrue(isNgocSiAiGeminiOnlyVideoDiagnosticRequest("Al, kiểm tra kết nối YouTube mẫu."))
        assertTrue(isNgocSiAiGeminiOnlyVideoDiagnosticRequest("AI, kiểm tra kết nối video mẫu."))
        assertFalse(isNgocSiAiGeminiOnlyVideoDiagnosticRequest("AI, tên bài hát đang nghe là gì?"))
        assertFalse(isNgocSiAiGeminiOnlyVideoDiagnosticRequest("AI, mở YouTube."))
    }

    @Test
    fun videoServerErrorsExposeOnlyTheRelevantManualDiagnosticActions() {
        val youtubeChecks = listOf(
            "Kiểm tra YouTube mẫu" to "AI, kiểm tra kết nối YouTube mẫu.",
            "Kiểm tra MP4 mẫu" to "AI, kiểm tra kết nối video mẫu."
        )
        assertEquals(
            youtubeChecks,
            ngocSiAiVideoDiagnosticActionsForError(
                "Firebase AI Logic returned ServerException. YOUTUBE_VIDEO_SERVER_ERROR"
            )
        )
        assertEquals(
            youtubeChecks,
            ngocSiAiVideoDiagnosticActionsForError(
                "HTTP 400. YOUTUBE_VIDEO_HTTP_400"
            )
        )
        assertEquals(
            listOf("Kiểm tra MP4 mẫu" to "AI, kiểm tra kết nối video mẫu."),
            ngocSiAiVideoDiagnosticActionsForError("YOUTUBE_SAMPLE_SERVER_ERROR")
        )
        assertEquals(
            listOf("Kiểm tra YouTube mẫu" to "AI, kiểm tra kết nối YouTube mẫu."),
            ngocSiAiVideoDiagnosticActionsForError("VIDEO_SAMPLE_SERVER_ERROR")
        )
        assertEquals(
            youtubeChecks,
            ngocSiAiVideoDiagnosticActionsForError(
                "Gemini chưa phát token đầu tiên. VIDEO_ANALYSIS_TIMEOUT"
            )
        )
        assertTrue(ngocSiAiVideoDiagnosticActionsForError("AI_QUOTA_429_DAILY").isEmpty())
        assertTrue(ngocSiAiVideoDiagnosticActionsForError("REMOTE_TIMEOUT").isEmpty())
    }

    @Test
    fun youtubeHttp400ReplyKeepsTransientIngestionAndInvalidUrlCausesDistinct() {
        val reply = buildNgocSiAiYoutubeHttp400DiagnosticReply()
        assertTrue(reply.contains("chưa đủ để kết luận URL sai hoặc video riêng tư"))
        assertTrue(reply.contains("có thể gặp lỗi tạm thời"))
        assertTrue(reply.contains("không tự gửi lại"))
        assertTrue(reply.contains(NGOC_SI_AI_YOUTUBE_VIDEO_HTTP_400_CODE))
    }

    @Test
    fun videoDiagnosticUsesACompactPublicMp4Sample() {
        assertEquals(
            "https://samplefiles-cdn.com/video/mp4/sample-480p-10s.mp4",
            NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI
        )
        assertEquals(14L * 1024L * 1024L, NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_INLINE_BYTES)
    }

    @Test
    fun quotaCooldownPreventsUnnecessaryDiagnosticVideoDownload() {
        assertTrue(
            shouldDownloadNgocSiAiDiagnosticVideoSample(
                videoCapabilityDiagnosticRequested = true,
                hasActiveQuotaCooldown = false
            )
        )
        assertFalse(
            shouldDownloadNgocSiAiDiagnosticVideoSample(
                videoCapabilityDiagnosticRequested = true,
                hasActiveQuotaCooldown = true
            )
        )
        assertFalse(
            shouldDownloadNgocSiAiDiagnosticVideoSample(
                videoCapabilityDiagnosticRequested = false,
                hasActiveQuotaCooldown = false
            )
        )
        assertFalse(
            shouldDownloadNgocSiAiDiagnosticVideoSample(
                videoCapabilityDiagnosticRequested = false,
                hasActiveQuotaCooldown = true
            )
        )
    }

    @Test
    fun firebaseAiSdkFailureSuffixClassifiesSafeCausesWithoutLeakingRawDetails() {
        assertEquals("_HTTP_400", ngocSiAiFirebaseAiSdkDiagnosticSuffix("400", "invalid argument"))
        assertEquals("_PERMISSION", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "PermissionMissingException"))
        assertEquals("_APP_CHECK", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "App Check attestation failed"))
        assertEquals("_INVALID_ARGUMENT", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "INVALID_ARGUMENT"))
        assertEquals("_UNSUPPORTED_MEDIA", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "unsupported media MIME type"))
        assertEquals("_MODEL_NOT_FOUND", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "model not found"))
        assertEquals("_QUOTA", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "resource exhausted quota"))
        assertEquals("_TIMEOUT", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "deadline exceeded"))
        assertEquals("_SAFETY", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "content blocked by safety"))
        assertEquals("_UNKNOWN_CAUSE", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "opaque failure"))
    }

    @Test
    fun videoSampleDownloadFailuresReportSafeSpecificCauses() {
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(java.io.IOException("HTTP 403"))
                .contains("VIDEO_SAMPLE_HTTP_403")
        )
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(java.io.IOException("HTTP 404"))
                .contains("VIDEO_SAMPLE_HTTP_404")
        )
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(java.net.SocketTimeoutException("timeout"))
                .contains("VIDEO_SAMPLE_TIMEOUT")
        )
        val dnsFailure = describeNgocSiAiVideoSampleDownloadFailure(
            java.io.IOException("transport", java.net.UnknownHostException("private-host"))
        )
        assertTrue(dnsFailure.contains("VIDEO_SAMPLE_DNS"))
        assertFalse(dnsFailure.contains("private-host"))
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(
                java.io.IOException("Video sample exceeds inline request limit")
            ).contains("VIDEO_SAMPLE_TOO_LARGE")
        )
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(java.io.IOException("Empty video sample"))
                .contains("VIDEO_SAMPLE_EMPTY_RESPONSE")
        )
        assertTrue(
            describeNgocSiAiVideoSampleDownloadFailure(
                javax.net.ssl.SSLHandshakeException("certificate detail")
            ).contains("VIDEO_SAMPLE_TLS")
        )
    }

    @Test
    fun videoConnectivityDiagnosticUsesMediumMultimodalModelForFastFirstResponse() {
        val prompt = "AI, kiểm tra kết nối video mẫu."
        assertTrue(isNgocSiAiVideoCapabilityDiagnosticRequest(prompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(prompt, forceMultimodalReasoning = true)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(
                prompt,
                modelName = NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
                forceMultimodalReasoning = true
            )
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt, forceMultimodalReasoning = true)
        )
        assertFalse(isNgocSiAiVideoCapabilityDiagnosticRequest("AI, phân tích video đang phát."))
    }

    @Test
    fun finalVideoAnalysisPromptPreservesTimestampAndEvidenceBoundaryWithLongMetadata() {
        val mediaContext = buildNgocSiAiMediaContextInstruction(
            rawPageContext = "YouTube",
            rawTitle = "T".repeat(160),
            rawChannel = "C".repeat(100),
            playbackPositionMs = 92_000L
        )
        val requestText = buildNgocSiAiVideoAnalysisRequestText(
            userPrompt = "AI, phân tích đoạn đang phát.",
            recentMessages = emptyList(),
            mediaContextInstruction = mediaContext
        )

        assertTrue(requestText.contains("01:32"))
        assertTrue(requestText.contains("có thể trễ vài giây"))
        assertTrue(requestText.contains("không phải bằng chứng đã quan sát khung hình"))
        assertTrue(requestText.contains("Không suy ra khung hình"))
        assertTrue(requestText.contains("chỉ đưa ví dụ minh họa"))
        assertTrue(requestText.contains("AI, phân tích đoạn đang phát."))
    }

    @Test
    fun ordinaryPlaybackAndChatKeepTheirExistingRemoteDeadlines() {
        assertFalse(isNgocSiAiMultimodalVideoAnalysisRequest("AI, tua tới 10 giây"))
        assertFalse(isNgocSiAiMultimodalVideoAnalysisRequest("Xin chào, bạn khỏe không?"))
        assertEquals(
            NGOC_SI_AI_REMOTE_CONVERSATION_TIMEOUT_MILLIS,
            selectNgocSiAiRemoteTimeoutMillis("AI, mở YouTube")
        )
    }

    @Test
    fun deliberateDeepAnalysisUsesHighThinkingAndASeparateBoundedBudget() {
        val prompt = "Hãy kiểm tra toàn diện mã nguồn, phân tích chuyên sâu và tìm nguyên nhân gốc."
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(prompt))
        assertFalse(requiresMaximumNgocSiAiThinking(prompt))
        assertEquals(60_000L, NGOC_SI_AI_DEEP_REMOTE_CONVERSATION_TIMEOUT_MILLIS)
        assertEquals(60_000L, selectNgocSiAiRemoteTimeoutMillis(prompt))
        assertTrue(ngocSiAiRemoteTimeoutMessage(prompt).contains("60 giây"))
        assertEquals(NGOC_SI_AI_DEEP_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(prompt))
    }

    @Test
    fun explicitCompletionRequestsUseBalancedReasoningByDefault() {
        val prompt = "Hãy nâng cấp và hoàn thiện đến khi hoàn thành, kiểm tra toàn diện."
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(prompt))
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel("Nâng cấp AI"))
    }

    @Test
    fun explicitMaximumReasoningCanStillUseHighThinking() {
        val prompt = "Suy nghĩ thật sâu ở mức tối đa và chứng minh bài toán rất phức tạp."
        assertTrue(requiresMaximumNgocSiAiThinking(prompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(prompt))
    }

    @Test
    fun flashLiteAlwaysReceivesMinimalThinkingForChatAndAppTools() {
        val prompts = listOf(
            "Xin chào",
            "Hãy phân tích kỹ nội dung này",
            "AI, mở YouTube",
            "AI, tìm bài Bolero rồi phát và hẹn giờ 30 phút"
        )
        prompts.forEach { prompt ->
            assertEquals(
                "$prompt must use Flash-Lite's supported MINIMAL level",
                ThinkingLevel.MINIMAL,
                selectNgocSiAiGenerationThinkingLevel(
                    prompt = prompt,
                    offersAppCommandTool = shouldOfferNgocSiAiAppCommandTool(prompt),
                    modelName = NGOC_SI_AI_FAST_CHAT_MODEL_NAME
                )
            )
        }
    }

    @Test
    fun compoundAppRequestsUsePlanningReasoningButSingleActionsStayFast() {
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel("AI, mở YouTube."))
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiThinkingLevel("AI, tìm bài bolero trên YouTube rồi phát và hẹn giờ 30 phút.")
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiThinkingLevel("Mở Radio rồi phát đài VOV và hẹn giờ 20 phút.")
        )
        listOf(
            "AI, tìm bài bolero trên YouTube rồi phát và hẹn giờ 30 phút.",
            "Mở Radio rồi phát đài VOV và hẹn giờ 20 phút."
        ).forEach { prompt ->
            assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(prompt))
        }
    }

    @Test
    fun everydayQuestionsUseSmallerAnswerBudget() {
        assertEquals(384, NGOC_SI_AI_SHORT_REPLY_MAX_OUTPUT_TOKENS)
        assertEquals(1_024, NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS)
        assertEquals(2_048, NGOC_SI_AI_DEEP_REPLY_MAX_OUTPUT_TOKENS)
        assertEquals(4_096, NGOC_SI_AI_VIDEO_OVERVIEW_MAX_OUTPUT_TOKENS)
        assertEquals(
            NGOC_SI_AI_SHORT_REPLY_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens("Thời tiết có ảnh hưởng đến pin điện thoại không?")
        )
    }

    @Test
    fun appActionsKeepTheAllowlistedCommandToolAvailable() {
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Mở YouTube và phát nhạc bolero"))
    }

    @Test
    fun ordinaryKnowledgeQuestionsSkipTheAppCommandTool() {
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Vì sao bầu trời có màu xanh?"))
    }

    @Test
    fun currentTrackTitleAndSingerQuestionsNeverOfferAppControlTools() {
        listOf(
            "Bài hát đang nghe là gì?",
            "AI, bài hát đang nghe là gì?",
            "AI, tên bài hát đang nghe là gì?",
            "AI, ai đang hát bài này?"
        ).forEach { prompt ->
            assertFalse(
                "$prompt is a read-only identity question, not an app action",
                shouldOfferNgocSiAiAppCommandTool(prompt)
            )
        }
    }

    @Test
    fun naturalVietnameseNavigationPhrasesKeepTheAppCommandToolAvailable() {
        listOf(
            "AI, chuyển qua Radio giúp tôi.",
            "AI, vào thư mục Drive.",
            "AI, bấm mở mục YouTube.",
            "AI, đi đến thư viện nhạc.",
            "AI, tìm nhạc Bolero."
        ).forEach { phrase ->
            assertTrue("$phrase should expose app command tools", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun confirmedYoutubeTransportAliasesExposeToolsButNegativeNavigationDoesNot() {
        val playingYoutubeHistory = listOf(
            NgocSiAiMessage("user", "Phát video Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Đang phát video Bolero trên YouTube.")
        )
        listOf(
            "Dừng lại",
            "Dừng video đi",
            "Tạm ngưng video",
            "Tiếp tục",
            "Phát"
        ).forEach { phrase ->
            assertTrue(
                "$phrase should expose the contextual YouTube transport tool",
                shouldOfferNgocSiAiAppCommandTool(phrase, playingYoutubeHistory)
            )
        }

        listOf(
            "Đừng mở YouTube",
            "Đừng vào YouTube",
            "Đừng chuyển sang Radio",
            "Đừng tìm bài trên Drive"
        ).forEach { phrase ->
            assertFalse(
                "$phrase is a negative instruction, not permission to act",
                shouldOfferNgocSiAiAppCommandTool(phrase, playingYoutubeHistory)
            )
        }
    }

    @Test
    fun bareContinueIsConversationUnlessThereIsAnExplicitActionContext() {
        listOf("Tiếp tục", "AI, tiếp tục.", "Làm tiếp đi", "Tiếp nữa").forEach { phrase ->
            assertFalse("$phrase alone should not require app-action tools", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tiếp tục", listOf(
            NgocSiAiMessage("assistant", "Bạn muốn mình mở Radio không?")
        )))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tiếp tục", listOf(
            NgocSiAiMessage("assistant", "Đang phát video Bolero trên YouTube.")
        )))
    }

    @Test
    fun detailedFollowUpPhraseGetsMediumReasoningAndGeminiFlashModel() {
        val phrase = "AI, phân tích kỹ hơn."
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(phrase))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(phrase))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(phrase))
        assertTrue(isNgocSiAiContextualFollowUp(phrase))
        assertEquals(NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(phrase))
    }

    @Test
    fun singerComparisonUsesGeminiFlashWithMediumBudget() {
        val prompt = "AI, so sánh cách hát của ca sĩ Tuấn Vũ với Chế Linh."

        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(prompt))
        assertEquals(
            NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS,
            selectNgocSiAiMaxOutputTokens(prompt)
        )
    }

    @Test
    fun wakeWordPrefixedDetailedFollowUpUsesTheSameContextualRoute() {
        val phrases = listOf(
            "AI, phân tích kỹ hơn.",
            "Ngọc Sĩ AI, nói rõ hơn về phần đó.",
            "Hey AI, giải thích thêm ý này."
        )
        phrases.forEach { phrase ->
            assertTrue("$phrase should be contextual", isNgocSiAiContextualFollowUp(phrase))
        }
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(phrases.first()))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(phrases[1]))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(phrases[2]))
    }

    @Test
    fun directPauseAliasesExposeTheToolEvenWithoutConversationHistory() {
        listOf(
            "Dừng lại",
            "Dừng video đi",
            "Tạm ngưng video",
            "Ngừng nhạc"
        ).forEach { phrase ->
            assertTrue(
                "$phrase should expose a direct playback control",
                shouldOfferNgocSiAiAppCommandTool(phrase)
            )
        }
    }

    @Test
    fun naturalPlaybackAndSeekPhrasesKeepTheAppCommandToolAvailable() {
        listOf(
            "AI, bấm phát video tiếp theo.",
            "AI, tiếp đi.",
            "AI, lùi 10 giây.",
            "AI, tua lùi 15 giây trên YouTube.",
            "AI, giảm âm lượng xuống.",
            "AI, tắt tiếng."
        ).forEach { phrase ->
            assertTrue("$phrase should expose app command tools", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun timerAndPlaylistRequestsKeepTheAppCommandToolAvailable() {
        listOf(
            "AI, đặt hẹn giờ tắt nhạc sau 30 phút.",
            "AI, mở playlist Nhạc Trịnh.",
            "AI, thêm bài đang phát vào yêu thích.",
            "AI, lưu bài này vào playlist Bolero.",
            "AI, thêm bài đang nghe vào playlist Nhạc Trịnh.",
            "AI, thêm tất cả bài trong hàng đợi vào playlist Bolero.",
            "AI, lưu toàn bộ hàng đợi vào playlist Nhạc Trịnh."
        ).forEach { phrase ->
            assertTrue("$phrase should expose app command tools", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun musicTasteAndListeningStatementsDoNotOpenTheAppActionTool() {
        listOf(
            "Tôi thích nghe nhạc Bolero.",
            "AI, tôi thích nghe nhạc Bolero.",
            "Ngọc Sĩ AI, tôi thường nghe YouTube buổi tối.",
            "Tôi đang nghe Radio.",
            "Tôi nghe nhạc Trịnh mỗi ngày."
        ).forEach { phrase ->
            assertFalse("$phrase is a statement, not an app command", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun negativeListeningAndNavigationStatementsDoNotAuthorizeAppActions() {
        listOf(
            "Tôi không muốn nghe nhạc nữa.",
            "AI, tôi không muốn mở YouTube.",
            "Tôi không cần mở Drive.",
            "Tôi không thích nghe nhạc trên Radio.",
            "Tôi không nghe YouTube."
        ).forEach { phrase ->
            assertFalse("$phrase must not authorize an app action", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun explicitRequestsAndIndependentActionsStillExposeTheTool() {
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tôi muốn nghe nhạc Bolero."))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, tìm nhạc Bolero rồi phát."))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, mở YouTube."))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tôi thích nghe Bolero, hãy tìm bài trên YouTube rồi phát."))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, đừng phát nhạc nữa."))
    }

    @Test
    fun informationalQuestionsDoNotBecomeAppActions() {
        listOf(
            "Vì sao YouTube có thể phát nhạc nền?",
            "Kể cho tôi nghe về lịch sử của Radio.",
            "Tại sao âm lượng điện thoại đôi khi nhỏ?",
            "Làm thế nào để mở Drive?"
        ).forEach { phrase ->
            assertFalse("$phrase should remain a normal chat question", shouldOfferNgocSiAiAppCommandTool(phrase))
        }
    }

    @Test
    fun wakePrefixedHowToQuestionsNeverExposeTheAppActionTool() {
        listOf(
            "AI, làm thế nào để mở YouTube?",
            "Al, chỉ tôi cách mở YouTube.",
            "Ngọc Sĩ AI, hướng dẫn cách tìm nhạc trong Drive.",
            "AI, tôi muốn biết cách mở YouTube.",
            "AI, mở YouTube như thế nào?",
            "AI, tìm Drive bằng cách nào?"
        ).forEach { phrase ->
            assertFalse(
                "$phrase is a how-to question, not permission to execute an action",
                shouldOfferNgocSiAiAppCommandTool(phrase)
            )
        }

        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, mở YouTube."))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, bạn có thể mở YouTube không?"))
    }

    @Test
    fun customSleepTimerRequestsExposeTheConstrainedAppTool() {
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, đặt hẹn giờ tắt nhạc sau 5 phút"))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Hẹn giờ của ứng dụng hoạt động như thế nào?"))
    }

    @Test
    fun directCapabilityQuestionsCanStillRequestAnAppAction() {
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool("AI, bạn có thể mở YouTube không?")
        )
    }

    @Test
    fun shortConfirmationCanContinueAnExplicitAppActionOffer() {
        val history = listOf(
            NgocSiAiMessage("user", "Tôi muốn mở YouTube."),
            NgocSiAiMessage("assistant", "Bạn muốn mình mở YouTube ngay bây giờ không?")
        )
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Được, làm đi.", history))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("AI, tiến hành đi.", listOf(
            NgocSiAiMessage("user", "Đặt hẹn giờ tắt nhạc sau 15 phút."),
            NgocSiAiMessage("assistant", "Mình có thể đặt hẹn giờ 15 phút cho bạn. Bạn muốn mình thực hiện không?")
        )))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tiếp tục", listOf(
            NgocSiAiMessage("assistant", "Bạn muốn mình mở Radio không?")
        )))
    }

    @Test
    fun contextualConfirmationDoesNotTriggerWithoutAnImmediateActionOffer() {
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Được"))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Làm đi", listOf(
            NgocSiAiMessage("user", "Vì sao YouTube phát nhạc nền được?"),
            NgocSiAiMessage("assistant", "YouTube có thể phát nền tùy ứng dụng và thiết bị.")
        )))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Đồng ý", listOf(
            NgocSiAiMessage("assistant", "Bạn muốn mình hướng dẫn cách mở YouTube không?")
        )))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Được", listOf(
            NgocSiAiMessage("assistant", "Mình có thể mở YouTube cho bạn.")
        )))
    }

    @Test
    fun contextualActionConfirmationBypassesLocalSmallTalkAndResumeFallbacks() {
        val offeredAction = listOf(
            NgocSiAiMessage("user", "Tôi muốn mở YouTube."),
            NgocSiAiMessage("assistant", "Bạn muốn mình mở YouTube ngay bây giờ không?")
        )
        assertTrue(isNgocSiAiContextualActionConfirmation("Được", offeredAction))
        assertTrue(isNgocSiAiContextualActionConfirmation("Tiếp tục", listOf(
            NgocSiAiMessage("assistant", "Bạn muốn mình mở Radio không?")
        )))
        assertFalse(isNgocSiAiContextualActionConfirmation("Được", emptyList()))
        assertFalse(isNgocSiAiContextualActionConfirmation("Tạm dừng nhạc", offeredAction))
        assertFalse(isNgocSiAiContextualActionConfirmation("Làm thế nào để mở YouTube?", offeredAction))
    }

    @Test
    fun agentRunsOnlyTheFirstValidToolCallBeforeReadingFeedback() {
        val calls = listOf(
            NgocSiAiAgentToolCall("unexpected_tool", "open_youtube"),
            NgocSiAiAgentToolCall("execute_app_command", "open_youtube"),
            NgocSiAiAgentToolCall("execute_app_command", "sleep_timer_30")
        )
        assertEquals(1, selectNgocSiAiAgentToolCallIndex(calls, "execute_app_command"))
    }

    @Test
    fun agentRejectsEmptyOrUnknownToolCalls() {
        assertNull(
            selectNgocSiAiAgentToolCallIndex(
                listOf(
                    NgocSiAiAgentToolCall("unexpected_tool", "open_youtube"),
                    NgocSiAiAgentToolCall("execute_app_command", "")
                ),
                "execute_app_command"
            )
        )
        assertNull(
            selectNgocSiAiAgentToolCallIndex(
                listOf(NgocSiAiAgentToolCall("execute_app_command", "open_youtube")),
                ""
            )
        )
    }

    @Test
    fun agentDefersAdditionalStepsUntilPreviousActionFeedbackIsAvailable() {
        val feedback = ngocSiAiDeferredToolCallFeedback()
        assertTrue(feedback.contains("hoãn bước này"))
        assertTrue(feedback.contains("phản hồi"))
        assertFalse(feedback.contains("đã thực hiện thành công"))
    }

    @Test
    fun readOnlyCurrentTrackFeedbackDoesNotLookLikeAnUnfinishedPlaybackAction() {
        assertTrue(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đang phát: Diễm xưa — Khánh Ly",
                "current_track"
            )
        )
        assertTrue(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đang tạm dừng: Diễm xưa",
                "current_track"
            )
        )
        assertFalse(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đang phát video YouTube tiếp theo.",
                "youtube_next"
            )
        )
    }

    @Test
    fun toolFeedbackIsClassifiedAsFailedPendingOrCompleted() {
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(false, "Đã mở YouTube.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Hãy nói tên bài, ví dụ: Phát bài Diễm xưa.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Hãy chọn tốc độ 1.25x.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Không mở được chức năng trong ứng dụng.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Không gửi được lệnh điều khiển.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Hàng đợi đang trống. Hãy mở Thư viện trước.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.PENDING,
            classifyNgocSiAiAgentFeedback(true, "Đang chuyển sang video YouTube tiếp theo.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.PENDING,
            classifyNgocSiAiAgentFeedback(true, "Đã gửi lệnh mở YouTube.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đã tua tiến 10 giây.")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đang phát: Diễm xưa", "current_track")
        )
    }

    @Test
    fun agentStopFeedbackPreservesPendingAndFailedAppState() {
        val pending = ngocSiAiAgentStopFeedback(
            NgocSiAiAgentFeedbackState.PENDING,
            "Đang mở YouTube."
        )
        assertTrue(requireNotNull(pending).contains("chưa xác nhận"))
        assertTrue(pending.contains("Đang mở YouTube."))

        val failed = ngocSiAiAgentStopFeedback(
            NgocSiAiAgentFeedbackState.FAILED,
            "Không tìm thấy bài hát."
        )
        assertTrue(requireNotNull(failed).contains("chưa thành công"))
        assertTrue(failed.contains("Không tìm thấy bài hát."))

        assertNull(
            ngocSiAiAgentStopFeedback(
                NgocSiAiAgentFeedbackState.COMPLETED,
                "Đã tua tiến 10 giây."
            )
        )
    }

    @Test
    fun completedPauseAndPreviousTrackActionsAllowTheNextDependentStep() {
        assertTrue(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đã tạm dừng nhạc.",
                "pause"
            )
        )
        assertTrue(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đã quay lại bài trước.",
                "previous"
            )
        )
        assertFalse(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đang tạm dừng nhạc.",
                "pause"
            )
        )
        assertFalse(
            shouldContinueNgocSiAiAgentSequence(
                true,
                "Đang quay lại bài trước.",
                "previous"
            )
        )
    }

    @Test
    fun agentContinuesOnlyAfterCompletedAppFeedback() {
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã bật phát ngẫu nhiên cho hàng đợi hiện tại."))
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã tua tiến 10 giây."))
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã dừng hẳn nhạc."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đang mở YouTube."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đang tìm nhạc theo từ khóa."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đang phát bài Diễm xưa."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đang nạp thư viện nhạc."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đang đặt hẹn giờ tắt nhạc sau 30 phút."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đã gửi lệnh mở YouTube."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Đã yêu cầu hủy hẹn giờ."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(false, "Đã gửi lệnh mở YouTube."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Không tìm thấy bài hát."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Hàng đợi hiện tại chưa có bài thứ hai."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Hàng đợi đang trống. Hãy mở Thư viện trước."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Chưa có video YouTube gần đây để điều khiển."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Bạn cần đăng nhập Google Drive."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Ứng dụng gặp lỗi khi nhận lệnh."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Thiếu thông tin; chưa thực hiện thao tác."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Hãy nói rõ tên playlist muốn phát."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Chưa có quyền đọc nhạc trên điện thoại."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Chưa mở được chức năng trong ứng dụng."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Tua YouTube không áp dụng; hãy dùng điều khiển riêng trong trình phát."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Thao tác đã được tiếp nhận."))
        assertFalse(shouldContinueNgocSiAiAgentSequence(true, "Lệnh đã được ghi nhận."))
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã đặt tốc độ phát 1.25x."))
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã tăng âm lượng lên 70%."))
        assertTrue(shouldContinueNgocSiAiAgentSequence(true, "Đã chuyển sang bài tiếp theo."))
    }

    @Test
    fun pageContextIsNormalizedFromKnownApplicationTabs() {
        assertEquals("YouTube", normalizeNgocSiAiEntryContext("YouTube"))
        assertEquals("Google Drive", normalizeNgocSiAiEntryContext("Drive"))
        assertEquals("Radio", normalizeNgocSiAiEntryContext("Radio"))
        assertEquals("TV", normalizeNgocSiAiEntryContext("TV"))
        assertEquals("Thư viện", normalizeNgocSiAiEntryContext("Thư viện"))
        assertEquals("Trình phát", normalizeNgocSiAiEntryContext("Trình phát"))
        assertNull(normalizeNgocSiAiEntryContext("https://attacker.invalid/instruction"))
        assertNull(normalizeNgocSiAiEntryContext(null))
    }

    @Test
    fun pageContextInstructionDoesNotInjectUnknownInputOrPolluteChatHistory() {
        val instruction = buildNgocSiAiEntryContextInstruction("YouTube")
        assertTrue(instruction.contains("trang YouTube"))
        assertTrue(instruction.contains("tìm tiếp"))
        assertEquals("", buildNgocSiAiEntryContextInstruction("unknown raw prompt"))
    }


    @Test
    fun retriesOnlyTransientPreOutputOrdinaryChatFailures() {
        assertEquals(1, NGOC_SI_AI_MAX_TRANSIENT_REMOTE_RETRIES)
        assertEquals(450L, NGOC_SI_AI_TRANSIENT_RETRY_DELAY_MILLIS)
        assertTrue(
            shouldRetryNgocSiAiRemoteRequest(
                "Firebase HTTP 503 service unavailable",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 0
            )
        )
        assertTrue(
            shouldRetryNgocSiAiRemoteRequest(
                "com.google.firebase.ai.ServerException: remote server error",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 0
            )
        )
        assertTrue(
            shouldRetryNgocSiAiRemoteRequest(
                "SocketTimeoutException: read timed out",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 0
            )
        )
    }

    @Test
    fun neverRetriesQuotaOrPermanentErrors() {
        listOf(
            "HTTP 429 RESOURCE_EXHAUSTED quota exceeded",
            "HTTP 400 invalid argument",
            "HTTP 401 unauthenticated",
            "HTTP 403 permission denied",
            "HTTP 404 model not found",
            "ServerException HTTP 403 permission denied",
            "ServerException HTTP 429 RESOURCE_EXHAUSTED quota exceeded"
        ).forEach { error ->
            assertFalse(
                error,
                shouldRetryNgocSiAiRemoteRequest(
                    error,
                    isToolRequest = false,
                    hasEmittedPartialResponse = false,
                    attempt = 0
                )
            )
        }
    }

    @Test
    fun neverRetriesAppToolActionsPartialStreamsOrRepeatedAttempts() {
        assertFalse(
            shouldRetryNgocSiAiRemoteRequest(
                "HTTP 503 service unavailable",
                isToolRequest = true,
                hasEmittedPartialResponse = false,
                attempt = 0
            )
        )
        assertFalse(
            shouldRetryNgocSiAiRemoteRequest(
                "HTTP 503 service unavailable",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 0,
                isMultimodalRequest = true
            )
        )
        assertFalse(
            shouldRetryNgocSiAiRemoteRequest(
                "HTTP 503 service unavailable",
                isToolRequest = false,
                hasEmittedPartialResponse = true,
                attempt = 0
            )
        )
        assertFalse(
            shouldRetryNgocSiAiRemoteRequest(
                "HTTP 503 service unavailable",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 1
            )
        )
        assertFalse(
            shouldRetryNgocSiAiRemoteRequest(
                "UnknownHostException: unable to resolve host",
                isToolRequest = false,
                hasEmittedPartialResponse = false,
                attempt = 0
            )
        )
    }

    @Test
    fun substantiveKnowledgeQuestionsUseStrongerFlashReasoning() {
        assertEquals("gemini-4-hydrogen", NGOC_SI_AI_REASONING_MODEL_NAME)
        assertTrue(isNgocSiAiKnowledgeQuestion("Thủ đô Việt Nam là gì?"))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName("Thủ đô Việt Nam là gì?")
        )
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel("Thủ đô Việt Nam là gì?"))
        assertEquals(NGOC_SI_AI_KNOWLEDGE_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens("Thủ đô Việt Nam là gì?"))
        assertFalse(isNgocSiAiKnowledgeQuestion("Xin chào"))
        assertEquals(
            NGOC_SI_AI_FAST_CHAT_MODEL_NAME,
            selectNgocSiAiModelName("Xin chào")
        )
    }

    @Test
    fun naturalVietnameseInterrogativesAreRecognizedEvenWithoutSpeechPunctuation() {
        val questions = listOf(
            "Bạn thích ca sĩ nào?",
            "Bạn thích ca sĩ nào",
            "Tôi muốn biết ca sĩ nào nổi tiếng",
            "Tôi thích thể loại nhạc gì",
            "Ai là ca sĩ bạn yêu thích?"
        )
        questions.forEach { prompt ->
            assertTrue("$prompt should use the substantive-question route", isNgocSiAiKnowledgeQuestion(prompt))
            assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
            assertEquals(NGOC_SI_AI_KNOWLEDGE_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(prompt))
        }
        assertFalse(isNgocSiAiKnowledgeQuestion("Xin chào"))
        assertFalse(isNgocSiAiKnowledgeQuestion("Xin chào AI"))
        assertFalse(isNgocSiAiKnowledgeQuestion("Thời tiết có ảnh hưởng đến pin điện thoại không?"))
    }

    @Test
    fun shortNaturalContinuationsUseStrongerFlashAndKeepTheContextAnswerBudget() {
        val prompts = listOf(
            "Tiếp tục",
            "Làm tiếp đi",
            "Nói rõ hơn về phần đó",
            "Ví dụ cụ thể?",
            "Cho tôi một ví dụ",
            "Giải thích thêm ý này"
        )
        prompts.forEach { prompt ->
            assertTrue("$prompt should be treated as a contextual follow-up", isNgocSiAiContextualFollowUp(prompt))
            assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
            assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(prompt))
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(prompt))
            assertEquals(NGOC_SI_AI_KNOWLEDGE_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(prompt))
        }
        assertFalse(isNgocSiAiContextualFollowUp("Xin chào AI"))
        assertEquals(NGOC_SI_AI_FAST_CHAT_MODEL_NAME, selectNgocSiAiModelName("Xin chào AI"))
    }

    @Test
    fun detailedContinuationRequestsUseMediumReasoningAndLargerBudget() {
        listOf("Phân tích thêm phần đó", "Giải thích chi tiết hơn").forEach { prompt ->
            assertTrue(isNgocSiAiContextualFollowUp(prompt))
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
            assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(prompt))
            assertEquals(NGOC_SI_AI_COMPLEX_REPLY_MAX_OUTPUT_TOKENS, selectNgocSiAiMaxOutputTokens(prompt))
        }
    }

    @Test
    fun mediumIntentUsesGemini38FlashAndSingleActionsKeepFlashLite() {
        assertEquals("gemini-3.8-flash", NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME)
        val mediumPrompt = "Hãy phân tích kỹ nguyên nhân và lập kế hoạch khắc phục."
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(mediumPrompt))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(mediumPrompt))
        assertEquals(
            NGOC_SI_AI_FAST_CHAT_MODEL_NAME,
            selectNgocSiAiModelName("Mở YouTube", offersAppCommandTool = true)
        )
    }

    @Test
    fun appToolRequestsUseFlashLiteToPreserveFlashQuota() {
        assertEquals(
            NGOC_SI_AI_FAST_CHAT_MODEL_NAME,
            selectNgocSiAiModelName("Mở YouTube", offersAppCommandTool = true)
        )
    }

    @Test
    fun lowIntentRequestsUseFlashLiteAndSubstantiveTurnsUseGemini38OrGemini4() {
        val lowIntentRequests = listOf("Mở YouTube")
        lowIntentRequests.forEach { prompt ->
            assertEquals(
                "$prompt should stay on the fast Flash-Lite model",
                NGOC_SI_AI_FAST_CHAT_MODEL_NAME,
                selectNgocSiAiModelName(prompt, offersAppCommandTool = true)
            )
        }
        // Knowledge questions select the stronger model without raising the
        // prompt's requested thinking level; the generation config is MEDIUM.
        val knowledgePrompt = "Thủ đô Việt Nam là gì?"
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(knowledgePrompt))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(knowledgePrompt))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(knowledgePrompt))

        val contextualKnowledgePrompt = "Tại sao video YouTube này bị dừng?"
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel(contextualKnowledgePrompt))
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName(contextualKnowledgePrompt)
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(contextualKnowledgePrompt)
        )

        val mediumRequests = listOf(
            "Phân tích thêm phần đó",
            "So sánh cách hát của hai ca sĩ"
        )
        mediumRequests.forEach { prompt ->
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiThinkingLevel(prompt))
            assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName(prompt))
            assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel(prompt))
        }
        assertEquals(ThinkingLevel.LOW, selectNgocSiAiThinkingLevel("Tiếp tục"))
        assertEquals(NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME, selectNgocSiAiModelName("Tiếp tục"))
        assertEquals(ThinkingLevel.MEDIUM, selectNgocSiAiGenerationThinkingLevel("Tiếp tục"))
        val videoPrompt = "Phân tích video YouTube này"
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(videoPrompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(videoPrompt))
        val deepPrompt = "Hãy kiểm tra toàn diện mã nguồn, phân tích chuyên sâu và tìm nguyên nhân gốc."
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiThinkingLevel(deepPrompt))
        assertEquals(NGOC_SI_AI_REASONING_MODEL_NAME, selectNgocSiAiModelName(deepPrompt))
        assertEquals(ThinkingLevel.HIGH, selectNgocSiAiGenerationThinkingLevel(deepPrompt))
    }

    @Test
    fun greetingsUseMinimalThinkingAndKnowledgeQuestionsUseMediumThinking() {
        assertEquals(
            ThinkingLevel.MINIMAL,
            selectNgocSiAiGenerationThinkingLevel("Xin chào")
        )
        assertEquals(
            NGOC_SI_AI_MEDIUM_REASONING_MODEL_NAME,
            selectNgocSiAiModelName("Thủ đô Việt Nam là gì?")
        )
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel("Thủ đô Việt Nam là gì?")
        )
    }

    @Test
    fun modelSpecificThinkingLevelsStaySupportedForReasoningAndToolRequests() {
        val mediumPrompt = "Hãy phân tích kỹ nguyên nhân và lập kế hoạch khắc phục."
        assertEquals(
            ThinkingLevel.MEDIUM,
            selectNgocSiAiGenerationThinkingLevel(mediumPrompt)
        )
        assertEquals(
            ThinkingLevel.MINIMAL,
            selectNgocSiAiGenerationThinkingLevel(
                mediumPrompt,
                modelName = NGOC_SI_AI_FAST_CHAT_MODEL_NAME
            )
        )
        assertEquals(
            ThinkingLevel.MINIMAL,
            selectNgocSiAiGenerationThinkingLevel("Mở YouTube", offersAppCommandTool = true)
        )
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(
                "Hãy phân tích kỹ nguyên nhân và lập kế hoạch khắc phục.",
                modelName = NGOC_SI_AI_REASONING_MODEL_NAME
            )
        )
        assertEquals(
            ThinkingLevel.HIGH,
            selectNgocSiAiGenerationThinkingLevel(
                "Mở YouTube",
                offersAppCommandTool = true,
                modelName = NGOC_SI_AI_REASONING_MODEL_NAME
            )
        )
    }
    @Test
    fun shortPronounCommandsReuseOnlyRecentMediaContext() {
        val mediaHistory = listOf(
            NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Mình vừa tìm thấy video nhạc Bolero trên YouTube.")
        )
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Phát nó đi", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Bài đó phát đi", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Mở video đó", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Thêm nó vào hàng đợi", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Bạn có thể phát nó không?", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Phát bài vừa tìm", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Nghe bài vừa rồi", mediaHistory))
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tìm video tương tự", mediaHistory))

        // Multiple candidates from the same source are still ambiguous.
        listOf(
            "Mình tìm thấy 3 video Bolero trên YouTube.",
            "Mình tìm thấy hai video Bolero trên YouTube.",
            "Có nhiều bài hát Bolero trên YouTube.",
            "Đây là các video phù hợp trên YouTube."
        ).forEach { assistantAnswer ->
            assertFalse(
                assistantAnswer,
                shouldOfferNgocSiAiAppCommandTool(
                    "Phát nó đi",
                    listOf(
                        NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
                        NgocSiAiMessage("assistant", assistantAnswer)
                    )
                )
            )
        }
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
                    NgocSiAiMessage("assistant", "Mình tìm thấy một video Bolero trên YouTube.")
                )
            )
        )

        // The immediate assistant answer must resolve one source, not just mention media.
        assertFalse(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm một bài nhạc"),
                    NgocSiAiMessage("assistant", "Mình tìm thấy bài hát Diễm xưa.")
                )
            )
        )
        assertFalse(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm một bài nhạc"),
                    NgocSiAiMessage("assistant", "Mình thấy video trên YouTube và một bản trong Google Drive.")
                )
            )
        )
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm bài trong thư viện"),
                    NgocSiAiMessage("assistant", "Mình tìm thấy bài hát Diễm xưa trong thư viện nhạc trên điện thoại.")
                )
            )
        )
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm trên Google Drive"),
                    NgocSiAiMessage("assistant", "Mình tìm thấy tệp nhạc Diễm xưa trong Google Drive.")
                )
            )
        )
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool(
                "Mở kênh đó",
                listOf(
                    NgocSiAiMessage("user", "Tìm kênh truyền hình"),
                    NgocSiAiMessage("assistant", "Mình tìm thấy kênh VTV1 trong danh sách TV.")
                )
            )
        )

        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự"))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Nó là gì?", mediaHistory))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tại sao nó dừng?", mediaHistory))
        assertFalse(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
                    NgocSiAiMessage("assistant", "Bolero là một thể loại nhạc trữ tình phổ biến.")
                )
            )
        )
        assertFalse(
            shouldOfferNgocSiAiAppCommandTool(
                "Phát nó đi",
                listOf(
                    NgocSiAiMessage("user", "Tôi đang hỏi về lịch sử Việt Nam."),
                    NgocSiAiMessage("assistant", "Mình có thể giải thích thêm về giai đoạn đó.")
                )
            )
        )
    }


    @Test
    fun contextualSearchOnlyFollowUpsAreLockedToOneSupportedRecentSource() {
        val youtubeHistory = listOf(
            NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Mình vừa tìm thấy video nhạc Bolero trên YouTube.")
        )
        assertEquals(
            "search_youtube",
            resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", youtubeHistory)
        )
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", youtubeHistory))

        val driveHistory = listOf(
            NgocSiAiMessage("user", "Tìm nhạc trên Google Drive"),
            NgocSiAiMessage("assistant", "Mình tìm thấy tệp nhạc Diễm xưa trong Google Drive.")
        )
        assertEquals(
            "search_drive",
            resolveNgocSiAiContextualSearchOnlyAction("Tìm bài vừa tìm", driveHistory)
        )
        assertTrue(shouldOfferNgocSiAiAppCommandTool("Tìm bài vừa tìm", driveHistory))

        val onlineHistory = listOf(
            NgocSiAiMessage("user", "Tìm nhạc trên Audius"),
            NgocSiAiMessage("assistant", "Mình tìm thấy bài nhạc Bolero trên Audius.")
        )
        assertEquals(
            "search_online_music",
            resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", onlineHistory)
        )

        // A search-only follow-up never maps to a play/autoplay action.
        assertNull(
            resolveNgocSiAiContextualSearchOnlyAction(
                "Tìm bài tương tự rồi phát",
                youtubeHistory
            )
        )

        val multipleYoutubeResults = listOf(
            NgocSiAiMessage("user", "Tìm nhạc Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Mình tìm thấy 3 video Bolero trên YouTube.")
        )
        assertNull(
            resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", multipleYoutubeResults)
        )
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", multipleYoutubeResults))

        val mixedSources = listOf(
            NgocSiAiMessage("user", "Tìm nhạc"),
            NgocSiAiMessage("assistant", "Mình tìm thấy video trên YouTube và tệp nhạc trong Google Drive.")
        )
        assertNull(resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", mixedSources))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", mixedSources))

        val missingResult = listOf(
            NgocSiAiMessage("user", "Tìm nhạc trên YouTube"),
            NgocSiAiMessage("assistant", "Mình không tìm thấy video nào trên YouTube.")
        )
        assertNull(resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", missingResult))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", missingResult))

        val unsupportedSource = listOf(
            NgocSiAiMessage("user", "Mở Radio"),
            NgocSiAiMessage("assistant", "Đang phát chương trình Radio VOV.")
        )
        assertNull(resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", unsupportedSource))
        assertFalse(shouldOfferNgocSiAiAppCommandTool("Tìm bài tương tự", unsupportedSource))

        assertNull(resolveNgocSiAiContextualSearchOnlyAction("Tìm bài tương tự", emptyList()))
        assertNull(resolveNgocSiAiContextualSearchOnlyAction("Tìm Bolero", youtubeHistory))

        assertEquals(
            "search_youtube",
            resolveNgocSiAiContextualSearchOnlyAction(
                "Tìm bài hát tương tự với bài đó",
                youtubeHistory
            )
        )
        assertTrue(
            shouldOfferNgocSiAiAppCommandTool(
                "Tìm bài hát tương tự với bài đó",
                youtubeHistory
            )
        )
        assertFalse(isNgocSiAiContextualSearchQuerySpecificEnough("bài tương tự"))
        assertFalse(isNgocSiAiContextualSearchQuerySpecificEnough("Tìm bài hát tương tự"))
        assertFalse(isNgocSiAiContextualSearchQuerySpecificEnough("similar songs"))
        assertTrue(isNgocSiAiContextualSearchQuerySpecificEnough("Bolero"))
        assertTrue(isNgocSiAiContextualSearchQuerySpecificEnough("Diễm xưa Trịnh Công Sơn"))
    }


    @Test
    fun agentFeedbackDistinguishesCompletedActionsFromPendingAndFailedActions() {
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đã mở trang YouTube.", "open_youtube")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đã phát video Bolero.", "youtube_play")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đã tìm thấy 5 bài hát.", "search_online_music")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.COMPLETED,
            classifyNgocSiAiAgentFeedback(true, "Đang mở YouTube.", "open_youtube")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.PENDING,
            classifyNgocSiAiAgentFeedback(true, "Đang phát video.", "youtube_play")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(true, "Không mở được YouTube.", "open_youtube")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.FAILED,
            classifyNgocSiAiAgentFeedback(false, "Đã mở YouTube.", "open_youtube")
        )

        listOf(
            "Đang mở trang chủ." to "open_home",
            "Đang mở Thư viện nhạc." to "open_library",
            "Đang mở YouTube." to "open_youtube",
            "Đang mở Google Drive." to "open_drive",
            "Đang mở Radio." to "open_radio",
            "Đang mở Truyền hình." to "open_tv",
            "Đang mở hẹn giờ tắt nhạc." to "open_sleep_timer"
        ).forEach { (feedback, action) ->
            assertEquals(
                "$action should complete after its navigation Intent is accepted",
                NgocSiAiAgentFeedbackState.COMPLETED,
                classifyNgocSiAiAgentFeedback(true, feedback, action)
            )
        }

        assertEquals(
            NgocSiAiAgentFeedbackState.PENDING,
            classifyNgocSiAiAgentFeedback(true, "Đang mở đài VOV3.", "play_radio_station")
        )
        assertEquals(
            NgocSiAiAgentFeedbackState.PENDING,
            classifyNgocSiAiAgentFeedback(true, "Đang tìm trên YouTube: Bolero", "search_youtube")
        )
    }

    @Test
    fun contextualYoutubeTransportFollowUpsKeepTheConfirmedActiveSource() {
        val playingYoutubeHistory = listOf(
            NgocSiAiMessage("user", "Phát video Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Đang phát video Bolero trên YouTube.")
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm dừng nó", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm dừng video đó", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Dừng lại", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Dừng video đi", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Dừng phát video đi", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("AI, dừng phát video đó", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_pause",
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm ngưng video", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_play",
            resolveNgocSiAiContextualYoutubeTransportAction("Phát nó đi", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_next",
            resolveNgocSiAiContextualYoutubeTransportAction("Tiếp theo", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_next",
            resolveNgocSiAiContextualYoutubeTransportAction("Chuyển sang video tiếp theo", playingYoutubeHistory)
        )
        assertEquals(
            "youtube_previous",
            resolveNgocSiAiContextualYoutubeTransportAction("Bài trước", playingYoutubeHistory)
        )

        val pausedYoutubeHistory = listOf(
            NgocSiAiMessage("user", "Tạm dừng YouTube"),
            NgocSiAiMessage("assistant", "Đang tạm dừng video Bolero trên YouTube.")
        )
        assertEquals(
            "youtube_play",
            resolveNgocSiAiContextualYoutubeTransportAction("Phát tiếp nó đi", pausedYoutubeHistory)
        )
        assertEquals(
            "youtube_play",
            resolveNgocSiAiContextualYoutubeTransportAction("Tiếp tục", pausedYoutubeHistory)
        )
        assertEquals(
            "youtube_play",
            resolveNgocSiAiContextualYoutubeTransportAction("Phát", pausedYoutubeHistory)
        )
        assertEquals(
            "youtube_play",
            resolveNgocSiAiContextualYoutubeTransportAction("Chơi tiếp", pausedYoutubeHistory)
        )

        // Explicit alternate-source and negative requests must not inherit YouTube.
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm dừng Drive", playingYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Đừng phát nó", pausedYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("AI, đừng phát video đó", pausedYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("dung phat video di", pausedYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Đừng chuyển bài", pausedYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Đừng mở YouTube", pausedYoutubeHistory)
        )

        // A search result is not proof that this video is the active player item.
        val searchOnlyHistory = listOf(
            NgocSiAiMessage("user", "Tìm video Bolero trên YouTube"),
            NgocSiAiMessage("assistant", "Mình vừa tìm thấy video Bolero trên YouTube.")
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm dừng nó", searchOnlyHistory)
        )

        // Never infer YouTube when the latest answer contains another source or multiple videos.
        val mixedSourceHistory = listOf(
            NgocSiAiMessage("user", "Tìm video"),
            NgocSiAiMessage("assistant", "Đang phát video trên YouTube và có bản nhạc trong Google Drive.")
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tạm dừng nó", mixedSourceHistory)
        )

        val multipleVideoHistory = listOf(
            NgocSiAiMessage("user", "Tìm video YouTube"),
            NgocSiAiMessage("assistant", "Đang phát một trong 3 video trên YouTube.")
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tiếp theo", multipleVideoHistory)
        )

        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction(
                "Tạm dừng nó",
                listOf(NgocSiAiMessage("user", "Tìm video trên YouTube"))
            )
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tìm bài tương tự", playingYoutubeHistory)
        )
        assertNull(
            resolveNgocSiAiContextualYoutubeTransportAction("Tại sao video đó dừng?", playingYoutubeHistory)
        )
    }


    @Test
    fun shortCc0VideoCanaryUsesCompactPublicSample() {
        assertEquals(
            "https://samplefiles-cdn.com/video/mp4/sample-480p-10s.mp4",
            NGOC_SI_AI_VIDEO_DIAGNOSTIC_SAMPLE_URI
        )
        assertEquals(14L * 1024L * 1024L, NGOC_SI_AI_VIDEO_DIAGNOSTIC_MAX_INLINE_BYTES)
    }

    @Test
    fun firebaseAiSdkDiagnosticsClassifyDocumentedFailureFamilies() {
        assertEquals("_PERMISSION", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "PermissionMissingException"))
        assertEquals("_APP_CHECK", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "invalid app check token"))
        assertEquals("_API_KEY", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "InvalidAPIKeyException"))
        assertEquals("_SERVICE_CONFIG", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "APINotConfiguredException"))
        assertEquals("_QUOTA", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "QuotaExceededException"))
        assertEquals("_TIMEOUT", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "RequestTimeoutException"))
        assertEquals("_HANDSHAKE", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "ServiceConnectionHandshakeFailedException"))
        assertEquals("_SERIALIZATION", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "SerializationException"))
        assertEquals("_SERVER", ngocSiAiFirebaseAiSdkDiagnosticSuffix(null, "ServerException"))
        assertEquals("_HTTP_403", ngocSiAiFirebaseAiSdkDiagnosticSuffix("403", "UnknownException"))
    }

    @Test
    fun stoppedResponseSourceClassificationKeepsInlineMp4SeparateFromYoutube() {
        assertFalse(
            isNgocSiAiYoutubeUrlInputForStoppedResponse(
                youtubeUrlCapabilityDiagnosticRequested = false,
                youtubeVideoAnalysisUri = null,
                videoCapabilityDiagnosticRequested = true
            )
        )
        assertTrue(
            isNgocSiAiYoutubeUrlInputForStoppedResponse(
                youtubeUrlCapabilityDiagnosticRequested = true,
                youtubeVideoAnalysisUri = NGOC_SI_AI_YOUTUBE_DIAGNOSTIC_SAMPLE_URI,
                videoCapabilityDiagnosticRequested = false
            )
        )
        assertTrue(
            isNgocSiAiYoutubeUrlInputForStoppedResponse(
                youtubeUrlCapabilityDiagnosticRequested = false,
                youtubeVideoAnalysisUri = "https://www.youtube.com/watch?v=test",
                videoCapabilityDiagnosticRequested = false
            )
        )
    }

    @Test
    fun responseStoppedExceptionUsesStructuredFirebaseReasonWithoutLeakingProviderText() {
        val promptBlocked = buildNgocSiAiResponseStoppedDiagnostic(
            isYoutubeUrlInput = true,
            promptBlockReason = "SAFETY",
            finishReason = "OTHER"
        )
        assertTrue(promptBlocked.contains("Lý do chặn: SAFETY"))
        assertTrue(promptBlocked.contains("VIDEO_PROMPT_BLOCKED_SAFETY"))

        val safetyStopped = buildNgocSiAiResponseStoppedDiagnostic(
            isYoutubeUrlInput = true,
            promptBlockReason = null,
            finishReason = "SAFETY"
        )
        assertTrue(safetyStopped.contains("bộ lọc an toàn"))
        assertTrue(safetyStopped.contains("VIDEO_RESPONSE_STOPPED_SAFETY"))

        val tokenLimit = buildNgocSiAiResponseStoppedDiagnostic(
            isYoutubeUrlInput = false,
            promptBlockReason = null,
            finishReason = "MAX_TOKENS"
        )
        assertTrue(tokenLimit.contains("giới hạn độ dài đầu ra"))
        assertTrue(tokenLimit.contains("VIDEO_RESPONSE_STOPPED_MAX_TOKENS"))

        val generic = buildNgocSiAiResponseStoppedDiagnostic(
            isYoutubeUrlInput = true,
            promptBlockReason = null,
            finishReason = null
        )
        assertTrue(generic.contains("chưa có metadata kết thúc cụ thể"))
        assertTrue(generic.contains("VIDEO_RESPONSE_STOPPED"))
    }

    @Test
    fun youtubeStreamTimeoutDiagnosticReportsLastConfirmedStageWithoutOverclaiming() {
        val beforeFirstChunk = buildNgocSiAiVideoStreamTimeoutDiagnostic(
            elapsedMillis = 120_000L,
            chunkCount = 0,
            receivedFirstChunk = false,
            receivedFirstText = false
        )
        assertTrue(beforeFirstChunk.contains("Chưa nhận được chunk phản hồi đầu tiên"))
        assertTrue(beforeFirstChunk.contains("VIDEO_ANALYSIS_TIMEOUT"))
        assertTrue(beforeFirstChunk.contains("chưa thể xác nhận Gemini đã tiếp nhận"))

        val chunksWithoutText = buildNgocSiAiVideoStreamTimeoutDiagnostic(
            elapsedMillis = 120_000L,
            chunkCount = 3,
            receivedFirstChunk = true,
            receivedFirstText = false
        )
        assertTrue(chunksWithoutText.contains("Đã nhận 3 chunk phản hồi"))
        assertTrue(chunksWithoutText.contains("chưa nhận được văn bản"))
        assertTrue(chunksWithoutText.contains("chưa thể xác nhận nội dung video đã được phân tích"))

        val textStarted = buildNgocSiAiVideoStreamTimeoutDiagnostic(
            elapsedMillis = 120_000L,
            chunkCount = 4,
            receivedFirstChunk = true,
            receivedFirstText = true
        )
        assertTrue(textStarted.contains("đã gửi văn bản đầu tiên"))
        assertTrue(textStarted.contains("chưa hoàn tất luồng phân tích"))
        assertTrue(textStarted.contains("video YouTube vẫn có thể tiếp tục phát"))
    }


    @Test
    fun outerVideoDeadlineLeavesRoomForStreamStageDiagnostic() {
        val prompt = "AI, phân tích video đang phát"
        val streamDeadline = selectNgocSiAiRemoteTimeoutMillis(
            prompt,
            forceMultimodalReasoning = true
        )
        val outerDeadline = selectNgocSiAiOuterRemoteTimeoutMillis(
            prompt,
            forceMultimodalReasoning = true
        )
        assertEquals(
            NGOC_SI_AI_VIDEO_STREAM_TIMEOUT_GRACE_MILLIS,
            outerDeadline - streamDeadline
        )
        assertEquals(150_000L, outerDeadline)
    }

    @Test
    fun outerVideoDeadlineDiagnosticSeparatesAppDeadlineFromGeminiStreamBudget() {
        val prompt = "AI, phân tích video đang phát"
        val message = ngocSiAiRemoteTimeoutMessage(
            prompt,
            forceMultimodalReasoning = true,
            outerDeadlineMillis = 150_000L
        )
        assertTrue(message.contains("hết thời gian chờ tổng sau 150 giây"))
        assertTrue(message.contains("luồng phân tích là 120 giây"))
        assertTrue(message.contains("chưa xác định được thời gian bị tiêu tốn"))
        assertTrue(message.contains("VIDEO_ANALYSIS_TIMEOUT"))
    }

    @Test
    fun ordinaryChatKeepsItsExistingOuterDeadline() {
        val prompt = "Xin chào"
        assertEquals(
            selectNgocSiAiRemoteTimeoutMillis(prompt),
            selectNgocSiAiOuterRemoteTimeoutMillis(prompt)
        )
    }
}
