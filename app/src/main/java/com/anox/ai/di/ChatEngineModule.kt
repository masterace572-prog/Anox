package com.anox.ai.di

import com.anox.ai.core.documents.ContentResolverFileReader
import com.anox.ai.core.documents.FileContentReader
import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.arena.ArenaChatEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Chat engine binding (PRD 12.1).
 *
 * M2: real [ArenaChatEngine] — live Arena Router streaming, Room persistence,
 * real error handling. The UI layer talks only to the [ChatEngine] interface,
 * so swapping engines never touches screen code.
 *
 * Also binds [FileContentReader] → [ContentResolverFileReader] so the engine
 * can read attachments via ContentResolver in production while unit tests
 * inject fakes.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ChatEngineModule {

    @Binds
    @Singleton
    abstract fun bindChatEngine(impl: ArenaChatEngine): ChatEngine

    @Binds
    @Singleton
    abstract fun bindFileContentReader(impl: ContentResolverFileReader): FileContentReader
}
