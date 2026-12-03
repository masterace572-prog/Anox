package com.anox.ai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * All application-wide wiring (Hilt, WorkManager-free startup) happens here.
 * Anox intentionally starts no background services and performs no network I/O
 * at startup: returning users reach their last conversation immediately.
 */
@HiltAndroidApp
class AnoxApplication : Application() {

    @Inject
    lateinit var ttsService: com.anox.ai.core.tts.TtsService
        private set

    @Inject
    lateinit var ttsController: com.anox.ai.feature.chat.TtsController
        private set

    @Inject
    lateinit var voiceInputController: com.anox.ai.feature.chat.VoiceInputController
        private set

    override fun onCreate() {
        super.onCreate()
        // Debug-only: release builds never install the crash reporter.
        if (BuildConfig.DEBUG) {
            com.anox.ai.core.debug.CrashReporter.install(this)
        }
    }

    override fun onTerminate() {
        // Release the TTS engine to avoid leaking the native engine.
        ttsService.shutdown()
        super.onTerminate()
    }
}
