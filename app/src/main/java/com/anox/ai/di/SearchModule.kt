package com.anox.ai.di

import com.anox.ai.core.documents.DocumentExtractor
import com.anox.ai.core.search.BraveSearchProvider
import com.anox.ai.core.search.PageFetcher
import com.anox.ai.core.search.SearchCredentialProvider
import com.anox.ai.core.search.SearchCredentialStore
import com.anox.ai.core.search.SearchProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Singleton

/**
 * Web-search and document-extraction wiring (requirements §9/§16).
 *
 * [SearchProvider] is always the Brave Search provider bound to the
 * Keystore-backed [SearchCredentialStore]. It reports `configured = false`
 * until the owner provisions a token through the owner-only flow, so search
 * is disabled until authorized and never pretends to run (requirements §10).
 * No credential is embedded in the APK.
 */
@Module
@InstallIn(SingletonComponent::class)
object SearchModule {

    @Provides
    @Singleton
    fun provideSearchProvider(
        okHttpClient: OkHttpClient,
        json: Json,
        credentialStore: SearchCredentialStore,
    ): SearchProvider = BraveSearchProvider(okHttpClient, json, credentialStore)

    @Provides
    @Singleton
    fun providePageFetcher(okHttpClient: OkHttpClient): PageFetcher = PageFetcher(okHttpClient)

    @Provides
    @Singleton
    fun provideDocumentExtractor(): DocumentExtractor = DocumentExtractor()
}

/** Binds the search-credential interface to its Keystore-backed store. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SearchCredentialModule {

    @Binds
    @Singleton
    abstract fun bindSearchCredentialProvider(
        impl: SearchCredentialStore,
    ): SearchCredentialProvider
}
