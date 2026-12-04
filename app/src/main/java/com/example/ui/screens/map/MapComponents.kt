package com.example.ui.screens.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.model.CapturedLocation
import com.example.core.model.Incident
import com.example.core.model.MapZone
import com.example.core.model.Priority
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.VanRakshakThemeExtras
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.roundToInt

@Composable
fun LiveOperationsGoogleMapCard(
    mappedIncidents: List<Incident>,
    selectedIncident: Incident?,
    userLocation: CapturedLocation?,
    zoomLevel: Float,
    isMapLoaded: Boolean,
    onMapLoaded: () -> Unit,
    onMarkerClick: (String) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    val initialCenter = remember(selectedIncident?.id, userLocation) {
        when {
            selectedIncident?.hasValidCoordinates == true ->
                LatLng(selectedIncident.latitude!!, selectedIncident.longitude!!)
            userLocation?.isValid == true ->
                LatLng(userLocation.latitude, userLocation.longitude)
            else -> LatLng(
                GeoCoordinateValidator.DEFAULT_RESERVE_CENTER_LAT,
                GeoCoordinateValidator.DEFAULT_RESERVE_CENTER_LON
            )
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, zoomLevel)
    }

    LaunchedEffect(zoomLevel) {
        val current = cameraPositionState.position.target
        cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(current, zoomLevel))
    }

    LaunchedEffect(userLocation?.capturedAtEpochMillis) {
        if (userLocation?.isValid == true) {
            cameraPositionState.move(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(userLocation.latitude, userLocation.longitude),
                    zoomLevel.coerceAtLeast(13.5f)
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp)
            .testTag("live_google_map_container"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true
                ),
                onMapLoaded = onMapLoaded
            ) {
                mappedIncidents.forEach { incident ->
                    val lat = incident.latitude ?: return@forEach
                    val lon = incident.longitude ?: return@forEach
                    val hue = when {
                        incident.id == selectedIncident?.id -> BitmapDescriptorFactory.HUE_GREEN
                        incident.priority == Priority.CRITICAL -> BitmapDescriptorFactory.HUE_RED
                        incident.priority == Priority.HIGH -> BitmapDescriptorFactory.HUE_ORANGE
                        incident.priority == Priority.MEDIUM -> BitmapDescriptorFactory.HUE_AZURE
                        else -> BitmapDescriptorFactory.HUE_YELLOW
                    }
                    val sourceTag = if (incident.isDemoCoordinates) "DEMO DATA" else incident.locationSource.label
                    val markerState = remember(incident.id, lat, lon) {
                        MarkerState(position = LatLng(lat, lon))
                    }
                    Marker(
                        state = markerState,
                        title = "${incident.id}: ${incident.title}",
                        snippet = "${incident.category.label} • $sourceTag",
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            onMarkerClick(incident.id)
                            false
                        }
                    )
                }

                if (userLocation?.isValid == true) {
                    val userMarkerState = remember(
                        userLocation.latitude,
                        userLocation.longitude,
                        userLocation.capturedAtEpochMillis
                    ) {
                        MarkerState(position = LatLng(userLocation.latitude, userLocation.longitude))
                    }
                    Marker(
                        state = userMarkerState,
                        title = "Your Current Location",
                        snippet = GeoCoordinateValidator.formatAccuracy(userLocation.accuracyMeters),
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
                    )
                }
            }

            if (!isMapLoaded) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .testTag("map_loading_overlay"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text("Loading map tiles…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            MapZoomOverlayControls(
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
fun FallbackOperationsMapPlot(
    zones: List<MapZone>,
    mappedIncidents: List<Incident>,
    selectedIncidentId: String?,
    userLocation: CapturedLocation?,
    zoomLevel: Float,
    onMarkerClick: (String) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    val primaryGreen = MaterialTheme.colorScheme.primary
    val secondaryGreen = extras.secondaryGreen
    val sageBg = extras.lightSage

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(330.dp)
            .testTag("map_fallback_canvas"),
        shape = MaterialTheme.shapes.large,
        color = sageBg,
        border = BorderStroke(1.dp, extras.border)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val zoomLabel = String.format(java.util.Locale.US, "%.1fx", (zoomLevel / 12.5f).coerceIn(0.6f, 1.8f))

            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 48.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.08f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                }

                val riverPath = Path().apply {
                    moveTo(size.width * 0.56f, 0f)
                    cubicTo(
                        size.width * 0.68f, size.height * 0.25f,
                        size.width * 0.44f, size.height * 0.58f,
                        size.width * 0.62f, size.height
                    )
                }
                drawPath(
                    path = riverPath,
                    color = extras.info.copy(alpha = 0.22f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )

                zones.forEach { zone ->
                    val center = Offset(size.width * zone.centerX, size.height * zone.centerY)
                    val radius = size.minDimension * zone.radiusFraction
                    drawCircle(
                        color = secondaryGreen.copy(alpha = 0.12f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = primaryGreen.copy(alpha = 0.26f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            zones.forEach { zone ->
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = MaterialTheme.shapes.extraSmall,
                    border = BorderStroke(0.5.dp, extras.border),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = ((widthPx * zone.centerX) - 48).roundToInt().coerceAtLeast(8),
                            y = ((heightPx * zone.centerY) - 62).roundToInt().coerceAtLeast(8)
                        )
                    }
                ) {
                    Text(
                        text = zone.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            mappedIncidents.forEach { incident ->
                val lat = incident.latitude ?: return@forEach
                val lon = incident.longitude ?: return@forEach
                val fraction = GeoCoordinateValidator.reserveCoordinatesToFraction(lat, lon)
                    ?: (incident.mapXFraction to incident.mapYFraction)
                val isSelected = incident.id == selectedIncidentId
                val markerColor = when (incident.priority) {
                    Priority.CRITICAL -> extras.danger
                    Priority.HIGH -> extras.warning
                    Priority.MEDIUM -> extras.info
                    Priority.LOW -> extras.success
                }
                val markerSizePx = if (isSelected) 40 else 32
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = ((widthPx * fraction.first) - markerSizePx / 2).roundToInt()
                                    .coerceIn(8, (widthPx - markerSizePx - 8).roundToInt().coerceAtLeast(8)),
                                y = ((heightPx * fraction.second) - markerSizePx / 2).roundToInt()
                                    .coerceIn(8, (heightPx - markerSizePx - 8).roundToInt().coerceAtLeast(8))
                            )
                        }
                        .size(if (isSelected) 40.dp else 32.dp)
                        .clip(CircleShape)
                        .background(markerColor)
                        .border(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .clickable { onMarkerClick(incident.id) }
                        .testTag("map_marker_${incident.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(incident.category),
                        contentDescription = if (incident.isDemoCoordinates) {
                            "${incident.id} demo marker"
                        } else {
                            "${incident.id} citizen marker"
                        },
                        tint = Color.White,
                        modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                    )
                }
            }

            if (userLocation?.isValid == true) {
                val userFraction = GeoCoordinateValidator.reserveCoordinatesToFraction(
                    userLocation.latitude,
                    userLocation.longitude
                ) ?: (0.50f to 0.50f)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = ((widthPx * userFraction.first) - 18).roundToInt()
                                    .coerceIn(8, (widthPx - 44).roundToInt().coerceAtLeast(8)),
                                y = ((heightPx * userFraction.second) - 18).roundToInt()
                                    .coerceIn(8, (heightPx - 44).roundToInt().coerceAtLeast(8))
                            )
                        }
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                        .border(2.5.dp, Color.White, CircleShape)
                        .testTag("map_user_location_marker"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = "Your current location",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = MaterialTheme.shapes.extraSmall,
                border = BorderStroke(0.5.dp, extras.border),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Non-Live Coordinate Plot • Zoom $zoomLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            MapZoomOverlayControls(
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun MapZoomOverlayControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column {
            IconButton(
                onClick = onZoomIn,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("map_zoom_in_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Zoom in map"
                )
            }
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("map_zoom_out_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "Zoom out map"
                )
            }
        }
    }
}

@Composable
fun MissingMapConfigCard(
    statusSummary: String,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_missing_config_banner"),
        color = extras.warningContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = extras.onWarningContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Live Map Unavailable — API Key Not Configured",
                    style = MaterialTheme.typography.titleSmall,
                    color = extras.onWarningContainer
                )
                Text(
                    text = "$statusSummary Configure MAPS_API_KEY in the Secrets panel in AI Studio to render live Google Maps tiles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.onWarningContainer
                )
            }
        }
    }
}

