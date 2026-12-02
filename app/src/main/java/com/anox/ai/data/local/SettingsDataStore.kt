package com.anox.ai.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Non-sensitive settings backed by Preferences DataStore (PRD 17/18).
 * Dark is the default theme mode; selections persist across restarts.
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

    /**
     * First-launch flag: false until onboarding completes. Returning users
     * skip the animated splash and the connect screen (PRD 8.4).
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
        private val KEY_ONBOARDED = booleanPreferencesKey("onboarding_complete")
        const val MIN_TEXT_SCALE = 0.85f
        const val MAX_TEXT_SCALE = 1.4f
    }
}
