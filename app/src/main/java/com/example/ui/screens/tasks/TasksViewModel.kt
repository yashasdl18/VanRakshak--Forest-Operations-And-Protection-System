package com.example.ui.screens.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.FieldTask
import com.example.core.model.UiState
import com.example.core.service.TaskService
import com.example.core.util.TaskFilterOption
import com.example.core.util.filterTasks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiModel(
    val allCount: Int,
    val filteredTasks: List<FieldTask>,
    val activeFilter: TaskFilterOption
)

class TasksViewModel(
    private val taskService: TaskService
) : ViewModel() {

    private val _sourceState = MutableStateFlow<UiState<List<FieldTask>>>(UiState.Loading)
    private val _selectedFilter = MutableStateFlow(TaskFilterOption.ALL)
    val selectedFilter: StateFlow<TaskFilterOption> = _selectedFilter.asStateFlow()

    val uiState: StateFlow<UiState<TasksUiModel>> = combine(_sourceState, _selectedFilter) { source, filter ->
        when (source) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(source.message)
            is UiState.Success -> {
                UiState.Success(
                    TasksUiModel(
                        allCount = source.data.size,
                        filteredTasks = filterTasks(source.data, filter),
                        activeFilter = filter
                    )
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    init {
        loadTasks()
    }

    fun loadTasks() {
        viewModelScope.launch {
            _sourceState.value = UiState.Loading
            _sourceState.value = taskService.getTasks().fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error("Unable to load field tasks. Please retry.") }
            )
        }
    }

    fun selectFilter(option: TaskFilterOption) {
        _selectedFilter.value = option
    }

    fun updateTaskStatus(taskId: String, newStatus: com.example.core.model.TaskStatus) {
        viewModelScope.launch {
            taskService.updateTaskStatus(taskId, newStatus)
            loadTasks()
        }
    }

    class Factory(
        private val taskService: TaskService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(taskService) as T
        }
    }
}
