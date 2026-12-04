package com.example.ui.screens.reports

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.constants.NavRoutes
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.SessionState
import com.example.core.model.UiState
import com.example.core.service.PermissionService
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.IncidentStatusBadge
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.theme.VanRakshakThemeExtras

@Composable
fun MyReportsScreen(
    viewModel: MyReportsViewModel,
    authSession: SessionState.Authenticated,
    onCreateNewReport: () -> Unit,
    onReportClick: (String) -> Unit,
    onReturnDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRole = authSession.effectiveRole
    if (!PermissionService.canViewOwnReports(activeRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.MY_REPORTS,
            activeRole = activeRole,
            onReturnDashboard = onReturnDashboard
        )
        return
    }

    LaunchedEffect(activeRole, authSession.user.id) {
        viewModel.setCitizenContext(activeRole, authSession.user.id)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("my_reports_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("my_reports_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Submitted Reports",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Reports logged by ${authSession.user.fullName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (PermissionService.canCreateCitizenReport(activeRole)) {
                        Button(
                            onClick = onCreateNewReport,
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("my_reports_new_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAlert,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Report")
                        }
                    }
                }
            }

            item {
                DemoDisclaimerBanner(
                    title = "DEMO DATA / LOCAL DEMO SUBMISSION",
                    subtitle = AppConstants.DEMO_LOCAL_SUBMISSION_LABEL
                )
            }

            item {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_reports_search_field"),
                    placeholder = { Text("Search by title, ID, or location…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search my reports"
                        )
                    },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Filter by Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.category == null,
                                onClick = { viewModel.selectCategory(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("my_reports_filter_category_all")
                            )
                        }
                        items(IncidentCategory.entries) { category ->
                            FilterChip(
                                selected = filter.category == category,
                                onClick = { viewModel.selectCategory(category) },
                                label = { Text(category.label) },
                                modifier = Modifier.testTag(
                                    "my_reports_filter_category_${category.name.lowercase()}"
                                )
                            )
                        }
                    }

                    Text(
                        text = "Filter by Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.status == null,
                                onClick = { viewModel.selectStatus(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("my_reports_filter_status_all")
                            )
                        }
                        items(IncidentStatus.entries) { status ->
                            FilterChip(
                                selected = filter.status == status,
                                onClick = { viewModel.selectStatus(status) },
                                label = { Text(status.label) },
                                modifier = Modifier.testTag(
                                    "my_reports_filter_status_${status.name.lowercase()}"
                                )
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countText = when (val state = uiState) {
                        is UiState.Success ->
                            "${state.data.filtered.size} of ${state.data.totalOwnCount} submitted reports"
                        else -> "Loading your reports"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = viewModel::toggleSortOrder) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (filter.sortNewestFirst) "Newest" else "Oldest")
                        }
                        if (filter.hasActiveFilters) {
                            TextButton(
                                onClick = viewModel::clearFilters,
                                modifier = Modifier.testTag("my_reports_clear_filters_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FilterAltOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            when (val state = uiState) {
                is UiState.Loading -> item { LoadingStateView() }
                is UiState.Error -> item {
                    ErrorStateView(
                        message = state.message,
                        onRetry = viewModel::clearFilters
                    )
                }
                is UiState.Success -> {
                    val itemsList = state.data.filtered
                    if (itemsList.isEmpty()) {
                        item {
                            val hasFilters = filter.hasActiveFilters
                            EmptyStateView(
                                title = if (hasFilters) "No matching reports" else "No reports submitted yet",
                                description = if (hasFilters) {
                                    "No reports match your active search or filter selection."
                                } else {
                                    "You haven't submitted any local demo reports under this account yet."
                                },
                                actionLabel = if (hasFilters) "Clear Filters" else "Submit New Report",
                                onAction = if (hasFilters) viewModel::clearFilters else onCreateNewReport,
                                modifier = Modifier.testTag("my_reports_empty_state")
                            )
                        }
                    } else {
                        items(
                            items = itemsList,
                            key = { it.id }
                        ) { incident ->
                            CitizenReportCard(
                                incident = incident,
                                onClick = { onReportClick(incident.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun CitizenReportCard(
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
            .testTag("my_report_card_${incident.id}"),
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
                    style = MaterialTheme.typography.labelMedium,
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
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = incident.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = incident.locationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IncidentStatusBadge(status = incident.status)
                PriorityBadge(priority = incident.priority)
            }
        }
    }
}
