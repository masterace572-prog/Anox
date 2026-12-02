package com.anox.ai.feature.chat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Groups drawer history into the fixed buckets (PRD 8.3):
 * Today / Yesterday / Last 7 days / Older — day boundaries follow the
 * device zone. Pure and unit-tested.
 */
enum class HistoryGroup(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("Last 7 days"),
    OLDER("Older"),
}

object ConversationGrouper {

    fun group(
        conversations: List<EngineConversation>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<Pair<HistoryGroup, List<EngineConversation>>> {
        val today = LocalDate.now(Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()))
        val buckets = LinkedHashMap<HistoryGroup, MutableList<EngineConversation>>()

        val sorted = conversations.sortedByDescending { it.updatedAt }
        for (conversation in sorted) {
            val date = LocalDate.ofInstant(
                Instant.ofEpochMilli(conversation.updatedAt),
                ZoneId.systemDefault(),
            )
            val group = when {
                date == today -> HistoryGroup.TODAY
                date == today.minusDays(1) -> HistoryGroup.YESTERDAY
                date.isAfter(today.minusDays(7)) -> HistoryGroup.LAST_7_DAYS
                else -> HistoryGroup.OLDER
            }
            buckets.getOrPut(group) { mutableListOf() } += conversation
        }

        return HistoryGroup.entries
            .mapNotNull { g -> buckets[g]?.let { g to it } }
    }
}
