package com.anox.ai.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * Monochrome switch (DESIGN_SYSTEM §4): 44×26 track, 20dp thumb,
 * ink-primary when on, neutral border when off. 48dp touch wrapper.
 */
@Composable
fun AnoxSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }

    val trackColor = if (checked) palette.inkPrimary else palette.surfaceContainerHighest
    val thumbColor = if (checked) palette.inkOnPrimary else palette.inkMuted
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = tween(AnoxMotion.iconTransition),
        label = "switchThumb",
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 40.dp)
            .clip(RoundedCornerShape(AnoxShape.radiusFull))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(RoundedCornerShape(AnoxShape.radiusFull))
                .background(if (enabled) trackColor else palette.surfaceSunken)
                .border(1.dp, palette.border, RoundedCornerShape(AnoxShape.radiusFull)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (enabled) thumbColor else palette.inkTertiary),
            )
        }
    }
}
