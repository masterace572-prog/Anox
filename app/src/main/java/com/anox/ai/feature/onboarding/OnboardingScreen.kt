package com.anox.ai.feature.onboarding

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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxBlockButton
import com.anox.ai.core.designsystem.components.AnoxButtonStyle
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxMark
import com.anox.ai.core.designsystem.components.AnoxTextButton
import com.anox.ai.core.designsystem.components.AnoxTextField
import com.anox.ai.core.designsystem.components.AnoxWordmark
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.debug.CrashReporter
import com.anox.ai.data.local.SettingsDataStore
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.ValidationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val saving: Boolean = false,
    val error: Boolean = false,
    val hasExistingKey: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val apiKeyRepository: ApiKeyRepository,
    private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = apiKeyRepository.hasKey()
            _uiState.value = _uiState.value.copy(hasExistingKey = existing)
        }
    }

    fun connect(key: String, onConnected: () -> Unit) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = true)
            return
        }
        CrashReporter.note("onboarding.connect.start")
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(saving = true, error = false)
            // Validate the credential against Arena before persisting it
            // (requirements §3): a wrong key never reaches secure storage.
            val result = apiKeyRepository.validateKey(trimmed)
            if (result != ValidationResult.Valid) {
                CrashReporter.note("onboarding.connect.validation_failed")
                _uiState.value = _uiState.value.copy(saving = false, error = true)
                return@launch
            }
            CrashReporter.note("onboarding.connect.save_key")
            apiKeyRepository.saveKey(trimmed)
            CrashReporter.note("onboarding.connect.persist_flag")
            settingsDataStore.setOnboardingComplete(true)
            _uiState.value = _uiState.value.copy(saving = false)
            CrashReporter.note("onboarding.connect.navigate_chat")
            onConnected()
        }
    }

    fun clearError() {
        if (_uiState.value.error) _uiState.value = _uiState.value.copy(error = false)
    }
}

/**
 * First-launch connect screen (PRD 11.1): Arena key entry with paste and
 * visibility controls, one primary action, local-only disclosure copy.
 * No login, account or subscription — the key itself is the credential.
 */
@Composable
fun OnboardingScreen(
    onConnected: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val tick = rememberTickHaptic()

    var key by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AnoxSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(AnoxSpacing.xxxl))
        AnoxMark(size = 48.dp, color = palette.inkPrimary, contentDescription = "Anox")
        Spacer(Modifier.height(AnoxSpacing.sm))
        AnoxWordmark(color = palette.inkPrimary, fontSize = AnoxTypography.titleMedium.fontSize)
        Spacer(Modifier.height(AnoxSpacing.xxl))

        Text(
            text = stringResource(R.string.onboarding_title),
            style = AnoxTypography.headlineSmall,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AnoxSpacing.xs))
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = AnoxTypography.labelMedium,
            color = palette.inkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AnoxSpacing.xl))

        AnoxTextField(
            value = key,
            onValueChange = {
                key = it
                viewModel.clearError()
            },
            placeholder = stringResource(R.string.onboarding_key_hint),
            enabled = !state.saving,
            singleLine = true,
            visualTransformation = if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                autoCorrect = false,
            ),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldAction(
                        icon = R.drawable.ic_clipboard,
                        description = stringResource(R.string.onboarding_paste),
                        onClick = {
                            tick()
                            clipboard.getText()?.text?.let { pasted ->
                                key = pasted.trim()
                                viewModel.clearError()
                            }
                        },
                    )
                    FieldAction(
                        icon = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                        description = stringResource(
                            if (visible) R.string.onboarding_hide_key else R.string.onboarding_show_key,
                        ),
                        onClick = {
                            tick()
                            visible = !visible
                        },
                    )
                }
            },
            contentDescription = stringResource(R.string.onboarding_key_hint),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            fieldModifier = Modifier.testTag("onboarding_key"),
        )

        if (state.error) {
            Spacer(Modifier.height(AnoxSpacing.xs))
            Text(
                text = stringResource(R.string.onboarding_key_required),
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(AnoxSpacing.lg))
        AnoxBlockButton(
            text = stringResource(R.string.onboarding_connect),
            onClick = {
                tick()
                viewModel.connect(key, onConnected)
            },
            enabled = !state.saving,
            loading = state.saving,
        )
        Spacer(Modifier.height(AnoxSpacing.xs))
        AnoxTextButton(
            text = stringResource(R.string.onboarding_get_key),
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://platform.arena.ai/dashboard/keys")),
                    )
                }
            },
        )

        Spacer(Modifier.height(AnoxSpacing.xl))
        Text(
            text = stringResource(R.string.onboarding_disclosure),
            style = AnoxTypography.labelSmall,
            color = palette.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(AnoxSpacing.xxl))
    }
}

@Composable
private fun FieldAction(
    icon: Int,
    description: String,
    onClick: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(AnoxShape.radiusXs))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnoxIcon(icon, size = 18.dp, tint = palette.inkSecondary, contentDescription = description)
    }
}
