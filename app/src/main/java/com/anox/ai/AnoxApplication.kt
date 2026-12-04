package com.anox.ai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point (M6 final release).
 *
 * All application-wide wiring (Hilt, credential provisioning) happens here.
 * Anox intentionally starts no background services and performs no network
 * I/O at startup: returning users reach their last conversation immediately.
 *
 * On first launch after installation, [com.anox.ai.core.security.ReleaseCredentialInjector]
 * provisions the developer-provided Arena and Tavily credentials into
 * secure storage. No user-facing configuration is needed.
 */
@HiltAndroidApp
class AnoxApplication : Application() {

    @Inject
    lateinit var ttsService: com.anox.ai.core.tts.TtsService

    @Inject
    lateinit var ttsController: com.anox.ai.feature.chat.TtsController

    @Inject
    lateinit var voiceInputController: com.anox.ai.feature.chat.VoiceInputController

    @Inject
    lateinit var releaseCredentialInjector: com.anox.ai.core.security.ReleaseCredentialInjector

    override fun onCreate() {
        super.onCreate()
        // Debug-only: release builds never install the crash reporter.
        if (BuildConfig.DEBUG) {
            com.anox.ai.core.debug.CrashReporter.install(this)
        }
        // Provision developer-provided credentials on first launch.
        releaseCredentialInjector.provisionIfNeeded()
    }

    override fun onTerminate() {
        // Release the TTS engine to avoid leaking the native engine.
        ttsService.shutdown()
        super.onTerminate()
    }
}
