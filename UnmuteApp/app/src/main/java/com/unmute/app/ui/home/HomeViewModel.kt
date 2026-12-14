package com.unmute.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unmute.app.data.model.ClassroomSummary
import com.unmute.app.data.repository.ClassroomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ClassroomFilter {
    ALL,
    LIVE_ONLY,
}

enum class ClassroomSort {
    NEWEST,
    A_TO_Z,
}

data class HomeUiState(
    val isLoading: Boolean = false,
    val classrooms: List<ClassroomSummary> = emptyList(),
    val searchQuery: String = "",
    val filter: ClassroomFilter = ClassroomFilter.ALL,
    val sort: ClassroomSort = ClassroomSort.NEWEST,
    val error: String? = null,
) {
    val liveCount: Int
        get() = classrooms.count { it.isLive }

    val hasActiveFilter: Boolean
        get() = searchQuery.isNotBlank() || filter != ClassroomFilter.ALL

    val visibleClassrooms: List<ClassroomSummary>
        get() {
            val query = searchQuery.trim()
            val filtered = classrooms.filter { classroom ->
                val matchesLive = filter == ClassroomFilter.ALL || classroom.isLive
                val matchesQuery = query.isEmpty() ||
                        classroom.name.contains(query, ignoreCase = true) ||
                        classroom.courseCode.contains(query, ignoreCase = true)
                matchesLive && matchesQuery
            }

            val comparator = when (sort) {
                ClassroomSort.NEWEST -> compareByDescending<ClassroomSummary> { it.isLive }
                    .thenByDescending { it.latestActivityAt ?: "" }
                    .thenBy { it.name.lowercase() }

                ClassroomSort.A_TO_Z -> compareByDescending<ClassroomSummary> { it.isLive }
                    .thenBy { it.name.lowercase() }
            }

            return filtered.sortedWith(comparator)
        }
}

class HomeViewModel(
    private val repository: ClassroomRepository = ClassroomRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.getClassrooms()
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, classrooms = list, error = null) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterChange(filter: ClassroomFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun onSortChange(sort: ClassroomSort) {
        _uiState.update { it.copy(sort = sort) }
    }

    fun resetFilters() {
        _uiState.update { it.copy(searchQuery = "", filter = ClassroomFilter.ALL) }
    }

    fun clear() {
        _uiState.value = HomeUiState()
    }
}