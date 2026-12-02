package com.anox.ai.data.repository

import com.anox.ai.data.local.SettingsDataStore
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.ThemeMode
import com.anox.ai.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : SettingsRepository {

    override val settings: Flow<AnoxSettings> = settingsDataStore.settings

    override suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)

    override suspend fun setTextScale(scale: Float) = settingsDataStore.setTextScale(scale)

    override suspend fun setHapticsEnabled(enabled: Boolean) =
        settingsDataStore.setHapticsEnabled(enabled)
}
