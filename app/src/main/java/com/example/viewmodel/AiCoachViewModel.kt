package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiCoachService
import com.example.ai.GeneratedWordProblem
import com.example.data.ProgressSummary
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiCoachViewModel"

data class CoachChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface CoachChatUiState {
    data object Idle : CoachChatUiState
    data object Loading : CoachChatUiState
    data class Streaming(val partialReply: String) : CoachChatUiState
    data class Error(val message: String) : CoachChatUiState
}

sealed interface WordProblemUiState {
    data object Idle : WordProblemUiState
    data object Loading : WordProblemUiState
    data class Ready(
        val problem: GeneratedWordProblem,
        val selectedAnswer: Int? = null,
        val showHint: Boolean = false
    ) : WordProblemUiState
    data class Error(val message: String) : WordProblemUiState
}

class AiCoachViewModel : ViewModel() {

    private val coachService = GeminiCoachService()
    private val conversationHistory = mutableListOf<Content>()
    private var nextMessageId = 1L

    private val _messages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    val messages: StateFlow<List<CoachChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<CoachChatUiState>(CoachChatUiState.Idle)
    val chatState: StateFlow<CoachChatUiState> = _chatState.asStateFlow()

    private val _problemState = MutableStateFlow<WordProblemUiState>(WordProblemUiState.Idle)
    val problemState: StateFlow<WordProblemUiState> = _problemState.asStateFlow()

    fun sendMessage(rawText: String, progress: ProgressSummary) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        if (_chatState.value is CoachChatUiState.Loading || _chatState.value is CoachChatUiState.Streaming) {
            return
        }
        _messages.update { it + CoachChatMessage(nextMessageId++, isUser = true, text = text) }
        dispatchChatRequest(text, progress)
    }

    fun retryLastMessage(progress: ProgressSummary) {
        if (_chatState.value is CoachChatUiState.Loading || _chatState.value is CoachChatUiState.Streaming) {
            return
        }
        val lastUserText = _messages.value.lastOrNull { it.isUser }?.text?.trim().orEmpty()
        if (lastUserText.isEmpty()) return
        dispatchChatRequest(lastUserText, progress)
    }

    private fun dispatchChatRequest(text: String, progress: ProgressSummary) {
        _chatState.value = CoachChatUiState.Loading

        val progressContext = GeminiCoachService.buildProgressSummaryContext(progress)
        val historySnapshot = conversationHistory.toList()

        viewModelScope.launch {
            try {
                val fullReply = coachService.sendChatMessageStream(
                    history = historySnapshot,
                    userMessage = text,
                    progressContext = progressContext,
                    onPartialText = { partial ->
                        _chatState.value = CoachChatUiState.Streaming(partial)
                    }
                )
                if (fullReply.isNotBlank()) {
                    conversationHistory.add(content("user") { text(text) })
                    conversationHistory.add(content("model") { text(fullReply) })
                    _messages.update {
                        it + CoachChatMessage(nextMessageId++, isUser = false, text = fullReply)
                    }
                    _chatState.value = CoachChatUiState.Idle
                } else {
                    _chatState.value = CoachChatUiState.Error(
                        "Le Coach IA a renvoyé une réponse vide. Réessaie."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                _chatState.value = CoachChatUiState.Error(
                    "La réponse a pris trop de temps. Vérifie ta connexion et réessaie."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach chat failed", e)
                _chatState.value = CoachChatUiState.Error(
                    e.localizedMessage ?: "Impossible de contacter le Coach IA pour le moment."
                )
            }
        }
    }

    fun clearChat() {
        conversationHistory.clear()
        _messages.value = emptyList()
        _chatState.value = CoachChatUiState.Idle
    }

    fun generateWordProblem(theme: String, maxFactor: Int, progress: ProgressSummary) {
        if (_problemState.value is WordProblemUiState.Loading) return
        _problemState.value = WordProblemUiState.Loading

        viewModelScope.launch {
            try {
                val problem = coachService.generateWordProblem(
                    theme = theme,
                    maxFactor = maxFactor,
                    progress = progress
                )
                _problemState.value = WordProblemUiState.Ready(problem = problem)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Word problem generation timed out", e)
                _problemState.value = WordProblemUiState.Error(
                    "La création du problème a expiré. Réessaie dans un instant."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Word problem generation failed", e)
                _problemState.value = WordProblemUiState.Error(
                    e.localizedMessage ?: "Impossible de générer un problème pour le moment."
                )
            }
        }
    }

    fun toggleHint() {
        val current = _problemState.value as? WordProblemUiState.Ready ?: return
        _problemState.value = current.copy(showHint = !current.showHint)
    }

    fun answerWordProblem(
        chosen: Int,
        onAnswerRecorded: (factorA: Int, factorB: Int, isCorrect: Boolean) -> Unit
    ) {
        val current = _problemState.value as? WordProblemUiState.Ready ?: return
        if (current.selectedAnswer != null) return
        val isCorrect = chosen == current.problem.answer
        _problemState.value = current.copy(selectedAnswer = chosen)
        onAnswerRecorded(current.problem.factorA, current.problem.factorB, isCorrect)
    }
}
