package com.anox.ai.data.mapper

import com.anox.ai.core.database.ConversationEntity
import com.anox.ai.core.database.MessageEntity
import com.anox.ai.core.network.ArenaJson
import com.anox.ai.core.search.SearchSource
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageRole
import com.anox.ai.domain.model.MessageStatus
import com.anox.ai.feature.chat.ConversationPreset
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.builtins.ListSerializer

/** Entity <-> domain mapping (PRD 21: mappers live in the data layer). */

fun ConversationEntity.toDomain() = Conversation(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    draftText = draftText,
    lastScrollPosition = lastScrollPosition,
    presetName = preset,
)

fun Conversation.toEntity() = ConversationEntity(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    draftText = draftText,
    lastScrollPosition = lastScrollPosition,
    preset = presetName,
)

fun MessageEntity.toDomain() = Message(
    id = id,
    conversationId = conversationId,
    parentMessageId = parentMessageId,
    role = role.toMessageRole(),
    content = content,
    status = status.toMessageStatus(),
    createdAt = createdAt,
    finishReason = finishReason,
    publicReasoningSummary = publicReasoningSummary,
    traceId = traceId,
    sources = sourcesJson.decodeSources(),
)

fun Message.toEntity() = MessageEntity(
    id = id,
    conversationId = conversationId,
    parentMessageId = parentMessageId,
    role = role.apiValue,
    content = content,
    status = status.name.lowercase(),
    createdAt = createdAt,
    finishReason = finishReason,
    publicReasoningSummary = publicReasoningSummary,
    traceId = traceId,
    sources = sources.encodeSources(),
)

private fun String.toMessageRole(): MessageRole = when (this) {
    "system" -> MessageRole.SYSTEM
    "assistant" -> MessageRole.ASSISTANT
    else -> MessageRole.USER
}

private fun String.toMessageStatus(): MessageStatus = when (this) {
    "streaming" -> MessageStatus.STREAMING
    "interrupted" -> MessageStatus.INTERRUPTED
    "failed" -> MessageStatus.FAILED
    else -> MessageStatus.COMPLETE
}

// ---- citation (sources) JSON helpers -------------------------------------

private val SOURCES_JSON: Json = ArenaJson.default

private fun List<SearchSource>.encodeSources(): String? =
    if (isEmpty()) null else SOURCES_JSON.encodeToString(ListSerializer(SearchSource.serializer()), this)

private fun String?.decodeSources(): List<SearchSource> =
    if (this.isNullOrBlank()) emptyList() else runCatching {
        SOURCES_JSON.decodeFromString(ListSerializer(SearchSource.serializer()), this)
    }.getOrDefault(emptyList())
