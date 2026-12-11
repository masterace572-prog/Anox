package com.anox.ai.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Anox Mono color tokens (PRD 14.2/14.3/14.4).
 *
 * The design language is strictly monochrome: matte black, neutral whites,
 * soft charcoal surfaces. No gradients, no neon, no decorative colors.
 * Dark is the default visual identity on first launch.
 */

// ---------------------------------------------------------------------------
// Dark theme tokens
// ---------------------------------------------------------------------------
object AnoxDark {
    val Background = Color(0xFF101010)
    val Surface = Color(0xFF191919)
    val SurfaceElevated = Color(0xFF222222)
    val UserMessage = Color(0xFF252525)
    val OnBackground = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFFB0B0B0)
    val TextMuted = Color(0xFF8A8A8A)
    val Border = Color(0xFF303030)
    val PrimaryAction = Color(0xFFF2F2F2)
    val OnPrimaryAction = Color(0xFF101010)
    // M1 semantic extensions (DESIGN_SYSTEM §4)
    val InkTertiary = Color(0xFF6E6E6E)
    val SurfaceSunken = Color(0xFF141414)
    val SurfaceContainerHighest = Color(0xFF2A2A2A)
    val BorderStrong = Color(0xFF4A4A4A)
}

// ---------------------------------------------------------------------------
// Light theme tokens
// ---------------------------------------------------------------------------
object AnoxLight {
    val Background = Color(0xFFF8F8F6)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFEFEFEC)
    val UserMessage = Color(0xFFE9E9E6)
    val OnBackground = Color(0xFF151515)
    val TextSecondary = Color(0xFF5C5C5C)
    val TextMuted = Color(0xFF707070)
    val Border = Color(0xFFDDDDD9)
    val PrimaryAction = Color(0xFF151515)
    val OnPrimaryAction = Color(0xFFFFFFFF)
    // M1 semantic extensions (DESIGN_SYSTEM §4)
    val InkTertiary = Color(0xFF9A9A96)
    val SurfaceSunken = Color(0xFFF1F1EE)
    val SurfaceContainerHighest = Color(0xFFE4E4E0)
    val BorderStrong = Color(0xFFC4C4C0)
}

// ---------------------------------------------------------------------------
// AMOLED theme tokens (optional, PRD 14.4): pure black background, near-black
// surfaces, white primary typography, subtle neutral borders.
// ---------------------------------------------------------------------------
object AnoxAmoled {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF0A0A0A)
    val SurfaceElevated = Color(0xFF141414)
    val UserMessage = Color(0xFF1A1A1A)
    val OnBackground = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB0B0B0)
    val TextMuted = Color(0xFF8A8A8A)
    val Border = Color(0xFF2A2A2A)
    val PrimaryAction = Color(0xFFF2F2F2)
    val OnPrimaryAction = Color(0xFF000000)
    // M1 semantic extensions (DESIGN_SYSTEM §4)
    val InkTertiary = Color(0xFF6E6E6E)
    val SurfaceSunken = Color(0xFF050505)
    val SurfaceContainerHighest = Color(0xFF1F1F1F)
    val BorderStrong = Color(0xFF3A3A3A)
}
