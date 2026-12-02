package com.anox.ai.data.repository

import com.anox.ai.core.security.ApiKeyMasking
import com.anox.ai.core.security.ApiKeyStore
import com.anox.ai.domain.repository.ApiKeyRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Secure key lifecycle (PRD 20): encrypted at rest, removable, rotatable. */
@Singleton
class ApiKeyRepositoryImpl @Inject constructor(
    private val apiKeyStore: ApiKeyStore,
) : ApiKeyRepository {

    override suspend fun hasKey(): Boolean = apiKeyStore.hasKey()

    override suspend fun saveKey(plainKey: String) = apiKeyStore.save(plainKey)

    override suspend fun readKey(): String? = apiKeyStore.read()

    override suspend fun clearKey() = apiKeyStore.clear()

    override suspend fun maskedKey(): String? = ApiKeyMasking.mask(apiKeyStore.read())
}
