package com.anox.ai.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import com.anox.ai.data.local.SettingsDataStore
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.feature.onboarding.OnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * M1.1 regression: the onboarding → chat transition must accept a dummy
 * key, persist it locally and fire the navigation callback — no network.
 */
class OnboardingViewModelTest {

    private class FakeApiKeyRepository : ApiKeyRepository {
        var saved: String? = null
        var saveCalls = 0
        override suspend fun hasKey(): Boolean = saved != null
        override fun hasKeyFlow(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(saved != null)
        override suspend fun validateKey(plainKey: String): com.anox.ai.domain.repository.ValidationResult =
            com.anox.ai.domain.repository.ValidationResult.Valid
        override suspend fun saveKey(plainKey: String) {
            saveCalls++
            saved = plainKey
        }
        override suspend fun readKey(): String? = saved
        override suspend fun clearKey() {
            saved = null
        }
        override suspend fun maskedKey(): String? = saved?.let { "••••${it.takeLast(4)}" }
    }

    private class FakePreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(preferencesOf())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `connect with dummy key persists key, completes onboarding, navigates`() = runTest {
        val dataStore = SettingsDataStore(FakePreferencesDataStore())
        val repository = FakeApiKeyRepository()
        var navigated = 0
        val viewModel = OnboardingViewModel(repository, dataStore)

        viewModel.connect("anox-test-key") { navigated++ }
        advanceUntilIdle()

        assertEquals("anox-test-key", repository.saved)
        assertEquals(1, repository.saveCalls)
        assertTrue(dataStore.onboardingComplete.first())
        assertEquals(1, navigated)
        assertFalse(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.saving)
    }

    @Test
    fun `connect with blank key fails locally without saving or navigating`() = runTest {
        val dataStore = SettingsDataStore(FakePreferencesDataStore())
        val repository = FakeApiKeyRepository()
        var navigated = 0
        val viewModel = OnboardingViewModel(repository, dataStore)

        viewModel.connect("   ") { navigated++ }
        advanceUntilIdle()

        assertEquals(null, repository.saved)
        assertEquals(0, navigated)
        assertTrue(viewModel.uiState.value.error)
        assertFalse(dataStore.onboardingComplete.first())
    }

    @Test
    fun `init reports whether a key already exists`() = runTest {
        val dataStore = SettingsDataStore(FakePreferencesDataStore())
        val repository = FakeApiKeyRepository()

        val fresh = OnboardingViewModel(repository, dataStore)
        advanceUntilIdle()
        assertFalse(fresh.uiState.value.hasExistingKey)

        repository.saved = "anox-test-key"
        val returning = OnboardingViewModel(repository, dataStore)
        advanceUntilIdle()
        assertTrue(returning.uiState.value.hasExistingKey)
    }
}
