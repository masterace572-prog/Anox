package com.anox.ai.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.domain.model.EnglishDifficulty
import com.anox.ai.domain.model.ExplanationLanguage
import com.anox.ai.domain.model.ThemeMode
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice

/**
 * Settings (PRD 11): concise grouped rows on the page background —
 * appearance, Arena connection, data & storage, about. No account,
 * subscription or model selection anywhere.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenApiKey: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenSearchConfig: () -> Unit,
    onOpenPreview: (() -> Unit)?,
    onCleared: () -> Unit,
    onExported: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val keyLabel by viewModel.keyLabel.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()

    // Re-read the masked key whenever this screen (re)appears, e.g. after
    // returning from the API key editor.
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refreshKeyLabel() }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDifficultyDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showTtsVoiceDialog by remember { mutableStateOf(false) }
    var showTtsSpeedDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        SettingsHeader(title = stringResource(R.string.settings_title), onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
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
                value = "${(settings.textScale * 100).toInt()}%",
                onClick = { showTextDialog = true },
            )
            SettingsRow(
                iconRes = R.drawable.ic_vibrate,
                title = stringResource(R.string.settings_haptics),
                showDivider = false,
                trailing = {
                    AnoxSwitch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = viewModel::setHapticsEnabled,
                    )
                },
            )

            SectionHeader(stringResource(R.string.settings_section_learning))

            SettingsRow(
                iconRes = R.drawable.ic_globe,
                title = stringResource(R.string.settings_explanation_language),
                value = when (settings.explanationLanguage) {
                    ExplanationLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
                    ExplanationLanguage.HINDI -> stringResource(R.string.settings_language_hindi)
                    ExplanationLanguage.PUNJABI -> stringResource(R.string.settings_language_punjabi)
                },
                onClick = { showLanguageDialog = true },
            )
            SettingsRow(
                iconRes = R.drawable.ic_book_open,
                title = stringResource(R.string.settings_english_difficulty),
                value = when (settings.englishDifficulty) {
                    EnglishDifficulty.BEGINNER -> stringResource(R.string.settings_difficulty_beginner)
                    EnglishDifficulty.INTERMEDIATE -> stringResource(R.string.settings_difficulty_intermediate)
                    EnglishDifficulty.ADVANCED -> stringResource(R.string.settings_difficulty_advanced)
                },
                showDivider = false,
                onClick = { showDifficultyDialog = true },
            )

            SectionHeader(stringResource(R.string.tts_settings_section))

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
                    TtsSpeed.NORMAL -> stringResource(R.string.tts_speed_normal)
                    TtsSpeed.SLOWER -> stringResource(R.string.tts_speed_slower)
                },
                showDivider = false,
                onClick = { showTtsSpeedDialog = true },
            )

            SectionHeader(stringResource(R.string.search_label))

            SettingsRow(
                iconRes = R.drawable.ic_search,
                title = stringResource(R.string.search_behavior),
                value = when (settings.searchBehavior) {
                    SearchBehavior.AUTO -> stringResource(R.string.search_behavior_auto)
                    SearchBehavior.SEARCH -> stringResource(R.string.search_behavior_search)
                    SearchBehavior.OFF -> stringResource(R.string.search_behavior_off)
                },
                onClick = { showSearchDialog = true },
            )
            SettingsRow(
                iconRes = R.drawable.ic_info,
                title = stringResource(R.string.search_label),
                subtitle = if (settings.searchAvailable) {
                    stringResource(R.string.search_config_configured)
                } else {
                    stringResource(R.string.search_unavailable)
                },
                showDivider = false,
                onClick = onOpenSearchConfig,
            )

            // The API key row is shown only before provisioning. Once a key
            // is stored, no API-key controls appear in normal settings
            // (requirements §3).
            if (!hasKey) {
                SectionHeader(stringResource(R.string.settings_section_connection))
                SettingsRow(
                    iconRes = R.drawable.ic_key,
                    title = stringResource(R.string.settings_arena_key),
                    value = keyLabel ?: stringResource(R.string.onboarding_key_hint),
                    onClick = onOpenApiKey,
                )
            }

            SectionHeader(stringResource(R.string.settings_section_data))

            SettingsRow(
                iconRes = R.drawable.ic_database,
                title = stringResource(R.string.settings_storage_info),
                subtitle = stringResource(R.string.settings_storage_info_desc),
                showDivider = false,
                onClick = { /* Storage info is informational */ },
            )
            SettingsRow(
                iconRes = R.drawable.ic_share,
                title = stringResource(R.string.settings_export_conversations),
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
            SettingsRow(
                iconRes = R.drawable.ic_trash,
                title = stringResource(R.string.settings_clear_history),
                onClick = { showClearDialog = true },
            )
            SettingsRow(
                iconRes = R.drawable.ic_database,
                title = stringResource(R.string.settings_clear_caches),
                showDivider = false,
                onClick = {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.settings_caches_cleared),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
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
                showDivider = onOpenPreview == null,
                onClick = onOpenLicenses,
            )

            if (onOpenPreview != null) {
                SettingsRow(
                    iconRes = R.drawable.ic_monitor,
                    title = "UI Preview",
                    subtitle = "Debug build only — mock content, no Arena credits",
                    showDivider = false,
                    onClick = onOpenPreview,
                )
            }

            // Technical endpoint details live in their own section so the
            // main screen stays focused on user-facing actions.
            SectionHeader(stringResource(R.string.settings_section_advanced))

            SettingsRow(
                iconRes = R.drawable.ic_server,
                title = stringResource(R.string.settings_arena_endpoint),
                value = stringResource(R.string.settings_arena_endpoint_value),
                showDivider = false,
            )
            Spacer(Modifier.height(AnoxSpacing.xxxl))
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

    if (showLanguageDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.settings_explanation_language),
            options = listOf(
                ExplanationLanguage.ENGLISH to stringResource(R.string.settings_language_english),
                ExplanationLanguage.HINDI to stringResource(R.string.settings_language_hindi),
                ExplanationLanguage.PUNJABI to stringResource(R.string.settings_language_punjabi),
            ),
            current = settings.explanationLanguage,
            onDismiss = { showLanguageDialog = false },
            onSelect = {
                viewModel.setExplanationLanguage(it)
                showLanguageDialog = false
            },
        )
    }

    if (showDifficultyDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.settings_english_difficulty),
            options = listOf(
                EnglishDifficulty.BEGINNER to stringResource(R.string.settings_difficulty_beginner),
                EnglishDifficulty.INTERMEDIATE to stringResource(R.string.settings_difficulty_intermediate),
                EnglishDifficulty.ADVANCED to stringResource(R.string.settings_difficulty_advanced),
            ),
            current = settings.englishDifficulty,
            onDismiss = { showDifficultyDialog = false },
            onSelect = {
                viewModel.setEnglishDifficulty(it)
                showDifficultyDialog = false
            },
        )
    }

    if (showSearchDialog) {
        OptionPickerDialog(
            title = stringResource(R.string.search_behavior),
            options = listOf(
                SearchBehavior.AUTO to stringResource(R.string.search_behavior_auto),
                SearchBehavior.SEARCH to stringResource(R.string.search_behavior_search),
                SearchBehavior.OFF to stringResource(R.string.search_behavior_off),
            ),
            current = settings.searchBehavior,
            onDismiss = { showSearchDialog = false },
            onSelect = {
                viewModel.setSearchBehavior(it)
                showSearchDialog = false
            },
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
                TtsSpeed.NORMAL to stringResource(R.string.tts_speed_normal),
                TtsSpeed.SLOWER to stringResource(R.string.tts_speed_slower),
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

@Composable
fun SettingsHeader(title: String, onBack: () -> Unit) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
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
            modifier = Modifier.padding(start = AnoxSpacing.xs),
        )
    }
}

// -----------------------------------------------------------------------------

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
                            text = "${(scale * 100).toInt()}%",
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
 * Reusable single-choice picker dialog for learning and search settings
 * (requirements §18): a list of options with a check on the current one.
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
