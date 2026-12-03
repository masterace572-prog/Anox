package com.anox.ai.core.search

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anox.ai.core.security.KeyCipher
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/** Supplies the owner-provisioned search-provider token (never logged). */
fun interface SearchCredentialProvider {
    val hasKey: Boolean
    suspend fun getToken(): String?
}

/**
 * Secure at-rest storage for the search-provider credential (requirements §9
 * / §20). Mirrors [com.anox.ai.core.security.ApiKeyStore]: AES-GCM via the
 * Android Keystore, ciphertext only in DataStore. The token is a *separate*
 * credential from the Arena key and is never embedded in the APK.
 */
@Singleton
class SearchCredentialStore @Inject constructor(
    private val keyCipher: KeyCipher,
    private val dataStore: DataStore<Preferences>,
) : SearchCredentialProvider {

    override val hasKey: Boolean
        get() = runCatching { read() != null }.getOrDefault(false)

    override suspend fun getToken(): String? = read()

    suspend fun save(plainToken: String) {
        val normalized = plainToken.trim()
        require(normalized.isNotEmpty()) { "Search token must not be blank" }
        dataStore.edit { prefs -> prefs[BLOB] = keyCipher.encrypt(normalized) }
    }

    private suspend fun read(): String? {
        val blob = dataStore.data.first()[BLOB] ?: return null
        return try {
            keyCipher.decrypt(blob)
        } catch (e: Exception) {
            clear()
            null
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs -> prefs.remove(BLOB) }
    }

    companion object {
        private val BLOB = stringPreferencesKey("search_provider_token_blob")
    }
}
