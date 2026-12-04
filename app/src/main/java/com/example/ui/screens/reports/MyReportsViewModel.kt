package com.example.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MyReportsUiModel(
    val totalOwnCount: Int,
    val filtered: List<Incident>,
    val filter: IncidentFilter
)

class MyReportsViewModel(
    incidentService: IncidentService
) : ViewModel() {

    private val _filter = MutableStateFlow(IncidentFilter())
    val filter: StateFlow<IncidentFilter> = _filter.asStateFlow()

    private val _roleContext = MutableStateFlow<Pair<UserRole?, String>>(null to "")

    val uiState: StateFlow<UiState<MyReportsUiModel>> = combine(
        incidentService.incidentsFlow
            .catch { emit(emptyList()) },
        _filter,
        _roleContext
    ) { incidents, currentFilter, roleContext ->
        val ownReports = PermissionService.ownCitizenReportsFor(
            incidents = incidents,
            role = roleContext.first,
            userId = roleContext.second
        )
        val filtered = filterIncidents(ownReports, currentFilter)
        UiState.Success(
            MyReportsUiModel(
                totalOwnCount = ownReports.size,
                filtered = filtered,
                filter = currentFilter
            )
        ) as UiState<MyReportsUiModel>
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading
    )

    fun setCitizenContext(role: UserRole, userId: String) {
        if (_roleContext.value.first != role || _roleContext.value.second != userId) {
            _roleContext.value = role to userId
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
            return MyReportsViewModel(incidentService) as T
        }
    }
}
