package com.anox.ai.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxIconSize

/**
 * Floating circular control (DESIGN_SYSTEM §4, PRD 8.2, M1.2 refinement):
 * a 40dp matte disc with a 1px neutral border centered inside a 48dp
 * touch target — the header buttons, scroll-to-bottom and icon actions
 * all use this primitive. Press feedback: quick tint + 0.96 scale, no
 * ripple, no elevation.
 */
@Composable
fun FloatingIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String,
    badge: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tick = rememberTickHaptic()
    val buttonDescription = contentDescription

    val background by animateColorAsState(
        targetValue = when {
            !enabled -> palette.surfaceContainer
            pressed -> palette.surfaceContainerHighest
            else -> palette.surfaceContainer
        },
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "floatingBg",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "floatingScale",
    )

    Box(
        modifier = modifier
            .size(AnoxIconSize.touchTarget)
            .scale(scale)
            .semantics { this.contentDescription = buttonDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    tick()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(AnoxIconSize.floatingControl)
                .clip(CircleShape)
                .background(background)
                .border(AnoxBorder.thin, palette.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        if (badge) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(palette.inkPrimary),
            )
        }
    }
}
