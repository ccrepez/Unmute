package com.unmute.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.repository.ActiveLiveSession
import com.unmute.app.data.repository.ActiveLiveSessionStore
import com.unmute.app.data.repository.CaptionDisplaySettings
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.data.repository.CaptionRepository
import com.unmute.app.data.repository.ClassroomRepository
import com.unmute.app.data.repository.QuestionRepository
import com.unmute.app.model.AnswerStatus
import com.unmute.app.model.Caption
import com.unmute.app.model.LiveQuestion
import com.unmute.app.model.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/** Keadaan layar: memuat, live, berakhir, tidak ditemukan, atau diblokir. */
enum class SessionPhase { LOADING, LIVE, ENDED, NOT_FOUND, BLOCKED }

/** Semua data yang dibutuhkan layar caption. */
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

    /** Memperbesar huruf sampai batas maksimal. */
    fun withLargerFont() = copy(fontSizeSp = (fontSizeSp + FONT_STEP_SP).coerceAtMost(MAX_FONT_SP))

    /** Memperkecil huruf sampai batas minimal. */
    fun withSmallerFont() = copy(fontSizeSp = (fontSizeSp - FONT_STEP_SP).coerceAtLeast(MIN_FONT_SP))

    /** Memakai pengaturan tampilan yang tersimpan. */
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

data class CaptionParagraphText(
    val finalText: String,
    val liveText: String,
) {
    val isEmpty: Boolean get() = finalText.isEmpty() && liveText.isEmpty()

    companion object {
        /** Menggabungkan semua caption menjadi satu paragraf, ditambah kalimat yang sedang diucapkan. */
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

/** Satu pertanyaan beserta jawaban dosen sejauh ini. */
data class QuestionThread(val question: LiveQuestion, val answerText: String)

sealed interface JoinDecision {
    data object Allow : JoinDecision
    data class Blocked(val activeSession: ActiveLiveSession) : JoinDecision
}

object LiveSessionGuard {
    /** Sesi live kedua diblokir selama sesi yang pertama masih live. */
    fun decide(
        sessionId: String,
        sessionStatus: SessionStatus?,
        active: ActiveLiveSession?,
        activeStatus: SessionStatus?,
    ): JoinDecision = when {
        active == null -> JoinDecision.Allow
        active.sessionId == sessionId -> JoinDecision.Allow
        sessionStatus != SessionStatus.LIVE -> JoinDecision.Allow
        activeStatus != SessionStatus.LIVE -> JoinDecision.Allow
        else -> JoinDecision.Blocked(active)
    }
}

/** Mengatur logika layar caption mahasiswa. */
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

    /** Mendengarkan caption dan status sesi dari Firestore secara langsung. */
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
                    val phase = if (session.status == SessionStatus.ENDED) SessionPhase.ENDED else SessionPhase.LIVE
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

    /** Mengambil nama dan kode kelas dari Express. */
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

    /** Mengecek apakah mahasiswa boleh masuk ke sesi ini. */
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

    /** Meninggalkan sesi live sebelumnya, lalu masuk ke sesi ini. */
    fun switchToThisSession() {
        activeSessionStore?.clear()
        _uiState.update { it.copy(phase = SessionPhase.LOADING, blockedBy = null) }
        startObserving()
    }

    /** Menyimpan atau menghapus catatan sesi live yang sedang diikuti. */
    private fun rememberActiveSession(phase: SessionPhase) {
        val store = activeSessionStore ?: return
        when (phase) {
            SessionPhase.LIVE -> store.set(ActiveLiveSession(sessionId, _uiState.value.classroomName))
            SessionPhase.ENDED, SessionPhase.NOT_FOUND ->
                if (store.get()?.sessionId == sessionId) store.clear()
            else -> Unit
        }
    }

    /** Keadaan awal layar, memakai ukuran huruf yang tersimpan. */
    private fun initialState(): CaptionLiveUiState {
        val saved = preferences?.load(CaptionLiveUiState.DEFAULT_FONT_SP) ?: return CaptionLiveUiState()
        return CaptionLiveUiState().withDisplaySettings(saved)
    }

    /** Mengubah tampilan sekaligus menyimpan pilihannya di HP. */
    private fun updateDisplay(change: (CaptionLiveUiState) -> CaptionLiveUiState) {
        val updated = _uiState.updateAndGet(change)
        preferences?.save(CaptionDisplaySettings(updated.fontSizeSp, updated.highContrast))
    }

    /** Tombol perbesar huruf. */
    fun increaseFont() = updateDisplay { it.withLargerFont() }

    /** Tombol perkecil huruf. */
    fun decreaseFont() = updateDisplay { it.withSmallerFont() }

    /** Menyalakan atau mematikan kontras tinggi. */
    fun toggleHighContrast() = updateDisplay { it.copy(highContrast = !it.highContrast) }

    /** Menyimpan ketikan pertanyaan, dibatasi panjang maksimal. */
    fun onQuestionChange(text: String) = _uiState.update {
        it.copy(questionDraft = text.take(CaptionLiveUiState.MAX_QUESTION_LENGTH))
    }

    /** Mengirim pertanyaan ke dosen. Kalau gagal, ketikannya dikembalikan. */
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

    /** Menampilkan pesan singkat. */
    private fun showMessage(text: String, isError: Boolean) =
        _uiState.update { it.copy(questionMessage = QuestionMessage(text, isError)) }

    /** Menghapus pesan setelah ditampilkan. */
    fun onQuestionMessageShown() = _uiState.update { it.copy(questionMessage = null) }

    /** Membuka daftar pertanyaanku. */
    fun openMyQuestions() = _uiState.update { it.copy(showMyQuestions = true, openThreadId = null) }

    /** Membuka obrolan satu pertanyaan. */
    fun openThread(questionId: String) = _uiState.update { it.copy(showMyQuestions = true, openThreadId = questionId) }

    /** Kembali dari obrolan ke daftar. */
    fun backToMyQuestions() = _uiState.update { it.copy(openThreadId = null) }

    /** Menutup panel pertanyaan. */
    fun closeMyQuestions() = _uiState.update { it.copy(showMyQuestions = false, openThreadId = null) }

    /** Memantau pertanyaanku, obrolannya terbuka otomatis saat dosen mulai menjawab. */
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
                        val withMine = state.copy(myQuestions = mine)
                        if (justStarted == null) withMine else withMine.copy(showMyQuestions = true, openThreadId = justStarted)
                    }
                }
        }
    }
}
