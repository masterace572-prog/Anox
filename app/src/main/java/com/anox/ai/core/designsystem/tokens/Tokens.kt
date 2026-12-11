package com.anox.ai.core.designsystem.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Anox Mono design tokens (DESIGN_SYSTEM.md §4-§7).
 *
 * Every screen composes from these values — no arbitrary spacing, radii,
 * sizes or durations anywhere in the UI. Guarded by unit tests against doc
 * drift.
 */
object AnoxSpacing {
    /** 4dp grid (PRD 14.6). */
    val xxxs = 2.dp
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    /** Horizontal screen gutter for chat content and lists. */
    val screenGutter = 16.dp

    /** Comfortable reading margins around AI responses. */
    val messageGutter = 20.dp
}

object AnoxShape {
    val radiusXs = 8.dp
    val radiusSm = 12.dp
    val radiusMd = 16.dp
    val radiusLg = 20.dp
    val radiusXl = 24.dp
    val radiusFull = 999.dp

    /** User message bubble radius (PRD 9.3: 16–20dp). */
    val userBubble = 18.dp

    /** Composer container radius (PRD 10: ≈24dp). */
    val composer = 24.dp
}

object AnoxBorder {
    /** The single border weight used across the app — thin and quiet. */
    val thin = 1.dp
}

object AnoxIconSize {
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp

    /** Minimum interactive touch target (PRD 14.7 / 23). */
    val touchTarget = 48.dp

    /** Visible disc size of the floating circular controls. */
    val floatingControl = 40.dp

    /** Icon size inside a floating circular control. */
    val floatingControlIcon = 20.dp
}

/**
 * Shared button geometry (M1.2 button spec). Every button in the app is
 * built from these values so padding, height and loading behaviour stay
 * identical across primary, outline, tick and retry actions.
 */
object AnoxButtonSpec {
    /** Minimum button height (M1.2: 44–48dp). */
    val minHeight = 48.dp

    /** Horizontal content padding (M1.2: 20–24dp). */
    val contentPaddingH = 20.dp

    /** Gap between an icon and the label (or the loading spinner). */
    val iconGap = 8.dp

    /** Loading spinner diameter — matches the icon slot so the width
     *  never changes when the label is swapped for the indicator. */
    val loadingSize = 18.dp
}

object AnoxElevation {
    /**
     * Anox Mono relies on borders and matte surfaces, not shadows
     * (DESIGN_SYSTEM principle 3). Elevation is defined for completeness;
     * components default to 0.
     */
    val none = 0.dp
    val hairline = 0.5.dp
}

/** Typography sizes (DESIGN_SYSTEM §3) in sp — system font scaling applies. */
object AnoxTypeScale {
    val emptyHeading = 26.sp
    val screenHeading = 22.sp
    val headerTitle = 17.sp
    val composerInput = 16.sp
    val aiBody = 16.sp
    val userMessage = 15.sp
    val settingsTitle = 15.sp
    val bodySecondary = 13.sp
    val label = 12.sp
    val code = 13.sp
}

/** Motion durations in ms (DESIGN_SYSTEM §7 table). */
object AnoxMotion {
    const val buttonPress = 100
    const val iconTransition = 180
    const val attachmentAppear = 180
    const val themeChange = 200
    const val conversationChange = 220
    const val reasoningPanel = 220
    const val errorAppearance = 250
    const val bottomSheet = 240
    const val drawer = 260

    /** Entrance easing: smooth, no overshoot (emphasized decelerate). */
    val emphasizedDecelerate: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Exit easing (fast-out-linear-in). */
    val fastOutLinearIn: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** Standard ease for ambient state changes (press, fades). */
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
