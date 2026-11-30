package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import com.example.app.VanRakshakApp
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.Permission
import com.example.core.model.SessionState
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.MockAuthService
import com.example.core.service.PermissionService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakAuthAndPermissionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mock auth service authenticates all three demo accounts and rejects invalid ones`() = runTest {
        val auth = MockAuthService()

        val citizen = auth.login("citizen", "Citizen@123", rememberSession = true).getOrThrow()
        assertEquals(UserRole.CITIZEN, citizen.activeRole)
        assertEquals("USR-CIT-001", citizen.userId)

        val officer = auth.login("officer", "Officer@123", rememberSession = true).getOrThrow()
        assertEquals(UserRole.FOREST_OFFICER, officer.activeRole)
        assertEquals("USR-OFF-001", officer.userId)

        val admin = auth.login("admin", "Admin@123", rememberSession = false).getOrThrow()
        assertEquals(UserRole.ADMINISTRATOR, admin.activeRole)
        assertEquals("USR-ADM-001", admin.userId)

        assertTrue(auth.login("", "Citizen@123", true).isFailure)
        assertTrue(auth.login("citizen", "", true).isFailure)
        assertTrue(auth.login("citizen", "WrongPass", true).isFailure)
        assertTrue(auth.login("unknown", "Admin@123", true).isFailure)
    }

    @Test
    fun `session resolver handles expired sessions and unknown corrupted user IDs safely`() {
        val auth = MockAuthService()
        val now = 1_700_000_000_000L

        val expiredPrefs = UserPreferences(
            onboardingCompleted = true,
            persistedUserId = "USR-CIT-001",
            persistedActiveRole = UserRole.CITIZEN,
            persistedOriginalUserId = "USR-CIT-001",
            persistedIssuedAtMillis = now - 50_000L,
            persistedExpiresAtMillis = now - 1_000L
        )
        val expiredState = auth.resolveSessionState(expiredPrefs, nowMillis = now)
        assertTrue(expiredState is SessionState.Expired)
        assertEquals("citizen", (expiredState as SessionState.Expired).lastUsername)

        val corruptedPrefs = UserPreferences(
            onboardingCompleted = true,
            persistedUserId = "INVALID_CORRUPTED_USER",
            persistedActiveRole = UserRole.ADMINISTRATOR,
            persistedOriginalUserId = "INVALID_CORRUPTED_USER"
        )
        assertEquals(SessionState.Unauthenticated, auth.resolveSessionState(corruptedPrefs, now))
    }

    @Test
    fun `permission service enforces role boundaries and incident visibility`() {
        // Citizen boundaries
        assertTrue(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.HOME))
        assertTrue(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.INCIDENTS))
        assertFalse(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.MAP))
        assertFalse(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.TASKS))
        assertFalse(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.ADMIN_USERS))
        assertFalse(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.SETTINGS))

        // Officer boundaries
        assertTrue(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.MAP))
        assertTrue(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.TASKS))
        assertTrue(PermissionService.hasPermission(UserRole.FOREST_OFFICER, Permission.UPDATE_TASK_STATUS_MOCK))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.ADMIN_OPERATIONS))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.ADMIN_USERS))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.SETTINGS))

        // Admin boundaries
        assertTrue(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.ADMIN_OPERATIONS))
        assertTrue(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.ADMIN_USERS))
        assertTrue(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.ADMIN_ANALYTICS))
        assertTrue(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.SETTINGS))
        assertFalse(PermissionService.hasPermission(UserRole.ADMINISTRATOR, Permission.UPDATE_TASK_STATUS_MOCK))

        // Citizen only sees own + public incidents (not internal beat/survey incidents)
        val citizenVisible = PermissionService.visibleIncidentsFor(
            incidents = MockVanRakshakData.incidents,
            role = UserRole.CITIZEN,
            userId = "USR-CIT-001"
        )
        assertTrue(citizenVisible.any { it.id == "VR-2026-002" })
        assertTrue(citizenVisible.any { it.id == "VR-2026-008" }) // own submitted report
        assertFalse(citizenVisible.any { it.id == "VR-2026-001" }) // internal patrol log
        assertFalse(citizenVisible.any { it.id == "VR-2026-004" }) // internal survey record
    }

    @Test
    fun `unauthenticated user attempting protected route is gated to login screen`() {
        val prefs = FakePreferencesRepository(UserPreferences(onboardingCompleted = true))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("dashboard_screen").fetchSemanticsNodes().size)
    }

    @Test
    fun `login form validates empty inputs shows invalid credentials error and allows demo autofill login`() {
        val prefs = FakePreferencesRepository(UserPreferences(onboardingCompleted = true))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.LOGIN
            )
        }
        composeRule.waitForIdle()

        // Empty submission validation
        composeRule.onNodeWithTag("login_submit_button").performScrollTo()
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_username_field").performScrollTo()
        composeRule.onNodeWithTag("login_username_error", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_field").performScrollTo()
        composeRule.onNodeWithTag("login_password_error", useUnmergedTree = true).assertIsDisplayed()

        // Invalid credentials error
        composeRule.onNodeWithTag("login_username_field").performScrollTo()
        composeRule.onNodeWithTag("login_username_field").performTextInput("citizen")
        composeRule.onNodeWithTag("login_password_field").performScrollTo()
        composeRule.onNodeWithTag("login_password_field").performTextInput("WrongPass")
        composeRule.onNodeWithTag("login_password_visibility_toggle").performClick()
        composeRule.onNodeWithTag("login_submit_button").performScrollTo()
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("login_error_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("login_error_banner").performScrollTo()
        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()

        // Demo Access Autofill for Admin -> Login
        composeRule.onNodeWithTag("login_list")
            .performScrollToNode(hasTestTag("demo_autofill_administrator"))
        composeRule.onNodeWithTag("demo_autofill_administrator").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_submit_button").performScrollTo()
        composeRule.onNodeWithTag("login_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("admin_dashboard_section").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_dashboard_section").assertIsDisplayed()
        assertEquals(UserRole.ADMINISTRATOR, prefs.current.persistedActiveRole)
    }

    @Test
    fun `citizen unauthorized route navigation renders access denied screen and returns safely`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.CITIZEN))
        lateinit var navRef: androidx.navigation.NavHostController
        composeRule.setContent {
            val navController = rememberNavController()
            navRef = navController
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME,
                navController = navController
            )
        }
        composeRule.waitForIdle()

        // Verify Citizen dynamic nav excludes officer/admin routes
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_incidents").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_profile").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("nav_map").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tasks").fetchSemanticsNodes().size)

        // Attempt direct navigation to Administrator-only route
        composeRule.runOnUiThread {
            navRef.navigate(NavRoutes.ADMIN_USERS)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("access_denied_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("citizen_dashboard_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("citizen_dashboard_section"))
        composeRule.onNodeWithTag("citizen_dashboard_section").assertIsDisplayed()
    }

    @Test
    fun `profile display name edit stays isolated per user and restores original demo values`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.CITIZEN))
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
            .performScrollToNode(hasTestTag("profile_display_name_input"))
        composeRule.onNodeWithTag("profile_display_name_input").performTextClearance()
        composeRule.onNodeWithTag("profile_display_name_input").performTextInput("Ananya R. Custom")
        composeRule.onNodeWithTag("profile_save_name_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Ananya R. Custom", prefs.current.customDisplayNames["USR-CIT-001"])
        assertNull(prefs.current.customDisplayNames["USR-OFF-001"])

        // Switch role to Forest Officer -> verify Officer name is unaffected
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("role_option_forest_officer"))
        composeRule.onNodeWithTag("role_option_forest_officer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_full_name"))
        composeRule.onNodeWithTag("profile_full_name").assertTextEquals("Raghavendra Kumar")

        // Restore original Citizen user & reset profile
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("restore_original_user_button"))
        composeRule.onNodeWithTag("restore_original_user_button").performScrollTo()
        composeRule.onNodeWithTag("restore_original_user_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_reset_button"))
        composeRule.onNodeWithTag("profile_reset_button").performScrollTo()
        composeRule.onNodeWithTag("profile_reset_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_reset_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_name_feedback").assertIsDisplayed()
        assertFalse(prefs.current.customDisplayNames.containsKey("USR-CIT-001"))
    }

    @Test
    fun `session expiration simulation and logout return to login without clearing preferences`() {
        val prefs = FakePreferencesRepository(
            authenticatedPrefs(UserRole.FOREST_OFFICER).copy(
                readNotificationIds = setOf("NOTIF-001")
            )
        )
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()

        // Simulate Session Expiration
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("simulate_session_expired_button"))
        composeRule.onNodeWithTag("simulate_session_expired_button").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("session_expired_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("session_expired_banner").assertIsDisplayed()

        // Quick Enter again -> Log out with confirmation
        composeRule.onNodeWithTag("login_list")
            .performScrollToNode(hasTestTag("demo_quick_enter_citizen"))
        composeRule.onNodeWithTag("demo_quick_enter_citizen").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("citizen_dashboard_hero").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("citizen_dashboard_section"))
        composeRule.onNodeWithTag("citizen_dashboard_section").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("logout_button"))
        composeRule.onNodeWithTag("logout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_logout_button").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("login_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        assertNull(prefs.current.persistedUserId)
        // Non-session preferences preserved across logout
        assertTrue(prefs.current.onboardingCompleted)
        assertTrue(prefs.current.readNotificationIds.contains("NOTIF-001"))
    }
}
