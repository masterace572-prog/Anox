package com.anox.ai.data.mapper

import com.anox.ai.core.database.ConversationEntity
import com.anox.ai.core.database.MessageEntity
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageRole
import com.anox.ai.domain.model.MessageStatus

/** Entity <-> domain mapping (PRD 21: mappers live in the data layer). */

fun ConversationEntity.toDomain() = Conversation(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    draftText = draftText,
    lastScrollPosition = lastScrollPosition,
)

fun Conversation.toEntity() = ConversationEntity(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    draftText = draftText,
    lastScrollPosition = lastScrollPosition,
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
