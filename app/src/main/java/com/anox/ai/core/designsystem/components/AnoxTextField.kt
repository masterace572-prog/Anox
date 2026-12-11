package com.anox.ai.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.anox.ai.core.designsystem.theme.AnoxPalette
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape

/**
 * Monochrome matte text field (DESIGN_SYSTEM §4): surface-container
 * fill, 1px neutral border that strengthens to ink-muted on focus, radius
 * [AnoxShape.radiusMd], 14/12 padding, 16sp input (prevents zoom).
 * Used for the key input, paste-text dialog and search.
 */
@Composable
fun AnoxTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    textStyle: TextStyle = AnoxTypography.titleLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    contentDescription: String? = null,
    fieldModifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    val container = if (enabled) palette.surfaceContainer else palette.surfaceSunken
    var focused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.border
            focused -> palette.inkMuted
            else -> palette.border
        },
        animationSpec = tween(AnoxMotion.iconTransition),
        label = "fieldBorder",
    )

    val shape = RoundedCornerShape(AnoxShape.radiusMd)
    val fieldSemantics =
        if (contentDescription != null) {
            Modifier.semantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        }

    Row(
        modifier = modifier
            .clip(shape)
            .background(container)
            .border(AnoxBorder.thin, borderColor, shape)
            .then(fieldSemantics)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Box(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                FieldContent(
                    value = value,
                    placeholder = placeholder,
                    textStyle = textStyle,
                    palette = palette,
                    fieldModifier = fieldModifier,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    minLines = minLines,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    setFocused = { focused = it },
                )
            }
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                FieldContent(
                    value = value,
                    placeholder = placeholder,
                    textStyle = textStyle,
                    palette = palette,
                    fieldModifier = fieldModifier,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    minLines = minLines,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    setFocused = { focused = it },
                )
            }
        }
        if (trailingIcon != null) {
            Box(contentAlignment = Alignment.CenterEnd) {
                trailingIcon()
            }
        }
    }
}

/** Input + placeholder wiring shared by both field layouts. */
@Composable
private fun FieldContent(
    value: String,
    placeholder: String?,
    textStyle: TextStyle,
    palette: AnoxPalette,
    fieldModifier: Modifier,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    readOnly: Boolean,
    singleLine: Boolean,
    maxLines: Int,
    minLines: Int,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    setFocused: (Boolean) -> Unit,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.copy(color = palette.inkPrimary),
        cursorBrush = SolidColor(palette.inkPrimary),
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier
            .fillMaxWidth()
            .then(fieldModifier)
            .onFocusChanged { setFocused(it.isFocused) },
    )
    if (value.isEmpty() && placeholder != null) {
        Text(
            text = placeholder,
            style = textStyle,
            color = palette.inkSecondary,
        )
    }
}
