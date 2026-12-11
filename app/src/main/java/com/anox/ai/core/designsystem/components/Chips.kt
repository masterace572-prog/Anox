package com.anox.ai.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape

/**
 * Empty-state suggestion chip (PRD 8.1): one compact outline chip with a
 * 16dp icon + 13sp label, max four on screen, never a card grid.
 */
@Composable
fun SuggestionChip(
    text: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tick = rememberTickHaptic()

    val background by animateColorAsState(
        targetValue = if (pressed) palette.surfaceContainerHighest else palette.surfaceContainer,
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "suggestionBg",
    )
    val scale = if (pressed) 0.97f else 1f
    val shape = RoundedCornerShape(AnoxShape.radiusFull)

    Row(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(background)
            .border(AnoxBorder.thin, palette.border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    tick()
                    onClick()
                },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnoxIcon(resId = iconRes, size = 16.dp, tint = palette.inkMuted)
        Text(
            text = text,
            style = AnoxTypography.labelMedium,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Attachment chip (PRD 10.1): filename + size + remove control, radius
 * [AnoxShape.radiusXs], thin neutral border, no shadows.
 */
@Composable
fun AttachmentChip(
    name: String,
    sizeLabel: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int = com.anox.ai.R.drawable.ic_file,
) {
    val palette = LocalAnoxPalette.current
    val tick = rememberTickHaptic()
    val shape = RoundedCornerShape(AnoxShape.radiusXs)

    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceContainer)
            .border(AnoxBorder.thin, palette.border, shape)
            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnoxIcon(resId = iconRes, size = 16.dp, tint = palette.inkMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = AnoxTypography.labelMedium,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            if (sizeLabel.isNotEmpty()) {
                Text(
                    text = "  $sizeLabel",
                    style = AnoxTypography.labelSmall,
                    color = palette.inkSecondary,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(AnoxShape.radiusXs))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        tick()
                        onRemove()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnoxIcon(
                resId = com.anox.ai.R.drawable.ic_x,
                size = 14.dp,
                tint = palette.inkSecondary,
                contentDescription = "Remove attachment",
            )
        }
    }
}
