package com.anox.ai.core.designsystem.animation

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Global motion + haptics switches (DESIGN_SYSTEM §7.6, PRD 8.4).
 *
 * - [animationsEnabled] mirrors the system "Animator duration scale"
 *   (reduced motion) and is resolved once at activity level.
 * - [hapticsEnabled] follows the Anox haptics preference.
 *
 * Components must gate entrance and looping animations on these flags and
 * render an instant static state instead.
 */
data class MotionSettings(
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

val LocalMotionSettings = staticCompositionLocalOf { MotionSettings() }

/** True when the system animator scale is non-zero (animations allowed). */
fun systemAnimationsEnabled(context: Context): Boolean = try {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) != 0f
} catch (e: Settings.SettingNotFoundException) {
    true
} catch (e: SecurityException) {
    true
}
