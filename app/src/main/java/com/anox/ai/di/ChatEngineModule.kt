package com.anox.ai.di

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
 * Excluded from the debug build (see build.gradle.kts sourceSets) and replaced
 * by a debug module that provides [com.anox.ai.feature.chat.DebugChatEngine]
 * so instrumentation tests can exercise the UI without a real Arena credential.
 *
 * The [com.anox.ai.core.documents.FileContentReader] binding lives in
 * [DocumentsModule] so it survives the debug exclusion.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ChatEngineModule {

    @Binds
    @Singleton
    abstract fun bindChatEngine(impl: ArenaChatEngine): ChatEngine
}
