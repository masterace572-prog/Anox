package com.anox.ai.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxButtonSpec
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.theme.AnoxTypography

enum class AnoxButtonStyle { Filled, Outline }

/**
 * The single button primitive (DESIGN_SYSTEM §4, M1.2 button spec): 48dp
 * height, radius [AnoxShape.radiusLg], 20dp horizontal content padding,
 * press scale 0.98. Filled is ink-on-ink; Outline is a 1px neutral border
 * on transparent — never Material defaults.
 *
 * Loading keeps the button's exact width: the label stays in the layout
 * (faded out) while the spinner replaces only the icon slot, so a button
 * never collapses into a narrow pill when text is swapped for the
 * loading indicator.
 */
@Composable
fun AnoxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: AnoxButtonStyle = AnoxButtonStyle.Filled,
    icon: (@Composable () -> Unit)? = null,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val baseColor = when (style) {
        AnoxButtonStyle.Filled -> palette.inkPrimary
        AnoxButtonStyle.Outline -> Color.Transparent
    }
    val pressedColor = when (style) {
        AnoxButtonStyle.Filled -> palette.inkPrimary.copy(alpha = 0.86f)
        AnoxButtonStyle.Outline -> palette.surfaceContainerHighest
    }
    val background by animateColorAsState(
        targetValue = when {
            !enabled -> palette.surfaceContainer
            pressed -> pressedColor
            else -> baseColor
        },
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "buttonBg",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.98f else 1f,
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "buttonScale",
    )

    val contentColor = when {
        !enabled -> palette.inkTertiary
        style == AnoxButtonStyle.Filled -> palette.inkOnPrimary
        else -> palette.inkPrimary
    }

    // Label stays measurable while loading so the width never changes.
    val labelAlpha by animateFloatAsState(
        targetValue = if (loading) 0f else 1f,
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "buttonLabelAlpha",
    )

    Box(
        modifier = modifier
            .height(AnoxButtonSpec.minHeight)
            .scale(scale)
            .clip(RoundedCornerShape(AnoxShape.radiusLg))
            .background(background)
            .then(
                if (style == AnoxButtonStyle.Outline) {
                    Modifier.border(AnoxBorder.thin, if (enabled) palette.borderStrong else palette.border, RoundedCornerShape(AnoxShape.radiusLg))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AnoxButtonSpec.iconGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = AnoxButtonSpec.contentPaddingH)
                .height(AnoxButtonSpec.minHeight),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(AnoxButtonSpec.loadingSize),
                    color = contentColor,
                    strokeWidth = 2.dp,
                )
            } else {
                icon?.invoke()
                // Reserve the same slot as the spinner so the label swap
                // never changes the button width.
                if (icon == null) {
                    Box(Modifier.size(AnoxButtonSpec.loadingSize))
                }
            }
            Text(
                text = text,
                style = AnoxTypography.titleSmall,
                color = contentColor,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                // Remains measurable while loading (alpha 0) so the
                // button keeps exactly the same width as the non-loading
                // state — it never collapses into a narrow pill.
                modifier = Modifier.graphicsLayer { this.alpha = labelAlpha },
            )
        }
    }
}

/** Full-width convenience used by auth/settings forms. */
@Composable
fun AnoxBlockButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: AnoxButtonStyle = AnoxButtonStyle.Filled,
) {
    AnoxButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        loading = loading,
        style = style,
    )
}

/** Text-only action (e.g. secondary actions in error states). */
@Composable
fun AnoxTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(AnoxShape.radiusXs))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AnoxTypography.titleSmall,
            color = if (enabled) LocalAnoxPalette.current.inkPrimary
            else LocalAnoxPalette.current.inkTertiary,
        )
    }
}
