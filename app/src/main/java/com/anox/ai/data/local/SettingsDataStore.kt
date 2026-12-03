package com.anox.ai.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.tts.TtsSpeed
import com.anox.ai.core.tts.TtsVoice
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.EnglishDifficulty
import com.anox.ai.domain.model.ExplanationLanguage
import com.anox.ai.domain.model.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Non-sensitive settings backed by Preferences DataStore (PRD 17/18,
 * requirements §18). Dark is the default theme mode; all selections persist
 * across restarts.
 */
@Singleton
class SettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val settings: Flow<AnoxSettings> = dataStore.data.map { prefs ->
        AnoxSettings(
            themeMode = prefs[KEY_THEME_MODE]?.let { stored ->
                ThemeMode.entries.firstOrNull { it.name == stored }
            } ?: ThemeMode.DARK,
            textScale = prefs[KEY_TEXT_SCALE] ?: 1.0f,
            hapticsEnabled = prefs[KEY_HAPTICS] ?: true,
            explanationLanguage = prefs[KEY_EXPLANATION_LANG]?.let { stored ->
                ExplanationLanguage.entries.firstOrNull { it.name == stored }
            } ?: ExplanationLanguage.ENGLISH,
            englishDifficulty = prefs[KEY_ENGLISH_DIFFICULTY]?.let { stored ->
                EnglishDifficulty.entries.firstOrNull { it.name == stored }
            } ?: EnglishDifficulty.INTERMEDIATE,
            searchBehavior = prefs[KEY_SEARCH_BEHAVIOR]?.let { stored ->
                SearchBehavior.entries.firstOrNull { it.name == stored }
            } ?: SearchBehavior.AUTO,
            searchAvailable = prefs[KEY_SEARCH_AVAILABLE] ?: false,
            ttsVoice = prefs[KEY_TTS_VOICE]?.let { stored ->
                TtsVoice.entries.firstOrNull { it.name == stored }
            } ?: TtsVoice.AUTO,
            ttsSpeed = prefs[KEY_TTS_SPEED]?.let { stored ->
                TtsSpeed.entries.firstOrNull { it.name == stored }
            } ?: TtsSpeed.NORMAL,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setTextScale(scale: Float) {
        dataStore.edit { it[KEY_TEXT_SCALE] = scale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_HAPTICS] = enabled }
    }

    suspend fun setExplanationLanguage(language: ExplanationLanguage) {
        dataStore.edit { it[KEY_EXPLANATION_LANG] = language.name }
    }

    suspend fun setEnglishDifficulty(difficulty: EnglishDifficulty) {
        dataStore.edit { it[KEY_ENGLISH_DIFFICULTY] = difficulty.name }
    }

    suspend fun setSearchBehavior(behavior: SearchBehavior) {
        dataStore.edit { it[KEY_SEARCH_BEHAVIOR] = behavior.name }
    }

    suspend fun setSearchAvailable(available: Boolean) {
        dataStore.edit { it[KEY_SEARCH_AVAILABLE] = available }
    }

    suspend fun setTtsVoice(voice: TtsVoice) {
        dataStore.edit { it[KEY_TTS_VOICE] = voice.name }
    }

    suspend fun setTtsSpeed(speed: TtsSpeed) {
        dataStore.edit { it[KEY_TTS_SPEED] = speed.name }
    }

    /**
     * First-launch flag: false until onboarding completes. Returning users
     * skip the animated splash and the connect screen (PRD 8.4, requirements §3).
     */
    val onboardingComplete: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDED] ?: false
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[KEY_ONBOARDED] = complete }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TEXT_SCALE = floatPreferencesKey("text_scale")
        private val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
        private val KEY_EXPLANATION_LANG = stringPreferencesKey("explanation_language")
        private val KEY_ENGLISH_DIFFICULTY = stringPreferencesKey("english_difficulty")
        private val KEY_SEARCH_BEHAVIOR = stringPreferencesKey("search_behavior")
        private val KEY_SEARCH_AVAILABLE = booleanPreferencesKey("search_available")
        private val KEY_TTS_VOICE = stringPreferencesKey("tts_voice")
        private val KEY_TTS_SPEED = stringPreferencesKey("tts_speed")
        private val KEY_ONBOARDED = booleanPreferencesKey("onboarding_complete")
        const val MIN_TEXT_SCALE = 0.85f
        const val MAX_TEXT_SCALE = 1.4f
    }
}
