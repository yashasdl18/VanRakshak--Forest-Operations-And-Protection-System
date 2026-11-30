package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.app.VanRakshakApp
import com.example.core.constants.NavRoutes
import com.example.core.model.DemoSession
import com.example.core.model.Permission
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.DataStorePreferencesRepository
import com.example.core.service.DemoAuthDirectory
import com.example.core.service.LoginOutcome
import com.example.core.service.MockAuthService
import com.example.core.service.PermissionService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakAuthAndRbacTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mock auth validates empty, unknown, invalid password, and all 3 demo credentials`() = runBlocking {
        val auth = MockAuthService(simulatedDelayMillis = 0L)

        val empty = auth.login("", "", rememberSession = true, customDisplayNames = emptyMap())
        assertTrue(empty is LoginOutcome.ValidationError)
        assertNotNull((empty as LoginOutcome.ValidationError).usernameError)
        assertNotNull(empty.passwordError)

        val unknown = auth.login("unknown", "Citizen@123", rememberSession = true, customDisplayNames = emptyMap())
        assertTrue(unknown is LoginOutcome.ValidationError)
        assertNotNull((unknown as LoginOutcome.ValidationError).formError)

        val badPass = auth.login("citizen", "WrongPass", rememberSession = true, customDisplayNames = emptyMap())
        assertTrue(badPass is LoginOutcome.ValidationError)
        assertNotNull((badPass as LoginOutcome.ValidationError).formError)

        val citizenOk = auth.login("citizen", "Citizen@123", rememberSession = false, customDisplayNames = emptyMap())
        assertTrue(citizenOk is LoginOutcome.Success)
        assertEquals(UserRole.CITIZEN, (citizenOk as LoginOutcome.Success).user.role)
        assertFalse(citizenOk.session.rememberSession)

        val officerOk = auth.login("officer@vanrakshak.demo", "Officer@123", rememberSession = true, customDisplayNames = emptyMap())
        assertTrue(officerOk is LoginOutcome.Success)
        assertEquals(UserRole.FOREST_OFFICER, (officerOk as LoginOutcome.Success).user.role)

        val adminOk = auth.login("admin", "Admin@123", rememberSession = true, customDisplayNames = emptyMap())
        assertTrue(adminOk is LoginOutcome.Success)
        assertEquals(UserRole.ADMINISTRATOR, (adminOk as LoginOutcome.Success).user.role)
    }

    @Test
    fun `mock auth expires old sessions and restores original user after role preview`() {
        val auth = MockAuthService(simulatedDelayMillis = 0L)
        val now = 2_000_000L
        val validSession = DemoSession(
            userId = "USR-CIT-001",
            username = "citizen",
            role = UserRole.CITIZEN,
            rememberSession = true,
            loginTimestampMillis = 1_000_000L,
            expiresAtMillis = now + 50_000L
        )
        assertFalse(auth.isSessionExpired(validSession, now))
        assertNotNull(auth.resolveUserFromSession(validSession, emptyMap(), now))

        val expired = validSession.copy(expiresAtMillis = now - 1L)
        assertTrue(auth.isSessionExpired(expired, now))
        assertNull(auth.resolveUserFromSession(expired, emptyMap(), now))

        val (switchedUser, switchedSession) = auth.createDemoSessionForRole(
            targetRole = UserRole.ADMINISTRATOR,
            currentSession = validSession,
            customDisplayNames = emptyMap()
        )
        assertEquals(UserRole.ADMINISTRATOR, switchedUser.role)
        assertTrue(switchedSession.isRolePreviewOverride)
        assertEquals("USR-CIT-001", switchedSession.originalUserId)

        val restored = auth.restoreOriginalAccount(switchedSession, emptyMap())
        assertNotNull(restored)
        assertEquals(UserRole.CITIZEN, restored!!.first.role)
        assertFalse(restored.second.isRolePreviewOverride)
    }

    @Test
    fun `session encoder omits passwords and decoder recovers safely from corrupted json`() {
        val session = activeSessionFor(UserRole.FOREST_OFFICER)
        val json = DataStorePreferencesRepository.encodeSession(session)
        assertFalse(json.contains("Officer@123"))
        assertFalse(json.contains("password", ignoreCase = true))

        val decoded = DataStorePreferencesRepository.decodeSessionSafely(json)
        assertEquals(session, decoded)

        assertNull(DataStorePreferencesRepository.decodeSessionSafely("{corrupt-json"))
        assertNull(DataStorePreferencesRepository.decodeSessionSafely("{\"userId\":\"USR-1\"}"))
    }

    @Test
    fun `permission service strictly separates citizen officer and admin routes`() {
        val citizen = DemoAuthDirectory.findByRole(UserRole.CITIZEN).user
        val officer = DemoAuthDirectory.findByRole(UserRole.FOREST_OFFICER).user
        val admin = DemoAuthDirectory.findByRole(UserRole.ADMINISTRATOR).user

        assertFalse(PermissionService.canAccessRoute(citizen, NavRoutes.MAP))
        assertFalse(PermissionService.canAccessRoute(citizen, NavRoutes.TASKS))
        assertFalse(PermissionService.canAccessRoute(citizen, NavRoutes.USER_MANAGEMENT))
        assertFalse(PermissionService.canAccessRoute(citizen, NavRoutes.SETTINGS))
        assertFalse(PermissionService.hasPermission(citizen, Permission.VIEW_INCIDENT_INTERNAL_DETAILS))

        assertTrue(PermissionService.canAccessRoute(officer, NavRoutes.MAP))
        assertTrue(PermissionService.canAccessRoute(officer, NavRoutes.TASKS))
        assertTrue(PermissionService.canAccessRoute(officer, NavRoutes.OPERATIONS_OVERVIEW))
        assertFalse(PermissionService.canAccessRoute(officer, NavRoutes.USER_MANAGEMENT))
        assertFalse(PermissionService.canAccessRoute(officer, NavRoutes.ANALYTICS))
        assertFalse(PermissionService.canAccessRoute(officer, NavRoutes.SETTINGS))

        assertTrue(PermissionService.canAccessRoute(admin, NavRoutes.USER_MANAGEMENT))
        assertTrue(PermissionService.canAccessRoute(admin, NavRoutes.ANALYTICS))
        assertTrue(PermissionService.canAccessRoute(admin, NavRoutes.SETTINGS))
        assertTrue(PermissionService.canAccessRoute(admin, NavRoutes.OPERATIONS_OVERVIEW))
    }

    @Test
    fun `login form validates, toggles password, and signs in with demo access`() {
        val prefs = FakePreferencesRepository(UserPreferences(isLoaded = true, onboardingCompleted = true))
        composeRule.setContent {
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.LOGIN
            )
        }
        composeRule.waitForIdle()

        // Empty submission shows field errors
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_username_error").assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_error").assertIsDisplayed()

        // Invalid password shows error banner
        composeRule.onNodeWithTag("login_scroll_list")
            .performScrollToNode(hasTestTag("demo_fill_citizen"))
        composeRule.onNodeWithTag("demo_fill_citizen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_password_toggle").performClick()
        composeRule.onNodeWithTag("login_password_input").performTextReplacement("Wrong@999")
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()

        // Quick Enter enters Citizen Dashboard
        composeRule.onNodeWithTag("login_scroll_list")
            .performScrollToNode(hasTestTag("demo_quick_enter_citizen"))
        composeRule.onNodeWithTag("demo_quick_enter_citizen").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("citizen_dashboard_sections").assertIsDisplayed()
        assertEquals(UserRole.CITIZEN, prefs.current.persistedSession?.role)
    }

    @Test
    fun `citizen navigation hides officer tabs and blocks restricted routes with access denied`() {
        val prefs = FakePreferencesRepository(
            UserPreferences(
                isLoaded = true,
                onboardingCompleted = true,
                persistedSession = activeSessionFor(UserRole.CITIZEN)
            )
        )
        lateinit var controller: NavHostController
        composeRule.setContent {
            controller = rememberNavController()
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME,
                navController = controller
            )
        }
        composeRule.waitForIdle()

        // Citizen nav has My Reports & Alerts, not Map/Tasks/Users
        composeRule.onNodeWithTag("nav_incidents").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_notifications").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("nav_map").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("nav_users").fetchSemanticsNodes().isEmpty())

        // Citizen My Reports only includes Citizen's own submissions (e.g., VR-2026-002), not VR-2026-003
        composeRule.onNodeWithTag("nav_incidents").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incident_card_VR-2026-002").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("incident_card_VR-2026-003").fetchSemanticsNodes().isEmpty())

        // Detail view for Citizen's own report hides internal officer controls
        composeRule.onNodeWithTag("incident_card_VR-2026-002").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("incident_detail_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("incident_update_status_button").fetchSemanticsNodes().isEmpty())

        // Attempt to open Admin route directly shows Access Denied and recovers safely
        composeRule.runOnUiThread {
            controller.navigate(NavRoutes.USER_MANAGEMENT)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("access_denied_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `admin role accesses user management, analytics, and settings while officer is denied admin routes`() {
        val prefs = FakePreferencesRepository(
            UserPreferences(
                isLoaded = true,
                onboardingCompleted = true,
                persistedSession = activeSessionFor(UserRole.ADMINISTRATOR)
            )
        )
        lateinit var controller: NavHostController
        composeRule.setContent {
            controller = rememberNavController()
            VanRakshakApp(
                container = TestAppContainer(prefs),
                startDestination = NavRoutes.HOME,
                navController = controller
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_dashboard_sections").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_users").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_management_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_user_card_USR-CIT-001").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_user_card_USR-FO-002").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_user_card_USR-ADM-003").assertIsDisplayed()

        // Switch via Profile to Officer, then confirm Admin route is blocked
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("role_option_forest_officer"))
        composeRule.onNodeWithTag("role_option_forest_officer").performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            controller.navigate(NavRoutes.ANALYTICS)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()
    }

    @Test
    fun `profile edits display name, simulates expiry, and logs out with confirmation`() {
        val prefs = FakePreferencesRepository(
            UserPreferences(
                isLoaded = true,
                onboardingCompleted = true,
                persistedSession = activeSessionFor(UserRole.CITIZEN)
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

        // Edit display name isolated to Citizen userId
        composeRule.onNodeWithTag("edit_display_name_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("display_name_input").performTextReplacement("Ananya Green")
        composeRule.onNodeWithTag("save_display_name_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ananya Green").assertIsDisplayed()
        assertEquals("Ananya Green", prefs.current.customDisplayNames["USR-CIT-001"])

        // Simulate Session Expiry returns to Login screen with notice banner
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("simulate_session_expiry_button"))
        composeRule.onNodeWithTag("simulate_session_expiry_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()

        // Quick enter back in and test Logout confirmation dialog
        composeRule.onNodeWithTag("login_scroll_list")
            .performScrollToNode(hasTestTag("demo_quick_enter_officer"))
        composeRule.onNodeWithTag("demo_quick_enter_officer").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_logout_button"))
        composeRule.onNodeWithTag("profile_logout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_logout_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        assertNull(prefs.current.persistedSession)
    }
}
