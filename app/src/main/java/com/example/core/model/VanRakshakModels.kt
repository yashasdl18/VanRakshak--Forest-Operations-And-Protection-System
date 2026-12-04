package com.example.core.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(
    val displayName: String,
    val dashboardTitle: String,
    val summary: String
) {
    CITIZEN(
        displayName = "Citizen",
        dashboardTitle = "Citizen Portal",
        summary = "Report forest incidents, track your submissions, and view public safety advisories."
    ),
    FOREST_OFFICER(
        displayName = "Forest Officer",
        dashboardTitle = "Officer Dashboard",
        summary = "Manage assigned incidents, field tasks, operations map, and inspection workflows."
    ),
    ADMINISTRATOR(
        displayName = "Administrator",
        dashboardTitle = "Admin Command",
        summary = "Monitor division operations, demo user accounts, analytics previews, and system settings."
    )
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active (Demo)"),
    DEMO_ONLY("Demo Account")
}

data class DemoUser(
    val id: String,
    val username: String,
    val fullName: String,
    val initials: String,
    val role: UserRole,
    val designation: String?,
    val department: String,
    val accountType: String = "DEMO",
    val accountStatus: AccountStatus = AccountStatus.ACTIVE
)

data class AuthSession(
    val userId: String,
    val activeRole: UserRole,
    val originalUserId: String,
    val rememberSession: Boolean,
    val issuedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        nowMillis >= expiresAtEpochMillis

    val isRoleSwitched: Boolean
        get() = userId != originalUserId || activeRole != roleForUserId(originalUserId)

    private fun roleForUserId(id: String): UserRole = when (id) {
        "USR-CIT-001" -> UserRole.CITIZEN
        "USR-OFF-001" -> UserRole.FOREST_OFFICER
        "USR-ADM-001" -> UserRole.ADMINISTRATOR
        else -> activeRole
    }
}

sealed interface SessionState {
    data object Unauthenticated : SessionState
    data class Expired(val lastUsername: String? = null) : SessionState
    data class Authenticated(
        val user: DemoUser,
        val originalUser: DemoUser,
        val session: AuthSession
    ) : SessionState {
        val effectiveRole: UserRole get() = session.activeRole
        val isRoleSwitched: Boolean
            get() = session.activeRole != originalUser.role
    }
}

enum class Permission {
    VIEW_CITIZEN_DASHBOARD,
    SUBMIT_INCIDENT_REPORT_PREVIEW,
    CREATE_CITIZEN_REPORT,
    VIEW_OWN_REPORTS,
    VIEW_PUBLIC_INCIDENTS,
    VIEW_OFFICER_DASHBOARD,
    VIEW_ASSIGNED_INCIDENTS,
    VIEW_ALL_INCIDENTS,
    VIEW_INCIDENT_DETAILS,
    VIEW_FIELD_TASKS,
    UPDATE_TASK_STATUS_MOCK,
    VIEW_OPERATIONS_MAP,
    VIEW_INSPECTION_INTERFACES,
    VIEW_ADMIN_DASHBOARD,
    VIEW_OPERATIONS_OVERVIEW,
    VIEW_USER_MANAGEMENT,
    VIEW_ANALYTICS_PLACEHOLDER,
    ACCESS_SYSTEM_SETTINGS,
    MANAGE_DEMO_SETTINGS,
    VIEW_NOTIFICATIONS,
    EDIT_OWN_PROFILE
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class IncidentCategory(
    val label: String,
    val description: String
) {
    FOREST_FIRE(
        label = "Forest Fire",
        description = "Smoke plumes, dry brush ignition, or active flames in forest zones."
    ),
    WILDLIFE_CONFLICT(
        label = "Wildlife Conflict",
        description = "Animal sightings near villages, livestock encounters, or injured wildlife."
    ),
    ILLEGAL_LOGGING(
        label = "Illegal Logging",
        description = "Unauthorized tree felling, timber transport, or chainsaw activity."
    ),
    POACHING_SUSPICION(
        label = "Poaching Suspicion",
        description = "Wire snares, traps, suspicious night movement, or hunting signs."
    ),
    ENCROACHMENT(
        label = "Encroachment",
        description = "Unauthorized land clearing, fencing, or boundary pillar tampering."
    ),
    OTHER(
        label = "Other",
        description = "Blocked patrol tracks, damaged signage, or other forest safety hazards."
    )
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

enum class LocationSource(val label: String) {
    MANUAL("Manual Description"),
    GPS("Device GPS Capture"),
    MAP_SELECTION("Selected on Map")
}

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
    val reporterUserId: String,
    val assignedOfficer: String,
    val isPublicVisible: Boolean,
    val evidencePlaceholderNote: String,
    val timeline: List<TimelineEntry>,
    val villageOrLocality: String = "",
    val landmark: String = "",
    val locationNotes: String = "",
    val incidentDateTimeLabel: String = reportedAt,
    val additionalNotes: String = "",
    val evidenceLocalPath: String? = null,
    val evidenceDisplayName: String? = null,
    val evidenceMimeType: String? = null,
    val clientSubmissionToken: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAccuracyMeters: Float? = null,
    val locationCapturedAt: Long? = null,
    val locationSource: LocationSource = LocationSource.MANUAL,
    val isDemoCoordinates: Boolean = false
) {
    val hasValidCoordinates: Boolean
        get() = latitude != null &&
            longitude != null &&
            latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
}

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
    val targetRoles: Set<UserRole> = setOf(
        UserRole.CITIZEN,
        UserRole.FOREST_OFFICER,
        UserRole.ADMINISTRATOR
    ),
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
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notificationsEnabled: Boolean = true,
    val readNotificationIds: Set<String> = emptySet(),
    val customDisplayNames: Map<String, String> = emptyMap(),
    val persistedUserId: String? = null,
    val persistedActiveRole: UserRole? = null,
    val persistedOriginalUserId: String? = null,
    val persistedRememberSession: Boolean = true,
    val persistedIssuedAtMillis: Long = 0L,
    val persistedExpiresAtMillis: Long = 0L,
    val storageErrorMessage: String? = null
)
