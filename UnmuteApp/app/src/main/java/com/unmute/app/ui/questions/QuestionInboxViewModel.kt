package com.unmute.app.ui.questions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.LiveQuestion
import com.unmute.app.data.repository.QuestionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuestionInboxUiState(
    val questions: List<LiveQuestion> = emptyList(),
    val markingIds: Set<String> = emptySet(),
    val error: String? = null,
) {
    val unanswered: List<LiveQuestion> get() = questions.filter { !it.isAnswered }
    val answered: List<LiveQuestion> get() = questions.filter { it.isAnswered }
    val unansweredCount: Int get() = unanswered.size
}

class QuestionInboxViewModel(
    private val sessionId: String,
    private val repository: QuestionRepository = QuestionRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuestionInboxUiState())
    val uiState: StateFlow<QuestionInboxUiState> = _uiState.asStateFlow()

    init {
        if (sessionId.isNotBlank()) {
            viewModelScope.launch {
                repository.observeQuestions(sessionId)
                    .catch { e -> _uiState.update { it.copy(error = e.message ?: "Pertanyaan gagal dimuat") } }
                    .collect { items -> _uiState.update { it.copy(questions = items, error = null) } }
            }
        }
    }

    fun markAnswered(questionId: String) {
        if (questionId in _uiState.value.markingIds) return
        _uiState.update { it.copy(markingIds = it.markingIds + questionId) }
        viewModelScope.launch {
            runCatching { repository.markAnswered(sessionId, questionId) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Gagal menandai pertanyaan") } }
            _uiState.update { it.copy(markingIds = it.markingIds - questionId) }
        }
    }
}

internal fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

internal fun relativeTime(createdAtMillis: Long?, nowMillis: Long): String {
    if (createdAtMillis == null) return "baru saja"
    val minutes = ((nowMillis - createdAtMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        minutes < 24 * 60 -> "${minutes / 60} jam lalu"
        else -> "${minutes / (24 * 60)} hari lalu"
    }
}
