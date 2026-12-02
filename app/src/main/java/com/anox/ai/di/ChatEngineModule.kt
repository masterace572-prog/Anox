package com.anox.ai.di

import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.mock.MockChatEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Chat engine binding (PRD 12.1).
 *
 * M1: local [MockChatEngine] — canned responses, no network, no credits.
 * M2 replaces this single binding with the Arena-backed implementation;
 * UI code does not change.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ChatEngineModule {

    @Binds
    @Singleton
    abstract fun bindChatEngine(impl: MockChatEngine): ChatEngine
}
