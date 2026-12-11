package com.anox.ai.di

import android.content.Context
import com.anox.ai.core.tts.TtsService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * TTS service bindings (requirements §14).
 *
 * The TTS service is created once per process with the application context
 * and released from [com.anox.ai.AnoxApplication] onTerminate.
 */
@Module
@InstallIn(SingletonComponent::class)
object SpeechModule {

    @Provides
    @Singleton
    fun provideTtsService(@ApplicationContext context: Context): TtsService =
        TtsService(context)
}
