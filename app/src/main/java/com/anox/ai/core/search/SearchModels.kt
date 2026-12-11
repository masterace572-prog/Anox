package com.anox.ai.core.search

import kotlinx.serialization.Serializable

/**
 * Web-search configuration and behavior (requirements §9/§10).
 *
 * Three user-selectable behaviors:
 * - [AUTO]: decide whether current external information is needed.
 * - [SEARCH]: always retrieve web sources for the request.
 * - [OFF]: answer from conversation context and model knowledge only.
 *
 * Default is [AUTO] when an authorized search provider is configured.
 */
enum class SearchBehavior { AUTO, SEARCH, OFF }

/**
 * A single retrieved web source (requirements §11/§13). Only links actually
 * retrieved during research are ever shown — never fabricated.
 */
@Serializable
data class SearchSource(
    val title: String,
    val url: String,
    val siteName: String,
    val snippet: String = "",
    val publishedAt: String? = null,
)

/** A raw search-result entry returned by a provider (before selection). */
data class SearchResult(
    val title: String,
    val url: String,
    val snippet: String,
    val siteName: String,
    val publishedAt: String? = null,
)
