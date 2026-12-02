package com.anox.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.animation.MotionSettings
import com.anox.ai.core.designsystem.animation.systemAnimationsEnabled
import com.anox.ai.core.designsystem.theme.AnoxTheme
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.repository.SettingsRepository
import com.anox.ai.navigation.AnoxNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single-activity host (PRD 8.4/14): native splash → Compose nav graph.
 * Wires persisted theme mode, text scale and haptics around the whole
 * UI, enables edge-to-edge, and honours the system reduced-motion flag.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val reducedMotion = systemAnimationsEnabled(applicationContext)

        setContent {
            AnoxRoot(reducedMotion, settingsRepository)
        }
    }
}

@Composable
private fun AnoxRoot(
    reducedMotion: Boolean,
    settingsRepository: SettingsRepository,
) {
    // Defaults match the persisted defaults (dark theme), so the first
    // frame is already correct while DataStore resolves.
    val settings by settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = AnoxSettings())

    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, settings.textScale),
        LocalMotionSettings provides MotionSettings(
            animationsEnabled = !reducedMotion,
            hapticsEnabled = settings.hapticsEnabled,
        ),
    ) {
        AnoxTheme(mode = settings.themeMode) {
            AnoxNavHost(debug = BuildConfig.DEBUG)
        }
    }
}
