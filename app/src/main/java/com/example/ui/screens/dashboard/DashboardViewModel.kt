package com.example.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.ActivityItem
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.DemoUser
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.UiState
import com.example.core.service.AuthService
import com.example.core.service.DashboardService
import com.example.core.service.IncidentService
import com.example.core.service.TaskService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DashboardContent(
    val stats: DashboardStats,
    val allIncidents: List<Incident>,
    val tasks: List<FieldTask>,
    val activities: List<ActivityItem>,
    val demoOfficers: List<DemoOfficerOverview>,
    val demoApprovals: List<DemoPendingApproval>,
    val demoUserDirectory: List<DemoUser>
)

class DashboardViewModel(
    private val dashboardService: DashboardService,
    private val incidentService: IncidentService,
    private val taskService: TaskService,
    private val authService: AuthService
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<DashboardContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<DashboardContent>> = _uiState.asStateFlow()

    init {
        loadDashboard()
        observeIncidents()
    }

    private fun observeIncidents() {
        viewModelScope.launch {
            incidentService.incidentsFlow.collect { latestIncidents ->
                val current = _uiState.value
                if (current is UiState.Success) {
                    val sorted = latestIncidents.sortedByDescending { it.reportedEpochMillis }
                    _uiState.value = UiState.Success(current.data.copy(allIncidents = sorted))
                }
            }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val statsResult = dashboardService.getStats()
            val incidentsResult = incidentService.getIncidents()
            val tasksResult = taskService.getTasks()
            val activityResult = dashboardService.getRecentActivity()
            val officersResult = dashboardService.getDemoOfficers()
            val approvalsResult = dashboardService.getDemoPendingApprovals()

            if (statsResult.isSuccess &&
                incidentsResult.isSuccess &&
                tasksResult.isSuccess &&
                activityResult.isSuccess
            ) {
                val sortedIncidents = (incidentsResult.getOrNull() ?: emptyList())
                    .sortedByDescending { it.reportedEpochMillis }
                _uiState.value = UiState.Success(
                    DashboardContent(
                        stats = statsResult.getOrThrow(),
                        allIncidents = sortedIncidents,
                        tasks = tasksResult.getOrNull() ?: emptyList(),
                        activities = activityResult.getOrNull() ?: emptyList(),
                        demoOfficers = officersResult.getOrNull() ?: emptyList(),
                        demoApprovals = approvalsResult.getOrNull() ?: emptyList(),
                        demoUserDirectory = authService.getDemoUserDirectory()
                    )
                )
            } else {
                _uiState.value = UiState.Error(
                    "Unable to load dashboard demonstration data. Please retry."
                )
            }
        }
    }

    class Factory(
        private val dashboardService: DashboardService,
        private val incidentService: IncidentService,
        private val taskService: TaskService,
        private val authService: AuthService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                dashboardService = dashboardService,
                incidentService = incidentService,
                taskService = taskService,
                authService = authService
            ) as T
        }
    }
}
