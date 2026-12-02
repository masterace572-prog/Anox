package com.anox.ai.di

import com.anox.ai.core.connectivity.ConnectivityMonitor
import com.anox.ai.core.connectivity.ConnectivityObserver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the connectivity abstraction to the ConnectivityManager observer. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ConnectivityModule {

    @Binds
    @Singleton
    abstract fun bindConnectivityMonitor(impl: ConnectivityObserver): ConnectivityMonitor
}
