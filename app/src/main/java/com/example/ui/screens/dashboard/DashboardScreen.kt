package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.constants.AppConstants
import com.example.core.model.ActivityItem
import com.example.core.model.ActivityType
import com.example.core.model.DashboardStats
import com.example.core.model.DemoUser
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.SessionState
import com.example.core.model.TaskStatus
import com.example.core.model.UiState
import com.example.core.model.UserRole
import com.example.core.service.PermissionService
import com.example.core.util.timeOfDayGreeting
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.ErrorStateView
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.TaskStatusBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.VanRakshakThemeExtras
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    authSession: SessionState.Authenticated,
    unreadNotificationCount: Int,
    onNotificationsClick: () -> Unit,
    onReportIncidentClick: (String?) -> Unit,
    onMyReportsClick: () -> Unit,
    onCitizenReportClick: (String) -> Unit,
    onViewAllIncidentsClick: () -> Unit,
    onIncidentClick: (String) -> Unit,
    onViewAllTasksClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onOpenMapClick: () -> Unit,
    onOpenAdminOperationsClick: () -> Unit,
    onOpenAdminUsersClick: () -> Unit,
    onOpenAdminAnalyticsClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onSwitchRoleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val effectiveRole = authSession.effectiveRole
    val activeUser = authSession.user

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        timeOfDayGreeting(hour)
    }
    val dateLabel = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date())
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DashboardHeader(
                    greeting = greeting,
                    dateLabel = dateLabel,
                    user = activeUser,
                    effectiveRole = effectiveRole,
                    unreadCount = unreadNotificationCount,
                    onNotificationsClick = onNotificationsClick
                )
            }

            item {
                DemoSessionStatusStrip(
                    authSession = authSession,
                    onSwitchRoleClick = onSwitchRoleClick
                )
            }

            when (val state = uiState) {
                is UiState.Loading -> {
                    item { LoadingStateView() }
                }

                is UiState.Error -> {
                    item {
                        ErrorStateView(
                            message = state.message,
                            onRetry = { viewModel.loadDashboard() }
                        )
                    }
                }

                is UiState.Success -> {
                    val data = state.data
                    val visibleIncidents = PermissionService.visibleIncidentsFor(
                        incidents = data.allIncidents,
                        role = effectiveRole,
                        userId = activeUser.id
                    )

                    when (effectiveRole) {
                        UserRole.CITIZEN -> {
                            val ownReports = PermissionService.ownCitizenReportsFor(
                                incidents = data.allIncidents,
                                role = effectiveRole,
                                userId = activeUser.id
                            )
                            item {
                                DashboardHeroCard(
                                    title = "Protecting Our Forests",
                                    subtitle = "Submit local demo incident reports, attach optional evidence, and track your report status.",
                                    ctaLabel = "Submit New Report",
                                    onReportClick = { onReportIncidentClick(null) }
                                )
                            }

                            item {
                                QuickActionsSection(
                                    onQuickAction = { category -> onReportIncidentClick(category.name) }
                                )
                            }

                            item {
                                CitizenSummarySection(
                                    user = activeUser,
                                    allIncidents = data.allIncidents,
                                    onSubmitNewReportClick = { onReportIncidentClick(null) },
                                    onMyReportsClick = onMyReportsClick
                                )
                            }

                            item {
                                CitizenRecentSubmissionsSection(
                                    ownReports = ownReports.take(3),
                                    onMyReportsClick = onMyReportsClick,
                                    onReportClick = onCitizenReportClick
                                )
                            }

                            item {
                                ForestSafetyTipsCard()
                            }
                        }

                        UserRole.FOREST_OFFICER -> {
                            item {
                                OfficerOperationalShortcuts(
                                    onOpenMap = onOpenMapClick,
                                    onOpenIncidents = onViewAllIncidentsClick,
                                    onOpenTasks = onViewAllTasksClick,
                                    onOpenNotifications = onNotificationsClick
                                )
                            }

                            item {
                                OfficerSnapshotSection(
                                    user = activeUser,
                                    assignedIncidents = visibleIncidents,
                                    tasks = data.tasks
                                )
                            }

                            val criticalAlerts = visibleIncidents.filter {
                                it.priority == Priority.CRITICAL || it.priority == Priority.HIGH
                            }
                            if (criticalAlerts.isNotEmpty()) {
                                item {
                                    PriorityAlertsCard(
                                        alerts = criticalAlerts.take(2),
                                        onIncidentClick = onIncidentClick
                                    )
                                }
                            }

                            item {
                                OfficerTasksPreviewSection(
                                    tasks = data.tasks.filter { it.status != TaskStatus.COMPLETED }.take(3),
                                    onTaskClick = onTaskClick,
                                    onViewAllTasksClick = onViewAllTasksClick
                                )
                            }

                            item {
                                RecentIncidentsSection(
                                    title = "Assigned & Active Incidents (Demo)",
                                    incidents = visibleIncidents.take(3),
                                    onViewAll = onViewAllIncidentsClick,
                                    onIncidentClick = onIncidentClick
                                )
                            }

                            item {
                                DepartmentActivitySection(activities = data.activities)
                            }
                        }

                        UserRole.ADMINISTRATOR -> {
                            item {
                                AdminDerivedMetricsSection(
                                    demoUsers = data.demoUserDirectory,
                                    allIncidents = data.allIncidents,
                                    tasks = data.tasks
                                )
                            }

                            item {
                                SystemStatusIndicatorsCard()
                            }

                            item {
                                AdminNavigationShortcutsCard(
                                    onOpenOperations = onOpenAdminOperationsClick,
                                    onOpenUsers = onOpenAdminUsersClick,
                                    onOpenAnalytics = onOpenAdminAnalyticsClick,
                                    onOpenSettings = onOpenSettingsClick
                                )
                            }

                            item {
                                AdminOverviewCard(
                                    demoOfficers = data.demoOfficers,
                                    demoApprovals = data.demoApprovals
                                )
                            }

                            item {
                                RecentIncidentsSection(
                                    title = "System-Wide Incidents (Demo)",
                                    incidents = visibleIncidents.take(3),
                                    onViewAll = onViewAllIncidentsClick,
                                    onIncidentClick = onIncidentClick
                                )
                            }

                            item {
                                DepartmentActivitySection(activities = data.activities)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    dateLabel: String,
    user: DemoUser,
    effectiveRole: UserRole,
    unreadCount: Int,
    onNotificationsClick: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = user.initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Text(
                    text = "$greeting, ${user.fullName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(dateLabel)
                    append(" • ")
                    append(effectiveRole.displayName)
                    if (!user.designation.isNullOrBlank()) {
                        append(" (")
                        append(user.designation)
                        append(")")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extras.border)
        ) {
            IconButton(
                onClick = onNotificationsClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(
                                containerColor = extras.danger,
                                contentColor = Color.White
                            ) {
                                Text(unreadCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Open notifications center",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoSessionStatusStrip(
    authSession: SessionState.Authenticated,
    onSwitchRoleClick: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_role_strip"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (authSession.isRoleSwitched) {
                        "${AppConstants.DEMO_ROLE_SWITCH_LABEL} • Viewing as ${authSession.effectiveRole.displayName}"
                    } else {
                        "DEMO MODE • ${authSession.effectiveRole.dashboardTitle}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (authSession.isRoleSwitched) extras.warning else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Signed in as @${authSession.originalUser.username} (${authSession.user.accountType})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onSwitchRoleClick) {
                Text("Role / Profile")
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onReportClick: () -> Unit
) {
    val deepForest = VanRakshakThemeExtras.colors.deepForest
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_dashboard_hero"),
        shape = MaterialTheme.shapes.large,
        color = deepForest
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_forest_command_hero),
                contentDescription = "Forest canopy landscape",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                deepForest.copy(alpha = 0.92f),
                                deepForest.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onReportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = deepForest
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("hero_report_incident_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddAlert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ctaLabel)
                }
            }
        }
    }
}

@Composable
private fun QuickActionsSection(
    onQuickAction: (IncidentCategory) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Quick Reporting Categories",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        val actions = listOf(
            Triple(IncidentCategory.FOREST_FIRE, "Forest Fire", Icons.Outlined.LocalFireDepartment),
            Triple(IncidentCategory.WILDLIFE_CONFLICT, "Wildlife Conflict", Icons.Outlined.Pets),
            Triple(IncidentCategory.ILLEGAL_LOGGING, "Illegal Logging", Icons.Outlined.Forest),
            Triple(IncidentCategory.ENCROACHMENT, "Encroachment", Icons.Outlined.Gavel)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            actions.take(2).forEach { (category, label, icon) ->
                QuickActionTile(
                    label = label,
                    icon = icon,
                    accentColor = if (category == IncidentCategory.FOREST_FIRE) extras.danger else MaterialTheme.colorScheme.primary,
                    onClick = { onQuickAction(category) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_${category.name.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            actions.drop(2).forEach { (category, label, icon) ->
                QuickActionTile(
                    label = label,
                    icon = icon,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onQuickAction(category) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_${category.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CitizenSummarySection(
    user: DemoUser,
    allIncidents: List<Incident>,
    onSubmitNewReportClick: () -> Unit,
    onMyReportsClick: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val stats = com.example.core.util.CitizenReportValidator.computeCitizenStats(
        incidents = allIncidents,
        userId = user.id
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_dashboard_section"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "My Report Summary (Local Demo)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            DemoDisclaimerBanner(
                title = "DEMO DATA / LOCAL DEMO SUBMISSION",
                subtitle = "Statistics derived from reports submitted by ${user.fullName}."
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMetricCard(
                    label = "Submitted",
                    value = stats.submittedCount.toString(),
                    icon = Icons.Outlined.ReportProblem,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("citizen_stat_submitted")
                )
                StatMetricCard(
                    label = "Pending",
                    value = stats.pendingCount.toString(),
                    icon = Icons.Outlined.PendingActions,
                    tint = extras.warning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("citizen_stat_pending")
                )
                StatMetricCard(
                    label = "Resolved",
                    value = stats.resolvedCount.toString(),
                    icon = Icons.Outlined.AssignmentTurnedIn,
                    tint = extras.success,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("citizen_stat_resolved")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSubmitNewReportClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("citizen_submit_report_button")
                ) {
                    Text("Submit New Report")
                }
                OutlinedButton(
                    onClick = onMyReportsClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("citizen_my_reports_button")
                ) {
                    Text("My Reports")
                }
            }
        }
    }
}

@Composable
private fun CitizenRecentSubmissionsSection(
    ownReports: List<Incident>,
    onMyReportsClick: () -> Unit,
    onReportClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.testTag("citizen_recent_submissions_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Submissions",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onMyReportsClick,
                modifier = Modifier.testTag("citizen_view_all_my_reports")
            ) {
                Text("My Reports")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (ownReports.isEmpty()) {
            com.example.ui.components.EmptyStateView(
                title = "No recent submissions",
                description = "Submit your first local demo report to track its status here."
            )
        } else {
            ownReports.forEach { incident ->
                IncidentSummaryCard(
                    incident = incident,
                    onClick = { onReportClick(incident.id) }
                )
            }
        }
    }
}

@Composable
private fun ForestSafetyTipsCard() {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_safety_tips_card"),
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
                    imageVector = Icons.Outlined.HealthAndSafety,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Forest Safety & Emergency Info (Demo)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "• Keep clear of dry brush firelines during summer watch alerts.\n• Report wildlife sightings near village corridors promptly without approaching animals.\n• Demo Helpline Placeholder: 1800-000-VAN (fictional sample number).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OfficerOperationalShortcuts(
    onOpenMap: () -> Unit,
    onOpenIncidents: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Officer Field Shortcuts",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = "Operations Map",
                icon = Icons.Outlined.Map,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenMap,
                modifier = Modifier.weight(1f).testTag("officer_shortcut_map")
            )
            QuickActionTile(
                label = "Field Tasks",
                icon = Icons.AutoMirrored.Outlined.Assignment,
                accentColor = extras.info,
                onClick = onOpenTasks,
                modifier = Modifier.weight(1f).testTag("officer_shortcut_tasks")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = "Incidents",
                icon = Icons.Outlined.ReportProblem,
                accentColor = extras.warning,
                onClick = onOpenIncidents,
                modifier = Modifier.weight(1f).testTag("officer_shortcut_incidents")
            )
            QuickActionTile(
                label = "Notifications",
                icon = Icons.Outlined.Notifications,
                accentColor = extras.danger,
                onClick = onOpenNotifications,
                modifier = Modifier.weight(1f).testTag("officer_shortcut_notifications")
            )
        }
    }
}

@Composable
private fun OfficerSnapshotSection(
    user: DemoUser,
    assignedIncidents: List<Incident>,
    tasks: List<com.example.core.model.FieldTask>
) {
    val extras = VanRakshakThemeExtras.colors
    val pendingTasks = tasks.count { it.status == TaskStatus.PENDING || it.status == TaskStatus.ASSIGNED }
    val activeOps = tasks.count { it.status == TaskStatus.IN_PROGRESS }

    Column(
        modifier = Modifier.testTag("officer_dashboard_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Officer Duty Snapshot • ${user.designation ?: user.role.displayName}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        DemoDisclaimerBanner(title = AppConstants.DEMO_DATA_LABEL)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Assigned Incidents",
                value = assignedIncidents.size.toString(),
                icon = Icons.Outlined.ReportProblem,
                tint = extras.warning,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Pending Field Tasks",
                value = pendingTasks.toString(),
                icon = Icons.Outlined.PendingActions,
                tint = extras.danger,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Active Operations",
                value = activeOps.toString(),
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                tint = extras.info,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Completed Tasks",
                value = tasks.count { it.status == TaskStatus.COMPLETED }.toString(),
                icon = Icons.Outlined.AssignmentTurnedIn,
                tint = extras.success,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PriorityAlertsCard(
    alerts: List<Incident>,
    onIncidentClick: (String) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = extras.dangerContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.danger.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Priority Field Alerts (Demo)",
                style = MaterialTheme.typography.titleMedium,
                color = extras.onDangerContainer
            )
            alerts.forEach { alert ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onIncidentClick(alert.id) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${alert.id} • ${alert.title}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${alert.locationName} • ${alert.reportedAt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PriorityBadge(priority = alert.priority)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficerTasksPreviewSection(
    tasks: List<com.example.core.model.FieldTask>,
    onTaskClick: (String) -> Unit,
    onViewAllTasksClick: () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pending Field Tasks", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onViewAllTasksClick) { Text("View All") }
            }
            tasks.forEach { task ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onTaskClick(task.id) },
                    color = MaterialTheme.colorScheme.background,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${task.id} • ${task.title}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${task.locationName} • Due ${task.dueDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TaskStatusBadge(status = task.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDerivedMetricsSection(
    demoUsers: List<DemoUser>,
    allIncidents: List<Incident>,
    tasks: List<com.example.core.model.FieldTask>
) {
    val extras = VanRakshakThemeExtras.colors
    val citizenCount = demoUsers.count { it.role == UserRole.CITIZEN }
    val officerCount = demoUsers.count { it.role == UserRole.FOREST_OFFICER }
    val adminCount = demoUsers.count { it.role == UserRole.ADMINISTRATOR }
    val pendingIncidents = allIncidents.count {
        it.status != IncidentStatus.RESOLVED && it.status != IncidentStatus.REJECTED
    }
    val activeOperations = tasks.count { it.status != TaskStatus.COMPLETED }

    Column(
        modifier = Modifier.testTag("admin_dashboard_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "System Command Metrics (Derived Demo Data)",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        DemoDisclaimerBanner(
            title = "ADMINISTRATOR OVERVIEW (DEMO)",
            subtitle = "Counts derived dynamically from in-memory demo user directory and sample records."
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Total Demo Users",
                value = demoUsers.size.toString(),
                icon = Icons.Outlined.Groups,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Total Incidents",
                value = allIncidents.size.toString(),
                icon = Icons.Outlined.ReportProblem,
                tint = extras.danger,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Pending Incidents",
                value = pendingIncidents.toString(),
                icon = Icons.Outlined.PendingActions,
                tint = extras.warning,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Active Operations",
                value = activeOperations.toString(),
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                tint = extras.info,
                modifier = Modifier.weight(1f)
            )
        }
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Citizens: $citizenCount", style = MaterialTheme.typography.labelLarge)
                Text("Officers: $officerCount", style = MaterialTheme.typography.labelLarge)
                Text("Admins: $adminCount", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SystemStatusIndicatorsCard() {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("System Status Indicators (Demo)", style = MaterialTheme.typography.titleMedium)
            StatusIndicatorRow("Demo Auth Engine", "Active (In-Memory)")
            StatusIndicatorRow("RBAC Route Guard", "Enforced")
            StatusIndicatorRow("Local Preferences Store", "Operational")
        }
    }
}

@Composable
private fun StatusIndicatorRow(label: String, status: String) {
    val extras = VanRakshakThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircleOutline,
                contentDescription = null,
                tint = extras.success,
                modifier = Modifier.size(16.dp)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = status,
            style = MaterialTheme.typography.labelMedium,
            color = extras.success
        )
    }
}

@Composable
private fun AdminNavigationShortcutsCard(
    onOpenOperations: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Administrative Modules",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = "Operations Overview",
                icon = Icons.Outlined.AdminPanelSettings,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenOperations,
                modifier = Modifier.weight(1f).testTag("admin_shortcut_operations")
            )
            QuickActionTile(
                label = "User Directory",
                icon = Icons.Outlined.Groups,
                accentColor = extras.info,
                onClick = onOpenUsers,
                modifier = Modifier.weight(1f).testTag("admin_shortcut_users")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = "Analytics Preview",
                icon = Icons.Outlined.Analytics,
                accentColor = extras.warning,
                onClick = onOpenAnalytics,
                modifier = Modifier.weight(1f).testTag("admin_shortcut_analytics")
            )
            QuickActionTile(
                label = "System Settings",
                icon = Icons.Outlined.Settings,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f).testTag("admin_shortcut_settings")
            )
        }
    }
}

@Composable
private fun AdminOverviewCard(
    demoOfficers: List<com.example.core.model.DemoOfficerOverview>,
    demoApprovals: List<com.example.core.model.DemoPendingApproval>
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
            Text(
                text = "Division Roster & Approvals (Demo)",
                style = MaterialTheme.typography.titleMedium
            )
            demoOfficers.forEach { officer ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(officer.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${officer.zone} • ${officer.activeTasks} active tasks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = officer.statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            demoApprovals.firstOrNull()?.let { approval ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Pending approval preview: ${approval.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = tint.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentIncidentsSection(
    title: String,
    incidents: List<Incident>,
    onViewAll: () -> Unit,
    onIncidentClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onViewAll,
                modifier = Modifier.testTag("dashboard_view_all_incidents")
            ) {
                Text("View All")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        incidents.forEach { incident ->
            IncidentSummaryCard(
                incident = incident,
                onClick = { onIncidentClick(incident.id) }
            )
        }
    }
}

@Composable
fun IncidentSummaryCard(
    incident: Incident,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("incident_card_${incident.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = incident.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = incident.reportedAt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = incident.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${incident.category.label} • ${incident.locationName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityBadge(priority = incident.priority)
                IncidentStatusBadge(status = incident.status)
            }
        }
    }
}

@Composable
private fun DepartmentActivitySection(activities: List<ActivityItem>) {
    val extras = VanRakshakThemeExtras.colors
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Department Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Demo Timeline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            activities.forEachIndexed { index, activity ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = when (activity.activityType) {
                                    ActivityType.REPORT_SUBMITTED -> Icons.Outlined.AddAlert
                                    ActivityType.INSPECTION_COMPLETED -> Icons.AutoMirrored.Outlined.FactCheck
                                    ActivityType.CASE_ASSIGNED -> Icons.Outlined.Groups
                                    ActivityType.STATUS_UPDATED -> Icons.Outlined.History
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(16.dp)
                            )
                        }
                        if (index < activities.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(28.dp)
                                    .background(extras.border)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activity.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = activity.timestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
