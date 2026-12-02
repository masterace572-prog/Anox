package com.anox.ai.core.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Live internet connectivity (PRD 10 offline state, PRD 11 errors).
 *
 * Emits `false` the moment the default network is lost and `true` when it
 * returns — the chat screen shows the offline banner inline instead of a
 * full-screen error (PRD 11.8).
 */
@Singleton
class ConnectivityObserver @Inject constructor(
    @ApplicationContext private val context: Context,
) : ConnectivityMonitor {

    override val isOnline: Flow<Boolean> = callbackFlow {
        com.anox.ai.core.debug.CrashReporter.note("connectivity.collect.start")
        val manager = context.getSystemService(ConnectivityManager::class.java)

        // A connectivity monitor must never crash the UI: any SecurityException
        // (missing ACCESS_NETWORK_STATE on odd builds) or service failure
        // degrades to "assume online" so the chat stays usable (M1.1).
        fun currentOnline(): Boolean = runCatching {
            val network = manager?.activeNetwork ?: return@runCatching false
            val caps = manager.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(currentOnline())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                )
            }
        }

        trySend(currentOnline())
        if (manager != null) {
            runCatching { manager.registerDefaultNetworkCallback(callback) }
        }
        awaitClose {
            if (manager != null) {
                runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }
    }
}
