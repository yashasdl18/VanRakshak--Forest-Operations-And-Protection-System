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
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.constants.AppConstants
import com.example.core.model.ActivityItem
import com.example.core.model.ActivityType
import com.example.core.model.DashboardStats
import com.example.core.model.DemoRole
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.UiState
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
    demoRole: DemoRole,
    unreadNotificationCount: Int,
    onNotificationsClick: () -> Unit,
    onReportIncidentClick: (String?) -> Unit,
    onViewAllIncidentsClick: () -> Unit,
    onIncidentClick: (String) -> Unit,
    onViewAllTasksClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onSwitchRoleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DashboardHeader(
                    greeting = greeting,
                    dateLabel = dateLabel,
                    demoRole = demoRole,
                    unreadCount = unreadNotificationCount,
                    onNotificationsClick = onNotificationsClick
                )
            }

            item {
                DemoRolePreviewStrip(
                    demoRole = demoRole,
                    onSwitchRoleClick = onSwitchRoleClick
                )
            }

            item {
                DashboardHeroCard(
                    onReportClick = { onReportIncidentClick(null) }
                )
            }

            item {
                QuickActionsSection(
                    onQuickAction = { category -> onReportIncidentClick(category.label) }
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

                    item {
                        RoleSpecificPreviewSection(
                            demoRole = demoRole,
                            content = data,
                            onReportIncidentClick = { onReportIncidentClick(null) },
                            onIncidentClick = onIncidentClick,
                            onTaskClick = onTaskClick,
                            onViewAllIncidentsClick = onViewAllIncidentsClick,
                            onViewAllTasksClick = onViewAllTasksClick
                        )
                    }

                    item {
                        StatisticsSection(stats = data.stats)
                    }

                    item {
                        RecentIncidentsSection(
                            incidents = data.recentIncidents,
                            onViewAll = onViewAllIncidentsClick,
                            onIncidentClick = onIncidentClick
                        )
                    }

                    item {
                        DepartmentActivitySection(activities = data.activities)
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
    demoRole: DemoRole,
    unreadCount: Int,
    onNotificationsClick: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val initials = remember(demoRole) {
        demoRole.demoPersonName.split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
    }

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
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Text(
                    text = "$greeting, ${demoRole.demoPersonName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateLabel • ${demoRole.displayName} (Demo)",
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
private fun DemoRolePreviewStrip(
    demoRole: DemoRole,
    onSwitchRoleClick: () -> Unit
) {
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppConstants.DEMO_ROLE_DISCLAIMER,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Previewing ${demoRole.displayName} interface",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onSwitchRoleClick) {
                Text("Switch Role")
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    onReportClick: () -> Unit
) {
    val deepForest = VanRakshakThemeExtras.colors.deepForest
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    text = "Protecting Our Forests",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Stay informed, coordinate field operations, and help protect forest ecosystems.",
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
                    Text("Report Incident")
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
private fun RoleSpecificPreviewSection(
    demoRole: DemoRole,
    content: DashboardContent,
    onReportIncidentClick: () -> Unit,
    onIncidentClick: (String) -> Unit,
    onTaskClick: (String) -> Unit,
    onViewAllIncidentsClick: () -> Unit,
    onViewAllTasksClick: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("role_specific_section"),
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
                    text = when (demoRole) {
                        DemoRole.CITIZEN -> "Citizen Stewardship Preview"
                        DemoRole.FOREST_OFFICER -> "Officer Field Workspace"
                        DemoRole.ADMINISTRATOR -> "Division Command Overview"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = demoRole.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            when (demoRole) {
                DemoRole.CITIZEN -> {
                    Text(
                        text = "Community workflow preview: report environmental hazards responsibly, track sample submissions, and review wildlife corridor advisories.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = extras.warningContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Pets,
                                contentDescription = null,
                                tint = extras.onWarningContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wildlife Advisory Preview (Zone B)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extras.onWarningContainer
                                )
                                Text(
                                    text = "Avoid dusk transit near River Corridor grazing trail (sample notice).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.onWarningContainer
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onReportIncidentClick, modifier = Modifier.weight(1f)) {
                            Text("New Report Preview")
                        }
                        TextButton(onClick = onViewAllIncidentsClick, modifier = Modifier.weight(1f)) {
                            Text("Track Sample Reports")
                        }
                    }
                }

                DemoRole.FOREST_OFFICER -> {
                    Text(
                        text = "Assigned field queue preview: inspect active beat reports and monitor upcoming field verification tasks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    content.tasks.take(2).forEach { task ->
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
                                    Text(
                                        text = "${task.id} • ${task.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${task.locationName} • Due ${task.dueDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TaskStatusBadge(status = task.status)
                            }
                        }
                    }
                    TextButton(onClick = onViewAllTasksClick) {
                        Text("Open All Field Tasks")
                    }
                }

                DemoRole.ADMINISTRATOR -> {
                    Text(
                        text = "Division oversight preview: monitor fictional officer assignments and pending operational sign-offs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Officer Roster Preview (Demo)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    content.demoOfficers.take(3).forEach { officer ->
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
                                    imageVector = Icons.Outlined.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(officer.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${officer.zone} • ${officer.activeTasks} active tasks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = officer.statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    content.demoApprovals.firstOrNull()?.let { approval ->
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
    }
}

@Composable
private fun StatisticsSection(stats: DashboardStats) {
    val extras = VanRakshakThemeExtras.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Operational Snapshot",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Demo Only",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DemoDisclaimerBanner(title = AppConstants.DEMO_DATA_LABEL)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Active Incidents",
                value = stats.activeIncidents.toString(),
                icon = Icons.Outlined.ReportProblem,
                tint = extras.danger,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Pending Reports",
                value = stats.pendingReports.toString(),
                icon = Icons.Outlined.PendingActions,
                tint = extras.warning,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = "Resolved Cases",
                value = stats.resolvedCases.toString(),
                icon = Icons.Outlined.AssignmentTurnedIn,
                tint = extras.success,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "Field Inspections",
                value = stats.fieldInspections.toString(),
                icon = Icons.Outlined.FactCheck,
                tint = extras.info,
                modifier = Modifier.weight(1f)
            )
        }

        // Compact distribution bar visualization
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, extras.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sample Case Distribution (Demo)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val total = (stats.activeIncidents + stats.pendingReports + stats.resolvedCases)
                    .coerceAtLeast(1)
                    .toFloat()
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val activeW = size.width * (stats.activeIncidents / total)
                    val pendingW = size.width * (stats.pendingReports / total)
                    val resolvedW = (size.width - activeW - pendingW).coerceAtLeast(0f)

                    drawRoundRect(
                        color = extras.danger,
                        topLeft = Offset.Zero,
                        size = Size(activeW, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRect(
                        color = extras.warning,
                        topLeft = Offset(activeW, 0f),
                        size = Size(pendingW, size.height)
                    )
                    drawRoundRect(
                        color = extras.success,
                        topLeft = Offset(activeW + pendingW, 0f),
                        size = Size(resolvedW, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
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
        modifier = modifier,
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
                text = "Recent Incidents (Demo)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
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
                                    ActivityType.INSPECTION_COMPLETED -> Icons.Outlined.FactCheck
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
