package com.example.data

import com.example.data.db.ChatHistoryDao
import com.example.data.db.MessageEntity
import com.example.data.db.SessionEntity
import com.example.model.ChatMessage
import com.example.model.ConversationSession
import com.example.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatHistoryRepository(private val dao: ChatHistoryDao) {

    val sessions: Flow<List<ConversationSession>> = dao.observeSessions().map { list ->
        list.map {
            ConversationSession(
                id = it.id,
                title = it.title,
                lastMessagePreview = it.lastMessagePreview,
                updatedAt = it.updatedAt,
                messageCount = it.messageCount
            )
        }
    }

    fun observeMessages(sessionId: Long): Flow<List<ChatMessage>> {
        return dao.observeMessagesForSession(sessionId).map { list ->
            list.map { entity ->
                val role = runCatching { MessageRole.valueOf(entity.role) }
                    .getOrDefault(MessageRole.ASSISTANT)
                ChatMessage(
                    id = entity.id,
                    sessionId = entity.sessionId,
                    role = role,
                    text = entity.text,
                    timestamp = entity.timestamp,
                    languageHint = entity.languageHint,
                    actionSummary = entity.actionSummary
                )
            }
        }
    }

    suspend fun createSession(title: String = "New Conversation"): Long {
        return dao.insertSession(
            SessionEntity(
                title = title,
                lastMessagePreview = "",
                updatedAt = System.currentTimeMillis(),
                messageCount = 0
            )
        )
    }

    suspend fun addMessage(
        sessionId: Long,
        role: MessageRole,
        text: String,
        languageHint: String,
        actionSummary: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertMessage(
            MessageEntity(
                sessionId = sessionId,
                role = role.name,
                text = text,
                timestamp = now,
                languageHint = languageHint,
                actionSummary = actionSummary
            )
        )
        val existing = dao.getSessionById(sessionId)
        val nextTitle = if (existing == null || existing.title == "New Conversation") {
            if (role == MessageRole.USER) text.take(40).ifBlank { "Conversation" } else "New Conversation"
        } else {
            existing.title
        }
        dao.updateSessionAfterMessage(
            sessionId = sessionId,
            title = nextTitle,
            preview = text.take(90),
            updatedAt = now
        )
        return id
    }

    suspend fun deleteSession(sessionId: Long) = dao.deleteSession(sessionId)

    suspend fun deleteAllSessions() = dao.deleteAllSessions()

    suspend fun deleteMessage(messageId: Long) = dao.deleteMessage(messageId)
}
