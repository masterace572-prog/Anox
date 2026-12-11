package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import androidx.compose.ui.res.stringResource
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxShape

/**
 * Inline compact banner (DESIGN_SYSTEM §5): the default error surface for
 * no-internet / interrupted states over a conversation — never a full-screen
 * error when the composer is still usable. Thin border, matte fill, one
 * icon, title + one line, optional action + dismiss.
 */
@Composable
fun InlineBanner(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconRes: Int = R.drawable.ic_triangle_alert,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val palette = LocalAnoxPalette.current
    val shape = RoundedCornerShape(AnoxShape.radiusMd)

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceContainer)
            .border(AnoxBorder.thin, palette.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnoxIcon(resId = iconRes, size = 16.dp, tint = palette.inkSecondary)
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = AnoxTypography.titleSmall, color = palette.inkPrimary)
                if (description != null) {
                    Text(description, style = AnoxTypography.labelMedium, color = palette.inkSecondary)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                AnoxTextButton(secondaryActionLabel, onSecondaryAction)
            }
            if (actionLabel != null && onAction != null) {
                AnoxTextButton(actionLabel, onAction)
            }
            if (onDismiss != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(AnoxShape.radiusXs))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        )
                        .padding(start = 8.dp, top = 4.dp, end = 2.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnoxIcon(
                        resId = R.drawable.ic_x,
                        size = 16.dp,
                        tint = palette.inkMuted,
                        contentDescription = stringResource(R.string.nav_close),
                    )
                }
            }
        }
    }
}
