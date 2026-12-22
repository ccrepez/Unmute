package com.unmute.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.repository.CaptionWriteRepository
import com.unmute.app.data.repository.TEST_SESSION_ID
import com.unmute.app.util.SpeechCaptioner
import kotlinx.coroutines.launch

data class SpeechTestUiState(
    val listening: Boolean = false,
    val preparing: Boolean = false,
    val status: String = "Siap",
    val partial: String = "",
    val sentences: List<String> = emptyList(),
    val sentCount: Int = 0,
    val errorMessage: String = "",
)

class SpeechTestViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CaptionWriteRepository()
    private var nextSeq = 1L

    var uiState by mutableStateOf(SpeechTestUiState())
        private set

    private val captioner = SpeechCaptioner(
        context = application,
        onPartial = { text -> uiState = uiState.copy(partial = text) },
        onSentence = { text -> saveSentence(text) },
        onStatus = { text -> uiState = uiState.copy(status = text) },
    )

    fun startListening() {
        uiState = uiState.copy(preparing = true, errorMessage = "")
        viewModelScope.launch {
            try {
                nextSeq = repository.lastSeq(TEST_SESSION_ID) + 1
                captioner.start()
                uiState = uiState.copy(preparing = false, listening = true)
            } catch (e: Exception) {
                uiState = uiState.copy(preparing = false, errorMessage = "Gagal terhubung ke Firestore: ${e.message}")
            }
        }
    }

    fun stopListening() {
        captioner.stop()
        uiState = uiState.copy(listening = false)
    }

    fun resetSession() {
        uiState = uiState.copy(preparing = true, errorMessage = "")
        viewModelScope.launch {
            try {
                repository.resetSession(TEST_SESSION_ID)
                nextSeq = 1
                uiState = uiState.copy(preparing = false, partial = "", sentences = emptyList(), sentCount = 0)
            } catch (e: Exception) {
                uiState = uiState.copy(preparing = false, errorMessage = "Gagal mereset sesi: ${e.message}")
            }
        }
    }

    private fun saveSentence(text: String) {
        uiState = uiState.copy(sentences = uiState.sentences + text, partial = "")
        val seq = nextSeq
        nextSeq = nextSeq + 1
        viewModelScope.launch {
            try {
                repository.addCaption(TEST_SESSION_ID, seq, text)
                uiState = uiState.copy(sentCount = uiState.sentCount + 1)
            } catch (e: Exception) {
                uiState = uiState.copy(errorMessage = "Caption gagal terkirim: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        captioner.release()
    }
}
