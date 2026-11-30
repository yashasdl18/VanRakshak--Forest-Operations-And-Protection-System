package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.DemoUser
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.TaskStatus
import com.example.core.model.UserRole
import com.example.core.service.DemoAuthDirectory
import com.example.ui.components.PhaseNoticeDialog
import com.example.ui.components.TaskStatusBadge
import com.example.ui.theme.VanRakshakThemeExtras

@Composable
fun CitizenDashboardSections(
    user: DemoUser,
    content: DashboardContent,
    unreadCount: Int,
    onReportIncidentClick: (String?) -> Unit,
    onViewMyReportsClick: () -> Unit,
    onIncidentClick: (String) -> Unit,
    onOpenSafetyInfo: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    var showEmergencyInfo by remember { mutableStateOf(false) }

    val ownReports = remember(content.allIncidents, user.userId) {
        content.allIncidents.filter { it.reporterUserId == user.userId }
    }
    val activeOwn = ownReports.count {
        it.status != IncidentStatus.RESOLVED && it.status != IncidentStatus.REJECTED
    }
    val resolvedOwn = ownReports.count { it.status == IncidentStatus.RESOLVED }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_dashboard_sections"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DashboardHeroCard(
            title = "Community Forest Watch",
            subtitle = "Help protect nearby habitats with responsible reporting, safety guidance, and transparent report tracking.",
            ctaLabel = "Report Incident",
            onCtaClick = { onReportIncidentClick(null) }
        )

        QuickActionsSection(
            title = "Quick Report Categories",
            onQuickAction = { cat -> onReportIncidentClick(cat.label) }
        )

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
                    text = "My Report Summary (Demo)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "My Submissions",
                        value = ownReports.size.toString(),
                        icon = Icons.Outlined.ReportProblem,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "In Review / Active",
                        value = activeOwn.toString(),
                        icon = Icons.Outlined.PendingActions,
                        tint = extras.warning,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Resolved",
                        value = resolvedOwn.toString(),
                        icon = Icons.Outlined.CheckCircleOutline,
                        tint = extras.success,
                        modifier = Modifier.weight(1f)
                    )
                }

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
                                text = "Wildlife Corridor Advisory (Demo)",
                                style = MaterialTheme.typography.titleSmall,
                                color = extras.onWarningContainer
                            )
                            Text(
                                text = "Keep safe distance along River Corridor dusk grazing trails.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.onWarningContainer
                            )
                        }
                    }
                }
            }
        }

        RecentIncidentsSection(
            title = "My Recent Reports (Demo)",
            incidents = ownReports.take(3),
            onViewAll = onViewMyReportsClick,
            onIncidentClick = onIncidentClick
        )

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
                    text = "Community Resources",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSafetyInfo,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("citizen_safety_info_button")
                    ) {
                        Icon(Icons.Outlined.HealthAndSafety, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forest Safety")
                    }
                    OutlinedButton(
                        onClick = { showEmergencyInfo = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("citizen_emergency_info_button")
                    ) {
                        Icon(Icons.Outlined.Emergency, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Emergency Info")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Notifications ($unreadCount unread)")
                    }
                    TextButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Profile & Preferences")
                    }
                }
            }
        }
    }

    if (showEmergencyInfo) {
        PhaseNoticeDialog(
            title = "Emergency Contact Info (Demo)",
            message = "This portfolio prototype does not connect to live dispatch lines.\n\nDemo Range Helpline: 1800-000-FOREST (Fictional)\nDemo Fire Control Desk: +91-000-555-0199 (Fictional)\n\nIn a real emergency, always dial your local official emergency services.",
            onDismiss = { showEmergencyInfo = false }
        )
    }
}

