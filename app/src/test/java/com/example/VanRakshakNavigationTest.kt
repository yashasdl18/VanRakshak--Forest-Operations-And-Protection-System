package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.app.AppContainer
import com.example.app.VanRakshakApp
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.ActivityItem
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.DemoRole
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.MapZone
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.service.DashboardService
import com.example.core.service.IncidentService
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

private class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(onboardingCompleted = true)
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferencesFlow: Flow<UserPreferences> = state

    val current: UserPreferences get() = state.value

    override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> {
        state.value = state.value.copy(onboardingCompleted = completed)
        return Result.success(Unit)
    }

    override suspend fun setDemoRole(role: DemoRole): Result<Unit> {
        state.value = state.value.copy(demoRole = role)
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

    override suspend fun resetDemoPreferences(): Result<Unit> {
        state.value = UserPreferences(onboardingCompleted = false)
        return Result.success(Unit)
    }

    override fun clearStorageWarning() {
        state.value = state.value.copy(storageErrorMessage = null)
    }
}

private class ImmediateIncidentService : IncidentService {
    override suspend fun getIncidents(): Result<List<Incident>> =
        Result.success(MockVanRakshakData.incidents)

    override suspend fun getIncidentById(id: String): Result<Incident?> =
        Result.success(MockVanRakshakData.incidents.firstOrNull { it.id == id })
}

private class ImmediateTaskService : TaskService {
    override suspend fun getTasks(): Result<List<FieldTask>> =
        Result.success(MockVanRakshakData.tasks)

    override suspend fun getTaskById(id: String): Result<FieldTask?> =
        Result.success(MockVanRakshakData.tasks.firstOrNull { it.id == id })
}

private class ImmediateDashboardService : DashboardService {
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

private class TestAppContainer(
    override val preferencesRepository: PreferencesRepository
) : AppContainer {
    override val incidentService: IncidentService = ImmediateIncidentService()
    override val taskService: TaskService = ImmediateTaskService()
    override val dashboardService: DashboardService = ImmediateDashboardService()
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding skip transitions to dashboard and persists completion`() {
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

        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        assertTrue(prefs.current.onboardingCompleted)
    }

    @Test
    fun `bottom navigation switches across all 5 destinations and opens details`() {
        val prefs = FakePreferencesRepository(UserPreferences(onboardingCompleted = true))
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
        composeRule.onAllNodesWithText("MAP PREVIEW").onFirst().assertIsDisplayed()

        // Tasks + Task Detail
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasks_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tasks_list")
            .performScrollToNode(hasTestTag("task_card_TASK-001"))
        composeRule.onNodeWithTag("task_card_TASK-001").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("task_detail_screen").assertIsDisplayed()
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
        assertEquals(DemoRole.CITIZEN, prefs.current.demoRole)

        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("theme_mode_dark"))
        composeRule.onNodeWithTag("theme_mode_dark").performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, prefs.current.themeMode)
    }

    @Test
    fun `reset onboarding clears flag and returns to onboarding`() {
        val prefs = FakePreferencesRepository(UserPreferences(onboardingCompleted = true))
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
