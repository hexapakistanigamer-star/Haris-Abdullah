package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.DebateMessageEntity
import com.example.data.local.DebateSessionEntity
import com.example.data.local.MunazraDatabase
import com.example.data.repository.MunazraRepository
import com.example.domain.model.CuratedMunazraData
import com.example.domain.model.DebateLanguage
import com.example.domain.model.DebateMode
import com.example.domain.model.MunazraTopic
import com.example.domain.model.PrimarySourceEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MunazraViewModel"

sealed interface DebateAiState {
    data object Idle : DebateAiState
    data object Loading : DebateAiState
    data class Streaming(val partialText: String) : DebateAiState
    data class Error(val message: String, val failedPrompt: String) : DebateAiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MunazraViewModel(
    application: Application,
    private val repository: MunazraRepository
) : AndroidViewModel(application) {

    private val _selectedMode = MutableStateFlow(DebateMode.ACADEMIC)
    val selectedMode: StateFlow<DebateMode> = _selectedMode.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(DebateLanguage.ENGLISH)
    val selectedLanguage: StateFlow<DebateLanguage> = _selectedLanguage.asStateFlow()

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    private val _aiState = MutableStateFlow<DebateAiState>(DebateAiState.Idle)
    val aiState: StateFlow<DebateAiState> = _aiState.asStateFlow()

    private val _vaultSearchQuery = MutableStateFlow("")
    val vaultSearchQuery: StateFlow<String> = _vaultSearchQuery.asStateFlow()

    val savedSessions: StateFlow<List<DebateSessionEntity>> =
        repository.observeAllSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val activeMessages: StateFlow<List<DebateMessageEntity>> =
        _activeSessionId
            .flatMapLatest { sessionId ->
                if (sessionId == null) flowOf(emptyList())
                else repository.observeMessagesForSession(sessionId)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val bookmarkedMessages: StateFlow<List<DebateMessageEntity>> =
        repository.observeBookmarkedMessages()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val curatedTopics: List<MunazraTopic> = CuratedMunazraData.topics
    val primaryCompendium: List<PrimarySourceEntry> = CuratedMunazraData.primarySources

    private var activeInferenceJob: Job? = null

    fun setDebateMode(mode: DebateMode) {
        _selectedMode.value = mode
    }

    fun setDebateLanguage(language: DebateLanguage) {
        _selectedLanguage.value = language
    }

    fun updateVaultSearchQuery(query: String) {
        _vaultSearchQuery.value = query
    }

    fun startNewBlankDebate() {
        activeInferenceJob?.cancel()
        _activeSessionId.value = null
        _aiState.value = DebateAiState.Idle
    }

    fun openSavedSession(session: DebateSessionEntity) {
        activeInferenceJob?.cancel()
        _activeSessionId.value = session.id
        _selectedMode.value = runCatching { DebateMode.valueOf(session.debateMode) }
            .getOrDefault(DebateMode.ACADEMIC)
        _selectedLanguage.value = runCatching { DebateLanguage.valueOf(session.language) }
            .getOrDefault(DebateLanguage.ENGLISH)
        _aiState.value = DebateAiState.Idle
    }

    fun launchTopicDebate(topic: MunazraTopic) {
        startNewSessionAndSend(
            title = topic.title,
            topicTag = topic.caliphOrFocus,
            prompt = topic.openingPrompt
        )
    }

    fun launchSourceDebate(source: PrimarySourceEntry) {
        startNewSessionAndSend(
            title = source.title,
            topicTag = source.caliphName,
            prompt = source.debatePrompt
        )
    }

    fun submitDebateArgument(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val existingSessionId = _activeSessionId.value
        if (existingSessionId == null) {
            val shortTitle = trimmed.take(48).let {
                if (trimmed.length > 48) "$it..." else it
            }
            startNewSessionAndSend(
                title = shortTitle,
                topicTag = _selectedMode.value.shortLabel,
                prompt = trimmed
            )
        } else {
            sendArgumentToSession(existingSessionId, trimmed, saveUserMessage = true)
        }
    }

    fun retryLastFailedArgument() {
        val errorState = _aiState.value as? DebateAiState.Error ?: return
        val sessionId = _activeSessionId.value ?: return
        sendArgumentToSession(sessionId, errorState.failedPrompt, saveUserMessage = false)
    }

    fun toggleBookmark(message: DebateMessageEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(message.id, message.isBookmarked)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            if (_activeSessionId.value == sessionId) {
                activeInferenceJob?.cancel()
                _activeSessionId.value = null
                _aiState.value = DebateAiState.Idle
            }
            repository.deleteSession(sessionId)
        }
    }

    private fun startNewSessionAndSend(
        title: String,
        topicTag: String,
        prompt: String
    ) {
        activeInferenceJob?.cancel()
        activeInferenceJob = viewModelScope.launch {
            val mode = _selectedMode.value
            val language = _selectedLanguage.value
            val sessionId = repository.createSession(
                title = title,
                topicTag = topicTag,
                mode = mode,
                language = language
            )
            _activeSessionId.value = sessionId
            executeDebateTurn(sessionId, prompt, saveUserMessage = true)
        }
    }

    private fun sendArgumentToSession(
        sessionId: Long,
        prompt: String,
        saveUserMessage: Boolean
    ) {
        activeInferenceJob?.cancel()
        activeInferenceJob = viewModelScope.launch {
            executeDebateTurn(sessionId, prompt, saveUserMessage)
        }
    }

    private suspend fun executeDebateTurn(
        sessionId: Long,
        prompt: String,
        saveUserMessage: Boolean
    ) {
        val mode = _selectedMode.value
        val language = _selectedLanguage.value
        val appContext = getApplication<Application>()

        try {
            val priorMessages = repository.getMessagesOnce(sessionId)
            if (saveUserMessage) {
                repository.saveMessage(sessionId = sessionId, isUser = true, content = prompt)
            }
            repository.updateSessionMeta(sessionId = sessionId, mode = mode, language = language)

            _aiState.value = DebateAiState.Loading

            val fullReply = repository.streamMunazraReply(
                historyMessages = priorMessages,
                userArgument = prompt,
                mode = mode,
                language = language
            ) { partial ->
                _aiState.value = DebateAiState.Streaming(partial)
            }

            if (fullReply.isNotBlank()) {
                repository.saveMessage(sessionId = sessionId, isUser = false, content = fullReply)
                repository.updateSessionMeta(sessionId = sessionId, mode = mode, language = language)
                _aiState.value = DebateAiState.Idle
            } else {
                _aiState.value = DebateAiState.Error(
                    message = appContext.getString(R.string.error_empty_response),
                    failedPrompt = prompt
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Debate streaming timed out after fallback", e)
            _aiState.value = DebateAiState.Error(
                message = appContext.getString(R.string.error_timeout),
                failedPrompt = prompt
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI inference failed", e)
            _aiState.value = DebateAiState.Error(
                message = e.localizedMessage ?: appContext.getString(R.string.error_empty_response),
                failedPrompt = prompt
            )
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = MunazraDatabase.getInstance(application)
            val repository = MunazraRepository(db.munazraDao())
            return MunazraViewModel(application, repository) as T
        }
    }
}