@Composable
fun OfficerDashboardSections(
    content: DashboardContent,
    onReportIncidentClick: (String?) -> Unit,
    onViewAllIncidentsClick: () -> Unit,
    onIncidentClick: (String) -> Unit,
    onViewAllTasksClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onOpenMapClick: () -> Unit,
    onOpenOperationsOverview: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val assignedIncidents = remember(content.allIncidents) {
        content.allIncidents.filter {
            it.assignedOfficer.contains("R. Kumar", ignoreCase = true) ||
                it.priority == Priority.CRITICAL
        }
    }
    val pendingTasks = remember(content.tasks) {
        content.tasks.filter { it.status != TaskStatus.COMPLETED }
    }
    val priorityAlerts = remember(content.allIncidents) {
        content.allIncidents.filter {
            it.priority == Priority.CRITICAL || it.priority == Priority.HIGH
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("officer_dashboard_sections"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DashboardHeroCard(
            title = "Field Operations Command",
            subtitle = "Coordinate assigned beat incidents, inspect zone risk markers, and verify scheduled patrols.",
            ctaLabel = "Log Field Incident",
            onCtaClick = { onReportIncidentClick(null) }
        )

        StatisticsSection(
            title = "Today's Field Snapshot",
            stats = content.stats
        )

        if (priorityAlerts.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = extras.dangerContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.danger.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Priority Alerts (${priorityAlerts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = extras.onDangerContainer
                    )
                    priorityAlerts.take(2).forEach { alert ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onIncidentClick(alert.id) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${alert.id} • ${alert.title} (${alert.locationName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.onDangerContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = alert.priority.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.danger
                            )
                        }
                    }
                }
            }
        }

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
                        text = "Pending Field Tasks (${pendingTasks.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onViewAllTasksClick) {
                        Text("All Tasks")
                    }
                }
                pendingTasks.take(3).forEach { task ->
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
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenMapClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("officer_open_map_button")
            ) {
                Icon(Icons.Outlined.Map, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Operations Map")
            }
            OutlinedButton(
                onClick = onOpenOperationsOverview,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("officer_open_overview_button")
            ) {
                Icon(Icons.Outlined.Shield, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Zone Overview")
            }
        }

        RecentIncidentsSection(
            title = "Assigned & Active Incidents",
            incidents = assignedIncidents.take(3),
            onViewAll = onViewAllIncidentsClick,
            onIncidentClick = onIncidentClick
        )

        DepartmentActivitySection(activities = content.activities)

        OutlinedButton(
            onClick = onOpenNotifications,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Review Officer Alerts & Notifications")
        }
    }
}

@Composable
fun AdminDashboardSections(
    content: DashboardContent,
    onOpenUserManagement: () -> Unit,
    onOpenOperationsOverview: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllIncidentsClick: () -> Unit,
    onIncidentClick: (String) -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val allUsers = DemoAuthDirectory.accounts
    val citizenCount = allUsers.count { it.user.role == UserRole.CITIZEN }
    val officerCount = allUsers.count { it.user.role == UserRole.FOREST_OFFICER }
    val adminCount = allUsers.count { it.user.role == UserRole.ADMINISTRATOR }
    val activeCount = content.allIncidents.count {
        it.status == IncidentStatus.ASSIGNED || it.status == IncidentStatus.UNDER_INVESTIGATION
    }
    val pendingCount = content.allIncidents.count {
        it.status == IncidentStatus.PENDING || it.status == IncidentStatus.SUBMITTED
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_dashboard_sections"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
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
                        text = "System & Division Overview",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "DEMO ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Demo Users (${citizenCount}C/${officerCount}O/${adminCount}A)",
                        value = allUsers.size.toString(),
                        icon = Icons.Outlined.Groups,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Total Demo Incidents",
                        value = content.allIncidents.size.toString(),
                        icon = Icons.Outlined.ReportProblem,
                        tint = extras.info,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Pending Queue",
                        value = pendingCount.toString(),
                        icon = Icons.Outlined.PendingActions,
                        tint = extras.warning,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Active Cases",
                        value = activeCount.toString(),
                        icon = Icons.Outlined.VerifiedUser,
                        tint = extras.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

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
                    text = "System Status Indicators (Prototype)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusLineRow("Authentication Mode", "Demo RBAC Active", extras.success)
                StatusLineRow("Local Persistence", "DataStore Healthy", extras.success)
                StatusLineRow("Live Backend / GPS Sync", "Deferred to Phase 3", extras.warning)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Administrative Tools",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminActionCard(
                    title = "User Management",
                    subtitle = "${allUsers.size} demo accounts",
                    icon = Icons.Outlined.SupervisorAccount,
                    onClick = onOpenUserManagement,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_card_user_management")
                )
                AdminActionCard(
                    title = "Operations Overview",
                    subtitle = "${MockVanRakshakData.mapZones.size} zones • ${content.demoOfficers.size} officers",
                    icon = Icons.Outlined.Assignment,
                    onClick = onOpenOperationsOverview,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_card_operations")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminActionCard(
                    title = "Analytics",
                    subtitle = "Future phase preview",
                    icon = Icons.Outlined.Analytics,
                    onClick = onOpenAnalytics,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_card_analytics")
                )
                AdminActionCard(
                    title = "System Settings",
                    subtitle = "Demo configuration",
                    icon = Icons.Outlined.Settings,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_card_settings")
                )
            }
        }

        RecentIncidentsSection(
            title = "Division Incidents Snapshot",
            incidents = content.recentIncidents,
            onViewAll = onViewAllIncidentsClick,
            onIncidentClick = onIncidentClick
        )

        DepartmentActivitySection(activities = content.activities)
    }
}

@Composable
private fun StatusLineRow(label: String, status: String, tint: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

@Composable
private fun AdminActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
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
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
