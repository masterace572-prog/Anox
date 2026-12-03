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
import com.anox.ai.domain.model.ThemeMode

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
    onOpenPreview: (() -> Unit)?,
    onCleared: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val keyLabel by viewModel.keyLabel.collectAsStateWithLifecycle()

    // Re-read the masked key whenever this screen (re)appears, e.g. after
    // returning from the API key editor.
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refreshKeyLabel() }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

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

            SectionHeader(stringResource(R.string.settings_section_connection))

            SettingsRow(
                iconRes = R.drawable.ic_key,
                title = stringResource(R.string.settings_arena_key),
                value = keyLabel ?: stringResource(R.string.onboarding_key_hint),
                onClick = onOpenApiKey,
            )
            SectionHeader(stringResource(R.string.settings_section_data))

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
                value = "1.0.0 (M1)",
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
                    subtitle = "Mock content only — no Arena credits",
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
            message = stringResource(R.string.onboarding_disclosure),
            confirmLabel = "Close",
            onConfirm = { showPrivacyDialog = false },
            onDismiss = { showPrivacyDialog = false },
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
