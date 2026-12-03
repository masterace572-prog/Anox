package com.anox.ai.core.search

/**
 * Conservative local search-decision mechanism (requirements §10).
 *
 * When Arena structured tool calling is not assumed available, AUTO mode uses
 * this heuristic to decide whether current external information is needed.
 * It is deliberately conservative to avoid unnecessary API costs: it only
 * triggers for time-sensitive, factual or source-requesting queries, and
 * never for translation, grammar, creative writing, arithmetic or
 * document-summarization requests.
 *
 * This is a heuristic, not a guarantee — the explicit SEARCH/OFF controls
 * always override it.
 */
object SearchDecision {

    /** Query must be searched because it is time-sensitive / may have changed. */
    private val TIME_SENSITIVE = listOf(
        "recruitment", "recruit", "hiring", "job", "vacancy", "opening",
        "eligibility", "requirement", "requirements", "announcement",
        "news", "current affairs", "latest", "recent", "today", "today's",
        "tomorrow", "this year", "this month", "regulation", "regulations",
        "policy", "update", "updated", "changed", "change", "status",
        "fare", "fares", "schedule", "timetable", "delay", "cancelled",
        "canceled", "ban", "restriction", "visa", "salary", "pay",
    )

    /** Query explicitly asks for sources / evidence / citations. */
    private val SOURCE_REQUEST = listOf(
        "source", "sources", "cite", "citation", "reference", "references",
        "evidence", "prove", "according to", "accordingto", "official",
        "verify", "check the", "look up", "lookup", "search", "find online",
    )

    /** Topics that are unfamiliar / factual and benefit from current data. */
    private val FACTUAL = listOf(
        "what is", "what are", "who is", "who are", "where", "when did",
        "how does", "explain", "definition", "meaning of", "difference between",
        "compare", "history of", "capital of", "population", "gdp",
        "temperature", "weather", "distance", "convert",
    )

    /**
     * Topics that should NOT trigger a search even if they contain a
     * time-sensitive word (e.g. "translate", "grammar", "summarize").
     */
    private val SKIP_DESPITE_MATCH = listOf(
        "translate", "translation", "grammar", "grammar correction",
        "correct my", "spelling", "vocabulary", "practice", "roleplay",
        "summarize", "summarise", "summary", "rewrite", "draft", "essay",
        "story", "poem", "joke", "brainstorm", "ideas for",
    )

    /**
     * Decide whether AUTO mode should search for the given user text.
     * Returns true only when a strong time-sensitive / source-request /
     * unfamiliar-factual signal is present and no skip signal overrides it.
     */
    fun shouldSearch(text: String): Boolean {
        val t = text.lowercase()
        if (t.isBlank()) return false

        // Explicit skip topics win over everything else.
        if (SKIP_DESPITE_MATCH.any { t.contains(it) }) return false

        val wantsSources = SOURCE_REQUEST.any { t.contains(it) }
        val timeSensitive = TIME_SENSITIVE.any { t.contains(it) }
        val factual = FACTUAL.any { t.contains(it) } && !wantsSources && !timeSensitive

        // Source requests and time-sensitive topics always search. Factual
        // "what is X" queries search only when they are not obviously about
        // stable knowledge already in the model — kept conservative by
        // requiring a source or time signal for factual queries too.
        return wantsSources || timeSensitive
    }
}
