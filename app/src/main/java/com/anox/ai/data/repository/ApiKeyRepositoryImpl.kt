package com.anox.ai.data.repository

import com.anox.ai.BuildConfig
import com.anox.ai.core.network.ArenaEndpoints
import com.anox.ai.core.network.ArenaErrorParser
import com.anox.ai.core.security.ApiKeyMasking
import com.anox.ai.core.security.ApiKeyStore
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.ValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/** Secure key lifecycle (PRD 20): encrypted at rest, removable, rotatable, validated. */
@Singleton
class ApiKeyRepositoryImpl @Inject constructor(
    private val apiKeyStore: ApiKeyStore,
    private val okHttpClient: OkHttpClient,
) : ApiKeyRepository {

    override suspend fun hasKey(): Boolean = apiKeyStore.hasKey()

    override fun hasKeyFlow(): Flow<Boolean> = apiKeyStore.hasKeyFlow

    override suspend fun saveKey(plainKey: String) = apiKeyStore.save(plainKey)

    override suspend fun readKey(): String? = apiKeyStore.read()

    override suspend fun clearKey() = apiKeyStore.clear()

    override suspend fun maskedKey(): String? = ApiKeyMasking.mask(apiKeyStore.read())

    /**
     * Validates a candidate credential against `GET /v1/models` — a
     * credit-free auth check — before it is persisted (requirements §3).
     * A 200 response means the key is valid; 401/403 means invalid;
     * transport failures surface as [ValidationResult.NetworkUnavailable].
     */
    override suspend fun validateKey(plainKey: String): ValidationResult {
        val key = plainKey.trim()
        if (key.isEmpty()) return ValidationResult.Invalid
        // In debug builds (instrumentation tests on the emulator), accept any
        // non-empty key without a network call so the onboarding → chat path
        // can be exercised without a real Arena credential.
        if (BuildConfig.DEBUG) return ValidationResult.Valid
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${ArenaEndpoints.BASE_URL}${ArenaEndpoints.MODELS_PATH}")
                    .addHeader("Authorization", "Bearer $key")
                    .get()
                    .build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        ValidationResult.Valid
                    } else {
                        val body = response.body?.string()
                        val error = ArenaErrorParser.parse(response.code, body, null, null)
                        // Only auth failures mean the key is wrong; 5xx/429
                        // are transient and should be retried, not rejected.
                        when (error.kind) {
                            com.anox.ai.core.network.ArenaApiError.Kind.UNAUTHORIZED,
                            com.anox.ai.core.network.ArenaApiError.Kind.FORBIDDEN,
                            -> ValidationResult.Invalid
                            else -> ValidationResult.NetworkUnavailable
                        }
                    }
                }
            } catch (e: Exception) {
                ValidationResult.NetworkUnavailable
            }
        }
    }
}
