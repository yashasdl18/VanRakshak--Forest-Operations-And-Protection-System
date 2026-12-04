package com.example.ui.screens.incidents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.UiState
import com.example.core.model.UserRole
import com.example.core.service.IncidentService
import com.example.core.service.PermissionService
import com.example.core.util.IncidentFilter
import com.example.core.util.filterIncidents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IncidentsUiModel(
    val allCount: Int,
    val filtered: List<Incident>,
    val filter: IncidentFilter
)

class IncidentsViewModel(
    private val incidentService: IncidentService
) : ViewModel() {

    private val _sourceState = MutableStateFlow<UiState<List<Incident>>>(UiState.Loading)
    private val _filter = MutableStateFlow(IncidentFilter())
    private val _roleContext = MutableStateFlow<Pair<UserRole?, String>>(null to "")
    val filter: StateFlow<IncidentFilter> = _filter.asStateFlow()

    val uiState: StateFlow<UiState<IncidentsUiModel>> = combine(
        _sourceState,
        _filter,
        _roleContext
    ) { source, currentFilter, roleContext ->
        when (source) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(source.message)
            is UiState.Success -> {
                val scoped = if (roleContext.first != null) {
                    PermissionService.visibleIncidentsFor(
                        incidents = source.data,
                        role = roleContext.first,
                        userId = roleContext.second
                    )
                } else {
                    source.data
                }
                val filtered = filterIncidents(scoped, currentFilter)
                UiState.Success(
                    IncidentsUiModel(
                        allCount = scoped.size,
                        filtered = filtered,
                        filter = currentFilter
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
        loadIncidents()
        observeIncidents()
    }

    private fun observeIncidents() {
        viewModelScope.launch {
            incidentService.incidentsFlow.collect { latest ->
                if (_sourceState.value is UiState.Success) {
                    _sourceState.value = UiState.Success(latest)
                }
            }
        }
    }

    fun setRoleContext(role: UserRole, userId: String) {
        if (_roleContext.value.first != role || _roleContext.value.second != userId) {
            _roleContext.value = role to userId
        }
    }

    fun loadIncidents() {
        viewModelScope.launch {
            _sourceState.value = UiState.Loading
            val result = incidentService.getIncidents()
            _sourceState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error("Unable to load sample incidents. Please retry.") }
            )
        }
    }

    fun updateQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun selectCategory(category: IncidentCategory?) {
        val next = if (_filter.value.category == category) null else category
        _filter.value = _filter.value.copy(category = next)
    }

    fun selectStatus(status: IncidentStatus?) {
        val next = if (_filter.value.status == status) null else status
        _filter.value = _filter.value.copy(status = next)
    }

    fun selectPriority(priority: Priority?) {
        val next = if (_filter.value.priority == priority) null else priority
        _filter.value = _filter.value.copy(priority = next)
    }

    fun toggleSortOrder() {
        _filter.value = _filter.value.copy(sortNewestFirst = !_filter.value.sortNewestFirst)
    }

    fun clearFilters() {
        _filter.value = IncidentFilter()
    }

    class Factory(
        private val incidentService: IncidentService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IncidentsViewModel(incidentService) as T
        }
    }
}
