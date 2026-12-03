package com.anox.ai.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxBlockButton
import com.anox.ai.core.designsystem.components.AnoxButtonStyle
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxTextField
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.ValidationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ApiKeyUiState(
    val saved: Boolean = false,
    val error: Boolean = false,
    val busy: Boolean = false,
)

@HiltViewModel
class ApiKeyViewModel @Inject constructor(
    private val apiKeyRepository: ApiKeyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ApiKeyUiState())
    val uiState: StateFlow<ApiKeyUiState> = _uiState.asStateFlow()

    fun save(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = ApiKeyUiState(error = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = ApiKeyUiState(busy = true)
            // Validate against Arena before persisting (requirements §3).
            val result = apiKeyRepository.validateKey(trimmed)
            if (result != ValidationResult.Valid) {
                _uiState.value = ApiKeyUiState(error = true)
                return@launch
            }
            apiKeyRepository.saveKey(trimmed)
            _uiState.value = ApiKeyUiState(saved = true)
        }
    }

    fun reset() {
        _uiState.value = ApiKeyUiState()
    }
}

/**
 * Arena API key screen (PRD 11.1 / 8): secure input with paste and
 * visibility controls, save confirmation, masked preview of the stored
 * key. The value never leaves the device except to Arena itself (M2).
 */
@Composable
fun ApiKeyScreen(
    onBack: () -> Unit,
    viewModel: ApiKeyViewModel = hiltViewModel(),
) {
    val palette = LocalAnoxPalette.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val tick = rememberTickHaptic()
    val scope = rememberCoroutineScope()

    var key by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        SettingsHeader(title = stringResource(R.string.key_screen_title), onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AnoxSpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
            )
            Spacer(Modifier.height(AnoxSpacing.lg))

            AnoxTextField(
                value = key,
                onValueChange = {
                    key = it
                    if (state.error || state.saved) viewModel.reset()
                },
                placeholder = stringResource(R.string.onboarding_key_hint),
                singleLine = true,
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
                                    key = it.trim()
                                    viewModel.reset()
                                }
                            },
                        )
                        IconAction(
                            icon = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                            description = stringResource(
                                if (visible) {
                                    R.string.onboarding_hide_key
                                } else {
                                    R.string.onboarding_show_key
                                },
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
                        text = stringResource(R.string.key_invalid),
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
                            text = stringResource(R.string.key_saved),
                            style = AnoxTypography.labelMedium,
                            color = palette.inkPrimary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(AnoxSpacing.lg))
            AnoxBlockButton(
                text = stringResource(R.string.key_save),
                onClick = {
                    tick()
                    viewModel.save(key)
                },
                loading = state.busy,
            )
            Spacer(Modifier.height(AnoxSpacing.xs))
            AnoxBlockButton(
                text = stringResource(R.string.settings_cancel),
                onClick = onBack,
                style = AnoxButtonStyle.Outline,
            )

            Spacer(Modifier.height(AnoxSpacing.xl))
            Text(
                text = stringResource(R.string.onboarding_disclosure),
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
