package com.anox.ai.feature.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.anox.ai.R
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.components.AnoxLottie
import com.anox.ai.core.designsystem.components.AnoxMark
import com.anox.ai.core.designsystem.components.AnoxWordmark
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.data.local.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SplashViewModel @Inject constructor(
    settingsDataStore: SettingsDataStore,
) : ViewModel() {

    /** null while loading, then whether onboarding already completed. */
    val onboardingComplete: StateFlow<Boolean?> = settingsDataStore.onboardingComplete
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

/**
 * Animated splash (PRD 8.4): native splash hands off to this composition —
 * the chevron draws in once for first launch; returning users navigate on
 * the first frame with no artificial delay. Reduced motion skips straight
 * to the destination with a static mark.
 */
@Composable
fun SplashScreen(
    onFinished: (playOnboarding: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val complete by viewModel.onboardingComplete.collectAsStateWithLifecycle()
    val motion = LocalMotionSettings.current.animationsEnabled

    LaunchedEffect(complete) {
        when (complete) {
            null -> Unit // still reading the flag; native splash covers this
            true -> onFinished(false)
            false -> {
                if (motion) delay(SPLASH_MILLIS)
                onFinished(true)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (motion) {
                AnoxLottie(
                    resId = R.raw.anox_splash,
                    modifier = Modifier.size(160.dp),
                    tint = palette.inkPrimary,
                    fallback = {
                        AnoxMark(size = 72.dp, color = palette.inkPrimary, contentDescription = "Anox")
                    },
                )
            } else {
                AnoxMark(size = 72.dp, color = palette.inkPrimary, contentDescription = "Anox")
            }
            Spacer(Modifier.height(20.dp))
            AnoxWordmark(
                color = palette.inkPrimary,
                fontSize = AnoxTypography.titleMedium.fontSize,
            )
        }
    }
}

private const val SPLASH_MILLIS = 950L
