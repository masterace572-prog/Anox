package com.anox.ai

import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.DebugChatEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Instrumentation-test override (requirements §1, §25).
 *
 * Replaces the real [ChatEngine] binding with the canned [DebugChatEngine]
 * so UI regression tests can exercise the chat screen, message actions and
 * drawer without a real Arena credential or network. This module is included
 * ONLY in instrumentation test builds via `@TestInstallIn` — it never reaches
 * a normal debug or release APK.
 */
@Module
@TestInstallIn(replaces = [com.anox.ai.di.ChatEngineModule::class])
object TestChatEngineModule {

    @Provides
    @Singleton
    fun provideChatEngine(): ChatEngine = DebugChatEngine()
}
