package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape

/** Hairline separator — 1dp, border token, inset past the icon gutter. */
@Composable
fun AnoxDivider(modifier: Modifier = Modifier, color: Color? = null) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color ?: LocalAnoxPalette.current.border),
    )
}

/** Group heading above settings sections (12sp ink-secondary). */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = AnoxTypography.labelSmall,
        color = LocalAnoxPalette.current.inkSecondary,
    )
}

/**
 * Settings row (DESIGN_SYSTEM §5): 56dp min height, 20dp icon in a
 * 24dp slot, 15sp title, optional 13sp subtitle, trailing value/chevron,
 * hairline divider inset after the icon gutter. Never card-wrapped.
 */
@Composable
fun SettingsRow(
    iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    showDivider: Boolean = true,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = LocalAnoxPalette.current
    val titleColor = if (destructive) palette.inkPrimary else palette.inkPrimary
    val interactionSource = remember { MutableInteractionSource() }

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnoxIcon(
                resId = iconRes,
                size = 20.dp,
                tint = if (destructive) palette.inkSecondary else palette.inkMuted,
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
            ) {
                Text(
                    text = title,
                    style = AnoxTypography.titleSmall,
                    color = titleColor,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = AnoxTypography.labelMedium,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (value != null) {
                Text(
                    text = value,
                    style = AnoxTypography.labelMedium,
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            trailing?.invoke()
            if (onClick != null && trailing == null) {
                AnoxIcon(
                    resId = com.anox.ai.R.drawable.ic_chevron_right,
                    size = 18.dp,
                    tint = palette.inkTertiary,
                    contentDescription = null,
                )
            }
        }
        if (showDivider) {
            Box(Modifier.padding(start = 54.dp)) {
                AnoxDivider()
            }
        }
    }
}

/** Small square monochrome surface used for status tiles in previews. */
@Composable
fun StatusTile(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(AnoxShape.radiusSm))
            .background(LocalAnoxPalette.current.surfaceContainer)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
