package com.example

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.app.VanRakshakApp
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.CitizenReportDraft
import com.example.core.model.CitizenReportFormLimits
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Permission
import com.example.core.model.SessionState
import com.example.core.model.UserRole
import com.example.core.service.LocalIncidentRepository
import com.example.core.service.MockAuthService
import com.example.core.service.MockIncidentService
import com.example.core.service.PermissionService
import com.example.core.util.CitizenReportValidator
import com.example.ui.screens.reports.CitizenReportViewModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakCitizenReportingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `citizen report permissions block officer and administrator roles`() {
        assertTrue(PermissionService.canCreateCitizenReport(UserRole.CITIZEN))
        assertTrue(PermissionService.canViewOwnReports(UserRole.CITIZEN))
        assertTrue(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.citizenReport()))
        assertTrue(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.REPORT_REVIEW))
        assertTrue(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.MY_REPORTS))

        assertFalse(PermissionService.canCreateCitizenReport(UserRole.FOREST_OFFICER))
        assertFalse(PermissionService.canViewOwnReports(UserRole.FOREST_OFFICER))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.citizenReport()))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.REPORT_REVIEW))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.MY_REPORTS))

        assertFalse(PermissionService.canCreateCitizenReport(UserRole.ADMINISTRATOR))
        assertFalse(PermissionService.canViewOwnReports(UserRole.ADMINISTRATOR))
        assertFalse(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.citizenReport()))
        assertFalse(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.REPORT_REVIEW))
        assertFalse(PermissionService.canAccessRoute(UserRole.ADMINISTRATOR, NavRoutes.MY_REPORTS))
        assertFalse(PermissionService.hasPermission(UserRole.FOREST_OFFICER, Permission.CREATE_CITIZEN_REPORT))
        assertFalse(PermissionService.hasPermission(UserRole.ADMINISTRATOR, Permission.CREATE_CITIZEN_REPORT))
    }

    @Test
    fun `report validator rejects empty whitespace and oversized inputs and accepts valid draft`() {
        val emptyErrors = CitizenReportValidator.validate(CitizenReportDraft())
        assertFalse(emptyErrors.isValid)
        assertNotNull(emptyErrors.categoryError)
        assertNotNull(emptyErrors.titleError)
        assertNotNull(emptyErrors.descriptionError)
        assertNotNull(emptyErrors.locationAreaError)
        assertNotNull(emptyErrors.dateTimeError)

        val whitespaceErrors = CitizenReportValidator.validate(
            CitizenReportDraft(
                selectedCategory = IncidentCategory.FOREST_FIRE,
                title = "     ",
                description = "               ",
                locationAreaOrZone = "   ",
                incidentDateTimeLabel = "   "
            )
        )
        assertFalse(whitespaceErrors.isValid)
        assertNotNull(whitespaceErrors.titleError)
        assertNotNull(whitespaceErrors.descriptionError)
        assertNotNull(whitespaceErrors.locationAreaError)
        assertNotNull(whitespaceErrors.dateTimeError)

        val oversizedErrors = CitizenReportValidator.validate(
            CitizenReportDraft(
                selectedCategory = IncidentCategory.OTHER,
                title = "A".repeat(CitizenReportFormLimits.TITLE_MAX_LENGTH + 1),
                description = "B".repeat(CitizenReportFormLimits.DESCRIPTION_MAX_LENGTH + 1),
                locationAreaOrZone = "Forest Zone A",
                landmark = "L".repeat(CitizenReportFormLimits.LANDMARK_MAX_LENGTH + 1),
                additionalNotes = "N".repeat(CitizenReportFormLimits.ADDITIONAL_NOTES_MAX_LENGTH + 1),
                incidentDateTimeLabel = "Today, 10:00 AM"
            )
        )
        assertFalse(oversizedErrors.isValid)
        assertNotNull(oversizedErrors.titleError)
        assertNotNull(oversizedErrors.descriptionError)
        assertNotNull(oversizedErrors.landmarkError)
        assertNotNull(oversizedErrors.additionalNotesError)

        val validErrors = CitizenReportValidator.validate(
            CitizenReportDraft(
                selectedCategory = IncidentCategory.ILLEGAL_LOGGING,
                title = "Unauthorized teak cutting near trail",
                description = "Observed fresh tree stumps and stacked logs off the northern patrol path.",
                locationAreaOrZone = "Forest Zone A",
                villageOrLocality = "Chandpur",
                landmark = "North Culvert #2",
                incidentDateTimeLabel = "Today, 09:30 AM"
            )
        )
        assertTrue(validErrors.isValid)
    }

    @Test
    fun `citizen report viewmodel enforces role check prevents duplicates and attaches valid image`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = MockIncidentService(simulatedDelayMillis = 0L)
        val auth = MockAuthService(simulatedDelayMillis = 0L)
        val vm = CitizenReportViewModel(service, FakeDeviceLocationService())

        // Officer cannot submit through citizen submission workflow
        val officerSession = runBlocking {
            auth.quickDemoLogin(UserRole.FOREST_OFFICER, rememberSession = false)
        }
        val officerAuth = SessionState.Authenticated(
            user = MockVanRakshakData.officerDemoUser,
            originalUser = MockVanRakshakData.officerDemoUser,
            session = officerSession
        )
        vm.selectCategory(IncidentCategory.FOREST_FIRE)
        vm.updateTitle("Smoke plume on ridge")
        vm.updateDescription("Thick grey smoke spotted above dry grassland section.")
        vm.updateLocationAreaOrZone("Forest Zone C")
        vm.updateDateTimeLabel("Today, 11:15 AM")
        var officerSubmitted = false
        vm.submitConfirmedReport(officerAuth) { officerSubmitted = true }
        assertFalse(officerSubmitted)
        assertNotNull(vm.uiState.value.submitError)

        // Attach cancelled/null URI safely
        vm.attachPickedEvidence(context, null)
        assertNull(vm.uiState.value.evidenceError)

        // Attach unsupported non-image file safely
        val textFile = File(context.cacheDir, "invalid.txt").apply {
            writeText("not an image")
        }
        vm.attachPickedEvidence(context, Uri.fromFile(textFile))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.evidenceError != null || vm.uiState.value.draft.evidence != null
        }
        assertNotNull(vm.uiState.value.evidenceError)
        assertNull(vm.uiState.value.draft.evidence)

        // Valid PNG file attachment & removal
        val bmp = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888)
        val imgFile = File(context.cacheDir, "sample_evidence.png")
        ByteArrayOutputStream().use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            imgFile.writeBytes(out.toByteArray())
        }
        vm.attachPickedEvidence(context, Uri.fromFile(imgFile))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.uiState.value.draft.evidence != null
        }
        assertEquals("sample_evidence.png", vm.uiState.value.draft.evidence?.displayName)
        vm.removeEvidence()
        assertNull(vm.uiState.value.draft.evidence)

        // Duplicate submission prevention with same token
        val token = UUID.randomUUID().toString()
        val submission = CitizenReportSubmission(
            reporterUserId = MockVanRakshakData.citizenDemoUser.id,
            reporterDisplayName = MockVanRakshakData.citizenDemoUser.fullName,
            category = IncidentCategory.POACHING_SUSPICION,
            title = "Wire snare spotted near pond",
            description = "Found metallic snare wires tied along animal drinking trail.",
            locationAreaOrZone = "Forest Zone B",
            villageOrLocality = "Karanji",
            landmark = "Waterhole #2",
            locationNotes = "200m south of bamboo grove",
            incidentDateTimeLabel = "Today, 07:45 AM",
            additionalNotes = "Reported safely from distance",
            evidence = null,
            clientSubmissionToken = token
        )
        val first = runBlocking { service.submitCitizenReport(submission).getOrThrow() }
        val duplicate = runBlocking { service.submitCitizenReport(submission).getOrThrow() }
        assertEquals(first.id, duplicate.id)
        assertEquals(IncidentStatus.SUBMITTED, first.status)
        assertEquals("Citizen (Demo)", first.reporterType)
        assertEquals(MockVanRakshakData.citizenDemoUser.id, first.reporterUserId)
    }

    @Test
    fun `local incident repository persists citizen reports across restart and ignores malformed json`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalIncidentRepository(context)
        val token = UUID.randomUUID().toString()
        val created = repo1.submitCitizenReport(
            CitizenReportSubmission(
                reporterUserId = "USR-CIT-001",
                reporterDisplayName = "Ananya Rao",
                category = IncidentCategory.ENCROACHMENT,
                title = "Fresh boundary fence poles",
                description = "Wooden poles installed inside buffer boundary line near pillar 19.",
                locationAreaOrZone = "Forest Zone D",
                villageOrLocality = "Sevagram",
                landmark = "Boundary Pillar 19",
                locationNotes = "East trail",
                incidentDateTimeLabel = "Today, 09:00 AM",
                additionalNotes = "",
                evidence = null,
                clientSubmissionToken = token
            )
        ).getOrThrow()

        // Simulate app restart with fresh repository instance
        val repo2 = LocalIncidentRepository(context)
        val allAfterRestart = repo2.getIncidents().getOrThrow()
        val persisted = allAfterRestart.firstOrNull { it.id == created.id }
        assertNotNull(persisted)
        assertEquals("Fresh boundary fence poles", persisted?.title)
        assertEquals(IncidentStatus.SUBMITTED, persisted?.status)
        assertEquals("USR-CIT-001", persisted?.reporterUserId)
        assertEquals(1, persisted?.timeline?.size)

        // Base mock incidents remain intact and never overwritten
        MockVanRakshakData.incidents.forEach { base ->
            assertTrue(allAfterRestart.any { it.id == base.id && it.title == base.title })
        }

        // Malformed JSON resilience
        val parsed = LocalIncidentRepository.parseIncidentsJson("[{\"id\":\"\"}, \"corrupt\", {invalid}]")
        assertTrue(parsed.isEmpty())
    }

    @Test
    fun `end to end citizen reporting flow validates edits preserves data submits and updates my reports`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.CITIZEN))
        val container = TestAppContainer(prefs)
        composeRule.setContent {
            VanRakshakApp(
                container = container,
                startDestination = NavRoutes.HOME
            )
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("citizen_dashboard_hero").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify citizen dashboard summary stats & entry points
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("citizen_dashboard_section"))
        composeRule.onNodeWithTag("citizen_stat_submitted").assertTextContains("3", substring = true)
        composeRule.onNodeWithTag("citizen_submit_report_button").performScrollTo()
        composeRule.onNodeWithTag("citizen_submit_report_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("citizen_report_screen").assertIsDisplayed()

        // Empty form validation rejects submission
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_review_button"))
        composeRule.onNodeWithTag("report_review_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_category_error"))
        composeRule.onNodeWithTag("report_category_error").performScrollTo()
        composeRule.onNodeWithTag("report_category_error").assertIsDisplayed()

        // Verify every incident category can be selected
        IncidentCategory.entries.forEach { category ->
            val tag = "report_category_${category.name.lowercase()}"
            composeRule.onNodeWithTag("report_form_list").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).performScrollTo()
            composeRule.onNodeWithTag(tag).performClick()
        }
        // Select Forest Fire
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_category_forest_fire"))
        composeRule.onNodeWithTag("report_category_forest_fire").performScrollTo()
        composeRule.onNodeWithTag("report_category_forest_fire").performClick()

        // Fill form fields
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_title_input"))
        composeRule.onNodeWithTag("report_title_input").performScrollTo()
        composeRule.onNodeWithTag("report_title_input").performTextInput("Dry brush smoke near ridge")
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_description_input"))
        composeRule.onNodeWithTag("report_description_input").performScrollTo()
        composeRule.onNodeWithTag("report_description_input")
            .performTextInput("Observed light grey smoke rising near dry grass sector this morning.")
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_zone_chip_zone_c"))
        composeRule.onNodeWithTag("report_zone_chip_zone_c").performScrollTo()
        composeRule.onNodeWithTag("report_zone_chip_zone_c").performClick()
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_landmark_input"))
        composeRule.onNodeWithTag("report_landmark_input").performScrollTo()
        composeRule.onNodeWithTag("report_landmark_input").performTextInput("South Watchtower")
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_placeholder_evidence_button"))
        composeRule.onNodeWithTag("report_placeholder_evidence_button").performScrollTo()
        composeRule.onNodeWithTag("report_placeholder_evidence_button").performClick()

        // Proceed to Review
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_review_button"))
        composeRule.onNodeWithTag("report_review_button").performScrollTo()
        composeRule.onNodeWithTag("report_review_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_review_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Dry brush smoke near ridge").assertIsDisplayed()

        // Click Edit Report -> verifies entered values preserved
        composeRule.onNodeWithTag("report_review_list")
            .performScrollToNode(hasTestTag("review_edit_report_button"))
        composeRule.onNodeWithTag("review_edit_report_button").performScrollTo()
        composeRule.onNodeWithTag("review_edit_report_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("citizen_report_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_title_input"))
        composeRule.onNodeWithTag("report_title_input").performScrollTo()
        composeRule.onNodeWithTag("report_title_input").assertTextContains("Dry brush smoke near ridge")

        // Return to Review and Confirm Submission
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_review_button"))
        composeRule.onNodeWithTag("report_review_button").performScrollTo()
        composeRule.onNodeWithTag("report_review_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_review_list")
            .performScrollToNode(hasTestTag("review_confirm_submit_button"))
        composeRule.onNodeWithTag("review_confirm_submit_button").performScrollTo()
        composeRule.onNodeWithTag("review_confirm_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("report_success_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("submission_success_incident_id").assertIsDisplayed()
        composeRule.onNodeWithTag("submission_success_incident_id").assertTextContains("VR-2026-C", substring = true)

        // Open Report Details from Success screen
        composeRule.onNodeWithTag("report_success_list")
            .performScrollToNode(hasTestTag("success_view_detail_button"))
        composeRule.onNodeWithTag("success_view_detail_button").performScrollTo()
        composeRule.onNodeWithTag("success_view_detail_button").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("citizen_report_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dry brush smoke near ridge").assertIsDisplayed()
        composeRule.onNodeWithTag("citizen_report_detail_list")
            .performScrollToNode(hasText("Report Submitted (Local Demo)"))
        composeRule.onAllNodesWithText("Report Submitted (Local Demo)").fetchSemanticsNodes().let {
            assertTrue(it.isNotEmpty())
        }
        composeRule.onNodeWithTag("citizen_report_detail_back_button").performClick()
        composeRule.waitForIdle()

        // Navigate to My Reports and test search + filters + isolation
        composeRule.onNodeWithTag("nav_incidents").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_reports_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("my_reports_list")
            .performScrollToNode(hasText("Dry brush smoke near ridge"))
        composeRule.onNodeWithText("Dry brush smoke near ridge").assertIsDisplayed()
        // Officer internal incident must NOT be shown in My Reports
        assertEquals(0, composeRule.onAllNodesWithText("Suspected illegal logging").fetchSemanticsNodes().size)

        // Search and filter
        composeRule.onNodeWithTag("my_reports_list")
            .performScrollToNode(hasTestTag("my_reports_search_field"))
        composeRule.onNodeWithTag("my_reports_search_field").performTextInput("Dry brush")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_reports_list")
            .performScrollToNode(hasText("Dry brush smoke near ridge"))
        composeRule.onNodeWithText("Dry brush smoke near ridge").assertIsDisplayed()

        composeRule.onNodeWithTag("my_reports_list")
            .performScrollToNode(hasTestTag("my_reports_search_field"))
        composeRule.onNodeWithTag("my_reports_search_field").performTextClearance()
        composeRule.onNodeWithTag("my_reports_search_field").performTextInput("NO_MATCH_999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_reports_list")
            .performScrollToNode(hasTestTag("my_reports_empty_state"))
        composeRule.onNodeWithTag("my_reports_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("my_reports_clear_filters_button").performClick()
        composeRule.waitForIdle()

        // Dashboard stats reflect new report (3 -> 4)
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("citizen_stat_submitted"))
        composeRule.onNodeWithTag("citizen_stat_submitted").assertTextContains("4", substring = true)
    }

    @Test
    fun `officer and citizen privacy checks block unauthorized report access in UI`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.FOREST_OFFICER))
        val container = TestAppContainer(prefs)
        // Seed another citizen's private report
        val otherCitizenReport = runBlocking {
            container.incidentService.submitCitizenReport(
                CitizenReportSubmission(
                    reporterUserId = "USR-CIT-002",
                    reporterDisplayName = "Mohan Verma",
                    category = IncidentCategory.WILDLIFE_CONFLICT,
                    title = "Mohan private sighting",
                    description = "Leopard tracks seen near village well.",
                    locationAreaOrZone = "Forest Zone B",
                    villageOrLocality = "Mohanpur",
                    landmark = "Well #1",
                    locationNotes = "",
                    incidentDateTimeLabel = "Today, 06:00 AM",
                    additionalNotes = "",
                    evidence = null,
                    clientSubmissionToken = "token-mohan-1"
                )
            ).getOrThrow()
        }

        lateinit var navRef: androidx.navigation.NavHostController
        composeRule.setContent {
            val navController = rememberNavController()
            navRef = navController
            VanRakshakApp(
                container = container,
                startDestination = NavRoutes.HOME,
                navController = navController
            )
        }
        composeRule.waitForIdle()

        // Officer attempting citizen submission route gets Access Denied
        composeRule.runOnUiThread { navRef.navigate(NavRoutes.citizenReport()) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()

        // Switch to Citizen USR-CIT-001 (Ananya) and attempt opening USR-CIT-002's private report
        composeRule.onNodeWithTag("access_denied_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("role_option_citizen"))
        composeRule.onNodeWithTag("role_option_citizen").performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { navRef.navigate(NavRoutes.citizenReportDetail(otherCitizenReport.id)) }
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("access_denied_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()
        assertNotEquals(otherCitizenReport.reporterUserId, MockVanRakshakData.citizenDemoUser.id)
    }
}
