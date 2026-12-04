package com.example.ui.screens.reports

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.constants.NavRoutes
import com.example.core.model.Incident
import com.example.core.model.LocationSource
import com.example.core.model.SessionState
import com.example.core.service.PermissionService
import com.example.core.util.CitizenReportValidator
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.screens.reports.components.EvidencePreviewCard
import com.example.ui.theme.VanRakshakThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportReviewScreen(
    viewModel: CitizenReportViewModel,
    authSession: SessionState.Authenticated,
    onEditReport: () -> Unit,
    onSubmitted: (Incident) -> Unit,
    onReturnDashboard: () -> Unit
) {
    if (!PermissionService.canCreateCitizenReport(authSession.effectiveRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.REPORT_REVIEW,
            activeRole = authSession.effectiveRole,
            onReturnDashboard = onReturnDashboard
        )
        return
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val draft = uiState.draft
    val category = draft.selectedCategory
    val extras = VanRakshakThemeExtras.colors

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Review Demo Report") },
                navigationIcon = {
                    IconButton(
                        onClick = onEditReport,
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.testTag("review_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to edit report"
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
                .testTag("report_review_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            if (category == null) {
                EmptyStateView(
                    title = "Report draft incomplete",
                    description = "Return to the report form to complete required fields before reviewing.",
                    actionLabel = "Back to Form",
                    onAction = onEditReport,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                val estimatedPriority = CitizenReportValidator.defaultPriorityFor(category)
                val fullLocation = CitizenReportValidator.formatFullLocationSummary(
                    areaOrZone = draft.locationAreaOrZone,
                    locality = draft.villageOrLocality,
                    landmark = draft.landmark,
                    locationNotes = draft.locationNotes
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("report_review_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        DemoDisclaimerBanner(
                            title = "DEMO DATA / LOCAL DEMO SUBMISSION",
                            subtitle = AppConstants.DEMO_LOCAL_SUBMISSION_LABEL
                        )
                    }

                    if (!uiState.submitError.isNullOrBlank()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_submit_error"),
                                color = extras.dangerContainer,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, extras.danger.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = extras.onDangerContainer
                                    )
                                    Text(
                                        text = uiState.submitError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.onDangerContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(category),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(9.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = draft.title.trim(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    PriorityBadge(priority = estimatedPriority)
                                }

                                ReviewRow("Description", draft.description.trim())
                                ReviewRow("Forest Area / Zone", draft.locationAreaOrZone.trim())
                                if (draft.villageOrLocality.isNotBlank()) {
                                    ReviewRow("Village / Locality", draft.villageOrLocality.trim())
                                }
                                if (draft.landmark.isNotBlank()) {
                                    ReviewRow("Nearby Landmark", draft.landmark.trim())
                                }
                                if (draft.locationNotes.isNotBlank()) {
                                    ReviewRow("Location Details", draft.locationNotes.trim())
                                }
                                ReviewRow("Location Summary", fullLocation)
                                val captured = draft.capturedLocation
                                if (captured != null && captured.isValid) {
                                    val coordSummary = buildString {
                                        append(GeoCoordinateValidator.formatCoordinates(captured.latitude, captured.longitude))
                                        append(" • ")
                                        append(captured.source.label)
                                        if (captured.source == LocationSource.GPS && captured.accuracyMeters != null) {
                                            append(" (${GeoCoordinateValidator.formatAccuracy(captured.accuracyMeters)})")
                                        }
                                    }
                                    ReviewRow("Coordinates", coordSummary)
                                    ReviewRow(
                                        "Coordinate Captured",
                                        GeoCoordinateValidator.formatCapturedAt(captured.capturedAtEpochMillis)
                                    )
                                } else {
                                    ReviewRow("Coordinates", AppConstants.DEMO_GPS_PLACEHOLDER_LABEL)
                                }
                                ReviewRow("Date & Time", draft.incidentDateTimeLabel.trim())
                                if (draft.additionalNotes.isNotBlank()) {
                                    ReviewRow("Additional Notes", draft.additionalNotes.trim())
                                }
                                ReviewRow(
                                    "Reporter (Demo)",
                                    "${authSession.user.fullName} — Citizen (Demo)"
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Evidence Attachment Preview",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                EvidencePreviewCard(
                                    localFilePath = draft.evidence?.localFilePath,
                                    displayName = draft.evidence?.displayName,
                                    fallbackNote = "No photo attached. Report will be saved with a local demo evidence placeholder.",
                                    isDemoPlaceholder = draft.evidence?.isDemoPlaceholder == true
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    viewModel.submitConfirmedReport(
                                        authSession = authSession,
                                        onSubmitted = onSubmitted
                                    )
                                },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("review_confirm_submit_button")
                            ) {
                                if (uiState.isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Saving Local Demo Report…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Confirm Submission")
                                }
                            }

                            OutlinedButton(
                                onClick = onEditReport,
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("review_edit_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Edit Report")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
