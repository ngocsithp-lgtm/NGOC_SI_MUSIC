package com.ngocsi.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NgocSiAiHybridRoutingTest {
    @Test
    fun autoUsesQwenForShortLowRiskConversation() {
        assertEquals(
            NgocSiAiHybridRoute.LOCAL_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "AI, kể một câu chuyện ngắn về âm nhạc.",
                localModelInstalled = true,
                preferLocalModel = false,
                onlineConfigured = true
            )
        )
        assertTrue(isNgocSiAiSimpleLocalConversation("Viết lời chúc sinh nhật ngắn."))
        assertTrue(isNgocSiAiSimpleLocalConversation("Xin chào"))
    }

    @Test
    fun autoUsesGeminiForFactualComplexAndMediaQuestions() {
        val prompts = listOf(
            "Vì sao Qwen không phân tích được video?",
            "Phân tích kỹ video đang phát.",
            "Cho tôi biết ai đang hát trong video này.",
            "Tìm kiếm bài Biển nhớ mới nhất."
        )
        prompts.forEach { prompt ->
            assertFalse(isNgocSiAiSimpleLocalConversation(prompt))
            assertEquals(
                NgocSiAiHybridRoute.REMOTE_MODEL,
                selectNgocSiAiHybridRoute(
                    prompt = prompt,
                    localModelInstalled = true,
                    preferLocalModel = false,
                    onlineConfigured = true,
                    requiresMultimodal = prompt.contains("video") || prompt.contains("đang hát")
                )
            )
        }
    }

    @Test
    fun explicitLocalPreferenceUsesQwenForTextButDoesNotPretendItCanRunTools() {
        assertEquals(
            NgocSiAiHybridRoute.LOCAL_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "Giải thích một khái niệm.",
                localModelInstalled = true,
                preferLocalModel = true,
                onlineConfigured = true
            )
        )
        assertEquals(
            NgocSiAiHybridRoute.LOCAL_ONLY_BLOCKED,
            selectNgocSiAiHybridRoute(
                prompt = "Tạo playlist và thêm bài hát.",
                localModelInstalled = true,
                preferLocalModel = true,
                onlineConfigured = true,
                requiresAppTools = true
            )
        )
    }

    @Test
    fun appToolsAndMultimodalTasksNeverRouteToTextOnlyQwenInAutoMode() {
        assertEquals(
            NgocSiAiHybridRoute.REMOTE_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "Tạo playlist Bolero.",
                localModelInstalled = true,
                preferLocalModel = false,
                onlineConfigured = true,
                requiresAppTools = true
            )
        )
        assertEquals(
            NgocSiAiHybridRoute.REMOTE_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "Phân tích video đang phát.",
                localModelInstalled = true,
                preferLocalModel = false,
                onlineConfigured = true,
                requiresMultimodal = true
            )
        )
    }

    @Test
    fun offlineUsesQwenWhenInstalledAndReportsUnavailableWhenNotInstalled() {
        assertEquals(
            NgocSiAiHybridRoute.LOCAL_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "Vì sao điều này xảy ra?",
                localModelInstalled = true,
                preferLocalModel = false,
                onlineConfigured = false
            )
        )
        assertEquals(
            NgocSiAiHybridRoute.REMOTE_UNAVAILABLE,
            selectNgocSiAiHybridRoute(
                prompt = "Xin chào",
                localModelInstalled = false,
                preferLocalModel = false,
                onlineConfigured = false
            )
        )
        assertEquals(
            NgocSiAiHybridRoute.REMOTE_UNAVAILABLE,
            selectNgocSiAiHybridRoute(
                prompt = "Phân tích video đang phát.",
                localModelInstalled = true,
                preferLocalModel = false,
                onlineConfigured = false,
                requiresMultimodal = true
            )
        )
    }

    @Test
    fun autoUsesGeminiWhenQwenIsNotInstalled() {
        assertEquals(
            NgocSiAiHybridRoute.REMOTE_MODEL,
            selectNgocSiAiHybridRoute(
                prompt = "Kể một câu chuyện ngắn.",
                localModelInstalled = false,
                preferLocalModel = false,
                onlineConfigured = true
            )
        )
    }
}
