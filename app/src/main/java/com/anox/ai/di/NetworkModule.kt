package com.anox.ai.di

import com.anox.ai.core.network.ApiKeyProvider
import com.anox.ai.core.network.ArenaClient
import com.anox.ai.core.network.ArenaEndpoints
import com.anox.ai.core.network.ArenaJson
import com.anox.ai.core.network.DefaultArenaClient
import com.anox.ai.core.security.ApiKeyStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

/**
 * Arena networking bindings (PRD 5).
 *
 * Single shared OkHttp client with conservative timeouts:
 * - connect 15s (transport failures surface quickly),
 * - read 120s (streaming gaps while the router prepares a response),
 * - write 30s (request bodies are small).
 * Call-level timeout is intentionally unbounded so long generations are not
 * cut off. Certificate validation is never customized (PRD 20).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    abstract fun bindApiKeyProvider(apiKeyStore: ApiKeyStore): ApiKeyProvider

    companion object {

        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        @Provides
        @Singleton
        fun provideJson(): Json = ArenaJson.default

        @Provides
        @Singleton
        fun provideArenaClient(
            okHttpClient: OkHttpClient,
            json: Json,
            apiKeyProvider: ApiKeyProvider,
        ): ArenaClient = DefaultArenaClient(
            okHttpClient = okHttpClient,
            json = json,
            baseUrl = ArenaEndpoints.BASE_URL,
            apiKeyProvider = apiKeyProvider,
        )
    }
}
