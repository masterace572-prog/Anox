package com.anox.ai.di

import com.anox.ai.core.documents.ContentResolverFileReader
import com.anox.ai.core.documents.FileContentReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds the production [FileContentReader] to its ContentResolver-backed
 * implementation. Kept separate from [ChatEngineModule] so the debug build
 * can exclude the engine module without losing this binding.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DocumentsModule {

    @Binds
    @Singleton
    abstract fun bindFileContentReader(impl: ContentResolverFileReader): FileContentReader
}
