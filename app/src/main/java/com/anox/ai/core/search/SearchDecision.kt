package com.anox.ai.core.search

/**
 * Adaptive local search-decision mechanism (M6).
 *
 * When Arena structured tool calling is not assumed available, AUTO mode
 * uses this heuristic to decide whether current external information is
 * needed. It searches for time-sensitive, factual, source-requesting and
 * research-oriented queries — and skips for translation, grammar, creative
 * writing, arithmetic or document-summarization requests.
 *
 * This is a heuristic, not a guarantee — the explicit SEARCH/OFF controls
 * always override it. The goal is to let the agent reach out to trusted
 * web sources and hand off current, verified information to the user.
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
        "exam", "exam date", "result", "result date", "admit card",
        "cutoff", "cut off", "ranking", "score",
    )

    /** Query explicitly asks for sources / evidence / citations. */
    private val SOURCE_REQUEST = listOf(
        "source", "sources", "cite", "citation", "reference", "references",
        "evidence", "prove", "according to", "accordingto", "official",
        "verify", "check the", "look up", "lookup", "search", "find online",
        "find on the", "google", "browse", "research", "find out",
        "what is the latest", "what's the latest",
    )

    /** Topics that are unfamiliar / factual and benefit from current data. */
    private val FACTUAL = listOf(
        "what is", "what are", "who is", "who are", "where", "when did",
        "how does", "explain", "definition", "meaning of", "difference between",
        "compare", "history of", "capital of", "population", "gdp",
        "temperature", "weather", "distance", "convert",
        "who won", "who is the", "latest news", "trending",
    )

    /** Research / information-seeking phrasing. */
    private val RESEARCH = listOf(
        "tell me about", "info about", "information about", "details about",
        "learn about", "know about", "facts about", "about the",
        "is there", "are there", "can i", "how to", "how do i",
        "steps to", "process of", "procedure for",
    )

    /**
     * Topics that should NOT trigger a search even if they contain a
     * time-sensitive word (e.g. "translate", "grammar", "summarize").
     */
    private val SKIP_DESPITE_MATCH = listOf(
        "translate", "translation", "grammar", "grammar correction",
        "correct my", "spelling", "vocabulary", "practice", "roleplay",
        "summarize", "summarise", "summary", "rewrite", "draft", "essay",
        "write a story", "tell a story", "poem", "joke", "brainstorm", "ideas for",
        "code", "coding", "function", "class", "method", "debug",
    )

    /**
     * Decide whether AUTO mode should search for the given user text.
     * Returns true when a time-sensitive, source-request, factual or
     * research signal is present and no skip signal overrides it.
     */
    fun shouldSearch(text: String): Boolean {
        val t = text.lowercase()
        if (t.isBlank()) return false

        // Explicit skip topics win over everything else.
        if (SKIP_DESPITE_MATCH.any { t.contains(it) }) return false

        val wantsSources = SOURCE_REQUEST.any { t.contains(it) }
        val timeSensitive = TIME_SENSITIVE.any { t.contains(it) }
        val factual = FACTUAL.any { t.contains(it) }
        val research = RESEARCH.any { t.contains(it) }

        // Source requests and time-sensitive topics always search.
        // Factual "what is X" queries search when they seek current data.
        // Research phrasing ("tell me about X") searches for trusted info.
        return wantsSources || timeSensitive || (factual && research)
    }
}
