package com.unmute.app.ui.caption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.AnswerStatus
import com.unmute.app.data.model.Caption
import com.unmute.app.data.model.LiveQuestion
import com.unmute.app.data.repository.ActiveLiveSession
import com.unmute.app.data.repository.ActiveLiveSessionStore
import com.unmute.app.data.repository.CaptionDisplaySettings
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.data.repository.CaptionRepository
import com.unmute.app.data.repository.ClassroomRepository
import com.unmute.app.data.repository.QuestionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// State
// ---------------------------------------------------------------------------------------------

/** LOADING → LIVE → ENDED. NOT_FOUND: no such session. BLOCKED: student already follows another live session. */
enum class SessionPhase { LOADING, LIVE, ENDED, NOT_FOUND, BLOCKED }

data class CaptionLiveUiState(
    val phase: SessionPhase = SessionPhase.LOADING,
    val title: String = "",
    val classroomName: String = "",
    val courseCode: String = "",
    val captions: List<Caption> = emptyList(),
    val liveText: String = "",
    val fontSizeSp: Int = DEFAULT_FONT_SP,
    val highContrast: Boolean = false,
    val error: String? = null,
    val questionDraft: String = "",
    val isSendingQuestion: Boolean = false,
    val questionMessage: QuestionMessage? = null,
    val blockedBy: ActiveLiveSession? = null,
    val myQuestions: List<LiveQuestion> = emptyList(),
    val showMyQuestions: Boolean = false,
    val openThreadId: String? = null,
) {
    val paragraph: CaptionParagraphText get() = CaptionParagraphText.from(captions, liveText)

    val subtitle: String
        get() = listOf(classroomName, courseCode).filter { it.isNotBlank() }.joinToString(" · ")

    val openThread: QuestionThread?
        get() = myQuestions.firstOrNull { it.id == openThreadId }
            ?.let { QuestionThread(it, it.answerText(captions, liveText)) }

    val canSendQuestion: Boolean
        get() = phase == SessionPhase.LIVE &&
            !isSendingQuestion &&
            questionDraft.isNotBlank() &&
            questionDraft.length <= MAX_QUESTION_LENGTH

    val canDecreaseFont: Boolean get() = fontSizeSp > MIN_FONT_SP
    val canIncreaseFont: Boolean get() = fontSizeSp < MAX_FONT_SP

    fun withLargerFont() = copy(fontSizeSp = (fontSizeSp + FONT_STEP_SP).coerceAtMost(MAX_FONT_SP))

    fun withSmallerFont() = copy(fontSizeSp = (fontSizeSp - FONT_STEP_SP).coerceAtLeast(MIN_FONT_SP))

    fun withDisplaySettings(settings: CaptionDisplaySettings) = copy(
        fontSizeSp = settings.fontSizeSp.coerceIn(MIN_FONT_SP, MAX_FONT_SP),
        highContrast = settings.highContrast,
    )

    companion object {
        const val DEFAULT_FONT_SP = 22
        const val MIN_FONT_SP = 16
        const val MAX_FONT_SP = 36
        const val FONT_STEP_SP = 2
        const val MAX_QUESTION_LENGTH = 300
    }
}

