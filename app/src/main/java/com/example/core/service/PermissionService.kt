package com.example.core.service

import com.example.core.constants.NavRoutes
import com.example.core.model.Permission
import com.example.core.model.UserRole

object PermissionService {

    private val rolePermissions: Map<UserRole, Set<Permission>> = mapOf(
        UserRole.CITIZEN to setOf(
            Permission.VIEW_CITIZEN_DASHBOARD,
            Permission.SUBMIT_INCIDENT_REPORT_PREVIEW,
            Permission.CREATE_CITIZEN_REPORT,
            Permission.VIEW_OWN_REPORTS,
            Permission.VIEW_PUBLIC_INCIDENTS,
            Permission.VIEW_INCIDENT_DETAILS,
            Permission.VIEW_NOTIFICATIONS,
            Permission.EDIT_OWN_PROFILE
        ),
        UserRole.FOREST_OFFICER to setOf(
            Permission.VIEW_OFFICER_DASHBOARD,
            Permission.VIEW_ASSIGNED_INCIDENTS,
            Permission.VIEW_INCIDENT_DETAILS,
            Permission.VIEW_FIELD_TASKS,
            Permission.UPDATE_TASK_STATUS_MOCK,
            Permission.VIEW_OPERATIONS_MAP,
            Permission.VIEW_INSPECTION_INTERFACES,
            Permission.VIEW_NOTIFICATIONS,
            Permission.EDIT_OWN_PROFILE
        ),
        UserRole.ADMINISTRATOR to setOf(
            Permission.VIEW_ADMIN_DASHBOARD,
            Permission.VIEW_ALL_INCIDENTS,
            Permission.VIEW_INCIDENT_DETAILS,
            Permission.VIEW_OPERATIONS_MAP,
            Permission.VIEW_FIELD_TASKS,
            Permission.VIEW_OPERATIONS_OVERVIEW,
            Permission.VIEW_USER_MANAGEMENT,
            Permission.VIEW_ANALYTICS_PLACEHOLDER,
            Permission.ACCESS_SYSTEM_SETTINGS,
            Permission.MANAGE_DEMO_SETTINGS,
            Permission.VIEW_NOTIFICATIONS,
            Permission.EDIT_OWN_PROFILE
        )
    )

    fun permissionsFor(role: UserRole): Set<Permission> =
        rolePermissions[role].orEmpty()

    fun hasPermission(role: UserRole?, permission: Permission): Boolean {
        if (role == null) return false
        return rolePermissions[role]?.contains(permission) == true
    }

    fun hasAnyPermission(role: UserRole?, vararg permissions: Permission): Boolean {
        if (role == null) return false
        val granted = rolePermissions[role].orEmpty()
        return permissions.any { granted.contains(it) }
    }

    fun canCreateCitizenReport(role: UserRole?): Boolean =
        hasPermission(role, Permission.CREATE_CITIZEN_REPORT)

    fun canViewOwnReports(role: UserRole?): Boolean =
        hasPermission(role, Permission.VIEW_OWN_REPORTS)

    fun canAccessRoute(role: UserRole?, route: String?): Boolean {
        if (route == null) return false
        // Public routes
        if (route == NavRoutes.SPLASH ||
            route == NavRoutes.ONBOARDING ||
            route == NavRoutes.LOGIN ||
            route == NavRoutes.ACCESS_DENIED
        ) {
            return true
        }
        if (role == null) return false

        return when {
            route == NavRoutes.HOME -> hasAnyPermission(
                role,
                Permission.VIEW_CITIZEN_DASHBOARD,
                Permission.VIEW_OFFICER_DASHBOARD,
                Permission.VIEW_ADMIN_DASHBOARD
            )

            route == NavRoutes.INCIDENTS -> hasAnyPermission(
                role,
                Permission.VIEW_OWN_REPORTS,
                Permission.VIEW_PUBLIC_INCIDENTS,
                Permission.VIEW_ASSIGNED_INCIDENTS,
                Permission.VIEW_ALL_INCIDENTS
            )

            route == NavRoutes.MY_REPORTS ->
                canViewOwnReports(role)

            route.startsWith("citizen_report_detail/") ->
                canViewOwnReports(role) && hasPermission(role, Permission.VIEW_INCIDENT_DETAILS)

            route.startsWith("incident_detail/") ->
                hasPermission(role, Permission.VIEW_INCIDENT_DETAILS)

            route.startsWith("citizen_report") ||
                route == NavRoutes.REPORT_REVIEW ||
                route == NavRoutes.MAP_LOCATION_PICKER ||
                route.startsWith("report_success/") ||
                route.startsWith("report_placeholder") ->
                canCreateCitizenReport(role)

            route == NavRoutes.MAP ->
                hasPermission(role, Permission.VIEW_OPERATIONS_MAP)

            route == NavRoutes.TASKS ->
                hasPermission(role, Permission.VIEW_FIELD_TASKS)

            route.startsWith("task_detail/") ->
                hasPermission(role, Permission.VIEW_FIELD_TASKS)

            route == NavRoutes.NOTIFICATIONS ->
                hasPermission(role, Permission.VIEW_NOTIFICATIONS)

            route == NavRoutes.PROFILE ->
                hasPermission(role, Permission.EDIT_OWN_PROFILE)

            route == NavRoutes.SETTINGS ->
                hasPermission(role, Permission.ACCESS_SYSTEM_SETTINGS)

            route == NavRoutes.ADMIN_OPERATIONS ->
                hasPermission(role, Permission.VIEW_OPERATIONS_OVERVIEW)

            route == NavRoutes.ADMIN_USERS ->
                hasPermission(role, Permission.VIEW_USER_MANAGEMENT)

            route == NavRoutes.ADMIN_ANALYTICS ->
                hasPermission(role, Permission.VIEW_ANALYTICS_PLACEHOLDER)

            else -> false
        }
    }

