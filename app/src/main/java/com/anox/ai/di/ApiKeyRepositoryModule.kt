package com.anox.ai.di

import com.anox.ai.data.repository.ApiKeyRepositoryImpl
import com.anox.ai.domain.repository.ApiKeyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Arena credential repository binding.
 *
 * Kept in its own module so instrumentation tests can uninstall it via
 * [dagger.hilt.android.testing.UninstallModules] and substitute a test
 * implementation without disturbing the other repository bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ApiKeyRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindApiKeyRepository(impl: ApiKeyRepositoryImpl): ApiKeyRepository
}
