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