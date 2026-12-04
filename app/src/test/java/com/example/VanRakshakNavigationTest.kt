package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.app.AppContainer
import com.example.app.VanRakshakApp
import com.example.core.constants.AppConstants
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.location.DeviceLocationResult
import com.example.core.location.DeviceLocationService
import com.example.core.location.LocationPermissionStatus
import com.example.core.location.MapConfiguration
import com.example.core.model.ActivityItem
import com.example.core.model.AuthSession
import com.example.core.model.CapturedLocation
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.LocationSource
import com.example.core.model.MapZone
import com.example.core.model.TaskStatus
import com.example.core.model.ThemeMode
import com.example.core.model.TimelineEntry
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.AuthService
import com.example.core.service.DashboardService
import com.example.core.service.IncidentService
import com.example.core.service.MockAuthService
import com.example.core.service.PreferencesRepository
import com.example.core.service.TaskService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(onboardingCompleted = true)
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferencesFlow: Flow<UserPreferences> = state

    val current: UserPreferences get() = state.value

    override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> {
        state.value = state.value.copy(onboardingCompleted = completed)
        return Result.success(Unit)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode): Result<Unit> {
        state.value = state.value.copy(themeMode = themeMode)
        return Result.success(Unit)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean): Result<Unit> {
        state.value = state.value.copy(notificationsEnabled = enabled)
        return Result.success(Unit)
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        state.value = state.value.copy(
            readNotificationIds = state.value.readNotificationIds + notificationId
        )
        return Result.success(Unit)
    }

    override suspend fun markAllNotificationsRead(notificationIds: Collection<String>): Result<Unit> {
        state.value = state.value.copy(
            readNotificationIds = state.value.readNotificationIds + notificationIds
        )
        return Result.success(Unit)
    }

    override suspend fun saveSession(session: AuthSession?): Result<Unit> {
        if (session == null || !session.rememberSession) {
            return clearSessionOnly()
        }
        state.value = state.value.copy(
            persistedUserId = session.userId,
            persistedActiveRole = session.activeRole,
            persistedOriginalUserId = session.originalUserId,
            persistedRememberSession = session.rememberSession,
            persistedIssuedAtMillis = session.issuedAtEpochMillis,
            persistedExpiresAtMillis = session.expiresAtEpochMillis
        )
        return Result.success(Unit)
    }

    override suspend fun clearSessionOnly(): Result<Unit> {
        state.value = state.value.copy(
            persistedUserId = null,
            persistedActiveRole = null,
            persistedOriginalUserId = null,
            persistedIssuedAtMillis = 0L,
            persistedExpiresAtMillis = 0L
        )
        return Result.success(Unit)
    }

    override suspend fun setCustomDisplayName(userId: String, displayName: String): Result<Unit> {
        state.value = state.value.copy(
            customDisplayNames = state.value.customDisplayNames + (userId to displayName.trim())
        )
        return Result.success(Unit)
    }

    override suspend fun resetCustomDisplayName(userId: String): Result<Unit> {
        state.value = state.value.copy(
            customDisplayNames = state.value.customDisplayNames - userId
        )
        return Result.success(Unit)
    }

    override suspend fun resetDemoPreferences(): Result<Unit> {
        state.value = UserPreferences(onboardingCompleted = false)
        return Result.success(Unit)
    }

    override fun clearStorageWarning() {
        state.value = state.value.copy(storageErrorMessage = null)
    }
}

class ImmediateIncidentService : IncidentService {
    private val delegate = com.example.core.service.MockIncidentService(simulatedDelayMillis = 0L)
    override val incidentsFlow = delegate.incidentsFlow

    override suspend fun getIncidents(): Result<List<Incident>> =
        Result.success(delegate.getIncidents().getOrDefault(MockVanRakshakData.incidents))

    override suspend fun getIncidentById(id: String): Result<Incident?> =
        delegate.getIncidentById(id)

    override suspend fun submitCitizenReport(
        submission: com.example.core.model.CitizenReportSubmission
    ): Result<Incident> = delegate.submitCitizenReport(submission)

    override suspend fun getCitizenReports(userId: String): Result<List<Incident>> =
        delegate.getCitizenReports(userId)
}

class ImmediateTaskService : TaskService {
    private val tasks = MockVanRakshakData.tasks.toMutableList()

    override suspend fun getTasks(): Result<List<FieldTask>> =
        Result.success(tasks.toList())

    override suspend fun getTaskById(id: String): Result<FieldTask?> =
        Result.success(tasks.firstOrNull { it.id == id })

    override suspend fun updateTaskStatus(taskId: String, newStatus: TaskStatus): Result<FieldTask> {
        val idx = tasks.indexOfFirst { it.id == taskId }
        val current = tasks[idx]
        val updated = current.copy(
            status = newStatus,
            timeline = current.timeline + TimelineEntry(
                id = "TT-TEST",
                title = "Status Updated (Demo): ${newStatus.label}",
                description = "Test mock update",
                timestampLabel = "Just now",
                actorLabel = "Raghavendra Kumar (Demo)"
            )
        )
        tasks[idx] = updated
        return Result.success(updated)
    }
}

class ImmediateDashboardService : DashboardService {
    override suspend fun getStats(): Result<DashboardStats> =
        Result.success(MockVanRakshakData.dashboardStats)

    override suspend fun getRecentActivity(): Result<List<ActivityItem>> =
        Result.success(MockVanRakshakData.activities)

    override suspend fun getMapZones(): Result<List<MapZone>> =
        Result.success(MockVanRakshakData.mapZones)

