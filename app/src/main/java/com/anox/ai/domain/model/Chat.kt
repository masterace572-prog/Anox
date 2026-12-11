package com.anox.ai.domain.model

import com.anox.ai.core.search.SearchSource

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
    /** Selected preset name (requirements §15); null → GENERAL. */
    val presetName: String = "GENERAL",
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
    /** Retrieved web sources attached to this message (citations). */
    val sources: List<SearchSource> = emptyList(),
)

/** Appearance settings (PRD 14, 17). Dark is the default on first launch. */
enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
    AMOLED,
}

/** Explanation languages for educational assistance (requirements §5/§18). */
enum class ExplanationLanguage { ENGLISH, HINDI, PUNJABI }

/** English difficulty default (requirements §5/§18). */
enum class EnglishDifficulty { BEGINNER, INTERMEDIATE, ADVANCED }

data class AnoxSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    /** Preferred explanation language (requirements §18 Learning). */
    val explanationLanguage: ExplanationLanguage = ExplanationLanguage.ENGLISH,
    /** Default English difficulty for tutor practice (requirements §18). */
    val englishDifficulty: EnglishDifficulty = EnglishDifficulty.INTERMEDIATE,
    /** Default web-search behavior (requirements §10/§18). */
    val searchBehavior: com.anox.ai.core.search.SearchBehavior =
        com.anox.ai.core.search.SearchBehavior.AUTO,
    /** Whether a search provider is configured/available (requirements §13). */
    val searchAvailable: Boolean = false,
    /** TTS pronunciation voice preference (requirements §14). */
    val ttsVoice: com.anox.ai.core.tts.TtsVoice = com.anox.ai.core.tts.TtsVoice.AUTO,
    /** TTS playback speed preference (requirements §14). */
    val ttsSpeed: com.anox.ai.core.tts.TtsSpeed = com.anox.ai.core.tts.TtsSpeed.NORMAL,
)
