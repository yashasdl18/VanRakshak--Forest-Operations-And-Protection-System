package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.CapturedLocation
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.LocationSource
import com.example.core.service.CitizenReportStorage
import com.example.core.service.CitizenReportStorageSnapshot
import com.example.core.service.LocalIncidentRepository
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeCitizenReportStorage(
    initialSnapshot: CitizenReportStorageSnapshot = CitizenReportStorageSnapshot()
) : CitizenReportStorage {
    private val state = MutableStateFlow(initialSnapshot)
    var failNextWrite: Boolean = false
    var failNextRead: Boolean = false
    var simulatedWriteDelayMs: Long = 0L

    override val snapshotFlow: Flow<CitizenReportStorageSnapshot> = state

    override suspend fun readSnapshot(): CitizenReportStorageSnapshot {
        if (failNextRead) {
            failNextRead = false
            throw IOException("Simulated DataStore read failure")
        }
        return state.value
    }

    override suspend fun writeSnapshot(incidents: List<Incident>, nextSequence: Int) {
        if (simulatedWriteDelayMs > 0L) delay(simulatedWriteDelayMs)
        if (failNextWrite) {
            failNextWrite = false
            throw IOException("Simulated DataStore write failure")
        }
        state.value = CitizenReportStorageSnapshot(incidents = incidents, nextSequence = nextSequence)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalIncidentRepositoryTest {

    private fun sampleSubmission(
        title: String = "Smoke near boundary ridge",
        token: String = UUID.randomUUID().toString(),
        userId: String = "USR-CIT-001"
    ) = CitizenReportSubmission(
        reporterUserId = userId,
        reporterDisplayName = "Ananya Rao",
        category = IncidentCategory.FOREST_FIRE,
        title = title,
        description = "Observed dense grey smoke rising from dry grass sector.",
        locationAreaOrZone = "Forest Zone C",
        villageOrLocality = "Chandpur",
        landmark = "South Watchtower",
        locationNotes = "200m south of trail",
        incidentDateTimeLabel = "Today, 10:00 AM",
        additionalNotes = "",
        evidence = null,
        clientSubmissionToken = token
    )

    @Test
    fun `successful submission persists report and keeps existing mock incidents intact`() = runTest {
        val storage = FakeCitizenReportStorage()
        val repo = LocalIncidentRepository(storage)

        val result = repo.submitCitizenReport(sampleSubmission(title = "Confirmed fireline hazard"))
        assertTrue(result.isSuccess)
        val created = result.getOrThrow()

        val persisted = storage.readSnapshot().incidents
        assertEquals(1, persisted.size)
        assertEquals(created.id, persisted.first().id)

        val flowIncidents = repo.incidentsFlow.first()
        assertTrue(flowIncidents.any { it.id == created.id })
        MockVanRakshakData.incidents.forEach { mock ->
            assertTrue(flowIncidents.any { it.id == mock.id && it.title == mock.title })
        }
    }

    @Test
    fun `failed DataStore write returns failure and never exposes unsaved report in incidentsFlow`() = runTest {
        val storage = FakeCitizenReportStorage()
        val repo = LocalIncidentRepository(storage)

        // First persist one valid report
        val first = repo.submitCitizenReport(sampleSubmission(title = "Saved baseline report")).getOrThrow()

        // Fail the next write
        storage.failNextWrite = true
        val tokenFailed = UUID.randomUUID().toString()
        val failedResult = repo.submitCitizenReport(
            sampleSubmission(title = "Unsaved ghost report", token = tokenFailed)
        )
        assertTrue(failedResult.isFailure)

        // Unsaved report must NOT appear in incidentsFlow or getIncidents()
        val flowItems = repo.incidentsFlow.first()
        assertFalse(flowItems.any { it.title == "Unsaved ghost report" })
        assertFalse(repo.getIncidents().getOrThrow().any { it.title == "Unsaved ghost report" })
        // Existing persisted report must remain intact
        assertTrue(flowItems.any { it.id == first.id })

        // Retrying with same token after storage recovers succeeds and persists cleanly
        val retryResult = repo.submitCitizenReport(
            sampleSubmission(title = "Unsaved ghost report", token = tokenFailed)
        )
        assertTrue(retryResult.isSuccess)
        assertTrue(repo.incidentsFlow.first().any { it.id == retryResult.getOrThrow().id })
    }

    @Test
    fun `failed read does not overwrite previously persisted reports`() = runTest {
        val storage = FakeCitizenReportStorage()
        val repo = LocalIncidentRepository(storage)
        val first = repo.submitCitizenReport(sampleSubmission(title = "Existing report 1")).getOrThrow()

        storage.failNextRead = true
        val failed = repo.submitCitizenReport(sampleSubmission(title = "Blocked during read error"))
        assertTrue(failed.isFailure)
        assertEquals(1, storage.readSnapshot().incidents.size)
        assertEquals(first.id, storage.readSnapshot().incidents.first().id)
    }

    @Test
    fun `retrying with same token after success does not create duplicate report`() = runTest {
        val storage = FakeCitizenReportStorage()
        val repo = LocalIncidentRepository(storage)
        val token = UUID.randomUUID().toString()

        val first = repo.submitCitizenReport(sampleSubmission(title = "Unique report", token = token)).getOrThrow()
        val duplicate = repo.submitCitizenReport(sampleSubmission(title = "Unique report", token = token)).getOrThrow()

        assertEquals(first.id, duplicate.id)
        assertEquals(1, storage.readSnapshot().incidents.size)
    }

    @Test
    fun `concurrent submissions preserve every record with distinct IDs`() = runTest {
        val storage = FakeCitizenReportStorage().apply { simulatedWriteDelayMs = 15L }
        val repo = LocalIncidentRepository(storage)

        val submissions = (1..6).map { idx ->
            async {
                repo.submitCitizenReport(
                    sampleSubmission(title = "Concurrent report #$idx")
                ).getOrThrow()
            }
        }
        val created = submissions.awaitAll()
        val distinctIds = created.map { it.id }.toSet()
        assertEquals(6, distinctIds.size)
        assertEquals(6, storage.readSnapshot().incidents.size)

        val allFromFlow = repo.incidentsFlow.first()
        created.forEach { item ->
            assertTrue(allFromFlow.any { it.id == item.id && it.title == item.title })
        }
    }

    @Test
    fun `restart restores persisted reports from DataStore without losing existing entries`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalIncidentRepository(context)
        val first = repo1.submitCitizenReport(
            sampleSubmission(title = "Persisted before restart A")
        ).getOrThrow()
        val second = repo1.submitCitizenReport(
            sampleSubmission(title = "Persisted before restart B")
        ).getOrThrow()

        val repo2 = LocalIncidentRepository(context)
        val restored = repo2.getIncidents().getOrThrow()
        assertNotNull(restored.firstOrNull { it.id == first.id })
        assertNotNull(restored.firstOrNull { it.id == second.id })
    }

    @Test
    fun `loads old Phase 3 stored JSON reports without coordinate fields and never fabricates coordinates`() {
        val phase3LegacyJson = """
            [
              {
                "id": "VR-2026-C150",
                "title": "Legacy Phase 3 citizen report",
                "category": "WILDLIFE_CONFLICT",
                "description": "Elephant herd spotted near buffer canal.",
                "priority": "MEDIUM",
                "status": "SUBMITTED",
                "locationName": "Forest Zone B • Chandpur",
                "zoneId": "ZONE_B",
                "mapXFraction": 0.72,
                "mapYFraction": 0.28,
                "reportedAt": "01 Dec 2026, 08:00 AM",
                "reportedEpochMillis": 1764550000000,
                "reporterType": "Citizen (Demo)",
                "reporterUserId": "USR-CIT-001",
                "assignedOfficer": "Unassigned",
                "isPublicVisible": false,
                "evidencePlaceholderNote": "No photo attached.",
                "villageOrLocality": "Chandpur",
                "landmark": "Canal Gate",
                "locationNotes": "",
                "incidentDateTimeLabel": "01 Dec 2026, 08:00 AM",
                "additionalNotes": "",
                "timeline": []
              }
            ]
        """.trimIndent()

        val parsed = LocalIncidentRepository.parseIncidentsJson(phase3LegacyJson)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("VR-2026-C150", item.id)
        assertEquals(null, item.latitude)
        assertEquals(null, item.longitude)
        assertFalse(item.hasValidCoordinates)
        assertEquals(LocationSource.MANUAL, item.locationSource)
        assertFalse(item.isDemoCoordinates)
    }

    @Test
    fun `discards malformed or out of range coordinates safely while preserving valid report`() {
        val malformedCoordsJson = """
            [
              {
                "id": "VR-2026-C151",
                "title": "Corrupt coords report",
                "category": "OTHER",
                "description": "Report with out-of-range latitude that must be sanitized.",
                "priority": "LOW",
                "status": "SUBMITTED",
                "locationName": "Forest Zone A",
                "zoneId": "ZONE_A",
                "mapXFraction": 0.27,
                "mapYFraction": 0.30,
                "reportedAt": "01 Dec 2026, 09:00 AM",
                "reportedEpochMillis": 1764553600000,
                "reporterType": "Citizen (Demo)",
                "reporterUserId": "USR-CIT-001",
                "assignedOfficer": "Unassigned",
                "isPublicVisible": false,
                "evidencePlaceholderNote": "",
                "latitude": 124.55,
                "longitude": 77.20,
                "locationSource": "GPS",
                "timeline": []
              }
            ]
        """.trimIndent()

        val parsed = LocalIncidentRepository.parseIncidentsJson(malformedCoordsJson)
        assertEquals(1, parsed.size)
        val sanitized = parsed.first()
        assertEquals("VR-2026-C151", sanitized.id)
        assertFalse(sanitized.hasValidCoordinates)
        assertEquals(null, sanitized.latitude)
        assertEquals(null, sanitized.longitude)
        assertEquals(LocationSource.MANUAL, sanitized.locationSource)
    }

    @Test
    fun `persists and restores valid GPS and map-selected coordinates cleanly across restart`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalIncidentRepository(context)
        val createdWithGps = repo1.submitCitizenReport(
            sampleSubmission(title = "GPS captured smoke report").copy(
                capturedLocation = CapturedLocation(
                    latitude = 21.48821,
                    longitude = 77.21345,
                    accuracyMeters = 9.5f,
                    capturedAtEpochMillis = 1_764_560_000_000L,
                    source = LocationSource.GPS
                )
            )
        ).getOrThrow()

        val repo2 = LocalIncidentRepository(context)
        val restored = repo2.getIncidentById(createdWithGps.id).getOrThrow()
        assertNotNull(restored)
        assertTrue(restored!!.hasValidCoordinates)
        assertEquals(21.48821, restored.latitude!!, 0.00001)
        assertEquals(77.21345, restored.longitude!!, 0.00001)
        assertEquals(9.5f, restored.locationAccuracyMeters!!, 0.01f)
        assertEquals(1_764_560_000_000L, restored.locationCapturedAt)
        assertEquals(LocationSource.GPS, restored.locationSource)
        assertFalse(restored.isDemoCoordinates)
    }
}