/** All finished captions joined into one paragraph, plus the words still being spoken at the end. */
data class CaptionParagraphText(
    val finalText: String,
    val liveText: String,
) {
    val isEmpty: Boolean get() = finalText.isEmpty() && liveText.isEmpty()

    companion object {
        fun from(captions: List<Caption>, liveText: String): CaptionParagraphText {
            val finalText = captions.map { it.text.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
            val live = liveText.trim()
            return CaptionParagraphText(
                finalText = finalText,
                liveText = if (live.isNotEmpty() && finalText.isNotEmpty()) " $live" else live,
            )
        }
    }
}

data class QuestionMessage(val text: String, val isError: Boolean)

/** One question of the student and the lecturer's answer so far. */
data class QuestionThread(val question: LiveQuestion, val answerText: String)

// ---------------------------------------------------------------------------------------------
// One live session per student
// ---------------------------------------------------------------------------------------------

sealed interface JoinDecision {
    data object Allow : JoinDecision
    data class Blocked(val activeSession: ActiveLiveSession) : JoinDecision
}

/** Opening a second live session is blocked only while the one already joined is still live. */
object LiveSessionGuard {
    private const val LIVE = "LIVE"

    fun decide(
        sessionId: String,
        sessionStatus: String?,
        active: ActiveLiveSession?,
        activeStatus: String?,
    ): JoinDecision = when {
        active == null -> JoinDecision.Allow
        active.sessionId == sessionId -> JoinDecision.Allow
        sessionStatus != LIVE -> JoinDecision.Allow
        activeStatus != LIVE -> JoinDecision.Allow
        else -> JoinDecision.Blocked(active)
    }
}

// ---------------------------------------------------------------------------------------------
// ViewModel
// ---------------------------------------------------------------------------------------------

class CaptionLiveViewModel(
    private val sessionId: String,
    private val repository: CaptionRepository = CaptionRepository(),
    private val questionRepository: QuestionRepository = QuestionRepository(),
    private val classroomRepository: ClassroomRepository = ClassroomRepository(),
    private val preferences: CaptionPreferences? = null,
    private val activeSessionStore: ActiveLiveSessionStore? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<CaptionLiveUiState> = _uiState.asStateFlow()

    private var loadedClassroomId: String? = null
    private var observing = false

    init {
        viewModelScope.launch {
            when (val decision = checkJoin()) {
                is JoinDecision.Blocked -> _uiState.update {
                    it.copy(phase = SessionPhase.BLOCKED, blockedBy = decision.activeSession)
                }
                JoinDecision.Allow -> startObserving()
            }
        }
    }

    // --- Listening to the session ------------------------------------------------------------

    private fun startObserving() {
        if (observing) return
        observing = true
        observeMyQuestions()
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
                        rememberActiveSession(SessionPhase.NOT_FOUND)
                        return@collect
                    }
                    val phase = if (session.status == STATUS_ENDED) SessionPhase.ENDED else SessionPhase.LIVE
                    _uiState.update {
                        it.copy(
                            title = session.title,
                            liveText = if (phase == SessionPhase.ENDED) "" else session.liveText,
                            phase = phase,
                        )
                    }
                    rememberActiveSession(phase)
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
                rememberActiveSession(_uiState.value.phase)
            }
        }
    }

    // --- One live session per student --------------------------------------------------------

    private suspend fun checkJoin(): JoinDecision {
        val store = activeSessionStore ?: return JoinDecision.Allow
        val active = store.get()?.takeIf { it.sessionId != sessionId } ?: return JoinDecision.Allow
        return runCatching {
            LiveSessionGuard.decide(
                sessionId = sessionId,
                sessionStatus = repository.fetchSessionStatus(sessionId),
                active = active,
                activeStatus = repository.fetchSessionStatus(active.sessionId),
            )
        }.getOrDefault(JoinDecision.Allow)
    }

    /** Leave the live session the student was following and join this one instead. */
    fun switchToThisSession() {
        activeSessionStore?.clear()
        _uiState.update { it.copy(phase = SessionPhase.LOADING, blockedBy = null) }
        startObserving()
    }

    private fun rememberActiveSession(phase: SessionPhase) {
        val store = activeSessionStore ?: return
        when (phase) {
            SessionPhase.LIVE -> store.set(ActiveLiveSession(sessionId, _uiState.value.classroomName))
            SessionPhase.ENDED, SessionPhase.NOT_FOUND ->
                if (store.get()?.sessionId == sessionId) store.clear()
            else -> Unit
        }
    }

    // --- Font size and high contrast (remembered on the phone) -------------------------------

    private fun initialState(): CaptionLiveUiState {
        val saved = preferences?.load(CaptionLiveUiState.DEFAULT_FONT_SP) ?: return CaptionLiveUiState()
        return CaptionLiveUiState().withDisplaySettings(saved)
    }

    private fun updateDisplay(change: (CaptionLiveUiState) -> CaptionLiveUiState) {
        val updated = _uiState.updateAndGet(change)
        preferences?.save(CaptionDisplaySettings(updated.fontSizeSp, updated.highContrast))
    }

    fun increaseFont() = updateDisplay { it.withLargerFont() }

    fun decreaseFont() = updateDisplay { it.withSmallerFont() }

    fun toggleHighContrast() = updateDisplay { it.copy(highContrast = !it.highContrast) }

    // --- Sending a question ------------------------------------------------------------------

    fun onQuestionChange(text: String) = _uiState.update {
        it.copy(questionDraft = text.take(CaptionLiveUiState.MAX_QUESTION_LENGTH))
    }

    fun submitQuestion() {
        val state = _uiState.value
        if (!state.canSendQuestion) return
        val author = questionRepository.currentAuthor()
        if (author == null) {
            showMessage("Login dulu untuk mengirim pertanyaan", isError = true)
            return
        }
        val text = state.questionDraft.trim()
        _uiState.update { it.copy(isSendingQuestion = true, questionDraft = "") }
        viewModelScope.launch {
            runCatching { questionRepository.submitQuestion(sessionId, author, text) }
                .onSuccess {
                    _uiState.update { it.copy(isSendingQuestion = false) }
                    showMessage("Pertanyaan terkirim ke dosen", isError = false)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSendingQuestion = false, questionDraft = text) }
                    showMessage("Gagal mengirim pertanyaan: ${e.message ?: "coba lagi"}", isError = true)
                }
        }
    }

    private fun showMessage(text: String, isError: Boolean) =
        _uiState.update { it.copy(questionMessage = QuestionMessage(text, isError)) }

    fun onQuestionMessageShown() = _uiState.update { it.copy(questionMessage = null) }

    // --- My questions and their answer threads -----------------------------------------------

    fun openMyQuestions() = _uiState.update { it.copy(showMyQuestions = true, openThreadId = null) }

    fun openThread(questionId: String) = _uiState.update { it.copy(showMyQuestions = true, openThreadId = questionId) }

    fun backToMyQuestions() = _uiState.update { it.copy(openThreadId = null) }

    fun closeMyQuestions() = _uiState.update { it.copy(showMyQuestions = false, openThreadId = null) }

    /** Follows the student's own questions and opens a thread by itself when the lecturer starts answering it. */
    private fun observeMyQuestions() {
        val myId = questionRepository.currentAuthor()?.id ?: return
        val seenAnswering = mutableSetOf<String>()
        var firstLoad = true
        viewModelScope.launch {
            questionRepository.observeQuestions(sessionId)
                .catch { /* questions are optional on this screen; captions keep working */ }
                .collect { all ->
                    val mine = all.filter { it.studentId == myId }
                    val answeringNow = mine.filter { it.answerStatus == AnswerStatus.ANSWERING }.map { it.id }
                    val justStarted = if (firstLoad) null else answeringNow.firstOrNull { it !in seenAnswering }
                    seenAnswering += answeringNow
                    firstLoad = false
                    _uiState.update { state ->
                        if (justStarted == null) {
                            state.copy(myQuestions = mine)
                        } else {
                            state.copy(myQuestions = mine, showMyQuestions = true, openThreadId = justStarted)
                        }
                    }
                }
        }
    }

    companion object {
        private const val STATUS_ENDED = "ENDED"
    }
}
