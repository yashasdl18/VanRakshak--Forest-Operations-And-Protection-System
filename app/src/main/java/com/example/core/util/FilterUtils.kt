package com.example.core.util

import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.TaskStatus

data class IncidentFilter(
    val query: String = "",
    val category: IncidentCategory? = null,
    val status: IncidentStatus? = null,
    val priority: Priority? = null,
    val sortNewestFirst: Boolean = true
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() || category != null || status != null || priority != null
}

enum class TaskFilterOption(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed")
}

fun filterIncidents(
    incidents: List<Incident>,
    filter: IncidentFilter
): List<Incident> {
    val trimmedQuery = filter.query.trim().lowercase()
    val filtered = incidents.filter { incident ->
        val matchesQuery = trimmedQuery.isEmpty() ||
            incident.id.lowercase().contains(trimmedQuery) ||
            incident.title.lowercase().contains(trimmedQuery) ||
            incident.locationName.lowercase().contains(trimmedQuery)
        val matchesCategory = filter.category == null || incident.category == filter.category
        val matchesStatus = filter.status == null || incident.status == filter.status
        val matchesPriority = filter.priority == null || incident.priority == filter.priority
        matchesQuery && matchesCategory && matchesStatus && matchesPriority
    }

    return if (filter.sortNewestFirst) {
        filtered.sortedByDescending { it.reportedEpochMillis }
    } else {
        filtered.sortedBy { it.reportedEpochMillis }
    }
}

fun filterTasks(
    tasks: List<FieldTask>,
    option: TaskFilterOption,
    query: String = ""
): List<FieldTask> {
    val trimmedQuery = query.trim().lowercase()
    return tasks.filter { task ->
        val matchesOption = when (option) {
            TaskFilterOption.ALL -> true
            TaskFilterOption.PENDING -> task.status == TaskStatus.PENDING
            TaskFilterOption.IN_PROGRESS -> task.status == TaskStatus.IN_PROGRESS
            TaskFilterOption.COMPLETED -> task.status == TaskStatus.COMPLETED
        }
        val matchesQuery = trimmedQuery.isEmpty() ||
            task.id.lowercase().contains(trimmedQuery) ||
            task.title.lowercase().contains(trimmedQuery) ||
            task.locationName.lowercase().contains(trimmedQuery) ||
            task.assignedOfficer.lowercase().contains(trimmedQuery)
        matchesOption && matchesQuery
    }
}

fun timeOfDayGreeting(hourOfDay: Int): String = when (hourOfDay) {
    in 5..11 -> "Good Morning"
    in 12..16 -> "Good Afternoon"
    in 17..21 -> "Good Evening"
    else -> "Good Night"
}
