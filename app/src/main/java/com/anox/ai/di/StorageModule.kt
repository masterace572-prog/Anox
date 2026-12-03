package com.anox.ai.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.anox.ai.core.database.AnoxDatabase
import com.anox.ai.core.database.AttachmentDao
import com.anox.ai.core.database.ConversationDao
import com.anox.ai.core.database.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.anoxDataStore: DataStore<Preferences> by preferencesDataStore(name = "anox_prefs")

/**
 * Local storage bindings (PRD 18): Room is the single source of truth for chat
 * data; DataStore holds non-sensitive settings and the encrypted API key blob.
 */
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.anoxDataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AnoxDatabase =
        Room.databaseBuilder(context, AnoxDatabase::class.java, "anox.db")
            .addMigrations(AnoxDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideConversationDao(database: AnoxDatabase): ConversationDao =
        database.conversationDao()

    @Provides
    fun provideMessageDao(database: AnoxDatabase): MessageDao = database.messageDao()

    @Provides
    fun provideAttachmentDao(database: AnoxDatabase): AttachmentDao = database.attachmentDao()
}
