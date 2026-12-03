package com.anox.ai.feature.chat.mock

import com.anox.ai.feature.chat.AttachmentKind
import com.anox.ai.feature.chat.ChatRole
import com.anox.ai.feature.chat.EngineAttachment
import com.anox.ai.feature.chat.MessageStatus

/**
 * Canned content for the M1 UI preview build (PRD 12).
 *
 * Everything here is original sample text used ONLY by the mock engine:
 * no real Arena inference, no credits, no claims of live knowledge.
 * Responses exercise the full markdown surface — headings, lists, tables,
 * fenced code, quotes — so typography can be judged honestly.
 */
object MockContent {

    /** Deterministic response for a given prompt (stable across runs). */
    fun responseFor(prompt: String): String {
        val normalized = prompt.trim().lowercase()
        return when {
            normalized.isEmpty() -> fallback()
            normalized.contains("error") || normalized.contains("403") ||
                normalized.contains("exception") -> aboutErrors()
            normalized.contains("code") || normalized.contains("kotlin") ||
                normalized.contains("function") -> aboutCode()
            normalized.contains("draft") || normalized.contains("email") ||
                normalized.contains("message") -> aboutDrafting()
            normalized.contains("review") || normalized.contains("file") ||
                normalized.contains("document") -> aboutReview()
            else -> fallbackFor(normalized)
        }
    }

    fun fallback(): String = fallbackFor("")

    private fun fallbackFor(seed: String): String {
        val options = listOf(
            structuredAnswer(),
            tableAnswer(),
            shortAnswer(),
        )
        val index = (seed.hashCode().mod(options.size) + options.size) % options.size
        return options[index]
    }

    // -----------------------------------------------------------------------

    fun aboutErrors(): String = """
        |## Reading the error
        |
        |Arena returns errors as a structured envelope, so the useful details are rarely in the message alone:
        |
        |1. Check the `code` field — it names the failure precisely.
        |2. Read `trace_id` when you need to report the issue.
        |3. Respect `Retry-After` on rate limits instead of retrying immediately.
        |
        |```kotlin
        |fun describe(error: ArenaError): String = when (error.kind) {
        |    ArenaError.Kind.UNAUTHORIZED -> "Check your API key"
        |    ArenaError.Kind.RATE_LIMITED -> "Wait before retrying"
        |    ArenaError.Kind.INSUFFICIENT_CREDITS -> "Top up your balance"
        |    else -> "Try again shortly"
        |}
        |```
        |
        |> A403 usually means the key is valid but not permitted for this model.
        |
        |If the failure repeats, capture the trace ID — it is the fastest way to a precise answer.
    """.trimMargin()

    fun aboutCode(): String = """
        |## A small, testable function
        |
        |Here is a focused implementation with clear inputs and outputs:
        |
        |```kotlin
        |fun retryDelays(baseMs: Long, attempts: Int): List<Long> =
        |    (0 until attempts).map { attempt ->
        |        baseMs * (1L shl attempt) // exponential backoff
        |    }
        |```
        |
        |### Why this shape works
        |
        |- **Pure** — no I/O, so it is trivial to unit test.
        |- **Bounded** — callers cap `attempts`, so delays stay predictable.
        |- **Readable** — the intent (backoff) is visible in one line.
        |
        || Attempt | Delay |
        ||--------:|------:|
        || 1 | 250 ms |
        || 2 | 500 ms |
        || 3 | 1000 ms |
        |
        |Want it jittered? Add a small random offset inside the `map` — but keep the seed optional so tests stay deterministic.
    """.trimMargin()

    fun aboutDrafting(): String = """
        |Here is a concise draft you can adapt:
        |
        |> **Subject:** Quick update on the migration window
        |
        |Hi team,
        >
        |We are moving the schema migration to Thursday 02:00–04:00 UTC. Read-only mode will be on for roughly ten minutes. No action is needed before then; the runbook link is in the thread.
        >
        |Thanks,
        |Alex
        |
        |### Adjusting the tone
        |
        |1. Keep the first line actionable.
        |2. Put the time window where scanners stop.
        |3. End with a single, obvious next step.
    """.trimMargin()

    fun aboutReview(): String = """
        |## Review notes
        |
        |I read through the file. Three things stand out:
        |
        |1. **Error handling** — the retry path swallows the cause; pass it through.
        |2. **Naming** — `data2` hides intent; call it `pendingWrites`.
        |3. **Tests** — the boundary case (empty list) is not covered yet.
        |
        |```diff
        |- catch (e: Exception) { /* ignore */ }
        |+ catch (e: Exception) {
        |+     logger.warn("flush failed", e)
        |+     throw e
        |+ }
        |```
        |
        |Everything else looks intentional and clean — nice work.
    """.trimMargin()

