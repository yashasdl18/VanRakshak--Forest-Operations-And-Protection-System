package com.example.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.location.DeviceLocationResult
import com.example.core.location.DeviceLocationService
import com.example.core.location.LocationFailureReason
import com.example.core.location.LocationPermissionStatus
import com.example.core.location.MapConfiguration
import com.example.core.location.MapRenderMode
import com.example.core.model.CapturedLocation
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.MapZone
import com.example.core.model.UiState
import com.example.core.model.UserRole
import com.example.core.service.DashboardService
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
import kotlinx.coroutines.launch

data class OperationsMapData(
    val zones: List<MapZone>,
    val mappedIncidents: List<Incident>,
    val unmappedIncidents: List<Incident>,
    val selectedIncident: Incident?,
    val totalVisibleIncidents: Int
)

data class MapLocationUiState(
    val currentUserLocation: CapturedLocation? = null,
    val isApproximateOnly: Boolean = false,
    val isFetchingLocation: Boolean = false,
    val permissionStatus: LocationPermissionStatus = LocationPermissionStatus.UNKNOWN,
    val errorReason: LocationFailureReason? = null,
    val errorMessage: String? = null
)

private data class ActiveIdentity(
    val role: UserRole? = null,
    val userId: String = ""
)

private data class MapFilterParams(
    val query: String,
    val category: IncidentCategory?,
    val selectedIncidentId: String?,
    val identity: ActiveIdentity
)

