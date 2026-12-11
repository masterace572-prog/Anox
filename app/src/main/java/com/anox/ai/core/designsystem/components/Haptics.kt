package com.anox.ai.core.designsystem.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.anox.ai.core.designsystem.animation.LocalMotionSettings

/**
 * Single haptics gateway (DESIGN_SYSTEM §4): honours the Anox haptics
 * preference and the reduced-motion setting in one place. Returns a small
 * dispatcher — call with a [HapticFeedbackConstants] value.
 *
 * Common ticks:
 * - [HapticFeedbackConstants.KEYBOARD_TAP] — send / press confirms.
 * - [HapticFeedbackConstants.CLOCK_TICK] — stop, small state changes.
 */
@Composable
fun rememberAnoxHaptics(): (feedback: Int) -> Unit {
    val settings = LocalMotionSettings.current
    val view: View = LocalView.current
    return remember(settings, view) {
        { feedback: Int ->
            if (settings.hapticsEnabled && settings.animationsEnabled) {
                view.performHapticFeedback(feedback)
            }
        }
    }
}

/** Convenience: short tick (send press, chip remove). */
@Composable
fun rememberTickHaptic(): () -> Unit {
    val dispatch = rememberAnoxHaptics()
    return remember(dispatch) {
        { dispatch(HapticFeedbackConstants.KEYBOARD_TAP) }
    }
}
