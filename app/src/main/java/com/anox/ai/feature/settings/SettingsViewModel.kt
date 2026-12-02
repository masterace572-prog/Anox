package com.anox.ai.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anox.ai.data.local.SettingsDataStore
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.ThemeMode
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.SettingsRepository
import com.anox.ai.feature.chat.ChatEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Settings presentation (PRD 11): theme / text size / haptics, masked key
 * status, data actions (clear history via the mock engine in M1).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    settingsDataStore: SettingsDataStore,
    private val apiKeyRepository: ApiKeyRepository,
    private val chatEngine: ChatEngine,
) : ViewModel() {

    val settings: StateFlow<AnoxSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnoxSettings())

    private val _keyLabel = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val keyLabel: StateFlow<String?> = _keyLabel

    init {
        viewModelScope.launch { refreshKeyLabel() }
    }

    fun refreshKeyLabel() {
        viewModelScope.launch {
            _keyLabel.value = apiKeyRepository.maskedKey()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { settingsRepository.setTextScale(scale) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun clearHistory(onDone: () -> Unit) {
        chatEngine.clearAll()
        onDone()
    }

    companion object {
        /** Text-size steps offered in the picker (PRD 11.2). */
        val TEXT_SCALES = listOf(0.85f, 1.0f, 1.1f, 1.25f, 1.4f)
    }
}
