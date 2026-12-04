package com.example.ui.screens.reports

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.constants.NavRoutes
import com.example.core.model.Incident
import com.example.core.model.SessionState
import com.example.core.service.IncidentService
import com.example.core.service.PermissionService
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.theme.VanRakshakThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSubmissionSuccessScreen(
    incidentId: String,
    incidentService: IncidentService,
    authSession: SessionState.Authenticated,
    onViewDetails: (String) -> Unit,
    onGoToMyReports: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    if (!PermissionService.canCreateCitizenReport(authSession.effectiveRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.reportSuccess(incidentId),
            activeRole = authSession.effectiveRole,
            onReturnDashboard = onBackToDashboard
        )
        return
    }

    BackHandler {
        onBackToDashboard()
    }

    var submittedIncident by remember { mutableStateOf<Incident?>(null) }
    LaunchedEffect(incidentId) {
        submittedIncident = incidentService.getIncidentById(incidentId).getOrNull()
    }

    val extras = VanRakshakThemeExtras.colors

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Submission Confirmation") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("report_success_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("report_success_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    DemoDisclaimerBanner(
                        title = "LOCAL DEMO SUBMISSION",
                        subtitle = AppConstants.DEMO_LOCAL_SUBMISSION_LABEL
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, extras.success.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = extras.successContainer,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Report submitted locally",
                                    tint = extras.onSuccessContainer,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(36.dp)
                                )
                            }

                            Text(
                                text = "Demo Report Saved Locally",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Your citizen demonstration report has been recorded in local device storage with status SUBMITTED.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "GENERATED DEMO INCIDENT ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = incidentId,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("submission_success_incident_id")
                                    )
                                }
                            }

                            submittedIncident?.let { incident ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IncidentStatusBadge(status = incident.status)
                                    PriorityBadge(priority = incident.priority)
                                }
                                Text(
                                    text = "${incident.title} • ${incident.locationName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onViewDetails(incidentId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("success_view_detail_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Report Details")
                        }

                        OutlinedButton(
                            onClick = onGoToMyReports,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("success_my_reports_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ListAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Go to My Reports")
                        }

                        TextButton(
                            onClick = onBackToDashboard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("success_dashboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Return to Citizen Dashboard")
                        }
                    }
                }
            }
        }
    }
}
