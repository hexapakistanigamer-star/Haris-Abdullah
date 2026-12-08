package com.example.data.repository

import android.util.Log
import com.example.data.ai.HARIS_SYSTEM_INSTRUCTION
import com.example.data.local.DebateMessageEntity
import com.example.data.local.DebateSessionEntity
import com.example.data.local.MunazraDao
import com.example.domain.model.DebateLanguage
import com.example.domain.model.DebateMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeout

private const val TAG = "MunazraRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class MunazraRepository(private val dao: MunazraDao) {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(HARIS_SYSTEM_INSTRUCTION) }
        )

    // Lazily initialized so Firebase.ai is only accessed upon actual inference
    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun observeAllSessions(): Flow<List<DebateSessionEntity>> = dao.observeAllSessions()

    fun observeMessagesForSession(sessionId: Long): Flow<List<DebateMessageEntity>> =
        dao.observeMessagesForSession(sessionId)

    fun observeBookmarkedMessages(): Flow<List<DebateMessageEntity>> =
        dao.observeBookmarkedMessages()

    suspend fun getSessionById(sessionId: Long): DebateSessionEntity? =
        dao.getSessionById(sessionId)

    suspend fun getMessagesOnce(sessionId: Long): List<DebateMessageEntity> =
        dao.getMessagesForSessionOnce(sessionId)

    suspend fun createSession(
        title: String,
        topicTag: String,
        mode: DebateMode,
        language: DebateLanguage
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertSession(
            DebateSessionEntity(
                title = title,
                topicTag = topicTag,
                debateMode = mode.name,
                language = language.name,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateSessionMeta(
        sessionId: Long,
        mode: DebateMode,
        language: DebateLanguage
    ) {
        dao.updateSessionMeta(
            sessionId = sessionId,
            updatedAt = System.currentTimeMillis(),
            mode = mode.name,
            language = language.name
        )
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun saveMessage(
        sessionId: Long,
        isUser: Boolean,
        content: String
    ): Long {
        return dao.insertMessage(
            DebateMessageEntity(
                sessionId = sessionId,
                isUser = isUser,
                content = content,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBookmark(messageId: Long, currentlyBookmarked: Boolean) {
        dao.setMessageBookmarked(messageId, !currentlyBookmarked)
    }

    suspend fun streamMunazraReply(
        historyMessages: List<DebateMessageEntity>,
        userArgument: String,
        mode: DebateMode,
        language: DebateLanguage,
        onChunk: (String) -> Unit
    ): String {
        val historyContent: List<Content> = historyMessages.map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.content)
            }
        }

        val contextualPrompt = buildString {
            appendLine("[Debate Methodology: ${mode.displayName}] ${mode.instructionDirective}")
            appendLine("[Language Directive: ${language.displayName}] ${language.instructionDirective}")
            appendLine()
            append(userArgument)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = historyContent)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (
                "app check" in message ||
                "permission" in message ||
                "serviceusage" in message ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
            ) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
