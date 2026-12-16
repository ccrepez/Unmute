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
    val savingAnswer: Boolean = false,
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
    private var finishAnswer: (() -> Unit)? = null
    private var finishAnswerJob: Job? = null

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
        runFinishAnswer()
        captioner.stop()
        uiState = uiState.copy(listening = false, partial = "")
        clearLiveText()
    }

    fun finishAnswerAfterSentence(onFinish: () -> Unit) {
        if (uiState.partial.isEmpty()) {
            onFinish()
            return
        }
        finishAnswer = onFinish
        uiState = uiState.copy(savingAnswer = true)
        finishAnswerJob = viewModelScope.launch {
            delay(5000)
            runFinishAnswer()
        }
    }

    private fun runFinishAnswer() {
        val onFinish = finishAnswer
        if (onFinish == null) {
            return
        }
        finishAnswer = null
        finishAnswerJob?.cancel()
        finishAnswerJob = null
        uiState = uiState.copy(savingAnswer = false)
        onFinish()
    }

    fun endSession() {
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
        viewModelScope.launch {
            try {
                captionRepository.addCaption(uiState.sessionId, seq, text)
                runFinishAnswer()
                captionRepository.updateLiveText(uiState.sessionId, "")
                uiState = uiState.copy(sentCount = uiState.sentCount + 1)
            } catch (e: Exception) {
                uiState = uiState.copy(errorMessage = "Caption gagal terkirim: ${e.message}")
                runFinishAnswer()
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