@Composable
fun SelectedMarkerDetailsCard(
    incident: Incident,
    onInspectIncident: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_selected_incident_card"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${incident.id} • ${incident.category.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = if (incident.isDemoCoordinates) {
                        extras.warningContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = if (incident.isDemoCoordinates) "DEMO DATA" else incident.locationSource.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (incident.isDemoCoordinates) {
                            extras.onWarningContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = incident.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = incident.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityBadge(priority = incident.priority)
                IncidentStatusBadge(status = incident.status)
            }

            Text(
                text = "Location: ${incident.locationName} • ${incident.reportedAt}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (incident.hasValidCoordinates) {
                val coordText = GeoCoordinateValidator.formatCoordinates(
                    incident.latitude!!,
                    incident.longitude!!
                )
                val accuracyText = incident.locationAccuracyMeters?.let {
                    " (${GeoCoordinateValidator.formatAccuracy(it)})"
                }.orEmpty()
                Text(
                    text = "Coordinates: $coordText$accuracyText • Source: ${incident.locationSource.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "Coordinates: Not recorded — manual location description only",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onInspectIncident(incident.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("map_inspect_incident_button")
            ) {
                Text("Inspect Incident Details")
            }
        }
    }
}

@Composable
fun UnmappedReportsSection(
    unmappedIncidents: List<Incident>,
    onIncidentClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_unmapped_reports_section"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Reports Without GPS Coordinates (${unmappedIncidents.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "These records only have manual text descriptions and are intentionally not placed as map pins.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            unmappedIncidents.forEach { incident ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onIncidentClick(incident.id) }
                        .testTag("map_unmapped_item_${incident.id}"),
                    color = MaterialTheme.colorScheme.background,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${incident.id} • ${incident.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${incident.locationName} • ${incident.category.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IncidentStatusBadge(status = incident.status)
                    }
                }
            }
        }
    }
}

@Composable
fun MapLegendCard() {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem("Critical", extras.danger)
                LegendItem("High", extras.warning)
                LegendItem("Medium", extras.info)
                LegendItem("Low", extras.success)
                LegendItem("You", MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun UserLocationSummaryStrip(
    locationState: MapLocationUiState,
    onMyLocationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GpsFixed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                val userLoc = locationState.currentUserLocation
                val label = when {
                    locationState.isFetchingLocation -> "Capturing device GPS…"
                    userLoc != null -> {
                        val precision = if (locationState.isApproximateOnly) "Approximate" else "Precise"
                        val acc = GeoCoordinateValidator.formatAccuracy(userLoc.accuracyMeters)
                        "You: ${GeoCoordinateValidator.formatCoordinates(userLoc.latitude, userLoc.longitude)} ($precision, $acc)"
                    }
                    else -> "Foreground location optional — tap My Location to show your position."
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onMyLocationClick,
                enabled = !locationState.isFetchingLocation,
                modifier = Modifier
                    .height(40.dp)
                    .testTag("map_my_location_button")
            ) {
                if (locationState.isFetchingLocation) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("My Location")
            }
        }
    }
}
