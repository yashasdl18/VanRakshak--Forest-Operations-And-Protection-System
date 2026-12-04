package com.example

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
import com.example.app.VanRakshakApp
import com.example.core.constants.NavRoutes
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.location.DefaultMapConfiguration
import com.example.core.location.DeviceLocationResult
import com.example.core.location.LocationFailureReason
import com.example.core.location.LocationPermissionStatus
import com.example.core.location.MapRenderMode
import com.example.core.model.CapturedLocation
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.IncidentCategory
import com.example.core.model.LocationSource
import com.example.core.model.UiState
import com.example.core.model.UserRole
import com.example.core.service.MockIncidentService
import com.example.core.service.PermissionService
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.screens.map.MapViewModel
import com.example.ui.screens.map.OperationsMapData
import com.example.ui.screens.reports.CitizenReportViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VanRakshakLocationAndMapTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `coordinate validator rejects out of bounds and NaN and map config treats placeholders as missing`() {
        assertTrue(GeoCoordinateValidator.isValidCoordinates(21.48, 77.20))
        assertTrue(GeoCoordinateValidator.isValidCoordinates(-90.0, 180.0))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(null, 77.20))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(21.48, null))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(Double.NaN, 77.20))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(21.48, Double.POSITIVE_INFINITY))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(91.0, 77.20))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(-91.0, 77.20))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(21.48, 181.0))
        assertFalse(GeoCoordinateValidator.isValidCoordinates(21.48, -181.0))

        assertFalse(DefaultMapConfiguration.isValidConfiguredApiKey(null))
        assertFalse(DefaultMapConfiguration.isValidConfiguredApiKey(""))
        assertFalse(DefaultMapConfiguration.isValidConfiguredApiKey("MY_MAPS_API_KEY"))
        assertFalse(DefaultMapConfiguration.isValidConfiguredApiKey("YOUR_API_KEY"))
        assertFalse(DefaultMapConfiguration.isValidConfiguredApiKey("\${MAPS_API_KEY}"))
        assertTrue(DefaultMapConfiguration.isValidConfiguredApiKey("AIzaSyDemoValidKey1234567890"))
    }

    @Test
    fun `citizen report viewmodel handles GPS grant approximate denial timeout disabled and removal`() {
        val incidentService = MockIncidentService(simulatedDelayMillis = 0L)
        val fakeGps = FakeDeviceLocationService()
        val vm = CitizenReportViewModel(incidentService, fakeGps)

        vm.updateLocationAreaOrZone("Forest Zone B")

        // 1. GPS disabled
        fakeGps.nextResult = DeviceLocationResult.Error(
            reason = LocationFailureReason.GPS_DISABLED,
            message = "GPS off"
        )
        vm.captureCurrentGpsLocation()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(LocationFailureReason.GPS_DISABLED, vm.uiState.value.gpsErrorReason)
        assertNull(vm.uiState.value.draft.capturedLocation)
        assertEquals("Forest Zone B", vm.uiState.value.draft.locationAreaOrZone)

        // 2. Timeout
        fakeGps.nextResult = DeviceLocationResult.Error(
            reason = LocationFailureReason.TIMEOUT,
            message = "GPS timeout"
        )
        vm.captureCurrentGpsLocation()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(LocationFailureReason.TIMEOUT, vm.uiState.value.gpsErrorReason)
        assertNull(vm.uiState.value.draft.capturedLocation)

        // 3. Invalid coordinates
        fakeGps.nextResult = DeviceLocationResult.Error(
            reason = LocationFailureReason.INVALID_COORDINATES,
            message = "Invalid coordinates"
        )
        vm.captureCurrentGpsLocation()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(LocationFailureReason.INVALID_COORDINATES, vm.uiState.value.gpsErrorReason)

        // 4. Denied / Permanently Denied permission transitions
        vm.onGpsPermissionResult(LocationPermissionStatus.DENIED_CAN_RETRY, captureOnGrant = false)
        assertEquals(LocationPermissionStatus.DENIED_CAN_RETRY, vm.uiState.value.gpsPermissionStatus)
        assertEquals(LocationFailureReason.PERMISSION_DENIED, vm.uiState.value.gpsErrorReason)

        vm.onGpsPermissionResult(LocationPermissionStatus.PERMANENTLY_DENIED, captureOnGrant = false)
        assertEquals(LocationPermissionStatus.PERMANENTLY_DENIED, vm.uiState.value.gpsPermissionStatus)
        assertEquals(LocationFailureReason.PERMISSION_DENIED, vm.uiState.value.gpsErrorReason)

        // 5. Granted Approximate captures coordinates and flags approximate
        fakeGps.permissionStatus = LocationPermissionStatus.GRANTED_APPROXIMATE
        fakeGps.nextResult = DeviceLocationResult.Success(
            location = CapturedLocation(
                latitude = 21.47123,
                longitude = 77.19456,
                accuracyMeters = 350f,
                capturedAtEpochMillis = 1_764_510_000_000L,
                source = LocationSource.GPS
            ),
            isApproximateOnly = true
        )
        vm.onGpsPermissionResult(LocationPermissionStatus.GRANTED_APPROXIMATE, captureOnGrant = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isApproximateGpsOnly)
        assertEquals(21.47123, vm.uiState.value.draft.capturedLocation!!.latitude, 0.00001)

        // 6. Recapture triggers confirmation before overwriting existing coords
        fakeGps.permissionStatus = LocationPermissionStatus.GRANTED_PRECISE
        fakeGps.nextResult = DeviceLocationResult.Success(
            location = CapturedLocation(
                latitude = 21.49999,
                longitude = 77.22222,
                accuracyMeters = 6f,
                capturedAtEpochMillis = 1_764_520_000_000L,
                source = LocationSource.GPS
            ),
            isApproximateOnly = false
        )
        vm.captureCurrentGpsLocation(preferPrecise = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(vm.uiState.value.pendingCoordinateReplacement)
        assertEquals(21.47123, vm.uiState.value.draft.capturedLocation!!.latitude, 0.00001)

        // Confirm replacement
        vm.confirmPendingCoordinateReplacement()
        assertEquals(21.49999, vm.uiState.value.draft.capturedLocation!!.latitude, 0.00001)
        assertFalse(vm.uiState.value.isApproximateGpsOnly)

        // 7. Remove coordinates keeps manual entry intact
        vm.removeCapturedLocation()
        assertNull(vm.uiState.value.draft.capturedLocation)
        assertEquals("Forest Zone B", vm.uiState.value.draft.locationAreaOrZone)
    }

    @Test
    fun `map viewmodel separates mapped vs unmapped incidents enforces role visibility and handles config modes`() {
        val incidentService = ImmediateIncidentService()
        val dashboardService = ImmediateDashboardService()
        val fakeGps = FakeDeviceLocationService()

        runBlocking {
            incidentService.submitCitizenReport(
                CitizenReportSubmission(
                    reporterUserId = "USR-CIT-002",
                    reporterDisplayName = "Mohan Verma",
                    category = IncidentCategory.ENCROACHMENT,
                    title = "Mohan unmapped manual report",
                    description = "Boundary stake moved along east road.",
                    locationAreaOrZone = "Forest Zone D",
                    villageOrLocality = "",
                    landmark = "",
                    locationNotes = "",
                    incidentDateTimeLabel = "Today, 09:00 AM",
                    additionalNotes = "",
                    evidence = null,
                    clientSubmissionToken = "tok-mohan-map-1",
                    capturedLocation = null
                )
            ).getOrThrow()

            incidentService.submitCitizenReport(
                CitizenReportSubmission(
                    reporterUserId = "USR-CIT-001",
                    reporterDisplayName = "Ananya Rao",
                    category = IncidentCategory.FOREST_FIRE,
                    title = "Ananya mapped GPS report",
                    description = "Dry leaves burning near ridge.",
                    locationAreaOrZone = "Forest Zone C",
                    villageOrLocality = "",
                    landmark = "",
                    locationNotes = "",
                    incidentDateTimeLabel = "Today, 10:00 AM",
                    additionalNotes = "",
                    evidence = null,
                    clientSubmissionToken = "tok-ananya-map-1",
                    capturedLocation = CapturedLocation(
                        latitude = 21.46111,
                        longitude = 77.18111,
                        accuracyMeters = 11f,
                        capturedAtEpochMillis = 1_764_530_000_000L,
                        source = LocationSource.GPS
                    )
                )
            ).getOrThrow()
        }

        val liveVm = MapViewModel(
            dashboardService = dashboardService,
            incidentService = incidentService,
            deviceLocationService = fakeGps,
            mapConfiguration = FakeMapConfiguration(isLiveMapConfigured = true)
        )
        assertEquals(MapRenderMode.LIVE_GOOGLE_MAP, liveVm.mapRenderMode.value)
        assertFalse(liveVm.isLiveMapLoaded.value)
        liveVm.onLiveMapLoaded()
        assertTrue(liveVm.isLiveMapLoaded.value)

        liveVm.reportMapLoadError("Network tile failure")
        assertEquals(MapRenderMode.ERROR, liveVm.mapRenderMode.value)
        liveVm.retryMapDisplay()
        assertEquals(MapRenderMode.LIVE_GOOGLE_MAP, liveVm.mapRenderMode.value)

        // Collect uiState without blocking the main looper thread
        var latestState: UiState<OperationsMapData> = UiState.Loading
        val collectorJob: Job = CoroutineScope(Dispatchers.Unconfined).launch {
            liveVm.uiState.collect { latestState = it }
        }
        try {
            liveVm.setActiveIdentity(UserRole.ADMINISTRATOR, MockVanRakshakData.adminDemoUser.id)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val adminData = (latestState as UiState.Success).data
            assertTrue(adminData.mappedIncidents.any { it.title == "Ananya mapped GPS report" })
            assertTrue(adminData.unmappedIncidents.any { it.title == "Mohan unmapped manual report" })
            assertFalse(adminData.mappedIncidents.any { it.title == "Mohan unmapped manual report" })

            liveVm.setActiveIdentity(UserRole.FOREST_OFFICER, MockVanRakshakData.officerDemoUser.id)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val officerData = (latestState as UiState.Success).data
            assertFalse(officerData.unmappedIncidents.any { it.title == "Mohan unmapped manual report" })
            assertFalse(officerData.mappedIncidents.any { it.id == "VR-2026-004" })
        } finally {
            collectorJob.cancel()
        }
    }

    @Test
    fun `citizen report map picker attaches coordinates preserves form fields and asks confirmation before replace`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.CITIZEN))
        val fakeGps = FakeDeviceLocationService(
            permissionStatus = LocationPermissionStatus.GRANTED_PRECISE,
            nextResult = DeviceLocationResult.Error(
                reason = LocationFailureReason.GPS_DISABLED,
                message = "Location services disabled for test"
            )
        )
        val container = TestAppContainer(
            preferencesRepository = prefs,
            deviceLocationService = fakeGps,
            mapConfiguration = FakeMapConfiguration(isLiveMapConfigured = false)
        )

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

        // Open Citizen Report form
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("citizen_submit_report_button"))
        composeRule.onNodeWithTag("citizen_submit_report_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Fill fields BEFORE opening GPS or Map Picker
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_category_forest_fire"))
        composeRule.onNodeWithTag("report_category_forest_fire").performScrollTo().performClick()

        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_title_input"))
        composeRule.onNodeWithTag("report_title_input").performScrollTo()
            .performTextInput("Smoke near north fireline")

        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_description_input"))
        composeRule.onNodeWithTag("report_description_input").performScrollTo()
            .performTextInput("Light smoke plume visible from lookout trail this morning.")

        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_zone_chip_zone_a"))
        composeRule.onNodeWithTag("report_zone_chip_zone_a").performScrollTo().performClick()

        // Test GPS failure gracefully keeps manual entry usable
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_use_gps_button"))
        composeRule.onNodeWithTag("report_use_gps_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("report_gps_error_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_gps_error_card"))
        composeRule.onNodeWithTag("report_gps_error_card").performScrollTo().assertIsDisplayed()

        // Navigate to Map Location Picker
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_select_on_map_button"))
        composeRule.onNodeWithTag("report_select_on_map_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("map_location_picker_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Honest missing API key banner + fallback grid shown
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("map_missing_config_banner"))
        composeRule.onNodeWithTag("map_missing_config_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_fallback_grid"))
        composeRule.onNodeWithTag("picker_fallback_grid").performScrollTo().assertIsDisplayed()

        // Enter precise coordinates manually in picker & confirm
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_lat_input"))
        composeRule.onNodeWithTag("picker_lat_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("picker_lat_input").performTextInput("21.49100")
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_lon_input"))
        composeRule.onNodeWithTag("picker_lon_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("picker_lon_input").performTextInput("77.21100")
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_confirm_location_button"))
        composeRule.onNodeWithTag("picker_confirm_location_button").performScrollTo().performClick()

        // Returns to CitizenReportScreen WITHOUT auto-submitting; draft fields & coordinates preserved
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("citizen_report_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_title_input"))
        composeRule.onNodeWithTag("report_title_input").assertTextContains("Smoke near north fireline")

        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_captured_coordinates_summary"))
        composeRule.onNodeWithTag("report_captured_coordinates_summary").performScrollTo()
        composeRule.onNodeWithText("21.49100, 77.21100", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Selected on Map", substring = true).assertIsDisplayed()

        // Re-open Map Location Picker when coordinates already exist -> asks confirmation before replace
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_select_on_map_button"))
        composeRule.onNodeWithTag("report_select_on_map_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("map_location_picker_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_lat_input"))
        composeRule.onNodeWithTag("picker_lat_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("picker_lat_input").performTextInput("21.50200")
        composeRule.onNodeWithTag("map_picker_list")
            .performScrollToNode(hasTestTag("picker_confirm_location_button"))
        composeRule.onNodeWithTag("picker_confirm_location_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_replace_map_coords_button").assertIsDisplayed().performClick()

        // Verify updated coordinates and submit review flow
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("citizen_report_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_captured_coordinates_summary"))
        composeRule.onNodeWithTag("report_captured_coordinates_summary").performScrollTo()
        composeRule.onNodeWithText("21.50200, 77.21100", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("report_form_list")
            .performScrollToNode(hasTestTag("report_review_button"))
        composeRule.onNodeWithTag("report_review_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_review_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("report_review_list")
            .performScrollToNode(hasText("21.50200, 77.21100", substring = true))
        composeRule.onNodeWithTag("report_review_list")
            .performScrollToNode(hasTestTag("review_confirm_submit_button"))
        composeRule.onNodeWithTag("review_confirm_submit_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("report_success_screen").fetchSemanticsNodes().isNotEmpty()
        }
        val persistedReport = container.incidentService.let { svc ->
            runBlocking { svc.getCitizenReports(MockVanRakshakData.citizenDemoUser.id).getOrThrow() }
                .firstOrNull { it.title == "Smoke near north fireline" }
        }
        assertNotNull(persistedReport)
        assertTrue(persistedReport!!.hasValidCoordinates)
        assertEquals(LocationSource.MAP_SELECTION, persistedReport.locationSource)
        assertEquals(21.50200, persistedReport.latitude!!, 0.00001)
    }

    @Test
    fun `operations map renders missing key fallback marker card unmapped reports and blocks citizens`() {
        val prefs = FakePreferencesRepository(authenticatedPrefs(UserRole.FOREST_OFFICER))
        val container = TestAppContainer(
            preferencesRepository = prefs,
            deviceLocationService = FakeDeviceLocationService(),
            mapConfiguration = FakeMapConfiguration(isLiveMapConfigured = false)
        )
        // Seed one officer-visible unmapped report (manual text only, no GPS)
        runBlocking {
            container.incidentService.submitCitizenReport(
                CitizenReportSubmission(
                    reporterUserId = MockVanRakshakData.officerDemoUser.id,
                    reporterDisplayName = MockVanRakshakData.officerDemoUser.fullName,
                    category = IncidentCategory.OTHER,
                    title = "Patrol track fallen branch (manual only)",
                    description = "Fallen sal branch blocking east trail bend.",
                    locationAreaOrZone = "Forest Zone A",
                    villageOrLocality = "",
                    landmark = "",
                    locationNotes = "",
                    incidentDateTimeLabel = "Today, 07:30 AM",
                    additionalNotes = "",
                    evidence = null,
                    clientSubmissionToken = "tok-officer-unmapped-1",
                    capturedLocation = null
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

        // Navigate to Operations Map as Forest Officer
        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_missing_config_banner"))
        composeRule.onNodeWithTag("map_missing_config_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_fallback_canvas"))
        composeRule.onNodeWithTag("map_fallback_canvas").performScrollTo().assertIsDisplayed()

        // User location request captures position and shows user marker
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_my_location_button"))
        composeRule.onNodeWithTag("map_my_location_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_fallback_canvas"))
        composeRule.onNodeWithTag("map_fallback_canvas").performScrollTo()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithTag("map_user_location_marker").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("map_user_location_marker").assertIsDisplayed()

        // Select incident marker and inspect detail card
        composeRule.onNodeWithTag("map_marker_VR-2026-003").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_selected_incident_card"))
        composeRule.onNodeWithTag("map_selected_incident_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("DEMO DATA", substring = true).assertIsDisplayed()

        // Reports without GPS coordinates appear separately (manual-only report)
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_unmapped_reports_section"))
        composeRule.onNodeWithTag("map_unmapped_reports_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasText("Patrol track fallen branch (manual only)", substring = true))
        composeRule.onNodeWithText("Patrol track fallen branch (manual only)", substring = true)
            .assertIsDisplayed()

        // Empty filter state
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_search_field"))
        composeRule.onNodeWithTag("map_search_field").performScrollTo()
            .performTextInput("NON_EXISTENT_ZONE_999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_content_list")
            .performScrollToNode(hasTestTag("map_empty_state"))
        composeRule.onNodeWithTag("map_empty_state").performScrollTo().assertIsDisplayed()

        // Citizen attempting Operations Map or Officer attempting Map Location Picker gets Access Denied
        assertFalse(PermissionService.canAccessRoute(UserRole.CITIZEN, NavRoutes.MAP))
        assertFalse(PermissionService.canAccessRoute(UserRole.FOREST_OFFICER, NavRoutes.MAP_LOCATION_PICKER))
        composeRule.runOnUiThread { navRef.navigate(NavRoutes.MAP_LOCATION_PICKER) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()
    }
}
