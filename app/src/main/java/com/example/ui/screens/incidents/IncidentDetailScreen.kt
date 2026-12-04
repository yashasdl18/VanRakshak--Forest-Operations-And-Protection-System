package com.example.ui.screens.incidents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.model.Incident
import com.example.core.model.LocationSource
import com.example.core.model.UiState
import com.example.core.service.IncidentService
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PhaseNoticeDialog
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.VanRakshakThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentDetailScreen(
    incidentId: String,
    incidentService: IncidentService,
    activeRole: com.example.core.model.UserRole,
    userId: String,
    canManageIncident: Boolean,
    onBack: () -> Unit,
    onReturnDashboard: () -> Unit
) {
    var uiState by remember { mutableStateOf<UiState<Incident?>>(UiState.Loading) }
    var retryCounter by remember { mutableStateOf(0) }
    var phaseNoticeTitle by remember { mutableStateOf<String?>(null) }
    var phaseNoticeMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(incidentId, retryCounter) {
        uiState = UiState.Loading
        uiState = incidentService.getIncidentById(incidentId).fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error("Unable to load incident details. Please retry.") }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Incident $incidentId",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("incident_detail_back_button")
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
                .testTag("incident_detail_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = state.message,
                    onRetry = { retryCounter++ }
                )
                is UiState.Success -> {
                    val incident = state.data
                    when {
                        incident == null -> {
                            EmptyStateView(
                                title = "Incident not found",
                                description = "No demonstration record exists for ID $incidentId.",
                                actionLabel = "Go Back",
                                onAction = onBack,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        !com.example.core.service.PermissionService.canViewIncidentDetails(
                            incident = incident,
                            role = activeRole,
                            userId = userId
                        ) -> {
                            com.example.ui.screens.auth.AccessDeniedScreen(
                                attemptedRoute = com.example.core.constants.NavRoutes.incidentDetail(incidentId),
                                activeRole = activeRole,
                                onReturnDashboard = onReturnDashboard
                            )
                        }
                        else -> {
                            IncidentDetailBody(
                                incident = incident,
                                canManageIncident = canManageIncident,
                                onPhaseAction = { title, message ->
                                    phaseNoticeTitle = title
                                    phaseNoticeMessage = message
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (phaseNoticeTitle != null && phaseNoticeMessage != null) {
        PhaseNoticeDialog(
            title = phaseNoticeTitle!!,
            message = phaseNoticeMessage!!,
            onDismiss = {
                phaseNoticeTitle = null
                phaseNoticeMessage = null
            }
        )
    }
}

@Composable
private fun IncidentDetailBody(
    incident: Incident,
    canManageIncident: Boolean,
    onPhaseAction: (String, String) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoDisclaimerBanner(
                title = AppConstants.DEMO_DATA_LABEL,
                subtitle = "Incident status workflows and officer assignment are planned for future phases."
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(
                                imageVector = categoryIcon(incident.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${incident.id} • ${incident.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = incident.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PriorityBadge(priority = incident.priority)
                        IncidentStatusBadge(status = incident.status)
                    }

                    Text(
                        text = incident.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Case Metadata (Demo)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MetadataRow(Icons.Outlined.LocationOn, "Location", incident.locationName)
                    if (incident.hasValidCoordinates) {
                        val coordText = GeoCoordinateValidator.formatCoordinates(
                            incident.latitude!!,
                            incident.longitude!!
                        )
                        val suffix = buildString {
                            append(" • ${incident.locationSource.label}")
                            if (incident.locationSource == LocationSource.GPS && incident.locationAccuracyMeters != null) {
                                append(" (${GeoCoordinateValidator.formatAccuracy(incident.locationAccuracyMeters)})")
                            }
                            if (incident.isDemoCoordinates) {
                                append(" [DEMO DATA]")
                            }
                        }
                        MetadataRow(Icons.Outlined.LocationOn, "Coordinates", "$coordText$suffix")
                    } else {
                        MetadataRow(Icons.Outlined.LocationOn, "Coordinates", "Not recorded (manual entry)")
                    }
                    MetadataRow(Icons.Outlined.Schedule, "Reported At", incident.reportedAt)
                    MetadataRow(Icons.Outlined.PersonOutline, "Reporter Type", incident.reporterType)
                    MetadataRow(Icons.Outlined.AssignmentInd, "Assigned Officer", incident.assignedOfficer)
                }
            }
        }

        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Evidence Attachment",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    com.example.ui.screens.reports.components.EvidencePreviewCard(
                        localFilePath = incident.evidenceLocalPath,
                        displayName = incident.evidenceDisplayName,
                        fallbackNote = incident.evidencePlaceholderNote,
                        isDemoPlaceholder = incident.evidenceLocalPath == null &&
                            !incident.evidenceDisplayName.isNullOrBlank()
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Incident Timeline (Demo)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    incident.timeline.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                                if (index < incident.timeline.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.5.dp)
                                            .height(34.dp)
                                            .background(extras.border)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = entry.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${entry.timestampLabel} • ${entry.actorLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (canManageIncident) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onPhaseAction(
                                "Case Workflow Planned for Phase 3",
                                "Live incident status workflows and audit logs will be enabled once backend persistence is connected in Phase 3."
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Update,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Status")
                    }
                    OutlinedButton(
                        onClick = {
                            onPhaseAction(
                                "Officer Dispatch Planned for Phase 3",
                                "Live officer dispatch and case reassignment will be introduced in a future phase."
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AssignmentInd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Assign Officer")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(122.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
