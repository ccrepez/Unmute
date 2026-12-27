package com.unmute.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.repository.QuestionRepository
import com.unmute.app.model.AnswerStatus
import com.unmute.app.model.LiveQuestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Data daftar pertanyaan di HP dosen. */
data class QuestionInboxUiState(
    val questions: List<LiveQuestion> = emptyList(),
    val markingIds: Set<String> = emptySet(),
    val error: String? = null,
) {
    val unanswered: List<LiveQuestion>
        get() = questions.filter { !it.isAnswered }
            .sortedByDescending { it.answerStatus == AnswerStatus.ANSWERING }
    val answering: LiveQuestion? get() = questions.firstOrNull { it.answerStatus == AnswerStatus.ANSWERING }
    val answered: List<LiveQuestion> get() = questions.filter { it.isAnswered }
    val unansweredCount: Int get() = unanswered.size
}

/** Mengatur logika daftar pertanyaan dosen. */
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

    /** Menandai pertanyaan sudah dijawab. */
    fun markAnswered(questionId: String) = runOn(questionId, "Gagal menandai pertanyaan") {
        if (_uiState.value.answering?.id == questionId) {
            repository.finishAnswering(sessionId, questionId)
        } else {
            repository.markAnswered(sessionId, questionId)
        }
    }

    /** Mulai menjawab: ucapan dosen setelah ini menjadi jawabannya. */
    fun startAnswering(questionId: String) = runOn(questionId, "Gagal memulai menjawab") {
        repository.startAnswering(sessionId, questionId, previousQuestionId = _uiState.value.answering?.id)
    }

    /** Selesai menjawab, jawabannya disimpan. */
    fun finishAnswering(questionId: String) = runOn(questionId, "Gagal menyelesaikan jawaban") {
        repository.finishAnswering(sessionId, questionId)
    }

    /** Menjalankan aksi dengan loading, penanganan error, dan mencegah klik ganda. */
    private fun runOn(questionId: String, errorText: String, action: suspend () -> Unit) {
        if (questionId in _uiState.value.markingIds) return
        _uiState.update { it.copy(markingIds = it.markingIds + questionId) }
        viewModelScope.launch {
            runCatching { action() }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: errorText) } }
            _uiState.update { it.copy(markingIds = it.markingIds - questionId) }
        }
    }
}
