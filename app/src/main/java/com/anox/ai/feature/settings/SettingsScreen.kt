package com.anox.ai.feature.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxDialog
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxSwitch
import com.anox.ai.core.designsystem.components.SectionHeader
import com.anox.ai.core.designsystem.components.SettingsRow
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice
import com.anox.ai.domain.model.ThemeMode

/**
 * Settings (M5.2 simplified): concise grouped rows on the page background —
 * Appearance, Voice, Web search, Data & privacy, About. No learning section,
 * no technical endpoint info, no API key or provider configuration entries
 * in the normal user interface. Credential provisioning remains available
 * through a private developer-controlled mechanism until final release.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onCleared: () -> Unit,
    onExported: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showTtsVoiceDialog by remember { mutableStateOf(false) }
    var showTtsSpeedDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val scrollState = rememberScrollState()

            // Floating header title fade (same behaviour as chat): the
            // title hides while rows scroll so text never sits under it,
            // and returns the moment scrolling stops.
            var titleVisible by remember { mutableStateOf(true) }
            LaunchedEffect(scrollState) {
                snapshotFlow { scrollState.isScrollInProgress }
                    .collect { scrolling -> titleVisible = !scrolling }
            }
            val titleAlpha by animateFloatAsState(
                targetValue = if (titleVisible) 1f else 0f,
                animationSpec = tween(AnoxMotion.iconTransition),
                label = "settingsTitleAlpha",
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
            ) {
                // Part of the scroll content: clears the floating header
                // at rest, then scrolls underneath it like the chat list.
                Spacer(Modifier.height(56.dp))

                SectionHeader(stringResource(R.string.settings_section_appearance))

                SettingsRow(
                    iconRes = R.drawable.ic_sun,
                    title = stringResource(R.string.settings_theme),
                    value = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                        ThemeMode.AMOLED -> stringResource(R.string.settings_theme_amoled)
                    },
                    onClick = { showThemeDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_type,
                    title = stringResource(R.string.settings_text_size),
                    value = textSizeLabel(settings.textScale),
                    onClick = { showTextDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_vibrate,
                    title = stringResource(R.string.settings_vibration),
                    showDivider = false,
                    trailing = {
                        AnoxSwitch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = viewModel::setHapticsEnabled,
                        )
                    },
                )

                SectionHeader(stringResource(R.string.settings_section_voice))

                SettingsRow(
                    iconRes = R.drawable.ic_volume,
                    title = stringResource(R.string.tts_voice_label),
                    value = when (settings.ttsVoice) {
                        TtsVoice.AUTO -> stringResource(R.string.tts_voice_auto)
                        TtsVoice.INDIA -> stringResource(R.string.tts_voice_india)
                        TtsVoice.UK -> stringResource(R.string.tts_voice_uk)
                        TtsVoice.US -> stringResource(R.string.tts_voice_us)
                    },
                    onClick = { showTtsVoiceDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_volume,
                    title = stringResource(R.string.tts_speed_label),
                    value = when (settings.ttsSpeed) {
                        TtsSpeed.SLOW -> stringResource(R.string.tts_speed_slow)
                        TtsSpeed.NORMAL -> stringResource(R.string.tts_speed_normal)
                        TtsSpeed.FAST -> stringResource(R.string.tts_speed_fast)
                    },
                    showDivider = false,
                    onClick = { showTtsSpeedDialog = true },
                )

                SectionHeader(stringResource(R.string.search_label))

                SettingsRow(
                    iconRes = R.drawable.ic_search,
                    title = stringResource(R.string.search_automatic),
                    showDivider = false,
                    trailing = {
                        AnoxSwitch(
                            checked = settings.searchBehavior == SearchBehavior.AUTO,
                            onCheckedChange = { enabled ->
                                viewModel.setSearchBehavior(
                                    if (enabled) SearchBehavior.AUTO else SearchBehavior.OFF,
                                )
                            },
                        )
                    },
                )

                SectionHeader(stringResource(R.string.settings_section_data))

                SettingsRow(
                    iconRes = R.drawable.ic_trash,
                    title = stringResource(R.string.settings_clear_history),
                    onClick = { showClearDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_share,
                    title = stringResource(R.string.settings_export_conversations),
                    showDivider = false,
                    onClick = {
                        viewModel.exportConversations {
                            if (it) {
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_export_success),
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_export_failed),
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                )

                SectionHeader(stringResource(R.string.settings_section_about))

                SettingsRow(
                    iconRes = R.drawable.ic_info,
                    title = stringResource(R.string.settings_about),
                    value = "1.0.0",
                    showDivider = false,
                    onClick = { showPrivacyDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_lock,
                    title = stringResource(R.string.settings_privacy),
                    onClick = { showPrivacyDialog = true },
                )
                SettingsRow(
                    iconRes = R.drawable.ic_book_open,
                    title = stringResource(R.string.settings_licenses),
                    showDivider = false,
                    onClick = onOpenLicenses,
                )

                Spacer(Modifier.height(AnoxSpacing.xxxl))
            }

            SettingsHeader(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                titleAlpha = titleAlpha,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            current = settings.themeMode,
            onDismiss = { showThemeDialog = false },
            onSelect = {
                viewModel.setThemeMode(it)
                showThemeDialog = false
            },
        )
    }

    if (showTextDialog) {
        TextSizeDialog(
            current = settings.textScale,
            onDismiss = { showTextDialog = false },
            onSelect = {
                viewModel.setTextScale(it)
                showTextDialog = false
            },
        )
    }

    if (showClearDialog) {
        AnoxDialog(
            title = stringResource(R.string.settings_clear_history),
            message = stringResource(R.string.settings_clear_history_confirm),
            confirmLabel = stringResource(R.string.settings_clear),
            dismissLabel = stringResource(R.string.settings_cancel),
            onConfirm = {
                viewModel.clearHistory { onCleared() }
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false },
        )
    }

    if (showPrivacyDialog) {
        AnoxDialog(
            title = stringResource(R.string.settings_privacy),
            message = stringResource(R.string.privacy_disclosure),
            confirmLabel = "Close",
            onConfirm = { showPrivacyDialog = false },
            onDismiss = { showPrivacyDialog = false },
        )
    }

    if (showTtsVoiceDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.tts_voice_label),
            options = listOf(
                TtsVoice.AUTO to stringResource(R.string.tts_voice_auto),
                TtsVoice.INDIA to stringResource(R.string.tts_voice_india),
                TtsVoice.UK to stringResource(R.string.tts_voice_uk),
                TtsVoice.US to stringResource(R.string.tts_voice_us),
            ),
            current = settings.ttsVoice,
            onDismiss = { showTtsVoiceDialog = false },
            onSelect = {
                viewModel.setTtsVoice(it)
                showTtsVoiceDialog = false
            },
        )
    }

    if (showTtsSpeedDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.tts_speed_label),
            options = listOf(
                TtsSpeed.SLOW to stringResource(R.string.tts_speed_slow),
                TtsSpeed.NORMAL to stringResource(R.string.tts_speed_normal),
                TtsSpeed.FAST to stringResource(R.string.tts_speed_fast),
            ),
            current = settings.ttsSpeed,
            onDismiss = { showTtsSpeedDialog = false },
            onSelect = {
                viewModel.setTtsSpeed(it)
                showTtsSpeedDialog = false
            },
        )
    }
}

/** Convert a text-scale float to a simple descriptive label. */
@Composable
private fun textSizeLabel(scale: Float): String = when {
    scale <= 0.9f -> stringResourceLocal(R.string.text_size_small)
    scale <= 1.0f -> stringResourceLocal(R.string.text_size_default)
    scale <= 1.2f -> stringResourceLocal(R.string.text_size_large)
    else -> stringResourceLocal(R.string.text_size_extra_large)
}

