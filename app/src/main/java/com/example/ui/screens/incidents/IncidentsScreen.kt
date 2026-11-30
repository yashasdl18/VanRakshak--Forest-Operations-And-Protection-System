package com.example.ui.screens.incidents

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
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.AppConstants
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.UiState
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.dashboard.IncidentSummaryCard

@Composable
fun IncidentsScreen(
    viewModel: IncidentsViewModel,
    activeRole: com.example.core.model.UserRole,
    userId: String,
    onIncidentClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.runtime.LaunchedEffect(activeRole, userId) {
        viewModel.setRoleContext(activeRole, userId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    val screenTitle = when (activeRole) {
        com.example.core.model.UserRole.CITIZEN -> "My Reports & Public Alerts"
        com.example.core.model.UserRole.FOREST_OFFICER -> "Assigned & Active Incidents"
        com.example.core.model.UserRole.ADMINISTRATOR -> "System Incidents Directory"
    }
    val scopeNote = when (activeRole) {
        com.example.core.model.UserRole.CITIZEN ->
            "Scoped to your submitted demo reports and public forest advisories."
        com.example.core.model.UserRole.FOREST_OFFICER ->
            "Scoped to incidents assigned to your range and public alerts."
        com.example.core.model.UserRole.ADMINISTRATOR ->
            "Administrator view: showing all division demonstration incidents."
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("incidents_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("incidents_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    DemoDisclaimerBanner(
                        title = AppConstants.DEMO_DATA_LABEL,
                        subtitle = scopeNote
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incidents_search_field"),
                    placeholder = { Text("Search by ID, title, or location…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search incidents"
                        )
                    },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Clear search query"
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
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.category == null,
                                onClick = { viewModel.selectCategory(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("filter_category_all")
                            )
                        }
                        items(IncidentCategory.entries) { category ->
                            FilterChip(
                                selected = filter.category == category,
                                onClick = { viewModel.selectCategory(category) },
                                label = { Text(category.label) },
                                modifier = Modifier.testTag("filter_category_${category.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.status == null,
                                onClick = { viewModel.selectStatus(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("filter_status_all")
                            )
                        }
                        items(IncidentStatus.entries) { status ->
                            FilterChip(
                                selected = filter.status == status,
                                onClick = { viewModel.selectStatus(status) },
                                label = { Text(status.label) },
                                modifier = Modifier.testTag("filter_status_${status.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Priority",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filter.priority == null,
                                onClick = { viewModel.selectPriority(null) },
                                label = { Text("All") },
                                modifier = Modifier.testTag("filter_priority_all")
                            )
                        }
                        items(Priority.entries) { priority ->
                            FilterChip(
                                selected = filter.priority == priority,
                                onClick = { viewModel.selectPriority(priority) },
                                label = { Text(priority.label) },
                                modifier = Modifier.testTag("filter_priority_${priority.name.lowercase()}")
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
                        is UiState.Success -> "${state.data.filtered.size} of ${state.data.allCount} demo records"
                        else -> "Demo records"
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
                                modifier = Modifier.testTag("incidents_clear_filters_button")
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
                is UiState.Loading -> {
                    item { LoadingStateView() }
                }

                is UiState.Error -> {
                    item {
                        ErrorStateView(
                            message = state.message,
                            onRetry = viewModel::loadIncidents
                        )
                    }
                }

                is UiState.Success -> {
                    if (state.data.filtered.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No incidents found",
                                description = "No demonstration records match your active search or filter selection.",
                                actionLabel = if (filter.hasActiveFilters) "Clear Filters" else null,
                                onAction = if (filter.hasActiveFilters) viewModel::clearFilters else null,
                                modifier = Modifier.testTag("incidents_empty_state")
                            )
                        }
                    } else {
                        items(
                            items = state.data.filtered,
                            key = { it.id }
                        ) { incident ->
                            IncidentSummaryCard(
                                incident = incident,
                                onClick = { onIncidentClick(incident.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
