package com.anox.ai.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anox.ai.core.search.SearchCredentialProvider
import com.anox.ai.core.search.SearchProvider
import com.anox.ai.data.local.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SearchConfigUiState(
    val saving: Boolean = false,
    val error: Boolean = false,
    val saved: Boolean = false,
    val configured: Boolean = false,
)

/**
 * Search credential provisioning (requirements §3, §9, §13).
 *
 * Lets the owner add / remove a Brave Search token. The token is stored
 * encrypted in the Keystore-backed [SearchCredentialStore] and is never
 * logged or embedded in the APK.
 */
@HiltViewModel
class SearchConfigViewModel @Inject constructor(
    private val credentialProvider: SearchCredentialProvider,
    private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchConfigUiState())
    val uiState: StateFlow<SearchConfigUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { refreshConfigured() }
    }

    fun refreshConfigured() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(configured = credentialProvider.hasKey())
        }
    }

    fun saveToken(token: String, onDone: () -> Unit) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = SearchConfigUiState(error = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(saving = true, error = false)
            (credentialProvider as com.anox.ai.core.search.SearchCredentialStore).save(trimmed)
            settingsDataStore.setSearchAvailable(true)
            _uiState.value = _uiState.value.copy(saving = false, configured = true, saved = true)
            onDone()
        }
    }

    fun removeToken(onDone: () -> Unit) {
        viewModelScope.launch {
            (credentialProvider as com.anox.ai.core.search.SearchCredentialStore).clear()
            settingsDataStore.setSearchAvailable(false)
            _uiState.value = _uiState.value.copy(configured = false)
            onDone()
        }
    }

    fun reset() {
        _uiState.value = _uiState.value.copy(error = false, saved = false)
    }
}
