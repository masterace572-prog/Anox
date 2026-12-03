package com.anox.ai.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxBlockButton
import com.anox.ai.core.designsystem.components.AnoxButtonStyle
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxTextButton
import com.anox.ai.core.designsystem.components.AnoxTextField
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

/**
 * Brave Search credential provisioning (requirements §3, §9, §13).
 *
 * Owner-only screen: enter / remove a Brave Search subscription token.
 * The token is encrypted on the device and never embedded in the APK.
 */
@Composable
fun SearchConfigScreen(
    onBack: () -> Unit,
    viewModel: SearchConfigViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val tick = rememberTickHaptic()
    val context = androidx.compose.ui.platform.LocalContext.current

    var token by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        SettingsHeader(
            title = stringResource(R.string.search_config_title),
            onBack = onBack,
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AnoxSpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.search_config_subtitle),
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
            )
            Spacer(Modifier.height(AnoxSpacing.lg))

            // Status indicator
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnoxIcon(
                    if (state.configured) R.drawable.ic_check else R.drawable.ic_search,
                    size = 18.dp,
                    tint = if (state.configured) palette.inkPrimary else palette.inkMuted,
                )
                Text(
                    text = if (state.configured)
                        stringResource(R.string.search_config_configured)
                    else
                        stringResource(R.string.search_config_not_configured),
                    style = AnoxTypography.labelMedium,
                    color = if (state.configured) palette.inkPrimary else palette.inkSecondary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Spacer(Modifier.height(AnoxSpacing.md))

            AnoxTextField(
                value = token,
                onValueChange = {
                    token = it
                    if (state.error || state.saved) viewModel.reset()
                },
                placeholder = stringResource(R.string.search_config_token_hint),
                singleLine = true,
                enabled = !state.saving,
                visualTransformation = if (visible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconAction(
                            icon = R.drawable.ic_clipboard,
                            description = stringResource(R.string.onboarding_paste),
                            onClick = {
                                tick()
                                clipboard.getText()?.text?.let {
                                    token = it.trim()
                                    viewModel.reset()
                                }
                            },
                        )
                        IconAction(
                            icon = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                            description = stringResource(
                                if (visible) R.string.onboarding_hide_key
                                else R.string.onboarding_show_key,
                            ),
                            onClick = {
                                tick()
                                visible = !visible
                            },
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            when {
                state.error -> {
                    Spacer(Modifier.height(AnoxSpacing.xs))
                    Text(
                        text = stringResource(R.string.search_config_invalid),
                        style = AnoxTypography.labelMedium,
                        color = palette.inkSecondary,
                    )
                }
                state.saved -> {
                    Spacer(Modifier.height(AnoxSpacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnoxIcon(
                            R.drawable.ic_check,
                            size = 16.dp,
                            tint = palette.inkPrimary,
                        )
                        Text(
                            text = stringResource(R.string.search_config_saved),
                            style = AnoxTypography.labelMedium,
                            color = palette.inkPrimary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(AnoxSpacing.lg))

            if (state.configured) {
                AnoxBlockButton(
                    text = stringResource(R.string.search_config_remove),
                    onClick = {
                        tick()
                        viewModel.removeToken {
                            token = ""
                            visible = false
                        }
                    },
                    style = AnoxButtonStyle.Outline,
                )
            } else {
                AnoxBlockButton(
                    text = stringResource(R.string.search_config_save),
                    onClick = {
                        tick()
                        viewModel.saveToken(token) { token = "" }
                    },
                    loading = state.saving,
                )
            }

            Spacer(Modifier.height(AnoxSpacing.xs))
            AnoxBlockButton(
                text = stringResource(R.string.settings_cancel),
                onClick = onBack,
                style = AnoxButtonStyle.Outline,
            )

            Spacer(Modifier.height(AnoxSpacing.xl))
            AnoxTextButton(
                text = stringResource(R.string.search_config_get_token),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://api-dashboard.search.brave.com/")),
                        )
                    }
                },
            )

            Spacer(Modifier.height(AnoxSpacing.md))
            Text(
                text = stringResource(R.string.search_config_disclosure),
                style = AnoxTypography.labelSmall,
                color = palette.inkSecondary,
            )
            Spacer(Modifier.height(AnoxSpacing.xxxl))
        }
    }
}

@Composable
private fun IconAction(
    icon: Int,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .padding(4.dp)
            .size(36.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnoxIcon(
            icon,
            size = 18.dp,
            tint = LocalAnoxPalette.current.inkSecondary,
            contentDescription = description,
        )
    }
}
