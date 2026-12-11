package com.anox.ai.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.anox.ai.R
import com.anox.ai.core.designsystem.tokens.AnoxTypeScale

/**
 * Locally bundled fonts (DESIGN_SYSTEM §3):
 * - Inter (OFL 1.1) for UI and conversation text.
 * - JetBrains Mono (OFL 2.1) for code.
 *
 * No network font fetching; weights are exactly the bundled instances
 * (400/500/600 Inter, 400/500/700 JetBrains Mono) — no synthetic weights.
 */
object AnoxFonts {
    val Inter: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )

    val Mono: FontFamily = FontFamily(
        Font(R.font.jetbrainsmono_regular, FontWeight.Normal),
        Font(R.font.jetbrainsmono_medium, FontWeight.Medium),
        Font(R.font.jetbrainsmono_bold, FontWeight.Bold),
    )
}

/**
 * Anox type scale. Sizes come from [AnoxTypeScale]; line heights follow the
 * PRD (AI body ≈1.5–1.6× font size). Inter is the default family for every
 * role; code styles switch to JetBrains Mono.
 */
val AnoxTypography = Typography(
    // Empty-state heading: 26sp
    headlineMedium = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = AnoxTypeScale.emptyHeading,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp,
    ),
    // Screen heading: 22sp
    headlineSmall = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = AnoxTypeScale.screenHeading,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    // Header title / wordmark base: 17sp
    titleMedium = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = AnoxTypeScale.headerTitle,
        lineHeight = 24.sp,
    ),
    // AI response body: 16sp, ~1.55 line height
    bodyLarge = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.aiBody,
        lineHeight = 25.sp,
    ),
    // User message: 15sp
    bodyMedium = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.userMessage,
        lineHeight = 23.sp,
    ),
    // Composer input: 16sp
    titleLarge = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.composerInput,
        lineHeight = 24.sp,
    ),
    // Settings row title: 15sp
    titleSmall = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = AnoxTypeScale.settingsTitle,
        lineHeight = 20.sp,
    ),
    // Secondary labels: 13sp
    labelMedium = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.bodySecondary,
        lineHeight = 18.sp,
    ),
    // Small labels: 12sp
    labelSmall = TextStyle(
        fontFamily = AnoxFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.label,
        lineHeight = 16.sp,
    ),
    // Code: 13sp JetBrains Mono
    labelLarge = TextStyle(
        fontFamily = AnoxFonts.Mono,
        fontWeight = FontWeight.Normal,
        fontSize = AnoxTypeScale.code,
        lineHeight = 20.sp,
    ),
)

/** Inline monospace style used by markdown code spans. */
val InlineCodeStyle: TextStyle = TextStyle(
    fontFamily = AnoxFonts.Mono,
    fontWeight = FontWeight.Normal,
    fontSize = AnoxTypeScale.code,
)
