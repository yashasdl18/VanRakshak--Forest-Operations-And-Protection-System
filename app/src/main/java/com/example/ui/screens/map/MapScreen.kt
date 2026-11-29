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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.MapZone
import com.example.core.model.Priority
import com.example.core.model.UiState
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.VanRakshakThemeExtras
import kotlin.math.roundToInt

/**
 * Abstraction boundary for Phase 1 Map Preview.
 * Future phases can swap MapCanvasPreview with a real GIS/Maps SDK renderer
 * while keeping MapScreen filters, legend, and marker selection intact.
 */
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    onIncidentClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val extras = VanRakshakThemeExtras.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("map_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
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
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_search_field"),
                    placeholder = { Text("Search sample markers or zones…") },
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
                                text = "Showing ${data.filteredIncidents.size} sample incident markers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    text = "${data.zones.size} Sample Zones",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item {
                        ForestMapPreviewCanvas(
                            zones = data.zones,
                            incidents = data.filteredIncidents,
                            selectedIncidentId = data.selectedIncident?.id,
                            onMarkerClick = viewModel::selectIncident
                        )
                    }

                    item {
                        MapLegendCard()
                    }

                    item {
                        val selected = data.selectedIncident
                        if (selected == null) {
                            EmptyStateView(
                                title = "No matching sample markers",
                                description = "Adjust search or category filters to inspect sample forest zone markers.",
                                actionLabel = "Reset Filters",
                                onAction = {
                                    viewModel.updateQuery("")
                                    viewModel.selectCategory(null)
                                }
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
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
                                            text = "${selected.id} • ${selected.locationName} (Sample)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = selected.reportedAt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = selected.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PriorityBadge(priority = selected.priority)
                                        IncidentStatusBadge(status = selected.status)
                                    }
                                    Button(
                                        onClick = { onIncidentClick(selected.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                    ) {
                                        Text("Inspect Incident Details")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForestMapPreviewCanvas(
    zones: List<MapZone>,
    incidents: List<Incident>,
    selectedIncidentId: String?,
    onMarkerClick: (String) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val primaryGreen = MaterialTheme.colorScheme.primary
    val secondaryGreen = extras.secondaryGreen
    val sageBg = extras.lightSage

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
        shape = MaterialTheme.shapes.large,
        color = sageBg,
        border = BorderStroke(1.dp, extras.border)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle grid lines
                val step = 48.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.07f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = primaryGreen.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                }

                // Sample river corridor path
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
                    color = extras.info.copy(alpha = 0.24f),
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )

                // Forest zone perimeter overlays
                zones.forEach { zone ->
                    val center = Offset(size.width * zone.centerX, size.height * zone.centerY)
                    val radius = size.minDimension * zone.radiusFraction
                    drawCircle(
                        color = secondaryGreen.copy(alpha = 0.12f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = primaryGreen.copy(alpha = 0.28f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // Zone labels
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

            // Sample incident markers
            incidents.forEach { incident ->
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
                                x = ((widthPx * incident.mapXFraction) - markerSizePx / 2).roundToInt()
                                    .coerceIn(8, (widthPx - markerSizePx - 8).roundToInt()),
                                y = ((heightPx * incident.mapYFraction) - markerSizePx / 2).roundToInt()
                                    .coerceIn(8, (heightPx - markerSizePx - 8).roundToInt())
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
                        contentDescription = "${incident.id} sample marker",
                        tint = Color.White,
                        modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                    )
                }
            }

            // Corner preview watermark
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Non-GPS Concept Canvas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MapLegendCard() {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("Critical", extras.danger)
            LegendItem("High", extras.warning)
            LegendItem("Medium", extras.info)
            LegendItem("Low", extras.success)
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
