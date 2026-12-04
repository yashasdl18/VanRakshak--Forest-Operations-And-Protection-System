package com.example.core.constants

object AppConstants {
    const val APP_NAME = "VanRakshak"
    const val APP_TAGLINE = "Protecting Forests. Empowering Guardians."
    const val APP_DESCRIPTION = "Forest Operations & Protection Management System"
    const val APP_VERSION = "v1.3.0-phase4"
    const val DEMO_DATA_LABEL = "Demo data — not live department records."
    const val DEMO_LOCAL_SUBMISSION_LABEL =
        "DEMO DATA / LOCAL DEMO SUBMISSION — Stored locally on this device only. No government or live server transmission."
    const val DEMO_GPS_PRIVACY_LABEL =
        "Location is captured only when you explicitly request GPS or map pin selection. No background tracking or server upload."
    const val DEMO_GPS_PLACEHOLDER_LABEL =
        "No GPS coordinates attached — manual location description recorded."
    const val DEMO_AUTH_DISCLAIMER =
        "DEMO MODE: Demonstration authentication only. Not government authentication or production security."
    const val DEMO_ROLE_SWITCH_LABEL = "DEMO ROLE SWITCHING"
    const val MAP_PREVIEW_BANNER_TITLE = "OPERATIONS MAP"
    const val MAP_PREVIEW_DISCLAIMER =
        "Demo incident markers are clearly labeled DEMO DATA. Real citizen submissions only show coordinates when captured by the user."
    const val SESSION_DURATION_MILLIS = 12 * 60 * 60 * 1000L // 12h simulated demo session
}

object NavRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val HOME = "home"
    const val INCIDENTS = "incidents"
    const val MY_REPORTS = "my_reports"
    const val MAP = "map"
    const val MAP_LOCATION_PICKER = "map_location_picker"
    const val TASKS = "tasks"
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val ADMIN_OPERATIONS = "admin_operations"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_ANALYTICS = "admin_analytics"
    const val ACCESS_DENIED = "access_denied"
    const val REPORT_REVIEW = "report_review"

    const val ARG_INCIDENT_ID = "incidentId"
    const val INCIDENT_DETAIL = "incident_detail/{$ARG_INCIDENT_ID}"
    const val CITIZEN_REPORT_DETAIL = "citizen_report_detail/{$ARG_INCIDENT_ID}"
    const val REPORT_SUCCESS = "report_success/{$ARG_INCIDENT_ID}"

    const val ARG_TASK_ID = "taskId"
    const val TASK_DETAIL = "task_detail/{$ARG_TASK_ID}"

    const val ARG_CATEGORY = "category"
    const val CITIZEN_REPORT = "citizen_report?$ARG_CATEGORY={$ARG_CATEGORY}"
    const val REPORT_PLACEHOLDER = "report_placeholder?$ARG_CATEGORY={$ARG_CATEGORY}"

    fun incidentDetail(incidentId: String): String = "incident_detail/$incidentId"
    fun citizenReportDetail(incidentId: String): String = "citizen_report_detail/$incidentId"
    fun reportSuccess(incidentId: String): String = "report_success/$incidentId"
    fun taskDetail(taskId: String): String = "task_detail/$taskId"
    fun citizenReport(category: String? = null): String =
        if (category.isNullOrBlank()) "citizen_report"
        else "citizen_report?$ARG_CATEGORY=$category"
    fun reportPlaceholder(category: String? = null): String =
        if (category.isNullOrBlank()) "report_placeholder"
        else "report_placeholder?$ARG_CATEGORY=$category"
}
