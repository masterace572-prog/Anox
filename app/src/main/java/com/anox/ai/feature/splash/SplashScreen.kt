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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.components.AnoxLottie
import com.anox.ai.core.designsystem.components.AnoxMark
import com.anox.ai.core.designsystem.components.AnoxWordmark
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * Animated splash (M6 final): native splash hands off to this composition —
 * the logomark draws in once; the app navigates straight to chat on the
 * first frame with no onboarding and no artificial delay. Reduced motion
 * skips straight to a static mark.
 *
 * Credentials are pre-provisioned by the developer at build time (see
 * `ReleaseCredentialInjector`), so no user-facing configuration is needed.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val motion = LocalMotionSettings.current.animationsEnabled

    LaunchedEffect(Unit) {
        if (motion) {
            kotlinx.coroutines.delay(SPLASH_MILLIS)
        }
        onFinished()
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
