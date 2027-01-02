package com.ngocsi.music

/**
 * The hybrid router keeps deterministic app commands and explicit media analysis
 * out of the small text model. In AUTO mode, Qwen handles short, low-risk chat;
 * Gemini handles factual, complex, tool-assisted, and multimodal requests.
 */
internal enum class NgocSiAiHybridRoute {
    LOCAL_MODEL,
    REMOTE_MODEL,
    LOCAL_ONLY_BLOCKED,
    REMOTE_UNAVAILABLE
}

/**
 * Conservative classifier for chat that a small on-device text model can answer
 * without external facts, live data, app tools, or media evidence.
 */
internal fun isNgocSiAiSimpleLocalConversation(prompt: String): Boolean {
    val normalized = stripNgocSiAiDirectIntentWakePrefix(
        normalizeNgocSiAiVoicePhrase(prompt)
    ).trim()

    if (normalized.isBlank() || normalized.length > 220) return false

    val smallTalk = setOf(
        "xin chao",
        "chao",
        "chao ban",
        "ban khoe khong",
        "cam on",
        "cam on ban",
        "tam biet",
        "hen gap lai"
    )
    if (normalized in smallTalk) return true

    if (
        isNgocSiAiKnowledgeQuestion(normalized) ||
        isNgocSiAiContextualFollowUp(normalized) ||
        requiresMaximumNgocSiAiThinking(normalized)
    ) return false

    val remoteOrEvidenceMarkers = listOf(
        "phan tich", "giai thich", "so sanh", "danh gia",
        "lap ke hoach", "huong dan", "nghien cuu", "chung minh",
        "tom tat", "dich ", "tra cuu", "kiem tra", "tim kiem",
        "video", "youtube", "hinh anh", "anh nay", "am thanh",
        "ai dang hat", "nhan dien", "ten bai hat", "loi bai hat",
        "moi nhat", "hom nay", "tin tuc", "gia bao nhieu",
        "luat ", "phap ly", "thuoc", "benh ", "dau tu", "tai chinh",
        "mo radio", "mo drive", "mo playlist", "phat nhac",
        "tam dung nhac", "chuyen bai", "hen gio", "tim bai hat"
    )
    if (remoteOrEvidenceMarkers.any(normalized::contains)) return false

    val questionMarkers = listOf(
        " la gi", " la ai", " tai sao", " vi sao", " o dau",
        " khi nao", " bao nhieu", " nhu the nao", " the nao",
        " co phai", " ai dang", " nguoi nao", " nghi sao",
        " why ", " what ", " who ", " when ", " where ", " how "
    )
    if (questionMarkers.any { " $normalized ".contains(it) }) return false
    if (normalized.contains("?")) return false

    // A short statement or creative-writing request is suitable for local chat.
    return true
}

/**
 * Selects the execution path before a model request is started.
 * Explicit local preference is respected; AUTO uses local inference only for
 * low-risk text chat and keeps tool/video tasks on their required path.
 */
internal fun selectNgocSiAiHybridRoute(
    prompt: String,
    localModelInstalled: Boolean,
    preferLocalModel: Boolean,
    onlineConfigured: Boolean,
    requiresAppTools: Boolean = false,
    requiresMultimodal: Boolean = false
): NgocSiAiHybridRoute {
    if (requiresMultimodal) {
        return if (onlineConfigured) {
            NgocSiAiHybridRoute.REMOTE_MODEL
        } else {
            NgocSiAiHybridRoute.REMOTE_UNAVAILABLE
        }
    }

    if (preferLocalModel && requiresAppTools) {
        return NgocSiAiHybridRoute.LOCAL_ONLY_BLOCKED
    }

    if (requiresAppTools) {
        return if (onlineConfigured) {
            NgocSiAiHybridRoute.REMOTE_MODEL
        } else {
            NgocSiAiHybridRoute.REMOTE_UNAVAILABLE
        }
    }

    if (
        localModelInstalled &&
        (preferLocalModel || !onlineConfigured || isNgocSiAiSimpleLocalConversation(prompt))
    ) {
        return NgocSiAiHybridRoute.LOCAL_MODEL
    }

    return if (onlineConfigured) {
        NgocSiAiHybridRoute.REMOTE_MODEL
    } else {
        NgocSiAiHybridRoute.REMOTE_UNAVAILABLE
    }
}
