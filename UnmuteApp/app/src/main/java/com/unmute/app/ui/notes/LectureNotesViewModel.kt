package com.unmute.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.SessionNotes
import com.unmute.app.data.model.SessionQuestionItem
import com.unmute.app.data.repository.NotesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LectureNotesUiState(
    val isLoading: Boolean = true,
    val notes: SessionNotes? = null,
    val error: String? = null,
    val questions: List<SessionQuestionItem> = emptyList(),
    val isLoadingQuestions: Boolean = true,
    val questionsError: String? = null,
    val searchQuery: String = "",
    val isRegenerating: Boolean = false,
    val regenerateError: String? = null,
)

class LectureNotesViewModel(
    private val sessionId: String,
    private val repository: NotesRepository = NotesRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(LectureNotesUiState())
    val uiState: StateFlow<LectureNotesUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadNotes(showLoading = _uiState.value.notes == null)
        loadQuestions()
    }

    fun loadNotes(showLoading: Boolean = true) {
        if (showLoading) {
            _uiState.update { it.copy(isLoading = true, error = null) }
        }
        viewModelScope.launch {
            repository.getSessionNotes(sessionId)
                .onSuccess { notes ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notes = notes,
                            error = null,
                            regenerateError = null,
                        )
                    }
                    if (notes.isProcessing) {
                        startPolling()
                    } else {
                        stopPolling()
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
        }
    }

    fun loadQuestions() {
        _uiState.update { it.copy(isLoadingQuestions = true, questionsError = null) }
        viewModelScope.launch {
            repository.getSessionQuestions(sessionId)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(isLoadingQuestions = false, questions = list, questionsError = null)
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoadingQuestions = false, questionsError = e.message)
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun regenerate() {
        if (_uiState.value.isRegenerating) return
        _uiState.update { it.copy(isRegenerating = true, regenerateError = null) }
        viewModelScope.launch {
            repository.regenerateSessionNotes(sessionId)
                .onSuccess {
                    _uiState.update { current ->
                        current.copy(
                            isRegenerating = false,
                            regenerateError = null,
                            notes = current.notes?.copy(
                                status = SessionNotes.STATUS_PROCESSING,
                                summary = null,
                            ) ?: SessionNotes(status = SessionNotes.STATUS_PROCESSING),
                        )
                    }
                    startPolling()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isRegenerating = false, regenerateError = e.message) }
                }
        }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            repeat(MAX_POLL_ATTEMPTS) {
                delay(POLL_INTERVAL_MS)
                val result = repository.getSessionNotes(sessionId)
                val updated = result.getOrNull() ?: return@repeat
                _uiState.update { it.copy(notes = updated, error = null) }
                if (!updated.isProcessing) {
                    return@launch
                }
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    companion object {
        private const val POLL_INTERVAL_MS = 3_000L
        private const val MAX_POLL_ATTEMPTS = 40
    }
}
