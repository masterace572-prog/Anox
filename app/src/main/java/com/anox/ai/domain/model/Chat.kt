package com.anox.ai.domain.model

/**
 * Domain models: immutable, framework-free (PRD 21).
 * Persistence details (Room) and transport details (Arena DTOs) are mapped at
 * the data-layer boundary.
 */

enum class MessageRole(val apiValue: String) {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant"),
}

/** Message lifecycle (PRD 5.3/16.4). */
enum class MessageStatus {
    /** Assistant answer fully received. */
    COMPLETE,

    /** Currently streaming. */
    STREAMING,

    /** Stream dropped mid-answer; partial text is preserved. */
    INTERRUPTED,

    /** Request failed; partial text (if any) is preserved. */
    FAILED,
}

data class Conversation(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val draftText: String? = null,
    val lastScrollPosition: Int = 0,
)

data class Message(
    val id: String,
    val conversationId: String,
    val parentMessageId: String? = null,
    val role: MessageRole,
    val content: String,
    val status: MessageStatus,
    val createdAt: Long,
    val finishReason: String? = null,
    val publicReasoningSummary: String? = null,
    val traceId: String? = null,
)

/** Appearance settings (PRD 14, 17). Dark is the default on first launch. */
enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
    AMOLED,
}

data class AnoxSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
)
