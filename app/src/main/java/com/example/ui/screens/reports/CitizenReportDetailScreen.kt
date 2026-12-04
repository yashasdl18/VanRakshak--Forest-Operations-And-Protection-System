package com.example.ui.screens.reports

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
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.core.constants.NavRoutes
import com.example.core.model.Incident
import com.example.core.model.LocationSource
import com.example.core.model.SessionState
import com.example.core.model.UiState
import com.example.core.service.IncidentService
import com.example.core.service.PermissionService
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.screens.reports.components.EvidencePreviewCard
import com.example.ui.theme.VanRakshakThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitizenReportDetailScreen(
    incidentId: String,
    incidentService: IncidentService,
    authSession: SessionState.Authenticated,
    onBack: () -> Unit,
    onReturnDashboard: () -> Unit
) {
    val activeRole = authSession.effectiveRole
    if (!PermissionService.canViewOwnReports(activeRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.citizenReportDetail(incidentId),
            activeRole = activeRole,
            onReturnDashboard = onReturnDashboard
        )
        return
    }

    var uiState by remember { mutableStateOf<UiState<Incident?>>(UiState.Loading) }
    var retryCount by remember { mutableStateOf(0) }

    LaunchedEffect(incidentId, retryCount) {
        uiState = UiState.Loading
        uiState = incidentService.getIncidentById(incidentId).fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error("Unable to load report details. Please retry.") }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Report $incidentId") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("citizen_report_detail_back_button")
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
                .testTag("citizen_report_detail_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = state.message,
                    onRetry = { retryCount++ }
                )
                is UiState.Success -> {
                    val incident = state.data
                    when {
                        incident == null -> {
                            EmptyStateView(
                                title = "Report not found",
                                description = "No local demo report exists for ID $incidentId.",
                                actionLabel = "Go Back",
                                onAction = onBack,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        incident.reporterUserId != authSession.user.id ||
                            !PermissionService.canViewIncidentDetails(
                                incident = incident,
                                role = activeRole,
                                userId = authSession.user.id
                            ) -> {
                            AccessDeniedScreen(
                                attemptedRoute = NavRoutes.citizenReportDetail(incidentId),
                                activeRole = activeRole,
                                onReturnDashboard = onReturnDashboard
                            )
                        }
                        else -> {
                            CitizenReportDetailBody(incident = incident)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CitizenReportDetailBody(incident: Incident) {
    val extras = VanRakshakThemeExtras.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag("citizen_report_detail_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoDisclaimerBanner(
                title = "DEMO DATA / LOCAL DEMO SUBMISSION",
                subtitle = AppConstants.DEMO_LOCAL_SUBMISSION_LABEL
            )
        }

        item {
            DetailSectionCard {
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
                            style = MaterialTheme.typography.labelMedium,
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
                    IncidentStatusBadge(status = incident.status)
                    PriorityBadge(priority = incident.priority)
                }

                Text(
                    text = incident.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        item {
            DetailSectionCard {
                Text(
                    text = "Submission Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                DetailInfoRow(Icons.Outlined.Schedule, "Submitted On", incident.reportedAt)
                DetailInfoRow(Icons.Outlined.Event, "Incident Time", incident.incidentDateTimeLabel)
                DetailInfoRow(Icons.Outlined.PersonOutline, "Reporter Type", incident.reporterType)
                DetailInfoRow(Icons.Outlined.AssignmentInd, "Handling Status", incident.assignedOfficer)
                if (incident.additionalNotes.isNotBlank()) {
                    DetailInfoRow(Icons.AutoMirrored.Outlined.Notes, "Additional Notes", incident.additionalNotes)
                }
            }
        }

        item {
            DetailSectionCard {
                Text(
                    text = "Location Description",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                DetailInfoRow(Icons.Outlined.LocationOn, "Location", incident.locationName)
                if (incident.villageOrLocality.isNotBlank()) {
                    DetailInfoRow(Icons.Outlined.LocationOn, "Locality", incident.villageOrLocality)
                }
                if (incident.landmark.isNotBlank()) {
                    DetailInfoRow(Icons.Outlined.LocationOn, "Landmark", incident.landmark)
                }
                if (incident.locationNotes.isNotBlank()) {
                    DetailInfoRow(Icons.AutoMirrored.Outlined.Notes, "Details", incident.locationNotes)
                }
                if (incident.hasValidCoordinates) {
                    DetailInfoRow(
                        Icons.Outlined.LocationOn,
                        "Coordinates",
                        GeoCoordinateValidator.formatCoordinates(incident.latitude!!, incident.longitude!!)
                    )
                    val sourceDetail = if (incident.locationSource == LocationSource.GPS &&
                        incident.locationAccuracyMeters != null
                    ) {
                        "${incident.locationSource.label} (${GeoCoordinateValidator.formatAccuracy(incident.locationAccuracyMeters)})"
                    } else {
                        incident.locationSource.label
                    }
                    DetailInfoRow(Icons.Outlined.LocationOn, "Source", sourceDetail)
                    DetailInfoRow(
                        Icons.Outlined.Schedule,
                        "Captured At",
                        GeoCoordinateValidator.formatCapturedAt(incident.locationCapturedAt)
                    )
                } else {
                    Text(
                        text = AppConstants.DEMO_GPS_PLACEHOLDER_LABEL,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            DetailSectionCard {
                Text(
                    text = "Evidence Attachment",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                EvidencePreviewCard(
                    localFilePath = incident.evidenceLocalPath,
                    displayName = incident.evidenceDisplayName,
                    fallbackNote = incident.evidencePlaceholderNote,
                    isDemoPlaceholder = incident.evidenceLocalPath == null &&
                        !incident.evidenceDisplayName.isNullOrBlank()
                )
            }
        }

        item {
            DetailSectionCard {
                Text(
                    text = "Report Timeline",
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Officer assignment and live status updates are planned for a future phase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    content: @Composable () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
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
            content()
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(114.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
