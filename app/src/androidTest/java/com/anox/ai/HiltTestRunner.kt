package com.anox.ai

import android.app.Application
import android.content.Context
import dagger.hilt.android.testing.HiltTestApplication
import androidx.test.runner.AndroidJUnitRunner

/**
 * Test runner that substitutes [HiltTestApplication] for the production
 * [com.anox.ai.AnoxApplication] (@HiltAndroidApp). Hilt instrumentation
 * tests cannot use a real @HiltAndroidApp application — they require the
 * generated Hilt test application so the test component is built correctly.
 */
class HiltTestRunner : AndroidJUnitRunner() {

    override fun newApplication(
        cl: ClassLoader,
        name: String,
        context: Context,
    ): Application {
        return super.newApplication(cl, HiltTestApplication::class.java.name, context)
    }
}
