package com.anox.ai.feature.chat

import com.anox.ai.core.tts.TtsService
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges the low-level [TtsService] to the chat UI (requirements §14).
 *
 * Tracks which message is currently being spoken, applies the user's
 * voice/speed preferences, and stops playback when the conversation
 * changes or the user navigates away.
 */
@Singleton
class TtsController @Inject constructor(
    private val ttsService: TtsService,
    private val settingsRepository: SettingsRepository,
) {
    /** Currently-spoken message id (null when idle). */
    val speakingId: StateFlow<String?> = ttsService.speakingId

    /** Engine availability status. */
    val status: StateFlow<com.anox.ai.core.tts.TtsService.TtsStatus> = ttsService.status

    /**
     * Speak the content of [messageId]. Stops any current playback first.
     * Returns true if playback started.
     */
    suspend fun speak(messageId: String, content: String): Boolean {
        if (content.isBlank()) return false
        val settings = settingsRepository.settings.first()
        return ttsService.speak(
            text = content,
            messageId = messageId,
            speed = settings.ttsSpeed,
            voice = settings.ttsVoice,
        )
    }

    /** Stop current playback (called on conversation switch / screen exit). */
    fun stop() {
        ttsService.stopSpeak()
    }

    fun shutdown() {
        ttsService.shutdown()
    }

    /** Expose settings for the UI to read voice/speed preferences. */
    suspend fun currentSettings(): AnoxSettings = settingsRepository.settings.first()
}


