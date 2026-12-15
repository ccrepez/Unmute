package com.unmute.app.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.remote.ApiErrorParser
import com.unmute.app.data.repository.AuthRepository
import com.unmute.app.data.repository.ClassroomRepository
import com.unmute.app.data.repository.ProfileRepository
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loadingCount: Boolean = true,
    val classCount: Int = 0,
    val editing: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String = "",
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
            var count = 0
            if (classrooms != null) {
                count = classrooms.size
            }
            uiState = uiState.copy(loadingCount = false, classCount = count)
        }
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
                uiState = uiState.copy(saving = false, errorMessage = ApiErrorParser.message(e, "Gagal mengubah nama"))
            }
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
