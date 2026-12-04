package com.anox.ai.navigation

import com.anox.ai.feature.chat.TtsController
import com.anox.ai.feature.chat.VoiceInputController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Hilt entry point for app-wide controllers accessed from composables.
 *
 * The navigation host needs [TtsController] and [VoiceInputController]
 * which are injected into [com.anox.ai.AnoxApplication]. Using
 * [EntryPointAccessors] instead of casting the application to
 * [com.anox.ai.AnoxApplication] means this works in both production
 * (where the app is AnoxApplication) and instrumentation tests
 * (where the app is HiltTestApplication).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    val ttsController: TtsController
    val voiceInputController: VoiceInputController

    companion object {
        fun from(application: android.content.Context): AppEntryPoint {
            return EntryPointAccessors.fromApplication(
                application.applicationContext,
                AppEntryPoint::class.java,
            )
        }
    }
}
