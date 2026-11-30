package com.example.core.model

enum class UserRole(
    val displayName: String,
    val defaultDesignation: String?
) {
    CITIZEN(
        displayName = "Citizen",
        defaultDesignation = null
    ),
    FOREST_OFFICER(
        displayName = "Forest Officer",
        defaultDesignation = "Forest Range Officer"
    ),
    ADMINISTRATOR(
        displayName = "Administrator",
        defaultDesignation = "Operations Administrator"
    )
}

enum class Permission {
    VIEW_CITIZEN_DASHBOARD,
    VIEW_OFFICER_DASHBOARD,
    VIEW_ADMIN_DASHBOARD,
    SUBMIT_INCIDENT_WORKFLOW,
    VIEW_OWN_REPORTS,
    VIEW_ALL_INCIDENTS,
    VIEW_INCIDENT_INTERNAL_DETAILS,
    VIEW_OPERATIONS_MAP,
    VIEW_FIELD_TASKS,
    UPDATE_TASK_STATUS_DEMO,
    VIEW_NOTIFICATIONS,
    EDIT_OWN_PROFILE,
    VIEW_OPERATIONS_OVERVIEW,
    VIEW_USER_MANAGEMENT_DEMO,
    VIEW_ANALYTICS_PLACEHOLDER,
    ACCESS_SYSTEM_SETTINGS,
    SWITCH_DEMO_ROLE
}

enum class AccountStatus(val label: String) {
    ACTIVE_DEMO("Active (Demo)"),
    SESSION_EXPIRED("Session Expired")
}

data class DemoUser(
    val userId: String,
    val username: String,
    val fullName: String,
    val role: UserRole,
    val initials: String,
    val designation: String?,
    val departmentName: String,
    val accountType: String = "DEMO",
    val accountStatus: AccountStatus = AccountStatus.ACTIVE_DEMO
)

data class DemoAccountSpec(
    val user: DemoUser,
    val demoPassword: String,
    val roleSummary: String
)

data class DemoSession(
    val userId: String,
    val username: String,
    val role: UserRole,
    val rememberSession: Boolean,
    val loginTimestampMillis: Long,
    val expiresAtMillis: Long,
    val originalUserId: String = userId,
    val isRolePreviewOverride: Boolean = false
)

sealed interface AuthState {
    data object Loading : AuthState
    data class Unauthenticated(val noticeMessage: String? = null) : AuthState
    data class Authenticated(
        val user: DemoUser,
        val session: DemoSession
    ) : AuthState
}

fun computeInitials(fullName: String, fallback: String): String {
    val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
        parts.size == 1 -> parts.first().take(2).uppercase()
        else -> fallback
    }
}
