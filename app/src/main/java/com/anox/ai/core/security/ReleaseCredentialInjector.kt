package com.anox.ai.core.security

import com.anox.ai.core.search.SearchCredentialStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * Developer credential provisioning (M6 final release).
 *
 * On first launch after installation, this injector reads the XOR-obfuscated
 * Arena and Tavily credentials generated at build time by the
 * `generateReleaseCredentials` Gradle task, de-obfuscates them, and stores
 * them in the app's secure storage (Android Keystore via [ApiKeyStore] and
 * [SearchCredentialStore]).
 *
 * No user-facing configuration screens exist. The developer provides
 * credentials via `app/credentials.properties` (gitignored) before building
 * the release APK, or via GitHub Actions Secrets for CI builds.
 *
 * **Security note:** Obfuscation and signing reduce casual extraction but
 * do NOT make credentials embedded in an APK impossible to extract. This
 * mechanism is appropriate for a private two-person deployment where the
 * APK is distributed directly by the developer. For truly secure
 * configuration-free deployment, a gateway would be required.
 *
 * Credentials are only provisioned if they are not already stored — existing
 * conversations and credentials are never overwritten.
 *
 * Provisioning is **synchronous** ([runBlocking]) so credentials are ready
 * before the user can send the first message — no race condition where the
 * API key is still null when a chat request fires.
 */
@Singleton
class ReleaseCredentialInjector @Inject constructor(
    private val apiKeyStore: ApiKeyStore,
    private val searchCredentialStore: SearchCredentialStore,
) {

    private val provisioned = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * Provisions developer-provided credentials synchronously on first launch.
     * Safe to call multiple times — only provisions once per process.
     * Blocks until done so the API key is available before the first message.
     */
    fun provisionIfNeeded() {
        if (provisioned.getAndSet(true)) return
        runBlocking {
            try {
                // Only provision if not already stored (preserves existing
                // credentials and conversations across updates).
                if (!apiKeyStore.hasKey()) {
                    val arenaKey = deobfuscate(ReleaseCredentials.ARENA_KEY_OBFUSCATED)
                    if (arenaKey.isNotEmpty()) {
                        apiKeyStore.save(arenaKey)
                    }
                }
                if (!searchCredentialStore.hasKey()) {
                    val tavilyKey = deobfuscate(ReleaseCredentials.TAVILY_KEY_OBFUSCATED)
                    if (tavilyKey.isNotEmpty()) {
                        searchCredentialStore.save(tavilyKey)
                    }
                }
            } catch (e: Exception) {
                // Never crash the app on credential provisioning failure.
                // The user can still use the app; AI/search will report
                // unavailability with appropriate error messages.
            }
        }
    }

    /**
     * Returns true if an Arena API key is available (provisioned and stored).
     * Used by the UI to show a visible error banner when credentials are
     * missing rather than silently failing.
     */
    fun isArenaKeyAvailable(): Boolean = runBlocking { apiKeyStore.hasKey() }

    private fun deobfuscate(obfuscated: String): String {
        if (obfuscated.isEmpty()) return ""
        val bytes = obfuscated.split(",").map { it.toInt() }
            .map { (it xor OBF_KEY and 0xFF).toByte() }
            .toByteArray()
        return String(bytes, Charsets.UTF_8)
    }

    companion object {
        /** Must match the XOR key in build.gradle.kts generateReleaseCredentials.
         * 0x5A ^ 0x3F = 0x65 (101). */
        private val OBF_KEY: Int = 0x65
    }
}
