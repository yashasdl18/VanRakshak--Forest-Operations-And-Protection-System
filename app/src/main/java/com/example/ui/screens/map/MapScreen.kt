package com.example.ui.screens.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.location.LocationFailureReason
import com.example.core.location.LocationPermissionStatus
import com.example.core.location.MapRenderMode
import com.example.core.model.IncidentCategory
import com.example.core.model.UiState
import com.example.core.model.UserRole
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.LocationPermissionRationaleDialog
import com.example.ui.components.LocationStatusNoticeCard
import com.example.ui.components.openAppLocationSettings
import com.example.ui.components.openDeviceLocationSettings
import com.example.ui.components.rememberLocationPermissionRequester

@Composable
fun MapScreen(
    viewModel: MapViewModel,
    activeRole: UserRole,
    userId: String,
    onIncidentClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(activeRole, userId) {
        viewModel.setActiveIdentity(activeRole, userId)
    }

    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val mapRenderMode by viewModel.mapRenderMode.collectAsStateWithLifecycle()
    val isLiveMapLoaded by viewModel.isLiveMapLoaded.collectAsStateWithLifecycle()
    val mapErrorMessage by viewModel.mapErrorMessage.collectAsStateWithLifecycle()
    val zoomLevel by viewModel.zoomLevel.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()

    var showRationaleDialog by remember { mutableStateOf(false) }

    val permissionRequester = rememberLocationPermissionRequester(context) { result ->
        viewModel.onPermissionResult(result, captureIfGranted = true)
    }

    val onRequestUserLocation: () -> Unit = {
        val currentPerm = viewModel.refreshPermissionStatus()
        when (currentPerm) {
            LocationPermissionStatus.GRANTED_PRECISE,
            LocationPermissionStatus.GRANTED_APPROXIMATE -> {
                viewModel.captureCurrentUserLocation(
                    preferPrecise = currentPerm == LocationPermissionStatus.GRANTED_PRECISE
                )
            }
            LocationPermissionStatus.PERMANENTLY_DENIED -> {
                viewModel.onPermissionResult(LocationPermissionStatus.PERMANENTLY_DENIED)
            }
            LocationPermissionStatus.DENIED_CAN_RETRY,
            LocationPermissionStatus.UNKNOWN -> {
                if (permissionRequester.shouldShowRationale(false)) {
                    showRationaleDialog = true
                } else {
                    permissionRequester.launchRequest(false)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("map_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("map_content_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Operations Map",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = AppConstants.MAP_PREVIEW_BANNER_TITLE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    DemoDisclaimerBanner(
                        title = AppConstants.MAP_PREVIEW_BANNER_TITLE,
                        subtitle = AppConstants.MAP_PREVIEW_DISCLAIMER
                    )
                }
            }

            item {
                UserLocationSummaryStrip(
                    locationState = locationState,
                    onMyLocationClick = onRequestUserLocation
                )
            }

            if (!locationState.errorMessage.isNullOrBlank()) {
                item {
                    val reason = locationState.errorReason
                    val primaryLabel = when {
                        locationState.permissionStatus == LocationPermissionStatus.PERMANENTLY_DENIED ->
                            "Open App Settings"
                        reason == LocationFailureReason.GPS_DISABLED ->
                            "Location Settings"
                        reason == LocationFailureReason.PERMISSION_DENIED ->
                            "Try Permission Again"
                        else -> "Retry GPS"
                    }
                    LocationStatusNoticeCard(
                        title = when (reason) {
                            LocationFailureReason.PERMISSION_DENIED -> "Location Permission Not Granted"
                            LocationFailureReason.GPS_DISABLED -> "Location Services Disabled"
                            LocationFailureReason.TIMEOUT -> "Location Request Timed Out"
                            else -> "Location Unavailable"
                        },
                        message = locationState.errorMessage!!,
                        primaryActionLabel = primaryLabel,
                        onPrimaryAction = {
                            when {
                                locationState.permissionStatus == LocationPermissionStatus.PERMANENTLY_DENIED ->
                                    openAppLocationSettings(context)
                                reason == LocationFailureReason.GPS_DISABLED ->
                                    openDeviceLocationSettings(context)
                                reason == LocationFailureReason.PERMISSION_DENIED ->
                                    permissionRequester.launchRequest(false)
                                else -> onRequestUserLocation()
                            }
                        },
                        secondaryActionLabel = "Dismiss",
                        onSecondaryAction = viewModel::clearLocationError,
                        testTag = "map_location_error_card"
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_search_field"),
                    placeholder = { Text("Search incidents, coordinates, or zones…") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = "Search map")
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(imageVector = Icons.Outlined.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { viewModel.selectCategory(null) },
                            label = { Text("All Zones") }
                        )
                    }
                    items(IncidentCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { viewModel.selectCategory(category) },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            when (val state = uiState) {
                is UiState.Loading -> {
                    item { LoadingStateView() }
                }

                is UiState.Error -> {
                    item {
                        ErrorStateView(
                            message = state.message,
                            onRetry = viewModel::loadMapPreview
                        )
                    }
                }

                is UiState.Success -> {
                    val data = state.data
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${data.mappedIncidents.size} mapped markers • ${data.unmappedIncidents.size} without GPS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("map_marker_count_text")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${data.zones.size} Reserve Zones",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    when (mapRenderMode) {
                        MapRenderMode.LIVE_GOOGLE_MAP -> {
                            item {
                                LiveOperationsGoogleMapCard(
                                    mappedIncidents = data.mappedIncidents,
                                    selectedIncident = data.selectedIncident,
                                    userLocation = locationState.currentUserLocation,
                                    zoomLevel = zoomLevel,
                                    isMapLoaded = isLiveMapLoaded,
                                    onMapLoaded = viewModel::onLiveMapLoaded,
                                    onMarkerClick = viewModel::selectIncident,
                                    onZoomIn = viewModel::zoomIn,
                                    onZoomOut = viewModel::zoomOut
                                )
                            }
                        }

                        MapRenderMode.MISSING_API_KEY -> {
                            item {
                                MissingMapConfigCard(statusSummary = viewModel.mapConfigSummary)
                            }
                            item {
                                FallbackOperationsMapPlot(
                                    zones = data.zones,
                                    mappedIncidents = data.mappedIncidents,
                                    selectedIncidentId = data.selectedIncident?.id,
                                    userLocation = locationState.currentUserLocation,
                                    zoomLevel = zoomLevel,
                                    onMarkerClick = viewModel::selectIncident,
                                    onZoomIn = viewModel::zoomIn,
                                    onZoomOut = viewModel::zoomOut
                                )
                            }
                        }

                        MapRenderMode.ERROR -> {
                            item {
                                ErrorStateView(
                                    message = mapErrorMessage ?: "Unable to initialize live Operations Map.",
                                    onRetry = viewModel::retryMapDisplay,
                                    modifier = Modifier.testTag("map_error_state")
                                )
                            }
                        }
                    }

                    item {
                        MapLegendCard()
                    }

                    item {
                        val selected = data.selectedIncident
                        if (selected == null) {
                            EmptyStateView(
                                title = "No matching incidents on map",
                                description = "Adjust search or category filters to inspect forest incidents.",
                                actionLabel = "Reset Filters",
                                onAction = {
                                    viewModel.updateQuery("")
                                    viewModel.selectCategory(null)
                                },
                                modifier = Modifier.testTag("map_empty_state")
                            )
                        } else {
                            SelectedMarkerDetailsCard(
                                incident = selected,
                                onInspectIncident = onIncidentClick
                            )
                        }
                    }

                    if (data.unmappedIncidents.isNotEmpty()) {
                        item {
                            UnmappedReportsSection(
                                unmappedIncidents = data.unmappedIncidents,
                                onIncidentClick = onIncidentClick
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRationaleDialog) {
        LocationPermissionRationaleDialog(
            title = "Show Your Approximate Position?",
            message = "VanRakshak only checks your foreground location when you tap My Location to orient the Operations Map. Background tracking is never used.",
            onContinue = {
                showRationaleDialog = false
                permissionRequester.launchRequest(false)
            },
            onDismiss = {
                showRationaleDialog = false
                viewModel.onPermissionResult(LocationPermissionStatus.DENIED_CAN_RETRY, captureIfGranted = false)
            }
        )
    }
}
