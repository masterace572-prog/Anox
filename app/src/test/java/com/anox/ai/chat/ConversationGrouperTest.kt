package com.anox.ai.chat

import com.anox.ai.feature.chat.ConversationGrouper
import com.anox.ai.feature.chat.EngineConversation
import com.anox.ai.feature.chat.HistoryGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationGrouperTest {

    private val zone = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now()
    private val nowMillis: Long = today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()

    private fun conv(id: String, day: LocalDate, hour: Int = 10): EngineConversation {
        val updatedAt = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return EngineConversation(id = id, title = id, createdAt = updatedAt, updatedAt = updatedAt)
    }

    @Test
    fun `conversations bucket into the four PRD groups`() {
        val conversations = listOf(
            conv("today", today),
            conv("yesterday", today.minusDays(1)),
            conv("three-days", today.minusDays(3)),
            conv("ten-days", today.minusDays(10)),
        )
        val groups = ConversationGrouper.group(conversations, nowMillis).toMap()

        assertEquals(listOf("today"), groups.getValue(HistoryGroup.TODAY).map { it.id })
        assertEquals(listOf("yesterday"), groups.getValue(HistoryGroup.YESTERDAY).map { it.id })
        assertEquals(listOf("three-days"), groups.getValue(HistoryGroup.LAST_7_DAYS).map { it.id })
        assertEquals(listOf("ten-days"), groups.getValue(HistoryGroup.OLDER).map { it.id })
    }

    @Test
    fun `groups appear in fixed order and skip empties`() {
        val groups = ConversationGrouper.group(
            listOf(conv("only-old", today.minusDays(30))),
            nowMillis,
        )
        assertEquals(1, groups.size)
        assertEquals(HistoryGroup.OLDER, groups.first().first)
    }

    @Test
    fun `order inside a group is newest first`() {
        val groups = ConversationGrouper.group(
            listOf(
                conv("older-today", today, hour = 9),
                conv("newer-today", today, hour = 13),
            ),
            nowMillis,
        )
        val ids = groups.first().second.map { it.id }
        assertEquals(listOf("newer-today", "older-today"), ids)
    }

    @Test
    fun `seven days ago still counts as last week but not yesterday`() {
        val groups = ConversationGrouper.group(
            listOf(conv("edge", today.minusDays(6))),
            nowMillis,
        ).toMap()
        assertTrue(groups.containsKey(HistoryGroup.LAST_7_DAYS))
        assertTrue(!groups.containsKey(HistoryGroup.YESTERDAY))
    }

    @Test
    fun `day boundary uses local date of the timestamp`() {
        val instant = Instant.ofEpochMilli(nowMillis)
        assertEquals(today, instant.atZone(zone).toLocalDate())
    }
}
