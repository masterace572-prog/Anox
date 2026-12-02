package com.anox.ai.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Anox database (PRD 18).
 *
 * Schema version 1 is the initial creation — no migrations are required yet.
 * Future schema changes MUST add a numbered [Migration] (never destructive
 * recreation), per PRD 18.
 */
@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        AttachmentEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AnoxDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun attachmentDao(): AttachmentDao
}
