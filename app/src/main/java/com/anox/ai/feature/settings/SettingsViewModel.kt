package com.anox.ai.feature.settings

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice
import com.anox.ai.data.local.SettingsDataStore
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.EnglishDifficulty
import com.anox.ai.domain.model.ExplanationLanguage
import com.anox.ai.domain.model.ThemeMode
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.SettingsRepository
import com.anox.ai.feature.chat.ChatEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Settings presentation (PRD 11, requirements §3/§18): theme / text size /
 * haptics, learning options, search behaviour, masked key status, data
 * actions (clear history via the real engine in M2).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    settingsDataStore: SettingsDataStore,
    private val apiKeyRepository: ApiKeyRepository,
    private val chatEngine: ChatEngine,
    application: android.app.Application,
) : AndroidViewModel(application) {

    val settings: StateFlow<AnoxSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnoxSettings())

    /** True once an Arena credential has been provisioned (requirements §3). */
    val hasKey: StateFlow<Boolean> = apiKeyRepository.hasKeyFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _keyLabel = MutableStateFlow<String?>(null)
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

    fun setExplanationLanguage(language: ExplanationLanguage) {
        viewModelScope.launch { settingsRepository.setExplanationLanguage(language) }
    }

    fun setEnglishDifficulty(difficulty: EnglishDifficulty) {
        viewModelScope.launch { settingsRepository.setEnglishDifficulty(difficulty) }
    }

    fun setSearchBehavior(behavior: SearchBehavior) {
        viewModelScope.launch { settingsRepository.setSearchBehavior(behavior) }
    }

    fun setTtsVoice(voice: TtsVoice) {
        viewModelScope.launch { settingsRepository.setTtsVoice(voice) }
    }

    fun setTtsSpeed(speed: TtsSpeed) {
        viewModelScope.launch { settingsRepository.setTtsSpeed(speed) }
    }

    fun clearHistory(onDone: () -> Unit) {
        chatEngine.clearAll()
        onDone()
    }

    /**
     * Exports all conversations as a plain-text file via a share intent
     * (requirements §9 Data). Returns true if the share was launched.
     */
    fun exportConversations(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val conversations = chatEngine.state.value.conversations
                val sb = StringBuilder("Anox — Conversation Export\n")
                sb.append("=".repeat(40)).append("\n\n")
                if (conversations.isEmpty()) {
                    sb.append("No conversations to export.\n")
                } else {
                    for (conv in conversations) {
                        sb.append("Conversation: ").append(conv.title).append("\n")
                        sb.append("-".repeat(40)).append("\n")
                        val msgs = chatEngine.state.value.messages[conv.id].orEmpty()
                        for (msg in msgs) {
                            sb.append("[").append(if (msg.role == com.anox.ai.feature.chat.ChatRole.USER) "You" else "Anox")
                                .append("] ").append(msg.content).append("\n\n")
                        }
                        sb.append("\n")
                    }
                }
                val text = sb.toString()
                val context = getApplication<android.app.Application>()
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                }
                runCatching {
                    context.startActivity(
                        android.content.Intent.createChooser(intent, "Export conversations"),
                    )
                }
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    companion object {
        /** Text-size steps offered in the picker (PRD 11.2). */
        val TEXT_SCALES = listOf(0.85f, 1.0f, 1.1f, 1.25f, 1.4f)
    }
}