class MapViewModel(
    private val dashboardService: DashboardService,
    private val incidentService: IncidentService,
    private val deviceLocationService: DeviceLocationService,
    private val mapConfiguration: MapConfiguration
) : ViewModel() {

    private val _zones = MutableStateFlow<List<MapZone>>(emptyList())
    private val _incidentsFlowState = MutableStateFlow<UiState<List<Incident>>>(UiState.Loading)
    private val _query = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<IncidentCategory?>(null)
    private val _selectedIncidentId = MutableStateFlow<String?>(null)
    private val _identity = MutableStateFlow(ActiveIdentity())

    private val _mapRenderMode = MutableStateFlow(
        if (mapConfiguration.isLiveMapConfigured) MapRenderMode.LIVE_GOOGLE_MAP
        else MapRenderMode.MISSING_API_KEY
    )
    private val _isLiveMapLoaded = MutableStateFlow(false)
    private val _mapErrorMessage = MutableStateFlow<String?>(null)
    private val _zoomLevel = MutableStateFlow(12.5f)
    private val _locationState = MutableStateFlow(
        MapLocationUiState(permissionStatus = deviceLocationService.checkPermissionStatus())
    )

    val query: StateFlow<String> = _query.asStateFlow()
    val selectedCategory: StateFlow<IncidentCategory?> = _selectedCategory.asStateFlow()
    val mapRenderMode: StateFlow<MapRenderMode> = _mapRenderMode.asStateFlow()
    val isLiveMapLoaded: StateFlow<Boolean> = _isLiveMapLoaded.asStateFlow()
    val mapErrorMessage: StateFlow<String?> = _mapErrorMessage.asStateFlow()
    val zoomLevel: StateFlow<Float> = _zoomLevel.asStateFlow()
    val locationState: StateFlow<MapLocationUiState> = _locationState.asStateFlow()
    val mapConfigSummary: String get() = mapConfiguration.statusSummary

    private val filterParams = combine(
        _query,
        _selectedCategory,
        _selectedIncidentId,
        _identity
    ) { query, category, selectedId, identity ->
        MapFilterParams(
            query = query,
            category = category,
            selectedIncidentId = selectedId,
            identity = identity
        )
    }

    val uiState: StateFlow<UiState<OperationsMapData>> = combine(
        _zones,
        _incidentsFlowState,
        filterParams
    ) { zones, incidentsState, params ->
        when (incidentsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(incidentsState.message)
            is UiState.Success -> {
                val roleScoped = if (params.identity.role != null) {
                    PermissionService.visibleIncidentsFor(
                        incidents = incidentsState.data,
                        role = params.identity.role,
                        userId = params.identity.userId
                    )
                } else {
                    incidentsState.data
                }
                val filtered = filterIncidents(
                    roleScoped,
                    IncidentFilter(query = params.query, category = params.category)
                )
                val mapped = filtered.filter { it.hasValidCoordinates }
                val unmapped = filtered.filter { !it.hasValidCoordinates }
                val selected = filtered.firstOrNull { it.id == params.selectedIncidentId }
                    ?: mapped.firstOrNull()
                    ?: unmapped.firstOrNull()
                UiState.Success(
                    OperationsMapData(
                        zones = zones,
                        mappedIncidents = mapped,
                        unmappedIncidents = unmapped,
                        selectedIncident = selected,
                        totalVisibleIncidents = roleScoped.size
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
        observeLiveIncidents()
        loadMapPreview()
    }

    private fun observeLiveIncidents() {
        viewModelScope.launch {
            incidentService.incidentsFlow
                .catch { error ->
                    _incidentsFlowState.value = UiState.Error(
                        error.message ?: "Unable to observe incident markers."
                    )
                }
                .collect { incidents ->
                    _incidentsFlowState.value = UiState.Success(incidents)
                }
        }
    }

    fun setActiveIdentity(role: UserRole, userId: String) {
        if (_identity.value.role != role || _identity.value.userId != userId) {
            _identity.value = ActiveIdentity(role = role, userId = userId)
        }
    }

    fun loadMapPreview() {
        viewModelScope.launch {
            _incidentsFlowState.value = UiState.Loading
            val zonesResult = dashboardService.getMapZones()
            val incidentsResult = incidentService.getIncidents()
            _zones.value = zonesResult.getOrNull() ?: emptyList()
            _incidentsFlowState.value = incidentsResult.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Unable to load operations map markers.") }
            )
            retryMapDisplay()
        }
    }

    fun retryMapDisplay() {
        _mapErrorMessage.value = null
        _isLiveMapLoaded.value = false
        _mapRenderMode.value = if (mapConfiguration.isLiveMapConfigured) {
            MapRenderMode.LIVE_GOOGLE_MAP
        } else {
            MapRenderMode.MISSING_API_KEY
        }
    }

    fun reportMapLoadError(message: String) {
        _mapErrorMessage.value = message
        _mapRenderMode.value = MapRenderMode.ERROR
    }

    fun onLiveMapLoaded() {
        _isLiveMapLoaded.value = true
    }

    fun zoomIn() {
        _zoomLevel.value = (_zoomLevel.value + 1.0f).coerceIn(5.0f, 18.0f)
    }

    fun zoomOut() {
        _zoomLevel.value = (_zoomLevel.value - 1.0f).coerceIn(5.0f, 18.0f)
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

    fun refreshPermissionStatus(): LocationPermissionStatus {
        val checked = deviceLocationService.checkPermissionStatus()
        val current = _locationState.value
        val preservedStatus = if (checked == LocationPermissionStatus.UNKNOWN &&
            (current.permissionStatus == LocationPermissionStatus.DENIED_CAN_RETRY ||
                current.permissionStatus == LocationPermissionStatus.PERMANENTLY_DENIED)
        ) {
            current.permissionStatus
        } else {
            checked
        }
        _locationState.value = current.copy(permissionStatus = preservedStatus)
        return preservedStatus
    }

    fun onPermissionResult(status: LocationPermissionStatus, captureIfGranted: Boolean = true) {
        when (status) {
            LocationPermissionStatus.GRANTED_PRECISE,
            LocationPermissionStatus.GRANTED_APPROXIMATE -> {
                _locationState.value = _locationState.value.copy(
                    permissionStatus = status,
                    errorReason = null,
                    errorMessage = null
                )
                if (captureIfGranted) {
                    captureCurrentUserLocation(preferPrecise = status == LocationPermissionStatus.GRANTED_PRECISE)
                }
            }
            LocationPermissionStatus.DENIED_CAN_RETRY -> {
                _locationState.value = _locationState.value.copy(
                    permissionStatus = status,
                    isFetchingLocation = false,
                    errorReason = LocationFailureReason.PERMISSION_DENIED,
                    errorMessage = "Location permission denied. You can still inspect all incident markers on the map."
                )
            }
            LocationPermissionStatus.PERMANENTLY_DENIED -> {
                _locationState.value = _locationState.value.copy(
                    permissionStatus = status,
                    isFetchingLocation = false,
                    errorReason = LocationFailureReason.PERMISSION_DENIED,
                    errorMessage = "Location permission was permanently denied. Open App Settings to enable foreground location."
                )
            }
            LocationPermissionStatus.UNKNOWN -> Unit
        }
    }

    fun captureCurrentUserLocation(preferPrecise: Boolean = false) {
        if (_locationState.value.isFetchingLocation) return
        viewModelScope.launch {
            _locationState.value = _locationState.value.copy(
                isFetchingLocation = true,
                errorReason = null,
                errorMessage = null
            )
            when (val result = deviceLocationService.captureCurrentLocation(preferPrecise = preferPrecise)) {
                is DeviceLocationResult.Success -> {
                    _locationState.value = _locationState.value.copy(
                        currentUserLocation = result.location,
                        isApproximateOnly = result.isApproximateOnly,
                        isFetchingLocation = false,
                        permissionStatus = deviceLocationService.checkPermissionStatus(),
                        errorReason = null,
                        errorMessage = null
                    )
                }
                is DeviceLocationResult.Error -> {
                    val updatedPermission = if (result.reason == LocationFailureReason.PERMISSION_DENIED) {
                        val currentStatus = _locationState.value.permissionStatus
                        if (currentStatus == LocationPermissionStatus.PERMANENTLY_DENIED) {
                            LocationPermissionStatus.PERMANENTLY_DENIED
                        } else {
                            LocationPermissionStatus.DENIED_CAN_RETRY
                        }
                    } else {
                        _locationState.value.permissionStatus
                    }
                    _locationState.value = _locationState.value.copy(
                        isFetchingLocation = false,
                        permissionStatus = updatedPermission,
                        errorReason = result.reason,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun clearLocationError() {
        _locationState.value = _locationState.value.copy(
            errorReason = null,
            errorMessage = null
        )
    }

    class Factory(
        private val dashboardService: DashboardService,
        private val incidentService: IncidentService,
        private val deviceLocationService: DeviceLocationService,
        private val mapConfiguration: MapConfiguration
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(
                dashboardService = dashboardService,
                incidentService = incidentService,
                deviceLocationService = deviceLocationService,
                mapConfiguration = mapConfiguration
            ) as T
        }
    }
}
