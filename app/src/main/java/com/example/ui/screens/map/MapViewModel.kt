package com.example.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.MapZone
import com.example.core.model.UiState
import com.example.core.service.DashboardService
import com.example.core.service.IncidentService
import com.example.core.util.IncidentFilter
import com.example.core.util.filterIncidents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MapPreviewData(
    val zones: List<MapZone>,
    val filteredIncidents: List<Incident>,
    val selectedIncident: Incident?
)

class MapViewModel(
    private val dashboardService: DashboardService,
    private val incidentService: IncidentService
) : ViewModel() {

    private val _zones = MutableStateFlow<List<MapZone>>(emptyList())
    private val _incidentsState = MutableStateFlow<UiState<List<Incident>>>(UiState.Loading)
    private val _query = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<IncidentCategory?>(null)
    private val _selectedIncidentId = MutableStateFlow<String?>(null)

    val query: StateFlow<String> = _query.asStateFlow()
    val selectedCategory: StateFlow<IncidentCategory?> = _selectedCategory.asStateFlow()

    val uiState: StateFlow<UiState<MapPreviewData>> = combine(
        _zones,
        _incidentsState,
        _query,
        _selectedCategory,
        _selectedIncidentId
    ) { zones, incidentsState, query, category, selectedId ->
        when (incidentsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(incidentsState.message)
            is UiState.Success -> {
                val filtered = filterIncidents(
                    incidentsState.data,
                    IncidentFilter(query = query, category = category)
                )
                val selected = filtered.firstOrNull { it.id == selectedId }
                    ?: filtered.firstOrNull()
                UiState.Success(
                    MapPreviewData(
                        zones = zones,
                        filteredIncidents = filtered,
                        selectedIncident = selected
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
        loadMapPreview()
    }

    fun loadMapPreview() {
        viewModelScope.launch {
            _incidentsState.value = UiState.Loading
            val zonesResult = dashboardService.getMapZones()
            val incidentsResult = incidentService.getIncidents()
            _zones.value = zonesResult.getOrNull() ?: emptyList()
            _incidentsState.value = incidentsResult.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error("Unable to load map preview markers.") }
            )
        }
    }

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun selectCategory(category: IncidentCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun selectIncident(incidentId: String) {
        _selectedIncidentId.value = incidentId
    }

    class Factory(
        private val dashboardService: DashboardService,
        private val incidentService: IncidentService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(dashboardService, incidentService) as T
        }
    }
}
