package com.anox.ai.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.anox.ai.domain.model.ThemeMode

/**
 * Raw Anox Mono palette exposed to components that need tokens outside the
 * Material 3 color roles (borders, user-message surfaces, muted text).
 */
data class AnoxPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val userMessage: Color,
    val onBackground: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val primaryAction: Color,
    val onPrimaryAction: Color,
    // --- M1 semantic extensions (DESIGN_SYSTEM §4) ---
    /** Dimmest text: disabled controls, timestamps, chevrons. */
    val inkTertiary: Color,
    /** Inset/disabled field fill (quieter than [surface]). */
    val surfaceSunken: Color,
    /** Pressed/highlighted matte fill. */
    val surfaceContainerHighest: Color,
    /** Stronger border for focus rings and outline buttons. */
    val borderStrong: Color,
) {
    // --- Semantic ink aliases used by the component library ---
    val inkPrimary: Color get() = onBackground
    val inkSecondary: Color get() = textSecondary
    val inkMuted: Color get() = textMuted
    val inkOnPrimary: Color get() = onPrimaryAction
    val surfaceContainer: Color get() = surface

    companion object {
        val Dark = AnoxPalette(
            background = AnoxDark.Background,
            surface = AnoxDark.Surface,
            surfaceElevated = AnoxDark.SurfaceElevated,
            userMessage = AnoxDark.UserMessage,
            onBackground = AnoxDark.OnBackground,
            textSecondary = AnoxDark.TextSecondary,
            textMuted = AnoxDark.TextMuted,
            border = AnoxDark.Border,
            primaryAction = AnoxDark.PrimaryAction,
            onPrimaryAction = AnoxDark.OnPrimaryAction,
            inkTertiary = AnoxDark.InkTertiary,
            surfaceSunken = AnoxDark.SurfaceSunken,
            surfaceContainerHighest = AnoxDark.SurfaceContainerHighest,
            borderStrong = AnoxDark.BorderStrong,
        )

        val Light = AnoxPalette(
            background = AnoxLight.Background,
            surface = AnoxLight.Surface,
            surfaceElevated = AnoxLight.SurfaceElevated,
            userMessage = AnoxLight.UserMessage,
            onBackground = AnoxLight.OnBackground,
            textSecondary = AnoxLight.TextSecondary,
            textMuted = AnoxLight.TextMuted,
            border = AnoxLight.Border,
            primaryAction = AnoxLight.PrimaryAction,
            onPrimaryAction = AnoxLight.OnPrimaryAction,
            inkTertiary = AnoxLight.InkTertiary,
            surfaceSunken = AnoxLight.SurfaceSunken,
            surfaceContainerHighest = AnoxLight.SurfaceContainerHighest,
            borderStrong = AnoxLight.BorderStrong,
        )

        val Amoled = AnoxPalette(
            background = AnoxAmoled.Background,
            surface = AnoxAmoled.Surface,
            surfaceElevated = AnoxAmoled.SurfaceElevated,
            userMessage = AnoxAmoled.UserMessage,
            onBackground = AnoxAmoled.OnBackground,
            textSecondary = AnoxAmoled.TextSecondary,
            textMuted = AnoxAmoled.TextMuted,
            border = AnoxAmoled.Border,
            primaryAction = AnoxAmoled.PrimaryAction,
            onPrimaryAction = AnoxAmoled.OnPrimaryAction,
            inkTertiary = AnoxAmoled.InkTertiary,
            surfaceSunken = AnoxAmoled.SurfaceSunken,
            surfaceContainerHighest = AnoxAmoled.SurfaceContainerHighest,
            borderStrong = AnoxAmoled.BorderStrong,
        )
    }
}

val LocalAnoxPalette = staticCompositionLocalOf { AnoxPalette.Dark }

object AnoxThemeTokens {
    val palette: AnoxPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAnoxPalette.current
}

private fun AnoxPalette.toColorScheme() = darkColorScheme(
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onBackground,
    surfaceContainerLowest = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceElevated,
    surfaceContainerHighest = userMessage,
    primary = primaryAction,
    onPrimary = onPrimaryAction,
    onPrimaryContainer = onPrimaryAction,
    secondary = textSecondary,
    onSecondary = background,
    outline = border,
    outlineVariant = border,
    error = textSecondary,
    onError = background,
)

private fun AnoxPalette.toLightColorScheme() = lightColorScheme(
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onBackground,
    surfaceContainerLowest = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceElevated,
    surfaceContainerHighest = userMessage,
    primary = primaryAction,
    onPrimary = onPrimaryAction,
    onPrimaryContainer = onPrimaryAction,
    secondary = textSecondary,
    onSecondary = background,
    outline = border,
    outlineVariant = border,
    error = textSecondary,
    onError = background,
)

/**
 * Anox theme: customized Material 3 with the monochrome Anox Mono palette.
 *
 * Dynamic (wallpaper-driven) colors are always disabled to preserve the
 * monochrome identity (PRD 14.4).
 *
 * @param mode theme selection; [ThemeMode.SYSTEM] follows the device setting.
 * @param content composable content.
 */
@Composable
fun AnoxTheme(
    mode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val palette = when {
        mode == ThemeMode.AMOLED -> AnoxPalette.Amoled
        dark -> AnoxPalette.Dark
        else -> AnoxPalette.Light
    }
    val colorScheme = if (dark) palette.toColorScheme() else palette.toLightColorScheme()

    CompositionLocalProvider(LocalAnoxPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AnoxTypography,
            content = content,
        )
    }
}
