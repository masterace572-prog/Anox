package com.anox.ai.domain.repository

import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.EnglishDifficulty
import com.anox.ai.domain.model.ExplanationLanguage
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageStatus
import com.anox.ai.domain.model.ThemeMode
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice
import kotlinx.coroutines.flow.Flow

/** Repository abstraction for chat persistence (PRD 21). */
interface ChatRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String): Flow<List<Message>>
    suspend fun getConversation(conversationId: String): Conversation?
    suspend fun createConversation(title: String): Conversation
    suspend fun renameConversation(conversationId: String, title: String)
    suspend fun deleteConversation(conversationId: String)
    suspend fun deleteAllConversations()
    suspend fun saveMessage(message: Message)
    suspend fun updateMessageContent(messageId: String, content: String, status: MessageStatus)
    suspend fun updateDraft(conversationId: String, draft: String?)
    suspend fun updateScrollPosition(conversationId: String, position: Int)
    suspend fun conversationCount(): Int
}

/** Non-sensitive preference storage (PRD 17/18, requirements §18). */
interface SettingsRepository {
    val settings: Flow<AnoxSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setTextScale(scale: Float)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setExplanationLanguage(language: ExplanationLanguage)
    suspend fun setEnglishDifficulty(difficulty: EnglishDifficulty)
    suspend fun setSearchBehavior(behavior: SearchBehavior)
    suspend fun setSearchAvailable(available: Boolean)
    suspend fun setTtsVoice(voice: TtsVoice)
    suspend fun setTtsSpeed(speed: TtsSpeed)
}

/** API key lifecycle (PRD 8/17/20): store, read, rotate, remove, validate. */
interface ApiKeyRepository {
    suspend fun hasKey(): Boolean

    /** Reactive key-presence flow (drives the "provisioned" UI state). */
    fun hasKeyFlow(): Flow<Boolean>

    suspend fun saveKey(plainKey: String)
    suspend fun readKey(): String?
    suspend fun clearKey()
    suspend fun maskedKey(): String?
    /**
     * Validates a credential against Arena (`GET /v1/models`) before
     * persisting it, so a wrong key never reaches secure storage
     * (requirements §3). Returns true on a 200 response.
     */
    suspend fun validateKey(plainKey: String): ValidationResult
}

/** Outcome of credential validation (requirements §3). */
sealed interface ValidationResult {
    data object Valid : ValidationResult
    data object Invalid : ValidationResult
    data object NetworkUnavailable : ValidationResult
}
