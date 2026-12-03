package com.anox.ai.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anox.ai.core.network.ApiKeyProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Secure at-rest storage for the user's Arena API key (PRD 20).
 *
 * The plaintext key never touches Room, DataStore values, logs or BuildConfig:
 * [KeyCipher] encrypts it with an Android Keystore AES-GCM key and only the
 * ciphertext blob is persisted. Supports removal and rotation (clear + save).
 */
@Singleton
class ApiKeyStore @Inject constructor(
    private val keyCipher: KeyCipher,
    private val dataStore: DataStore<Preferences>,
) : ApiKeyProvider {

    override suspend fun getApiKey(): String? = read()

    suspend fun hasKey(): Boolean = read() != null

    /** Reactive key-presence flow (for UI provisioning state). */
    val hasKeyFlow: kotlinx.coroutines.flow.Flow<Boolean>
        get() = dataStore.data.map { prefs -> prefs[BLOB] != null }

    suspend fun save(plainKey: String) {
        val normalized = plainKey.trim()
        require(normalized.isNotEmpty()) { "API key must not be blank" }
        com.anox.ai.core.debug.CrashReporter.note("keystore.encrypt.begin")
        dataStore.edit { prefs ->
            prefs[BLOB] = keyCipher.encrypt(normalized)
        }
        com.anox.ai.core.debug.CrashReporter.note("keystore.encrypt.done")
    }

    suspend fun read(): String? {
        val blob = dataStore.data.first()[BLOB] ?: return null
        return try {
            keyCipher.decrypt(blob)
        } catch (e: Exception) {
            // Undecryptable blob (e.g. keystore invalidated): drop it rather
            // than crash; the user re-enters the key in settings.
            clear()
            null
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs -> prefs.remove(BLOB) }
    }

    companion object {
        private val BLOB = stringPreferencesKey("arena_api_key_blob")
    }
}
