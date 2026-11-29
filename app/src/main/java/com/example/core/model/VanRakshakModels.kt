package com.example.core.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DemoRole(
    val displayName: String,
    val demoPersonName: String,
    val demoTitle: String,
    val demoDepartment: String,
    val demoEmployeeId: String,
    val summary: String
) {
    CITIZEN(
        displayName = "Citizen",
        demoPersonName = "Ananya Deshmukh",
        demoTitle = "Community Contributor (Demo)",
        demoDepartment = "Public Conservation Partner Preview",
        demoEmployeeId = "DEMO-CIT-108",
        summary = "Preview citizen reporting, wildlife advisories, and report tracking."
    ),
    FOREST_OFFICER(
        displayName = "Forest Officer",
        demoPersonName = "Rohan Kulkarni",
        demoTitle = "Beat Guard Officer (Demo)",
        demoDepartment = "North Range Field Operations (Demo)",
        demoEmployeeId = "DEMO-FO-204",
        summary = "Preview assigned incidents, field inspections, and patrol task workflows."
    ),
    ADMINISTRATOR(
        displayName = "Department Administrator",
        demoPersonName = "Meera Nair",
        demoTitle = "Range Operations Coordinator (Demo)",
        demoDepartment = "Forest Protection Command (Demo)",
        demoEmployeeId = "DEMO-ADM-012",
        summary = "Preview division statistics, officer roster overview, and pending approvals."
    )
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class IncidentCategory(val label: String) {
    FOREST_FIRE("Forest Fire"),
    WILDLIFE_CONFLICT("Wildlife Conflict"),
    ILLEGAL_LOGGING("Illegal Logging"),
    POACHING_SUSPICION("Poaching Suspicion"),
    ENCROACHMENT("Encroachment"),
    OTHER("Other")
}

enum class IncidentStatus(val label: String) {
    SUBMITTED("Submitted"),
    PENDING("Pending"),
    ASSIGNED("Assigned"),
    UNDER_INVESTIGATION("Under Investigation"),
    RESOLVED("Resolved"),
    REJECTED("Rejected")
}

enum class Priority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical")
}

data class TimelineEntry(
    val id: String,
    val title: String,
    val description: String,
    val timestampLabel: String,
    val actorLabel: String
)

data class Incident(
    val id: String,
    val title: String,
    val category: IncidentCategory,
    val description: String,
    val priority: Priority,
    val status: IncidentStatus,
    val locationName: String,
    val zoneId: String,
    val mapXFraction: Float,
    val mapYFraction: Float,
    val reportedAt: String,
    val reportedEpochMillis: Long,
    val reporterType: String,
    val assignedOfficer: String,
    val evidencePlaceholderNote: String,
    val timeline: List<TimelineEntry>
)

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed")
}

data class FieldTask(
    val id: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: TaskStatus,
    val locationName: String,
    val assignedOfficer: String,
    val dueDate: String,
    val relatedIncidentId: String?,
    val timeline: List<TimelineEntry>
)

enum class NotificationType(val label: String) {
    INCIDENT_RECEIVED("New Incident"),
    INSPECTION_SCHEDULED("Inspection"),
    STATUS_UPDATED("Status Update"),
    TASK_DUE("Task Reminder"),
    CRITICAL_ALERT("Critical Alert")
}

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val createdAt: String,
    val read: Boolean,
    val targetIncidentId: String? = null,
    val targetTaskId: String? = null
)

enum class ActivityType {
    REPORT_SUBMITTED,
    INSPECTION_COMPLETED,
    CASE_ASSIGNED,
    STATUS_UPDATED
}

data class ActivityItem(
    val id: String,
    val activityType: ActivityType,
    val title: String,
    val description: String,
    val timestamp: String
)

data class DashboardStats(
    val activeIncidents: Int,
    val pendingReports: Int,
    val resolvedCases: Int,
    val fieldInspections: Int
)

data class MapZone(
    val id: String,
    val name: String,
    val shortLabel: String,
    val terrainNote: String,
    val centerX: Float,
    val centerY: Float,
    val radiusFraction: Float
)

data class DemoOfficerOverview(
    val id: String,
    val name: String,
    val zone: String,
    val activeTasks: Int,
    val statusLabel: String
)

data class DemoPendingApproval(
    val id: String,
    val title: String,
    val zone: String,
    val requestedBy: String
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val demoRole: DemoRole = DemoRole.FOREST_OFFICER,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notificationsEnabled: Boolean = true,
    val readNotificationIds: Set<String> = emptySet(),
    val storageErrorMessage: String? = null
)