    fun structuredAnswer(): String = """
        |## Short answer
        |
        |Yes — and the trade-off is mostly about **when** you pay for the work.
        |
        |### The three options
        |
        |1. Do it eagerly and keep the result.
        |2. Do it lazily and cache the first result.
        |3. Skip it and recompute on demand.
        |
        |For most interactive paths, option 2 is the sweet spot: the first request stays honest, and everything after it is nearly free.
        |
        |```kotlin
        |val parsed by lazy { parse(raw) }
        |```
        |
        |> If the input can change, invalidate the cache explicitly — never rely on timing.
    """.trimMargin()

    fun tableAnswer(): String = """
        |Here is the comparison you asked for:
        |
        || Approach | Setup | Runtime | Best for |
        ||---|---|---|---|
        || Eager | Low | Predictable | Small, stable inputs |
        || Lazy | Medium | First-hit cost | Interactive paths |
        || Cached | Higher | Lowest | Repeated reads |
        |
        |### Recommendation
        |
        |Start **lazy**, measure the first-hit cost, then add a cache only if the same value is read more than once per session.
        |
        |- [x] Keeps the hot path simple
        |- [x] Avoids speculative work
        |- [ ] Adds one invalidation rule to maintain
    """.trimMargin()

    fun shortAnswer(): String =
        "Keep the interface small, make the default path obvious, and let the tests document the edge cases. " +
            "Everything else is a detail you can add once the shape is right."

    // -----------------------------------------------------------------------
    // Seeded conversations (realistic titles + history for the drawer)
    // -----------------------------------------------------------------------

    data class SeededConversation(
        val title: String,
        val ageMillis: Long,
        val messages: List<SeededMessage>,
    )

    data class SeededMessage(
        val role: ChatRole,
        val content: String,
        val status: MessageStatus,
        val attachments: List<EngineAttachment> = emptyList(),
    )

    fun seed(now: Long): List<SeededConversation> = listOf(
        SeededConversation(
            title = "Kotlin Flow exception handling",
            ageMillis = 2 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "How should I handle exceptions inside a Flow without killing the stream?",
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(
                    ChatRole.ASSISTANT,
                    structuredAnswer(),
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(
                    ChatRole.USER,
                    "And what about retries?",
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(
                    ChatRole.ASSISTANT,
                    "Use `retryWhen` with a bounded attempt count and a delay you can reason about:\n\n" +
                        "```kotlin\n" +
                        "flow.retryWhen { cause, attempt ->\n" +
                        "    if (attempt < 3) { delay(250L * attempt); true } else false\n" +
                        "}\n" +
                        "```\n\n" +
                        "That keeps recovery visible in the pipeline instead of hidden inside operators.",
                    MessageStatus.COMPLETE,
                ),
            ),
        ),
        SeededConversation(
            title = "403 from the completion API",
            ageMillis = 5 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "Explain this error: 403 with code `insufficient_permissions`",
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(ChatRole.ASSISTANT, aboutErrors(), MessageStatus.COMPLETE),
            ),
        ),
        SeededConversation(
            title = "Postgres migration review",
            ageMillis = 26 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "Review this migration for the users table",
                    MessageStatus.COMPLETE,
                    listOf(EngineAttachment("users_migration.sql", "4.2 KB", AttachmentKind.DOCUMENT)),
                ),
                SeededMessage(ChatRole.ASSISTANT, aboutReview(), MessageStatus.COMPLETE),
            ),
        ),
        SeededConversation(
            title = "Onboarding email copy",
            ageMillis = 3 * 24 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "Draft a short onboarding email about the maintenance window",
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(ChatRole.ASSISTANT, aboutDrafting(), MessageStatus.COMPLETE),
            ),
        ),
        SeededConversation(
            title = "Regex for access logs",
            ageMillis = 9 * 24 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "Write some code to parse an nginx access log line",
                    MessageStatus.COMPLETE,
                ),
                SeededMessage(ChatRole.ASSISTANT, aboutCode(), MessageStatus.COMPLETE),
            ),
        ),
        SeededConversation(
            title = "Quarterly report summary",
            ageMillis = 12 * 24 * 60 * 60 * 1000L,
            messages = listOf(
                SeededMessage(
                    ChatRole.USER,
                    "Summarize the attached report in three bullets",
                    MessageStatus.COMPLETE,
                    listOf(EngineAttachment("q3_report.pdf", "1.1 MB", AttachmentKind.DOCUMENT)),
                ),
                SeededMessage(
                    ChatRole.ASSISTANT,
                    "1. Revenue grew 12% quarter over quarter, led by the new tier.\n" +
                        "2. Churn fell slightly after the onboarding change.\n" +
                        "3. Infrastructure costs are flat — the migration paid for itself.",
                    MessageStatus.COMPLETE,
                ),
            ),
        ),
    )

    /** Empty-state suggestions (short label resource + icon + prompt). */
    data class Suggestion(val labelRes: Int, val icon: String, val prompt: String)

    val suggestions = listOf(
        Suggestion(com.anox.ai.R.string.empty_suggestion_summarize, "ic_book_open", "Summarize this document"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_code, "ic_code", "Write some code"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_draft, "ic_pen_line", "Draft a short message"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_explain, "ic_lightbulb", "Explain a concept"),
    )
}
