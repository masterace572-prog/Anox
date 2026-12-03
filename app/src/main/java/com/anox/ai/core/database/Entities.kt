package com.anox.ai.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent chat storage (PRD 18). Room is the single source of truth for
 * conversation data; deletions cascade to messages and attachments.
 */

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val draftText: String? = null,
    val lastScrollPosition: Int = 0,
    /** Selected conversation preset (requirements §15); persisted per chat. */
    val preset: String = "GENERAL",
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["conversationId", "createdAt"]),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val parentMessageId: String? = null,
    /** One of: system | user | assistant (API role names). */
    val role: String,
    val content: String,
    /** One of: complete | streaming | interrupted | failed. */
    val status: String,
    val createdAt: Long,
    val finishReason: String? = null,
    val publicReasoningSummary: String? = null,
    val traceId: String? = null,
    /** JSON-encoded [com.anox.ai.core.search.SearchSource] list (citations). */
    val sources: String? = null,
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["conversationId"])],
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    /** Nullable until the message carrying the attachment is sent. */
    val messageId: String? = null,
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
    val localPath: String,
    val extractedTextPath: String? = null,
    /** One of: pending | extracting | ready | failed | unsupported. */
    val extractionStatus: String,
    val createdAt: Long,
)