@Composable
private fun stringResourceLocal(res: Int): String =
    androidx.compose.ui.res.stringResource(res)

@Composable
/**
 * Floating header shared by Settings / Licenses / Doc preview: circular
 * back control + title with no bar or background. [titleAlpha] fades the
 * title while the content underneath scrolls (callers wire it to their
 * scroll state); defaults to fully visible for screens that pass nothing.
 */
fun SettingsHeader(
    title: String,
    onBack: () -> Unit,
    titleAlpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = AnoxSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        com.anox.ai.core.designsystem.components.FloatingIconButton(
            onClick = onBack,
            contentDescription = stringResource(R.string.nav_back),
            icon = { AnoxIcon(R.drawable.ic_arrow_left, size = 22.dp, tint = palette.inkPrimary) },
        )
        Text(
            text = title,
            style = AnoxTypography.titleMedium,
            color = palette.inkPrimary,
            modifier = Modifier
                .padding(start = AnoxSpacing.xs)
                .graphicsLayer { alpha = titleAlpha },
        )
    }
}

// ----------------------------------------------------------------------------

@Composable
private fun ThemePickerDialog(
    current: ThemeMode,
    onDismiss: () -> Unit,
    onSelect: (ThemeMode) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    AnoxDialog(
        title = stringResource(R.string.settings_theme),
        onDismiss = onDismiss,
        content = {
            Column {
                ThemeOption(ThemeMode.SYSTEM, R.drawable.ic_monitor, current, onSelect)
                ThemeOption(ThemeMode.LIGHT, R.drawable.ic_sun, current, onSelect)
                ThemeOption(ThemeMode.DARK, R.drawable.ic_moon, current, onSelect)
                ThemeOption(ThemeMode.AMOLED, R.drawable.ic_contrast, current, onSelect)
            }
        },
    )
}

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    icon: Int,
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val label = when (mode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
        ThemeMode.AMOLED -> stringResource(R.string.settings_theme_amoled)
    }
    val selected = mode == current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AnoxShape.radiusSm))
            .background(if (selected) palette.surfaceContainerHighest else palette.surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onSelect(mode) },
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnoxIcon(icon, size = 18.dp, tint = if (selected) palette.inkPrimary else palette.inkMuted)
        Text(
            text = label,
            style = AnoxTypography.titleSmall,
            color = palette.inkPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        )
        if (selected) {
            AnoxIcon(
                R.drawable.ic_check,
                size = 18.dp,
                tint = palette.inkPrimary,
                contentDescription = "Selected",
            )
        }
    }
}

