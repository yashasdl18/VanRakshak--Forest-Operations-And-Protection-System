package com.example.core.constants

object AppConstants {
    const val APP_NAME = "VanRakshak"
    const val APP_TAGLINE = "Protecting Forests. Empowering Guardians."
    const val APP_DESCRIPTION = "Forest Operations & Protection Management System"
    const val APP_VERSION = "v1.1.0-phase2"
    const val DEMO_DATA_LABEL = "Demo data — not live department records."
    const val DEMO_AUTH_DISCLAIMER =
        "DEMO MODE: Demonstration authentication only. Not government authentication or production security."
    const val DEMO_ROLE_SWITCH_LABEL = "DEMO ROLE SWITCHING"
    const val MAP_PREVIEW_BANNER_TITLE = "MAP PREVIEW"
    const val MAP_PREVIEW_DISCLAIMER =
        "Sample locations only. Live map and GPS integration planned for a future phase."
    const val SESSION_DURATION_MILLIS = 12 * 60 * 60 * 1000L // 12h simulated demo session
}

object NavRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val HOME = "home"
    const val INCIDENTS = "incidents"
    const val MAP = "map"
    const val TASKS = "tasks"
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val ADMIN_OPERATIONS = "admin_operations"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_ANALYTICS = "admin_analytics"
    const val ACCESS_DENIED = "access_denied"

    const val ARG_INCIDENT_ID = "incidentId"
    const val INCIDENT_DETAIL = "incident_detail/{$ARG_INCIDENT_ID}"

    const val ARG_TASK_ID = "taskId"
    const val TASK_DETAIL = "task_detail/{$ARG_TASK_ID}"

    const val ARG_CATEGORY = "category"
    const val REPORT_PLACEHOLDER = "report_placeholder?$ARG_CATEGORY={$ARG_CATEGORY}"

    fun incidentDetail(incidentId: String): String = "incident_detail/$incidentId"
    fun taskDetail(taskId: String): String = "task_detail/$taskId"
    fun reportPlaceholder(category: String? = null): String =
        if (category.isNullOrBlank()) "report_placeholder"
        else "report_placeholder?$ARG_CATEGORY=$category"
}
