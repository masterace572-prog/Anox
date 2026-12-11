package com.anox.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET draftText = :draft, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDraft(id: String, draft: String?, updatedAt: Long)

    @Query("UPDATE conversations SET lastScrollPosition = :position WHERE id = :id")
    suspend fun updateScrollPosition(id: String, position: Int)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun count(): Int
}

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeForConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getForConversation(conversationId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Query("UPDATE messages SET content = :content, status = :status WHERE id = :id")
    suspend fun updateContent(id: String, content: String, status: String)

    @Query("UPDATE messages SET status = :status, finishReason = :finishReason, traceId = :traceId WHERE id = :id")
    suspend fun markFinalized(id: String, status: String, finishReason: String?, traceId: String?)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun delete(id: String)

    /** PRD 9.5: delete a message and the conversation branch that follows it. */
    @Query(
        "DELETE FROM messages WHERE conversationId = :conversationId AND createdAt >= " +
            "(SELECT createdAt FROM messages WHERE id = :messageId)",
    )
    suspend fun deleteFrom(messageId: String, conversationId: String)
}

@Dao
interface AttachmentDao {

    @Query("SELECT * FROM attachments WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeForConversation(conversationId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attachment: AttachmentEntity)

    @Query("UPDATE attachments SET messageId = :messageId WHERE id = :id")
    suspend fun attachToMessage(id: String, messageId: String)

    @Query("UPDATE attachments SET extractionStatus = :status, extractedTextPath = :textPath WHERE id = :id")
    suspend fun updateExtraction(id: String, status: String, textPath: String?)

    @Query("SELECT * FROM attachments WHERE extractionStatus IN ('pending', 'extracting')")
    suspend fun getInFlight(): List<AttachmentEntity>

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun delete(id: String)
}
