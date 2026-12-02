package com.anox.ai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point.
 *
 * All application-wide wiring (Hilt, WorkManager-free startup) happens here.
 * Anox intentionally starts no background services and performs no network I/O
 * at startup: returning users reach their last conversation immediately.
 */
@HiltAndroidApp
class AnoxApplication : Application()