    override suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>> =
        Result.success(MockVanRakshakData.demoOfficers)

    override suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>> =
        Result.success(MockVanRakshakData.demoPendingApprovals)
}

class FakeDeviceLocationService(
    var permissionStatus: LocationPermissionStatus = LocationPermissionStatus.GRANTED_PRECISE,
    var locationServicesEnabled: Boolean = true,
    var nextResult: DeviceLocationResult = DeviceLocationResult.Success(
        location = CapturedLocation(
            latitude = 21.48500,
            longitude = 77.20500,
            accuracyMeters = 8.5f,
            capturedAtEpochMillis = 1_764_500_000_000L,
            source = LocationSource.GPS
        ),
        isApproximateOnly = false
    )
) : DeviceLocationService {
    override fun checkPermissionStatus(): LocationPermissionStatus = permissionStatus
    override fun isLocationServicesEnabled(): Boolean = locationServicesEnabled
    override suspend fun captureCurrentLocation(
        preferPrecise: Boolean,
        timeoutMillis: Long
    ): DeviceLocationResult = nextResult
}

class FakeMapConfiguration(
    override val isLiveMapConfigured: Boolean = false,
    override val statusSummary: String = "MAPS_API_KEY not configured (test fallback active)."
) : MapConfiguration

class TestAppContainer(
    override val preferencesRepository: PreferencesRepository,
    override val authService: AuthService = MockAuthService(simulatedDelayMillis = 0L),
    override val deviceLocationService: DeviceLocationService = FakeDeviceLocationService(),
    override val mapConfiguration: MapConfiguration = FakeMapConfiguration()
) : AppContainer {
    override val incidentService: IncidentService = ImmediateIncidentService()
    override val taskService: TaskService = ImmediateTaskService()
    override val dashboardService: DashboardService = ImmediateDashboardService()
}

fun authenticatedPrefs(
    role: UserRole = UserRole.FOREST_OFFICER,
    onboardingCompleted: Boolean = true
): UserPreferences {
    val user = when (role) {
        UserRole.CITIZEN -> MockVanRakshakData.citizenDemoUser
        UserRole.FOREST_OFFICER -> MockVanRakshakData.officerDemoUser
        UserRole.ADMINISTRATOR -> MockVanRakshakData.adminDemoUser
    }
    val now = System.currentTimeMillis()
    return UserPreferences(
        onboardingCompleted = onboardingCompleted,
        persistedUserId = user.id,
        persistedActiveRole = user.role,
        persistedOriginalUserId = user.id,
        persistedRememberSession = true,
        persistedIssuedAtMillis = now,
        persistedExpiresAtMillis = now + AppConstants.SESSION_DURATION_MILLIS
    )
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding skip transitions to login screen and persists completion`() {
        val prefs = FakePreferencesRepository(UserPreferences(onboardingCompleted = false))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.ONBOARDING
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        assertTrue(prefs.current.onboardingCompleted)
    }

    @Test
    fun `officer navigation switches across 5 destinations updates mock task and switches role`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.FOREST_OFFICER))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        // Notifications
        composeRule.onNodeWithTag("dashboard_notifications_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notifications_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mark_all_read_button").performClick()
        composeRule.waitForIdle()
        assertTrue(prefs.current.readNotificationIds.contains("NOTIF-001"))
        composeRule.onNodeWithTag("notifications_back_button").performClick()
        composeRule.waitForIdle()

        // Incidents + search + empty state + clear filters
        composeRule.onNodeWithTag("nav_incidents").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incidents_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("incidents_search_field").performTextInput("NO_SUCH_MATCH")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incidents_list")
            .performScrollToNode(hasTestTag("incidents_empty_state"))
        composeRule.onNodeWithTag("incidents_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("incidents_list")
            .performScrollToNode(hasTestTag("incidents_clear_filters_button"))
        composeRule.onNodeWithTag("incidents_clear_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incidents_list")
            .performScrollToNode(hasTestTag("incident_card_VR-2026-003"))
        composeRule.onNodeWithTag("incident_card_VR-2026-003").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incident_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("incident_detail_back_button").performClick()
        composeRule.waitForIdle()

        // Map
        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()
        composeRule.onAllNodesWithText("OPERATIONS MAP").onFirst().assertIsDisplayed()

        // Tasks + Task Detail + Mock Status Update
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasks_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tasks_list")
            .performScrollToNode(hasTestTag("task_card_TASK-001"))
        composeRule.onNodeWithTag("task_card_TASK-001").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("task_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("task_detail_list")
            .performScrollToNode(hasTestTag("task_status_option_in_progress"))
        composeRule.onNodeWithTag("task_status_option_in_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("task_status_feedback").assertIsDisplayed()
        composeRule.onNodeWithTag("task_detail_back_button").performClick()
        composeRule.waitForIdle()

        // Profile + Role switch + Theme switch
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("role_option_citizen"))
        composeRule.onNodeWithTag("role_option_citizen").performClick()
        composeRule.waitForIdle()
        assertEquals(UserRole.CITIZEN, prefs.current.persistedActiveRole)

        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("theme_mode_dark"))
        composeRule.onNodeWithTag("theme_mode_dark").performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, prefs.current.themeMode)
    }

    @Test
    fun `reset onboarding clears flag and returns to onboarding`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.FOREST_OFFICER))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("reset_onboarding_button"))
        composeRule.onNodeWithTag("reset_onboarding_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_reset_onboarding_button").performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("onboarding_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        assertFalse(prefs.current.onboardingCompleted)
    }
}
