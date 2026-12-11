package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

/**
 * Monochrome dialog (DESIGN_SYSTEM §5): matte surface, thin border,
 * radius [AnoxShape.radiusLg], text actions — never Material default
 * shapes or colored buttons.
 */
@Composable
fun AnoxDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    confirmLabel: String? = null,
    dismissLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val palette = LocalAnoxPalette.current
    val shape = RoundedCornerShape(AnoxShape.radiusLg)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier
                .clip(shape)
                .background(palette.surface)
                .padding(AnoxSpacing.lg)
                .semantics { dialog() },
        ) {
            Text(
                text = title,
                style = AnoxTypography.titleMedium,
                color = palette.inkPrimary,
            )
            if (message != null) {
                Spacer(Modifier.height(AnoxSpacing.sm))
                Text(
                    text = message,
                    style = AnoxTypography.labelMedium,
                    color = palette.inkSecondary,
                )
            }
            content?.let {
                Spacer(Modifier.height(AnoxSpacing.md))
                it()
            }
            if (confirmLabel != null || dismissLabel != null) {
                Spacer(Modifier.height(AnoxSpacing.lg))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        AnoxSpacing.xs,
                        Alignment.End,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissLabel?.let { label ->
                        AnoxTextButton(label, onDismiss)
                    }
                    confirmLabel?.let { label ->
                        AnoxButton(
                            text = label,
                            onClick = { onConfirm?.invoke() },
                        )
                    }
                }
            }
        }
    }
}
