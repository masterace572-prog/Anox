package com.anox.ai.core.connectivity

import kotlinx.coroutines.flow.Flow

/**
 * Connectivity source consumed by UI state holders (M1.1).
 *
 * Extracted as an interface so the onboarding→chat transition can be
 * regression-tested on the JVM with a fake, while [ConnectivityObserver]
 * remains the production implementation.
 */
interface ConnectivityMonitor {
    /** Emits true while the device has a validated internet path. */
    val isOnline: Flow<Boolean>
}