    fun requiredRoleDescriptionForRoute(route: String): String = when {
        route.startsWith("citizen_report") ||
            route == NavRoutes.REPORT_REVIEW ||
            route == NavRoutes.MAP_LOCATION_PICKER ||
            route.startsWith("report_success/") ||
            route.startsWith("report_placeholder") ||
            route == NavRoutes.MY_REPORTS ->
            "Citizen (Demo)"
        route == NavRoutes.MAP || route == NavRoutes.TASKS || route.startsWith("task_detail/") ->
            "Forest Officer or Administrator"
        route == NavRoutes.ADMIN_OPERATIONS ||
            route == NavRoutes.ADMIN_USERS ||
            route == NavRoutes.ADMIN_ANALYTICS ||
            route == NavRoutes.SETTINGS ->
            "Administrator"
        else -> "Authenticated Demo User"
    }

    fun ownCitizenReportsFor(
        incidents: List<com.example.core.model.Incident>,
        role: UserRole?,
        userId: String
    ): List<com.example.core.model.Incident> {
        if (!canViewOwnReports(role) || userId.isBlank()) return emptyList()
        return incidents
            .filter { it.reporterUserId == userId }
            .sortedByDescending { it.reportedEpochMillis }
    }

    fun canViewIncidentDetails(
        incident: com.example.core.model.Incident,
        role: UserRole?,
        userId: String
    ): Boolean {
        if (role == null || !hasPermission(role, Permission.VIEW_INCIDENT_DETAILS)) return false
        return when {
            hasPermission(role, Permission.VIEW_ALL_INCIDENTS) -> true
            hasPermission(role, Permission.VIEW_ASSIGNED_INCIDENTS) ->
                incident.assignedOfficer.contains("Raghavendra Kumar", ignoreCase = true) ||
                    incident.reporterUserId == userId ||
                    incident.isPublicVisible
            hasAnyPermission(role, Permission.VIEW_OWN_REPORTS, Permission.VIEW_PUBLIC_INCIDENTS) ->
                incident.reporterUserId == userId || incident.isPublicVisible
            else -> false
        }
    }

    fun visibleIncidentsFor(
        incidents: List<com.example.core.model.Incident>,
        role: UserRole?,
        userId: String
    ): List<com.example.core.model.Incident> = when {
        hasPermission(role, Permission.VIEW_ALL_INCIDENTS) -> incidents
        hasPermission(role, Permission.VIEW_ASSIGNED_INCIDENTS) -> incidents.filter {
            it.assignedOfficer.contains("Raghavendra Kumar", ignoreCase = true) ||
                it.reporterUserId == userId ||
                it.isPublicVisible
        }
        hasAnyPermission(role, Permission.VIEW_OWN_REPORTS, Permission.VIEW_PUBLIC_INCIDENTS) ->
            incidents.filter { incident ->
                incident.reporterUserId == userId || incident.isPublicVisible
            }
        else -> emptyList()
    }

    fun visibleNotificationsFor(
        notifications: List<com.example.core.model.AppNotification>,
        role: UserRole?
    ): List<com.example.core.model.AppNotification> {
        if (role == null || !hasPermission(role, Permission.VIEW_NOTIFICATIONS)) return emptyList()
        return notifications.filter { it.targetRoles.contains(role) }
    }
}
