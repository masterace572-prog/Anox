package com.anox.ai.di

import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.DebugChatEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Debug-only replacement for [ChatEngineModule]. Provides the canned-response
 * [DebugChatEngine] so instrumentation tests can exercise the chat UI, message
 * actions and drawer without a real Arena credential or network.
 *
 * The production [ChatEngineModule] is excluded from the debug source set
 * (see build.gradle.kts) to avoid a duplicate binding.
 */
@Module
@InstallIn(SingletonComponent::class)
object DebugChatEngineModule {

    @Provides
    @Singleton
    fun provideChatEngine(): ChatEngine = DebugChatEngine()
}
