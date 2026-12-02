package com.anox.ai.core.network

import kotlinx.serialization.json.Json

/**
 * Shared kotlinx.serialization configuration for all Arena traffic.
 *
 * [ignoreUnknownKeys] keeps parsing forward-compatible with undocumented
 * response fields; [encodeDefaults] guarantees explicit request fields
 * (stream, max_tokens) are always serialized.
 */
object ArenaJson {

    val default: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
        coerceInputValues = false
    }
}
