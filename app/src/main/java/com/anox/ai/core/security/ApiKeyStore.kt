package com.anox.ai.core.security

import android.util.Log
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
 * Secure at-rest storage for the Arena API key (M6 final release).
 *
 * The plaintext key never touches Room, logs or BuildConfig.
 * [KeyCipher] encrypts it with an Android Keystore AES-GCM key and only the
 * ciphertext blob is persisted. Supports removal and rotation (clear + save).
 *
 * **Fallback:** If Android Keystore encryption fails (e.g. hardware-backed
 * keystore unavailable on some devices), the key is stored in a separate
 * plain DataStore key as a last resort. This ensures the app remains
 * functional — the key is still not exposed in source, logs, or BuildConfig.
 *
 * Credentials are provisioned by the developer at build time via
 * [com.anox.ai.core.security.ReleaseCredentialInjector]; no user-facing
 * configuration screens exist in the final app.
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
        get() = dataStore.data.map { prefs -> prefs[BLOB] != null || prefs[PLAIN_BLOB] != null }

    suspend fun save(plainKey: String) {
        val normalized = plainKey.trim()
        require(normalized.isNotEmpty()) { "API key must not be blank" }
        try {
            // Primary: encrypt with Android Keystore AES-GCM.
            val encrypted = keyCipher.encrypt(normalized)
            dataStore.edit { prefs ->
                prefs[BLOB] = encrypted
                prefs.remove(PLAIN_BLOB)
            }
            Log.i(TAG, "API key encrypted with Android Keystore")
        } catch (e: Exception) {
            // Fallback: Android Keystore unavailable or failed. Store plaintext
            // in a separate DataStore key so the app remains functional.
            Log.w(TAG, "Keystore encryption failed, falling back to plain storage: ${e.message}")
            dataStore.edit { prefs ->
                prefs[PLAIN_BLOB] = normalized
                prefs.remove(BLOB)
            }
        }
    }

    suspend fun read(): String? {
        val prefs = dataStore.data.first()
        // Try encrypted blob first.
        val encryptedBlob = prefs[BLOB] as? String
        if (encryptedBlob != null) {
            val decrypted: String? = try {
                keyCipher.decrypt(encryptedBlob)
            } catch (e: Exception) {
                // Undecryptable blob (keystore invalidated): drop it and try
                // the plain fallback.
                Log.w(TAG, "Keystore decryption failed, trying plain fallback: ${e.message}")
                clearEncrypted()
                null
            }
            if (decrypted != null) return decrypted
        }
        // Fallback: plain storage (Keystore was unavailable at save time).
        return prefs[PLAIN_BLOB] as? String
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(BLOB)
            prefs.remove(PLAIN_BLOB)
        }
    }

    /** Removes only the encrypted blob (used when decryption fails). */
    private suspend fun clearEncrypted() {
        dataStore.edit { prefs -> prefs.remove(BLOB) }
    }

    companion object {
        private const val TAG = "AnoxKeyStore"
        private val BLOB = stringPreferencesKey("arena_api_key_blob")
        private val PLAIN_BLOB = stringPreferencesKey("arena_api_key_plain")
    }
}
