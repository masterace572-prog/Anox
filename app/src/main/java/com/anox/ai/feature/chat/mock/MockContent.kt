package com.anox.ai.feature.chat.mock

/**
 * Empty-state suggestion shortcuts (requirements §15).
 *
 * These are prompt-starter chips shown only on the empty chat screen. They
 * are NOT canned replies and do NOT seed any conversation history — pressing
 * one sends the prompt to the real Arena Router and starts a genuine
 * conversation (fresh installations start with empty history, §4).
 */
object MockContent {

    /** Empty-state suggestions (short label resource + icon + prompt). */
    data class Suggestion(val labelRes: Int, val icon: String, val prompt: String)

    val suggestions = listOf(
        Suggestion(com.anox.ai.R.string.empty_suggestion_learn_english, "ic_book_open", "Help me learn English"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_interview_prep, "ic_briefcase", "Practise a cabin crew interview"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_summarize, "ic_file_text", "Summarize this document"),
        Suggestion(com.anox.ai.R.string.empty_suggestion_study, "ic_lightbulb", "Help me study a topic"),
    )
}
