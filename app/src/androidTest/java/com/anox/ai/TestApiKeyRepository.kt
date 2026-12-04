package com.anox.ai

import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.ValidationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

/**
 * Test-only [ApiKeyRepository] that accepts any non-empty key without a
 * network call, so the onboarding → chat UI path can be exercised on the
 * emulator without a real Arena credential.
 *
 * Wired into instrumentation tests via `@BindValue` + `@UninstallModules`
 * (not `@TestInstallIn`) so the test binding never leaks into the debug
 * Hilt compilation.
 */
class TestApiKeyRepository @Inject constructor() : ApiKeyRepository {

    private val _hasKey = MutableStateFlow(false)
    private var storedKey: String? = null

    override suspend fun hasKey(): Boolean = _hasKey.value

    override fun hasKeyFlow(): Flow<Boolean> = _hasKey

    override suspend fun saveKey(plainKey: String) {
        storedKey = plainKey
        _hasKey.value = true
    }

    override suspend fun readKey(): String? = storedKey

    override suspend fun clearKey() {
        storedKey = null
        _hasKey.value = false
    }

    override suspend fun maskedKey(): String? {
        val key = storedKey ?: return null
        return if (key.length <= 4) "****"
        else "${key.take(2)}…${key.takeLast(2)}"
    }

    override suspend fun validateKey(plainKey: String): ValidationResult =
        if (plainKey.isNotBlank()) ValidationResult.Valid else ValidationResult.Invalid
}
