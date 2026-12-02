package com.anox.ai.domain.repository

import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageStatus
import com.anox.ai.domain.model.ThemeMode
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

/** Non-sensitive preference storage (PRD 17/18). */
interface SettingsRepository {
    val settings: Flow<AnoxSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setTextScale(scale: Float)
    suspend fun setHapticsEnabled(enabled: Boolean)
}

/** API key lifecycle (PRD 8/17/20): store, read, rotate, remove. */
interface ApiKeyRepository {
    suspend fun hasKey(): Boolean
    suspend fun saveKey(plainKey: String)
    suspend fun readKey(): String?
    suspend fun clearKey()
    suspend fun maskedKey(): String?
}
