package com.anox.ai.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Anox database (PRD 18).
 *
 * v1 → v2 migration adds the conversation `preset` column and the message
 * `sources` (citations) column. Migrations are numbered and additive — never
 * destructive recreation (PRD 18).
 */
@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        AttachmentEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AnoxDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        /** v1 → v2: add preset + sources columns. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN preset TEXT NOT NULL DEFAULT 'GENERAL'")
                db.execSQL("ALTER TABLE messages ADD COLUMN sources TEXT")
            }
        }
    }
}
