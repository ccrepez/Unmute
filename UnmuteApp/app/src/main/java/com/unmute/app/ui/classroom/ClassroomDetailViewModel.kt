package com.unmute.app.ui.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.ClassroomDetail
import com.unmute.app.data.repository.ClassroomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClassroomDetailUiState(
    val isLoading: Boolean = true,
    val detail: ClassroomDetail? = null,
    val error: String? = null,
    val isSubmitting: Boolean = false,
    val actionError: String? = null,
    val isDeleted: Boolean = false,
)

class ClassroomDetailViewModel(
    private val classroomId: String,
    private val repository: ClassroomRepository = ClassroomRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClassroomDetailUiState())
    val uiState: StateFlow<ClassroomDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    fun updateClassroom(name: String, courseCode: String, onSuccess: () -> Unit) {
        val cleanName = name.trim()
        val cleanCode = courseCode.trim()
        if (cleanName.isEmpty() || cleanCode.isEmpty()) {
            _uiState.update { it.copy(actionError = "Nama kelas dan kode mata kuliah wajib diisi") }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, actionError = null) }
        viewModelScope.launch {
            repository.updateClassroom(classroomId, cleanName, cleanCode)
                .onSuccess { updated ->
                    _uiState.update { current ->
                        current.copy(
                            isSubmitting = false,
                            detail = current.detail?.copy(
                                name = updated.name,
                                courseCode = updated.courseCode,
                            ),
                        )
                    }
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmitting = false, actionError = e.message) }
                }
        }
    }

    fun deleteClassroom() {
        val detail = _uiState.value.detail
        if (detail?.isLive == true) {
            _uiState.update {
                it.copy(actionError = "Kelas yang sedang LIVE tidak boleh dihapus. Akhiri sesi terlebih dahulu.")
            }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, actionError = null) }
        viewModelScope.launch {
            repository.deleteClassroom(classroomId)
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false, isDeleted = true) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmitting = false, actionError = e.message) }
                }
        }
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.getClassroomDetail(classroomId)
                .onSuccess { detail ->
                    _uiState.update { it.copy(isLoading = false, detail = detail, error = null) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
        }
    }
}