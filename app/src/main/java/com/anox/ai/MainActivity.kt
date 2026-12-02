package com.anox.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.anox.ai.core.designsystem.foundation.FoundationScreen
import com.anox.ai.core.designsystem.theme.AnoxTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for the Compose UI.
 *
 * Navigation structure (splash, onboarding, chat, drawer, settings) is added in
 * milestone M1/M2; M0 ships this shell so the build, theme and startup path are
 * real and testable end to end.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnoxTheme {
                FoundationScreen()
            }
        }
    }
}
