package com.unmute.app.ui.lecturer

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.remote.ApiErrorParser
import com.unmute.app.data.repository.CaptionWriteRepository
import com.unmute.app.data.repository.SessionRepository
import com.unmute.app.speech.SpeechCaptioner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LecturerSessionUiState(
    val starting: Boolean = true,
    val sessionId: String = "",
    val sessionTitle: String = "",
    val listening: Boolean = false,
    val ending: Boolean = false,
    val ended: Boolean = false,
    val status: String = "Siap",
    val partial: String = "",
    val sentences: List<String> = emptyList(),
    val sentCount: Int = 0,
    val errorMessage: String = "",
    val answeringQuestionId: String = "",
    val answeringQuestionText: String = "",
)

class LecturerSessionViewModel(
    application: Application,
    private val classroomId: String,
    private val classroomName: String,
) : AndroidViewModel(application) {

    private val sessionRepository = SessionRepository()
    private val captionRepository = CaptionWriteRepository()
    private var nextSeq = 1L
    private var pendingLiveText = ""
    private var liveTextJob: Job? = null
    private var answerText = ""

    var uiState by mutableStateOf(LecturerSessionUiState())
        private set

    private val captioner = SpeechCaptioner(
        context = application,
        onPartial = { text -> showPartial(text) },
        onSentence = { text -> saveSentence(text) },
        onStatus = { text -> uiState = uiState.copy(status = text) },
    )

    init {
        startSession()
    }

    fun startSession() {
        uiState = uiState.copy(starting = true, errorMessage = "")
        viewModelScope.launch {
            try {
                val session = sessionRepository.startSession(classroomId, makeTitle())
                nextSeq = captionRepository.lastSeq(session.id) + 1
                uiState = uiState.copy(starting = false, sessionId = session.id, sessionTitle = session.title)
            } catch (e: Exception) {
                uiState = uiState.copy(starting = false, errorMessage = ApiErrorParser.message(e, "Gagal memulai sesi"))
            }
        }
    }

    fun startListening() {
        if (uiState.sessionId.isEmpty() || uiState.ended) {
            return
        }
        captioner.start()
        uiState = uiState.copy(listening = true, errorMessage = "")
    }

    fun pauseListening() {
        captioner.stop()
        uiState = uiState.copy(listening = false, partial = "")
        clearLiveText()
    }

    fun startAnswering(questionId: String, questionText: String) {
        if (uiState.answeringQuestionId.isNotEmpty()) {
            finishAnswering()
        }
        answerText = ""
        uiState = uiState.copy(answeringQuestionId = questionId, answeringQuestionText = questionText)
        viewModelScope.launch {
            try {
                captionRepository.setAnsweringQuestion(uiState.sessionId, questionId)
            } catch (e: Exception) {
                uiState = uiState.copy(errorMessage = "Gagal memulai menjawab: ${e.message}")
            }
        }
    }

    fun finishAnswering() {
        val questionId = uiState.answeringQuestionId
        if (questionId.isEmpty()) {
            return
        }
        answerText = ""
        uiState = uiState.copy(answeringQuestionId = "", answeringQuestionText = "")
        viewModelScope.launch {
            try {
                captionRepository.markAnswered(uiState.sessionId, questionId)
                captionRepository.setAnsweringQuestion(uiState.sessionId, "")
            } catch (e: Exception) {
                uiState = uiState.copy(errorMessage = "Gagal menyelesaikan jawaban: ${e.message}")
            }
        }
    }

    fun endSession() {
        finishAnswering()
        captioner.stop()
        uiState = uiState.copy(listening = false, ending = true, errorMessage = "")
        clearLiveText()
        viewModelScope.launch {
            delay(1000)
            try {
                sessionRepository.endSession(uiState.sessionId)
                uiState = uiState.copy(ending = false, ended = true, partial = "", status = "Sesi berakhir")
            } catch (e: Exception) {
                uiState = uiState.copy(ending = false, errorMessage = ApiErrorParser.message(e, "Gagal mengakhiri sesi"))
            }
        }
    }

    private fun showPartial(text: String) {
        if (!uiState.listening) {
            return
        }
        uiState = uiState.copy(partial = text)
        pendingLiveText = text
        if (liveTextJob != null) {
            return
        }
        liveTextJob = viewModelScope.launch {
            delay(1000)
            liveTextJob = null
            sendLiveText(pendingLiveText)
        }
    }

    private fun clearLiveText() {
        liveTextJob?.cancel()
        liveTextJob = null
        pendingLiveText = ""
        viewModelScope.launch {
            sendLiveText("")
        }
    }

    private suspend fun sendLiveText(text: String) {
        try {
            captionRepository.updateLiveText(uiState.sessionId, text)
        } catch (e: Exception) {
            uiState = uiState.copy(errorMessage = "Teks live gagal terkirim: ${e.message}")
        }
    }

    private fun saveSentence(text: String) {
        liveTextJob?.cancel()
        liveTextJob = null
        pendingLiveText = ""
        uiState = uiState.copy(sentences = uiState.sentences + text, partial = "")
        val seq = nextSeq
        nextSeq = nextSeq + 1
        val questionId = uiState.answeringQuestionId
        if (questionId.isNotEmpty()) {
            answerText = "$answerText $text".trim()
        }
        val answer = answerText
        viewModelScope.launch {
            try {
                captionRepository.addCaption(uiState.sessionId, seq, text, questionId)
                if (questionId.isNotEmpty()) {
                    captionRepository.updateAnswer(uiState.sessionId, questionId, answer)
                }
                captionRepository.updateLiveText(uiState.sessionId, "")
                uiState = uiState.copy(sentCount = uiState.sentCount + 1)
            } catch (e: Exception) {
                uiState = uiState.copy(errorMessage = "Caption gagal terkirim: ${e.message}")
            }
        }
    }

    private fun makeTitle(): String {
        val format = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        return "$classroomName - ${format.format(Date())}"
    }

    override fun onCleared() {
        captioner.release()
    }
}
