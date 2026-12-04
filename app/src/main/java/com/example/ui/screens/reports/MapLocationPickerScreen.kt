package com.example.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.location.MapConfiguration
import com.example.core.model.SessionState
import com.example.core.service.PermissionService
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.screens.map.MissingMapConfigCard
import com.example.ui.theme.VanRakshakThemeExtras
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerScreen(
    viewModel: CitizenReportViewModel,
    mapConfiguration: MapConfiguration,
    authSession: SessionState.Authenticated,
    onLocationConfirmed: () -> Unit,
    onBack: () -> Unit,
    onReturnDashboard: () -> Unit
) {
    if (!PermissionService.canCreateCitizenReport(authSession.effectiveRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.MAP_LOCATION_PICKER,
            activeRole = authSession.effectiveRole,
            onReturnDashboard = onReturnDashboard
        )
        return
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val existing = uiState.draft.capturedLocation
    val extras = VanRakshakThemeExtras.colors

    val startLat = existing?.latitude ?: GeoCoordinateValidator.DEFAULT_RESERVE_CENTER_LAT
    val startLon = existing?.longitude ?: GeoCoordinateValidator.DEFAULT_RESERVE_CENTER_LON

    var selectedLat by remember { mutableDoubleStateOf(startLat) }
    var selectedLon by remember { mutableDoubleStateOf(startLon) }
    var latInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", startLat)) }
    var lonInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", startLon)) }
    var manualCoordError by remember { mutableStateOf<String?>(null) }
    var zoomLevel by remember { mutableFloatStateOf(13.0f) }
    var showReplaceDialog by remember { mutableStateOf(false) }

    val updatePickedCoordinates: (Double, Double) -> Unit = { lat, lon ->
        if (GeoCoordinateValidator.isValidCoordinates(lat, lon)) {
            selectedLat = lat
            selectedLon = lon
            latInput = String.format(Locale.US, "%.5f", lat)
            lonInput = String.format(Locale.US, "%.5f", lon)
            manualCoordError = null
        }
    }

    val commitSelection: () -> Unit = {
        if (viewModel.applyMapSelectedLocation(
                latitude = selectedLat,
                longitude = selectedLon,
                replaceExistingWithoutPrompt = true
            )
        ) {
            onLocationConfirmed()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Select Location on Map") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("picker_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("map_location_picker_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("map_picker_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DemoDisclaimerBanner(
                        title = "SELECT INCIDENT COORDINATES",
                        subtitle = AppConstants.DEMO_GPS_PRIVACY_LABEL
                    )
                }

                if (mapConfiguration.isLiveMapConfigured) {
                    item {
                        val cameraState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(LatLng(selectedLat, selectedLon), zoomLevel)
                        }
                        LaunchedEffect(zoomLevel) {
                            cameraState.move(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(selectedLat, selectedLon),
                                    zoomLevel
                                )
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .testTag("picker_live_google_map"),
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, extras.border)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraState,
                                    uiSettings = MapUiSettings(zoomControlsEnabled = false),
                                    onMapClick = { latLng ->
                                        updatePickedCoordinates(latLng.latitude, latLng.longitude)
                                    }
                                ) {
                                    val pinState = remember(selectedLat, selectedLon) {
                                        MarkerState(position = LatLng(selectedLat, selectedLon))
                                    }
                                    Marker(
                                        state = pinState,
                                        title = "Selected Incident Location",
                                        snippet = GeoCoordinateValidator.formatCoordinates(selectedLat, selectedLon)
                                    )
                                }

                                PickerZoomControls(
                                    onZoomIn = { zoomLevel = (zoomLevel + 1f).coerceIn(5f, 18f) },
                                    onZoomOut = { zoomLevel = (zoomLevel - 1f).coerceIn(5f, 18f) },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        MissingMapConfigCard(statusSummary = mapConfiguration.statusSummary)
                    }
                    item {
                        FallbackCoordinatePickerGrid(
                            selectedLat = selectedLat,
                            selectedLon = selectedLon,
                            onCoordinatePicked = updatePickedCoordinates
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_selected_coords_summary"),
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, extras.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Selected Coordinates: ${GeoCoordinateValidator.formatCoordinates(selectedLat, selectedLon)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tap anywhere on the coordinate surface above or fine-tune decimal coordinates below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = latInput,
                                    onValueChange = {
                                        latInput = it
                                        manualCoordError = null
                                    },
                                    label = { Text("Latitude") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("picker_lat_input")
                                )
                                OutlinedTextField(
                                    value = lonInput,
                                    onValueChange = {
                                        lonInput = it
                                        manualCoordError = null
                                    },
                                    label = { Text("Longitude") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("picker_lon_input")
                                )
                            }
                            if (!manualCoordError.isNullOrBlank()) {
                                Text(
                                    text = manualCoordError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("picker_manual_coord_error")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    GeoCoordinateValidator.parseCoordinateInput(latInput, lonInput).fold(
                                        onSuccess = { (lat, lon) -> updatePickedCoordinates(lat, lon) },
                                        onFailure = { manualCoordError = it.message }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("picker_apply_manual_coords_button")
                            ) {
                                Text("Preview Entered Coordinates")
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            GeoCoordinateValidator.parseCoordinateInput(latInput, lonInput).fold(
                                onSuccess = { (lat, lon) ->
                                    updatePickedCoordinates(lat, lon)
                                    if (existing != null) {
                                        showReplaceDialog = true
                                    } else {
                                        commitSelection()
                                    }
                                },
                                onFailure = { manualCoordError = it.message }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("picker_confirm_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm Location")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showReplaceDialog && existing != null) {
        ConfirmationDialog(
            title = "Replace Existing Coordinates?",
            message = "Replace ${GeoCoordinateValidator.formatCoordinates(existing.latitude, existing.longitude)} with ${GeoCoordinateValidator.formatCoordinates(selectedLat, selectedLon)}?",
            confirmLabel = "Replace Coordinates",
            dismissLabel = "Keep Existing",
            confirmTestTag = "confirm_replace_map_coords_button",
            onConfirm = {
                showReplaceDialog = false
                commitSelection()
            },
            onDismiss = { showReplaceDialog = false }
        )
    }
}

@Composable
private fun FallbackCoordinatePickerGrid(
    selectedLat: Double,
    selectedLon: Double,
    onCoordinatePicked: (Double, Double) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val primaryGreen = MaterialTheme.colorScheme.primary
    val zones = MockVanRakshakData.mapZones
    val markerFraction = GeoCoordinateValidator.reserveCoordinatesToFraction(selectedLat, selectedLon)
        ?: (0.50f to 0.50f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .testTag("picker_fallback_grid"),
        shape = MaterialTheme.shapes.large,
        color = extras.lightSage,
        border = BorderStroke(1.dp, extras.border)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val (lat, lon) = GeoCoordinateValidator.fractionToReserveCoordinates(
                            xFraction = offset.x / width,
                            yFraction = offset.y / height
                        )
                        onCoordinatePicked(lat, lon)
                    }
                }
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()

            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 44.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.09f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.09f),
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
                    color = extras.info.copy(alpha = 0.20f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )

                zones.forEach { zone ->
                    drawCircle(
                        color = primaryGreen.copy(alpha = 0.24f),
                        radius = size.minDimension * zone.radiusFraction,
                        center = Offset(size.width * zone.centerX, size.height * zone.centerY),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            zones.forEach { zone ->
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = ((widthPx * zone.centerX) - 42).roundToInt().coerceAtLeast(8),
                            y = ((heightPx * zone.centerY) - 50).roundToInt().coerceAtLeast(8)
                        )
                    }
                ) {
                    Text(
                        text = zone.name,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = ((widthPx * markerFraction.first) - 18).roundToInt()
                                .coerceIn(8, (widthPx - 44).roundToInt().coerceAtLeast(8)),
                            y = ((heightPx * markerFraction.second) - 18).roundToInt()
                                .coerceIn(8, (heightPx - 44).roundToInt().coerceAtLeast(8))
                        )
                    }
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.5.dp, Color.White, CircleShape)
                    .testTag("picker_selected_pin"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = "Selected coordinate pin",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Tap Grid to Select Pin (Non-Live Fallback)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PickerZoomControls(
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
            IconButton(onClick = onZoomIn, modifier = Modifier.size(44.dp)) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Zoom in")
            }
            IconButton(onClick = onZoomOut, modifier = Modifier.size(44.dp)) {
                Icon(imageVector = Icons.Outlined.Remove, contentDescription = "Zoom out")
            }
        }
    }
}
