package com.anox.ai.data.repository

import com.anox.ai.core.database.ConversationDao
import com.anox.ai.core.database.MessageDao
import com.anox.ai.data.mapper.toDomain
import com.anox.ai.data.mapper.toEntity
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageStatus
import com.anox.ai.domain.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed chat repository (PRD 18: Room is the single source of truth).
 * Conversation deletion cascades to messages and unreferenced attachment rows;
 * attachment files are cleaned up by the storage layer in milestone M3.
 */
@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
) : ChatRepository {

    override fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMessages(conversationId: String): Flow<List<Message>> =
        messageDao.observeForConversation(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getConversation(conversationId: String): Conversation? =
        conversationDao.getById(conversationId)?.toDomain()

    override suspend fun createConversation(title: String): Conversation {
        val now = System.currentTimeMillis()
        val conversation = Conversation(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            createdAt = now,
            updatedAt = now,
        )
        conversationDao.upsert(conversation.toEntity())
        return conversation
    }

    override suspend fun renameConversation(conversationId: String, title: String) {
        conversationDao.rename(conversationId, title, System.currentTimeMillis())
    }

    override suspend fun deleteConversation(conversationId: String) {
        conversationDao.delete(conversationId)
    }

    override suspend fun deleteAllConversations() {
        conversationDao.deleteAll()
    }

    override suspend fun saveMessage(message: Message) {
        messageDao.upsert(message.toEntity())
    }

    override suspend fun updateMessageContent(messageId: String, content: String, status: MessageStatus) {
        messageDao.updateContent(messageId, content, status.name.lowercase())
    }

    override suspend fun updateDraft(conversationId: String, draft: String?) {
        conversationDao.updateDraft(conversationId, draft, System.currentTimeMillis())
    }

    override suspend fun updateScrollPosition(conversationId: String, position: Int) {
        conversationDao.updateScrollPosition(conversationId, position)
    }

    override suspend fun conversationCount(): Int = conversationDao.count()
}
