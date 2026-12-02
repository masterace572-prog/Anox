package com.anox.ai.core.security

/**
 * Presentation helpers for the API key (PRD 8: never show the complete key
 * after setup; PRD 17: masked key in settings).
 *
 * Pure Kotlin — unit-testable without Android.
 */
object ApiKeyMasking {

    /**
     * Returns a masked representation: keeps at most the last four characters
     * for identification and replaces everything else with bullets.
     * Short keys are fully masked.
     */
    fun mask(key: String?): String {
        if (key.isNullOrBlank()) return ""
        val trimmed = key.trim()
        if (trimmed.length <= 8) return "•".repeat(trimmed.length)
        val visible = trimmed.takeLast(4)
        return "•".repeat(8) + visible
    }

    /** Stable, non-reversible fingerprint for "key present" indicators. */
    fun fingerprint(key: String?): String? {
        if (key.isNullOrBlank()) return null
        var hash = 0
        for (char in key.trim()) {
            hash = 31 * hash + char.code
        }
        return "%08x".format(hash)
    }
}
