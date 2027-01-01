package com.ngocsi.music

internal const val NGOC_SI_AI_MAX_HISTORY_MESSAGES = 12
internal const val NGOC_SI_AI_MAX_MESSAGE_CHARS = 2_000
internal const val NGOC_SI_AI_MAX_TOTAL_CHARS = 3_200
internal const val NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS = 700

/**
 * Keeps both the opening context and ending/conclusion of an older turn.
 * A simple take(700) can discard the conclusion a short follow-up refers to.
 */
internal fun compactNgocSiAiHistoricalContext(
    content: String,
    maxChars: Int = NGOC_SI_AI_MAX_CONTEXT_MESSAGE_CHARS
): String {
    val trimmed = content.trim()
    if (trimmed.length <= maxChars) return trimmed
    val marker = "\n[…phần giữa đã được lược bớt…]\n"
    if (maxChars <= marker.length) return trimmed.take(maxChars)
    val retained = maxChars - marker.length
    val prefix = (retained + 1) / 2
    val suffix = retained - prefix
    return trimmed.take(prefix) + marker + trimmed.takeLast(suffix)
}


/**
 * Rule-based offline answers are safe to add to conversation context only when
 * they form a complete text-only turn. Never store an error suffix, a partial
 * Gemini stream, or a reply that could imply an unexecuted app/media action.
 */
internal fun shouldPersistNgocSiAiOfflineFallbackTurn(
    fallbackReply: String?,
    hasEmittedPartialResponse: Boolean,
    isToolRequest: Boolean,
    requiresMultimodalAnalysis: Boolean
): Boolean = !fallbackReply.isNullOrBlank() &&
    !hasEmittedPartialResponse &&
    !isToolRequest &&
    !requiresMultimodalAnalysis

/**
 * Appends a completed hands-free turn only after the current history ends in an
 * assistant answer. This prevents a second input source from splitting a pending
 * user/assistant pair and corrupting the next Gemini request.
 */
internal fun appendCompletedNgocSiAiTurn(
    history: List<NgocSiAiMessage>,
    userText: String,
    assistantText: String
): List<NgocSiAiMessage> {
    val user = userText.trim()
    val assistant = assistantText.trim()
    require(user.isNotBlank() && assistant.isNotBlank()) {
        "Một lượt hội thoại hoàn chỉnh cần cả câu hỏi và câu trả lời."
    }
    require(history.none { it.role != "user" && it.role != "assistant" || it.content.isBlank() }) {
        "Lịch sử hội thoại hiện tại không hợp lệ."
    }
    require(
        history.isEmpty() ||
            (history.first().role == "user" &&
                history.last().role == "assistant" &&
                history.zipWithNext().all { (first, second) -> first.role != second.role })
    ) {
        "Không thể chèn lượt hội thoại khi câu hỏi trước chưa có câu trả lời."
    }

    val merged = history + NgocSiAiMessage("user", user) + NgocSiAiMessage("assistant", assistant)
    return merged.takeLast(NGOC_SI_AI_MAX_HISTORY_MESSAGES)
}

/**
 * Restores only completed user/assistant turns from persisted chat context.
 * A trailing user message means a request was interrupted before its answer was saved.
 */
internal fun restoreCompletedNgocSiAiConversation(
    messages: List<NgocSiAiMessage>
): List<NgocSiAiMessage> {
    // Remove an interrupted newest user turn before applying the size limit. Doing
    // this in the opposite order can discard one extra complete turn at the front.
    val completed = if (messages.lastOrNull()?.role == "user") {
        messages.dropLast(1)
    } else {
        messages
    }
    val bounded = completed.takeLast(NGOC_SI_AI_MAX_HISTORY_MESSAGES)
        .dropWhile { it.role == "assistant" }

    val rolesAlternate = bounded.zipWithNext().all { (first, second) ->
        first.role != second.role
    }
    val contentValid = bounded.all {
        (it.role == "user" || it.role == "assistant") && it.content.isNotBlank()
    }
    return if (
        contentValid &&
        rolesAlternate &&
        bounded.firstOrNull()?.role == "user" &&
        bounded.lastOrNull()?.role == "assistant"
    ) bounded else emptyList()
}

/**
 * Validates the messages for a Gemini request and trims the oldest complete turns
 * until the payload fits the smaller cloud-context budget.
 *
 * The newest user message is always retained. Older context is dropped in pairs so
 * trimming does not normally leave an assistant message at the start of the history.
 */
internal fun normalizeNgocSiAiHistory(
    messages: List<NgocSiAiMessage>
): List<NgocSiAiMessage> {
    val selected = messages.takeLast(NGOC_SI_AI_MAX_HISTORY_MESSAGES)
    if (selected.any { it.role != "user" && it.role != "assistant" }) {
        throw IllegalArgumentException("Loại tin nhắn không được hỗ trợ.")
    }
    if (selected.isEmpty() || selected.last().role != "user") {
        throw IllegalArgumentException("Tin nhắn chưa hợp lệ. Hãy gửi một câu hỏi mới.")
    }

    // Gemini chat history must alternate user/assistant turns. Reject malformed
    // persisted or concurrently merged state before it reaches the remote SDK.
    if (selected.zipWithNext().any { (first, second) -> first.role == second.role }) {
        throw IllegalArgumentException(
            "Lịch sử hội thoại không luân phiên giữa người dùng và trợ lý."
        )
    }

    var history = selected.mapIndexed { index, message ->
        val content = message.content.trim()
        if (content.isBlank()) {
            throw IllegalArgumentException("Tin nhắn không được để trống.")
        }
        if (index == selected.lastIndex && content.length > NGOC_SI_AI_MAX_MESSAGE_CHARS) {
            throw IllegalArgumentException("Mỗi tin nhắn phải có tối đa 2.000 ký tự.")
        }
        // Keep the newest request intact. Older turns retain both opening context
        // and ending/conclusion within the same bounded context budget.
        message.copy(
            content = if (index == selected.lastIndex) {
                content.take(NGOC_SI_AI_MAX_MESSAGE_CHARS)
            } else {
                compactNgocSiAiHistoricalContext(content)
            }
        )
    }

    if (history.firstOrNull()?.role == "assistant") {
        history = history.drop(1)
    }
    if (history.isEmpty() || history.last().role != "user") {
        throw IllegalArgumentException("Tin nhắn chưa hợp lệ. Hãy gửi một câu hỏi mới.")
    }

    while (history.sumOf { it.content.length } > NGOC_SI_AI_MAX_TOTAL_CHARS && history.size > 1) {
        history = history.drop(1)
        if (history.firstOrNull()?.role == "assistant") {
            history = history.drop(1)
        }
    }

    if (history.isEmpty() || history.last().role != "user") {
        throw IllegalArgumentException("Tin nhắn chưa hợp lệ. Hãy gửi một câu hỏi mới.")
    }
    if (history.sumOf { it.content.length } > NGOC_SI_AI_MAX_TOTAL_CHARS) {
        throw IllegalArgumentException("Lịch sử trò chuyện quá dài. Hãy bắt đầu câu hỏi ngắn hơn.")
    }
    return history
}
