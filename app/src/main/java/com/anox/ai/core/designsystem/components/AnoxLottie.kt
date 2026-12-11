package com.anox.ai.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * Lottie host for the bundled monochrome animations (DESIGN_SYSTEM §6).
 *
 * - All authored assets are white; [tint] recolors every stroke and fill at
 *   runtime via [LottieProperty.STROKE_COLOR]/[LottieProperty.COLOR] so one
 *   asset works in dark and light themes.
 * - When the system reduced-motion setting is active the composition is
 *   replaced by [fallback] — never a frozen half-state, never a forced
 *   delay.
 *
 * @param loop true for ambient state indicators (waiting, processing);
 *   false for one-shot messages (splash, errors).
 */
@Composable
fun AnoxLottie(
    resId: Int,
    modifier: Modifier = Modifier,
    loop: Boolean = false,
    tint: Color = LocalAnoxPalette.current.inkPrimary,
    fallback: @Composable () -> Unit = {},
) {
    if (!LocalMotionSettings.current.animationsEnabled) {
        fallback()
        return
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(resId))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = if (loop) LottieConstants.IterateForever else 1,
        ignoreSystemAnimatorScale = false,
    )
    val dynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, tint.toArgb(), "**"),
        rememberLottieDynamicProperty(LottieProperty.COLOR, tint.toArgb(), "**"),
    )
    LottieAnimation(
        composition = composition,
        progress = progress,
        modifier = modifier,
        dynamicProperties = dynamicProperties,
    )
}