@Composable
private fun TextSizeDialog(
    current: Float,
    onDismiss: () -> Unit,
    onSelect: (Float) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    AnoxDialog(
        title = stringResource(R.string.settings_text_size),
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsViewModel.TEXT_SCALES.forEach { scale ->
                    val selected = kotlin.math.abs(scale - current) < 0.01f
                    val label = textSizeLabel(scale)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AnoxShape.radiusSm))
                            .background(
                                if (selected) palette.surfaceContainerHighest
                                else palette.surface,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(scale) },
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = AnoxTypography.titleSmall,
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            AnoxIcon(
                                R.drawable.ic_check,
                                size = 18.dp,
                                tint = palette.inkPrimary,
                                contentDescription = "Selected",
                            )
                        }
                    }
                }
            }
        },
    )
}

/**
 * Reusable single-choice picker dialog for voice and search settings.
 */
@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    current: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    AnoxDialog(
        title = title,
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (value, label) ->
                    val selected = value == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AnoxShape.radiusSm))
                            .background(
                                if (selected) palette.surfaceContainerHighest
                                else palette.surface,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(value) },
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = AnoxTypography.titleSmall,
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            AnoxIcon(
                                R.drawable.ic_check,
                                size = 18.dp,
                                tint = palette.inkPrimary,
                                contentDescription = "Selected",
                            )
                        }
                    }
                }
            }
        },
    )
}
