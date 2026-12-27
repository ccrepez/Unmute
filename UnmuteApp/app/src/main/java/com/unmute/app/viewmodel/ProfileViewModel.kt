package com.unmute.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.remote.ApiErrorParser
import com.unmute.app.data.repository.AuthRepository
import com.unmute.app.data.repository.CaptionDisplaySettings
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.data.repository.ClassroomRepository
import com.unmute.app.data.repository.ProfileRepository
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loadingCount: Boolean = true,
    val classCount: Int = 0,
    val totalStudents: Int = 0,
    val captionFontSizeSp: Int = CaptionLiveUiState.DEFAULT_FONT_SP,
    val captionHighContrast: Boolean = false,
    val editing: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String = "",
    val confirmingLogout: Boolean = false,
    val confirmingPasswordReset: Boolean = false,
    val sendingPasswordReset: Boolean = false,
    val passwordResetMessage: String? = null,
    val passwordResetError: String? = null,
    val showLanguageInfo: Boolean = false,
)

class ProfileViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()
    private val classroomRepository = ClassroomRepository()
    private val authRepository = AuthRepository()

    var uiState by mutableStateOf(ProfileUiState())
        private set

    init {
        loadClassCount()
    }

    fun loadClassCount() {
        uiState = uiState.copy(loadingCount = true)
        viewModelScope.launch {
            val result = classroomRepository.getClassrooms()
            val classrooms = result.getOrNull()
            uiState = uiState.copy(
                loadingCount = false,
                classCount = classrooms?.size ?: 0,
                totalStudents = classrooms?.sumOf { it.memberCount } ?: 0,
            )
        }
    }

    fun loadCaptionPreferences(prefs: CaptionPreferences) {
        val settings = prefs.load(CaptionLiveUiState.DEFAULT_FONT_SP)
        uiState = uiState.copy(
            captionFontSizeSp = settings.fontSizeSp.coerceIn(
                CaptionLiveUiState.MIN_FONT_SP,
                CaptionLiveUiState.MAX_FONT_SP,
            ),
            captionHighContrast = settings.highContrast,
        )
    }

    fun updateCaptionFontSize(prefs: CaptionPreferences, fontSizeSp: Int) {
        val clamped = fontSizeSp.coerceIn(CaptionLiveUiState.MIN_FONT_SP, CaptionLiveUiState.MAX_FONT_SP)
        uiState = uiState.copy(captionFontSizeSp = clamped)
        prefs.save(CaptionDisplaySettings(clamped, uiState.captionHighContrast))
    }

    fun updateCaptionHighContrast(prefs: CaptionPreferences, highContrast: Boolean) {
        uiState = uiState.copy(captionHighContrast = highContrast)
        prefs.save(CaptionDisplaySettings(uiState.captionFontSizeSp, highContrast))
    }

    fun openEdit() {
        uiState = uiState.copy(editing = true, errorMessage = "")
    }

    fun closeEdit() {
        uiState = uiState.copy(editing = false, errorMessage = "")
    }

    fun saveName(name: String) {
        if (name.isBlank()) {
            uiState = uiState.copy(errorMessage = "Nama wajib diisi")
            return
        }
        uiState = uiState.copy(saving = true, errorMessage = "")
        viewModelScope.launch {
            try {
                profileRepository.updateName(name.trim())
                uiState = uiState.copy(saving = false, editing = false)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    saving = false,
                    errorMessage = ApiErrorParser.message(e, "Gagal mengubah nama"),
                )
            }
        }
    }

    fun openPasswordReset() {
        uiState = uiState.copy(
            confirmingPasswordReset = true,
            passwordResetMessage = null,
            passwordResetError = null,
        )
    }

    fun closePasswordReset() {
        if (uiState.sendingPasswordReset) return
        uiState = uiState.copy(
            confirmingPasswordReset = false,
            passwordResetMessage = null,
            passwordResetError = null,
        )
    }

    fun sendPasswordReset(email: String) {
        uiState = uiState.copy(
            sendingPasswordReset = true,
            passwordResetMessage = null,
            passwordResetError = null,
        )
        viewModelScope.launch {
            authRepository.sendPasswordReset(email)
                .onSuccess {
                    uiState = uiState.copy(
                        sendingPasswordReset = false,
                        passwordResetMessage = "Link ubah password sudah dikirim ke $email. Cek kotak masuk atau folder spam.",
                    )
                }
                .onFailure { e ->
                    uiState = uiState.copy(
                        sendingPasswordReset = false,
                        passwordResetError = e.message ?: "Gagal mengirim email ubah password",
                    )
                }
        }
    }

    fun openLanguageInfo() {
        uiState = uiState.copy(showLanguageInfo = true)
    }

    fun closeLanguageInfo() {
        uiState = uiState.copy(showLanguageInfo = false)
    }

    fun openLogoutConfirm() {
        uiState = uiState.copy(confirmingLogout = true)
    }

    fun closeLogoutConfirm() {
        uiState = uiState.copy(confirmingLogout = false)
    }

    fun logout() {
        uiState = uiState.copy(confirmingLogout = false)
        authRepository.logout()
    }
}