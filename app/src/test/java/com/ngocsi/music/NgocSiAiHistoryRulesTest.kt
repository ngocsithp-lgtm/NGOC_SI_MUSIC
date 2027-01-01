package com.ngocsi.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NgocSiAiHistoryRulesTest {
    @Test
    fun persistsOnlyCompleteSafeRuleBasedOfflineFallbackTurns() {
        assertTrue(
            shouldPersistNgocSiAiOfflineFallbackTurn(
                fallbackReply = "Câu trả lời cục bộ",
                hasEmittedPartialResponse = false,
                isToolRequest = false,
                requiresMultimodalAnalysis = false
            )
        )
        assertFalse(
            shouldPersistNgocSiAiOfflineFallbackTurn(
                fallbackReply = " ",
                hasEmittedPartialResponse = false,
                isToolRequest = false,
                requiresMultimodalAnalysis = false
            )
        )
        assertFalse(
            shouldPersistNgocSiAiOfflineFallbackTurn(
                fallbackReply = "Câu trả lời cục bộ",
                hasEmittedPartialResponse = true,
                isToolRequest = false,
                requiresMultimodalAnalysis = false
            )
        )
        assertFalse(
            shouldPersistNgocSiAiOfflineFallbackTurn(
                fallbackReply = "Câu trả lời cục bộ",
                hasEmittedPartialResponse = false,
                isToolRequest = true,
                requiresMultimodalAnalysis = false
            )
        )
        assertFalse(
            shouldPersistNgocSiAiOfflineFallbackTurn(
                fallbackReply = "Câu trả lời cục bộ",
                hasEmittedPartialResponse = false,
                isToolRequest = false,
                requiresMultimodalAnalysis = true
            )
        )
    }

    @Test
    fun restoreDropsAnInterruptedTrailingUserTurn() {
        val restored = restoreCompletedNgocSiAiConversation(
            listOf(
                NgocSiAiMessage("user", "Câu hỏi 1"),
                NgocSiAiMessage("assistant", "Trả lời 1"),
                NgocSiAiMessage("user", "Câu hỏi đang dở")
            )
        )

        assertEquals(
            listOf(
                NgocSiAiMessage("user", "Câu hỏi 1"),
                NgocSiAiMessage("assistant", "Trả lời 1")
            ),
            restored
        )
    }

    @Test
    fun restoreRejectsIncompleteOrMalformedStoredHistory() {
        assertTrue(
            restoreCompletedNgocSiAiConversation(
                listOf(NgocSiAiMessage("user", "Câu hỏi chưa được trả lời"))
            ).isEmpty()
        )
        assertTrue(
            restoreCompletedNgocSiAiConversation(
                listOf(
                    NgocSiAiMessage("user", "Câu hỏi 1"),
                    NgocSiAiMessage("user", "Câu hỏi 2"),
                    NgocSiAiMessage("assistant", "Trả lời")
                )
            ).isEmpty()
        )
    }

    @Test
    fun trimsWhitespaceAndKeepsTheNewestUserMessage() {
        val history = normalizeNgocSiAiHistory(
            listOf(NgocSiAiMessage(role = "user", content = "  Xin chào  "))
        )

        assertEquals(listOf(NgocSiAiMessage(role = "user", content = "Xin chào")), history)
    }

    @Test
    fun trimsOldestCompleteTurnsWhenTotalTextExceedsServerBudget() {
        val messages = buildList {
            repeat(4) {
                add(NgocSiAiMessage(role = "user", content = "u".repeat(2_000)))
                add(NgocSiAiMessage(role = "assistant", content = "a".repeat(2_000)))
            }
            add(NgocSiAiMessage(role = "user", content = "  câu hỏi mới  "))
        }

        val history = normalizeNgocSiAiHistory(messages)

        assertTrue(history.size <= NGOC_SI_AI_MAX_HISTORY_MESSAGES)
        assertTrue(history.sumOf { it.content.length } <= NGOC_SI_AI_MAX_TOTAL_CHARS)
        assertEquals("user", history.first().role)
        assertEquals("user", history.last().role)
        assertEquals("câu hỏi mới", history.last().content)
        assertFalse(history.first().role == "assistant")
    }

    @Test
    fun truncatesOversizedHistoricalAssistantAnswerButPreservesNewestUserMessage() {
        val history = normalizeNgocSiAiHistory(
            listOf(
                NgocSiAiMessage(role = "user", content = "Câu hỏi trước"),
                NgocSiAiMessage(role = "assistant", content = "a".repeat(2_500)),
                NgocSiAiMessage(role = "user", content = "Câu hỏi mới")
            )
        )

        assertEquals(NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS, history[1].content.length)
        assertEquals("Câu hỏi mới", history.last().content)
        assertEquals("user", history.last().role)
    }

    @Test
    fun compactsOlderContextWithoutLosingTheOpeningTopicOrFinalConclusion() {
        val longAnswer = buildString {
            append("CHỦ ĐỀ MỞ ĐẦU: nội dung cần nhớ. ")
            repeat(80) { append("Phần giải thích ở giữa. ") }
            append("KẾT LUẬN CUỐI: hãy giữ chi tiết này cho câu hỏi tiếp theo.")
        }

        val compact = compactNgocSiAiHistoricalContext(longAnswer)

        assertEquals(NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS, compact.length)
        assertTrue(compact.startsWith("CHỦ ĐỀ MỞ ĐẦU:"))
        assertTrue(compact.contains("phần giữa đã được lược bớt"))
        assertTrue(compact.endsWith("KẾT LUẬN CUỐI: hãy giữ chi tiết này cho câu hỏi tiếp theo."))
        assertEquals("Câu trả lời ngắn", compactNgocSiAiHistoricalContext("  Câu trả lời ngắn  "))
    }

    @Test
    fun retainsRecentCompleteTurnsWithinMessageAndCharacterBudgets() {
        val messages = buildList {
            repeat(9) { index ->
                add(NgocSiAiMessage(role = "user", content = "câu hỏi $index"))
                add(NgocSiAiMessage(role = "assistant", content = "trả lời $index"))
            }
            add(NgocSiAiMessage(role = "user", content = "câu hỏi cuối"))
        }

        val history = normalizeNgocSiAiHistory(messages)

        assertEquals(11, history.size)
        assertTrue(history.size <= NGOC_SI_AI_MAX_HISTORY_MESSAGES)
        assertTrue(history.sumOf { it.content.length } <= NGOC_SI_AI_MAX_TOTAL_CHARS)
        assertEquals("câu hỏi 4", history.first().content)
        assertEquals("câu hỏi cuối", history.last().content)
    }


    @Test
    fun boundsPriorContextButPreservesNewestQuestion() {
        val history = normalizeNgocSiAiHistory(
            listOf(
                NgocSiAiMessage(role = "user", content = "u".repeat(1_500)),
                NgocSiAiMessage(role = "assistant", content = "a".repeat(1_500)),
                NgocSiAiMessage(role = "user", content = "q".repeat(500))
            )
        )

        assertEquals(3, history.size)
        assertEquals(NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS, history[0].content.length)
        assertEquals(NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS, history[1].content.length)
        assertEquals(500, history.last().content.length)
        assertTrue(history.sumOf { it.content.length } <= NGOC_SI_AI_MAX_TOTAL_CHARS)
        assertEquals("user", history.last().role)
    }

    @Test
    fun rejectsConsecutiveMessagesFromTheSameRole() {
        val malformedHistories = listOf(
            listOf(
                NgocSiAiMessage("user", "Câu hỏi 1"),
                NgocSiAiMessage("user", "Câu hỏi 2")
            ),
            listOf(
                NgocSiAiMessage("user", "Câu hỏi 1"),
                NgocSiAiMessage("assistant", "Trả lời 1"),
                NgocSiAiMessage("assistant", "Trả lời trùng vai trò"),
                NgocSiAiMessage("user", "Câu hỏi mới")
            )
        )

        malformedHistories.forEach { malformed ->
            val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
                normalizeNgocSiAiHistory(malformed)
            }
            assertTrue(error.message!!.contains("không luân phiên"))
        }
    }

    @Test
    fun rejectsUnsupportedRoles() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            normalizeNgocSiAiHistory(listOf(NgocSiAiMessage(role = "system", content = "không hợp lệ")))
        }
        assertTrue(error.message!!.contains("không được hỗ trợ"))
    }

    @Test
    fun rejectsMessagesLongerThanTwoThousandCharacters() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            normalizeNgocSiAiHistory(
                listOf(NgocSiAiMessage(role = "user", content = "x".repeat(2_001)))
            )
        }
        assertTrue(error.message!!.contains("2.000"))
    }

    @Test
    fun requiresTheNewestMessageToBeFromTheUser() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            normalizeNgocSiAiHistory(
                listOf(NgocSiAiMessage(role = "user", content = "Xin chào"),
                        NgocSiAiMessage(role = "assistant", content = "Chào bạn"))
            )
        }
        assertTrue(error.message!!.contains("câu hỏi mới"))
    }

    @Test
    fun appendsCompletedWakeWordTurnAfterCurrentCompletedTurn() {
        val updated = appendCompletedNgocSiAiTurn(
            listOf(
                NgocSiAiMessage("user", "Câu hỏi trên màn hình"),
                NgocSiAiMessage("assistant", "Câu trả lời trên màn hình")
            ),
            "Câu hỏi bằng giọng nói",
            "Câu trả lời bằng giọng nói"
        )

        assertEquals(
            listOf(
                NgocSiAiMessage("user", "Câu hỏi trên màn hình"),
                NgocSiAiMessage("assistant", "Câu trả lời trên màn hình"),
                NgocSiAiMessage("user", "Câu hỏi bằng giọng nói"),
                NgocSiAiMessage("assistant", "Câu trả lời bằng giọng nói")
            ),
            updated
        )
    }

    @Test
    fun refusesToInterleaveWakeWordTurnAfterAnUnfinishedScreenQuestion() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            appendCompletedNgocSiAiTurn(
                listOf(NgocSiAiMessage("user", "Câu hỏi đang chờ Gemini")),
                "Câu hỏi bằng giọng nói",
                "Câu trả lời bằng giọng nói"
            )
        }
        assertTrue(error.message!!.contains("chưa có câu trả lời"))
    }

    @Test
    fun restoresSixMostRecentCompletedTurnsAfterTheActivityIsRecreated() {
        val messages = buildList {
            repeat(9) { index ->
                add(NgocSiAiMessage("user", "Câu hỏi $index"))
                add(NgocSiAiMessage("assistant", "Câu trả lời $index"))
            }
        }

        val restored = restoreCompletedNgocSiAiConversation(messages)

        assertEquals(NGOC_SI_AI_MAX_HISTORY_MESSAGES, restored.size)
        assertEquals("Câu hỏi 3", restored.first().content)
        assertEquals("Câu trả lời 8", restored.last().content)
        assertEquals("assistant", restored.last().role)
    }

    @Test
    fun restoresVoiceContextAcrossServiceRestartsAndKeepsOnlyCompletedTurns() {
        val stored = buildList {
            repeat(8) { index ->
                add(NgocSiAiMessage("user", "Câu hỏi $index"))
                add(NgocSiAiMessage("assistant", "Câu trả lời $index"))
            }
            add(NgocSiAiMessage("user", "Lượt bị ngắt"))
        }

        val restored = restoreCompletedNgocSiAiConversation(stored)

        assertEquals(NGOC_SI_AI_MAX_HISTORY_MESSAGES, restored.size)
        assertEquals("Câu hỏi 2", restored.first().content)
        assertEquals("Câu trả lời 7", restored.last().content)
        assertEquals("assistant", restored.last().role)
    }

    @Test
    fun appendingWakeWordTurnKeepsOnlySixMostRecentCompleteTurns() {
        val history = buildList {
            repeat(8) { index ->
                add(NgocSiAiMessage("user", "Câu hỏi $index"))
                add(NgocSiAiMessage("assistant", "Câu trả lời $index"))
            }
        }
        val updated = appendCompletedNgocSiAiTurn(
            history, "Câu hỏi mới", "Câu trả lời mới"
        )

        assertEquals(NGOC_SI_AI_MAX_HISTORY_MESSAGES, updated.size)
        assertEquals("Câu hỏi 3", updated.first().content)
        assertEquals("Câu hỏi mới", updated[updated.lastIndex - 1].content)
        assertEquals("assistant", updated.last().role)
    }
}
