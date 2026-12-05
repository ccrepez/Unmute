package com.unmute.app.ui.caption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.Caption
import com.unmute.app.data.repository.CaptionRepository
import com.unmute.app.data.repository.ClassroomRepository
import com.unmute.app.data.repository.QuestionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SessionPhase { LOADING, LIVE, ENDED, NOT_FOUND }

data class CaptionLiveUiState(
    val phase: SessionPhase = SessionPhase.LOADING,
    val title: String = "",
    val classroomName: String = "",
    val courseCode: String = "",
    val captions: List<Caption> = emptyList(),
    val fontSizeSp: Int = DEFAULT_FONT_SP,
    val highContrast: Boolean = false,
    val error: String? = null,
    val questionDraft: String = "",
    val isSendingQuestion: Boolean = false,
    val questionMessage: QuestionMessage? = null,
) {
    val isEnded: Boolean get() = phase == SessionPhase.ENDED

    val subtitle: String
        get() = listOf(classroomName, courseCode).filter { it.isNotBlank() }.joinToString(" · ")

    val canSendQuestion: Boolean
        get() = phase == SessionPhase.LIVE &&
            !isSendingQuestion &&
            questionDraft.isNotBlank() &&
            questionDraft.length <= MAX_QUESTION_LENGTH

    val canDecreaseFont: Boolean get() = fontSizeSp > MIN_FONT_SP
    val canIncreaseFont: Boolean get() = fontSizeSp < MAX_FONT_SP

    fun withLargerFont() = copy(fontSizeSp = (fontSizeSp + FONT_STEP_SP).coerceAtMost(MAX_FONT_SP))

    fun withSmallerFont() = copy(fontSizeSp = (fontSizeSp - FONT_STEP_SP).coerceAtLeast(MIN_FONT_SP))

    companion object {
        const val DEFAULT_FONT_SP = 22
        const val MIN_FONT_SP = 16
        const val MAX_FONT_SP = 36
        const val FONT_STEP_SP = 2
        const val MAX_QUESTION_LENGTH = 300
    }
}

data class QuestionMessage(val text: String, val isError: Boolean)

class CaptionLiveViewModel(
    private val sessionId: String,
    private val repository: CaptionRepository = CaptionRepository(),
    private val questionRepository: QuestionRepository = QuestionRepository(),
    private val classroomRepository: ClassroomRepository = ClassroomRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptionLiveUiState())
    val uiState: StateFlow<CaptionLiveUiState> = _uiState.asStateFlow()

    private var loadedClassroomId: String? = null

    init {
        viewModelScope.launch {
            repository.observeCaptions(sessionId)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { captions -> _uiState.update { it.copy(captions = captions, error = null) } }
        }
        viewModelScope.launch {
            repository.observeSession(sessionId)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { session ->
                    if (session == null) {
                        _uiState.update { it.copy(phase = SessionPhase.NOT_FOUND) }
                        return@collect
                    }
                    _uiState.update {
                        it.copy(
                            title = session.title,
                            phase = if (session.status == STATUS_ENDED) SessionPhase.ENDED else SessionPhase.LIVE,
                        )
                    }
                    loadClassroom(session.classroomId)
                }
        }
    }

    private fun loadClassroom(classroomId: String) {
        if (classroomId.isBlank() || classroomId == loadedClassroomId) return
        loadedClassroomId = classroomId
        viewModelScope.launch {
            classroomRepository.getClassroomDetail(classroomId).onSuccess { detail ->
                _uiState.update { it.copy(classroomName = detail.name, courseCode = detail.courseCode) }
            }
        }
    }

    fun increaseFont() = _uiState.update { it.withLargerFont() }

    fun decreaseFont() = _uiState.update { it.withSmallerFont() }

    fun toggleHighContrast() = _uiState.update { it.copy(highContrast = !it.highContrast) }

    fun onQuestionChange(text: String) = _uiState.update {
        it.copy(questionDraft = text.take(CaptionLiveUiState.MAX_QUESTION_LENGTH))
    }

    fun submitQuestion() {
        val state = _uiState.value
        if (!state.canSendQuestion) return
        val author = questionRepository.currentAuthor()
        if (author == null) {
            _uiState.update {
                it.copy(questionMessage = QuestionMessage("Login dulu untuk mengirim pertanyaan", isError = true))
            }
            return
        }
        val text = state.questionDraft.trim()
        _uiState.update { it.copy(isSendingQuestion = true, questionDraft = "") }
        viewModelScope.launch {
            runCatching {
                questionRepository.submitQuestion(sessionId = sessionId, author = author, text = text)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isSendingQuestion = false,
                        questionMessage = QuestionMessage("Pertanyaan terkirim ke dosen", isError = false),
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isSendingQuestion = false,
                        questionDraft = text,
                        questionMessage = QuestionMessage(
                            "Gagal mengirim pertanyaan: ${e.message ?: "coba lagi"}",
                            isError = true,
                        ),
                    )
                }
            }
        }
    }

    fun onQuestionMessageShown() = _uiState.update { it.copy(questionMessage = null) }

    companion object {
        private const val STATUS_ENDED = "ENDED"
    }
}
