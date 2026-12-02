package com.anox.ai.di

import com.anox.ai.data.repository.ApiKeyRepositoryImpl
import com.anox.ai.data.repository.ChatRepositoryImpl
import com.anox.ai.data.repository.SettingsRepositoryImpl
import com.anox.ai.domain.repository.ApiKeyRepository
import com.anox.ai.domain.repository.ChatRepository
import com.anox.ai.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Repository abstraction bindings (PRD 21: repository-based data flow). */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindApiKeyRepository(impl: ApiKeyRepositoryImpl): ApiKeyRepository
}
