package com.anox.ai.di

import android.content.Context
import com.anox.ai.core.speech.SpeechInputService
import com.anox.ai.core.tts.TtsService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * TTS and speech-recognition service bindings (requirements §14).
 *
 * Both services are created once per process with the application context
 * and released from [com.anox.ai.AnoxApplication] onTerminate.
 */
@Module
@InstallIn(SingletonComponent::class)
object SpeechModule {

    @Provides
    @Singleton
    fun provideTtsService(@ApplicationContext context: Context): TtsService =
        TtsService(context)

    @Provides
    @Singleton
    fun provideSpeechInputService(@ApplicationContext context: Context): SpeechInputService =
        SpeechInputService(context)
}
