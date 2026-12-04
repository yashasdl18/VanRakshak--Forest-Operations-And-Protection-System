package com.example.core.service

import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.ActivityItem
import com.example.core.model.AppNotification
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.IncidentStatus
import com.example.core.model.LocationSource
import com.example.core.model.MapZone
import com.example.core.model.TaskStatus
import com.example.core.model.TimelineEntry
import com.example.core.util.CitizenReportValidator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface IncidentService {
    val incidentsFlow: Flow<List<Incident>>
    suspend fun getIncidents(): Result<List<Incident>>
    suspend fun getIncidentById(id: String): Result<Incident?>
    suspend fun submitCitizenReport(submission: CitizenReportSubmission): Result<Incident>
    suspend fun getCitizenReports(userId: String): Result<List<Incident>>
}

interface TaskService {
    suspend fun getTasks(): Result<List<FieldTask>>
    suspend fun getTaskById(id: String): Result<FieldTask?>
    suspend fun updateTaskStatus(taskId: String, newStatus: TaskStatus): Result<FieldTask>
}

interface NotificationService {
    suspend fun getNotifications(readIds: Set<String>): Result<List<AppNotification>>
}

interface DashboardService {
    suspend fun getStats(): Result<DashboardStats>
    suspend fun getRecentActivity(): Result<List<ActivityItem>>
    suspend fun getMapZones(): Result<List<MapZone>>
    suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>>
    suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>>
}

class MockIncidentService(
    private val simulatedDelayMillis: Long = 60L
) : IncidentService {
    private val mutex = Mutex()
    private val _incidents = MutableStateFlow(
        MockVanRakshakData.incidents.sortedByDescending { it.reportedEpochMillis }
    )
    override val incidentsFlow: Flow<List<Incident>> = _incidents.asStateFlow()

    override suspend fun getIncidents(): Result<List<Incident>> = runCatching {
        if (simulatedDelayMillis > 0L) delay(simulatedDelayMillis)
        _incidents.value
    }

    override suspend fun getIncidentById(id: String): Result<Incident?> = runCatching {
        if (simulatedDelayMillis > 0L) delay(simulatedDelayMillis / 2L)
        _incidents.value.firstOrNull { it.id == id }
    }

    override suspend fun getCitizenReports(userId: String): Result<List<Incident>> = runCatching {
        _incidents.value.filter { it.reporterUserId == userId }
    }

    override suspend fun submitCitizenReport(
        submission: CitizenReportSubmission
    ): Result<Incident> = mutex.withLock {
        runCatching {
            val existing = _incidents.value.firstOrNull {
                !it.clientSubmissionToken.isNullOrBlank() &&
                    it.clientSubmissionToken == submission.clientSubmissionToken
            }
            if (existing != null) return@runCatching existing

            val now = System.currentTimeMillis()
            val formattedNow = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                .format(Date(now))
            val existingIds = _incidents.value.mapTo(HashSet()) { it.id }
            var seq = 101
            var candidateId: String
            do {
                candidateId = "VR-2026-C$seq"
                seq++
            } while (existingIds.contains(candidateId))

            val fullLocation = CitizenReportValidator.formatFullLocationSummary(
                areaOrZone = submission.locationAreaOrZone,
                locality = submission.villageOrLocality,
                landmark = submission.landmark,
                locationNotes = submission.locationNotes
            ).ifBlank { submission.locationAreaOrZone.trim() }

            val captured = submission.capturedLocation
            if (captured != null) {
                require(captured.isValid) { "Provided location coordinates are invalid." }
            }

            val created = Incident(
                id = candidateId,
                title = submission.title.trim(),
                category = submission.category,
                description = submission.description.trim(),
                priority = CitizenReportValidator.defaultPriorityFor(submission.category),
                status = IncidentStatus.SUBMITTED,
                locationName = fullLocation,
                zoneId = "ZONE_CITIZEN",
                mapXFraction = 0.50f,
                mapYFraction = 0.50f,
                reportedAt = formattedNow,
                reportedEpochMillis = now,
                reporterType = "Citizen (Demo)",
                reporterUserId = submission.reporterUserId,
                assignedOfficer = "Unassigned — Awaiting Range Review (Demo)",
                isPublicVisible = false,
                evidencePlaceholderNote = if (submission.evidence != null) {
                    "Local device photo attached (${submission.evidence.displayName}) for demonstration preview only."
                } else {
                    "No photo attached. Local demo placeholder recorded."
                },
                timeline = listOf(
                    TimelineEntry(
                        id = "TL-${candidateId}-1",
                        title = "Report Submitted (Local Demo)",
                        description = "Submitted by ${submission.reporterDisplayName} and stored locally.",
                        timestampLabel = formattedNow,
                        actorLabel = "${submission.reporterDisplayName} (Citizen Demo)"
                    )
                ),
                villageOrLocality = submission.villageOrLocality.trim(),
                landmark = submission.landmark.trim(),
                locationNotes = submission.locationNotes.trim(),
                incidentDateTimeLabel = submission.incidentDateTimeLabel.trim().ifBlank { formattedNow },
                additionalNotes = submission.additionalNotes.trim(),
                evidenceLocalPath = submission.evidence?.localFilePath,
                evidenceDisplayName = submission.evidence?.displayName,
                evidenceMimeType = submission.evidence?.mimeType,
                clientSubmissionToken = submission.clientSubmissionToken,
                latitude = captured?.latitude,
                longitude = captured?.longitude,
                locationAccuracyMeters = captured?.accuracyMeters?.takeIf { it.isFinite() && it >= 0f },
                locationCapturedAt = captured?.capturedAtEpochMillis,
                locationSource = captured?.source ?: LocationSource.MANUAL,
                isDemoCoordinates = false
            )
            _incidents.value = listOf(created) + _incidents.value
            created
        }
    }
}

class MockTaskService : TaskService {
    private val mutableTasks: MutableList<FieldTask> = MockVanRakshakData.tasks.toMutableList()

    override suspend fun getTasks(): Result<List<FieldTask>> = runCatching {
        delay(100)
        mutableTasks.toList()
    }

    override suspend fun getTaskById(id: String): Result<FieldTask?> = runCatching {
        delay(60)
        mutableTasks.firstOrNull { it.id == id }
    }

    override suspend fun updateTaskStatus(taskId: String, newStatus: TaskStatus): Result<FieldTask> =
        runCatching {
            delay(80)
            val index = mutableTasks.indexOfFirst { it.id == taskId }
            require(index >= 0) { "Demo task $taskId not found." }
            val current = mutableTasks[index]
            val updatedTimeline = current.timeline + TimelineEntry(
                id = "TT-MOCK-${current.timeline.size + 1}",
                title = "Status Updated (Demo): ${newStatus.label}",
                description = "In-memory demonstration status update applied by Forest Officer.",
                timestampLabel = "Just now",
                actorLabel = "Raghavendra Kumar (Demo)"
            )
            val updated = current.copy(status = newStatus, timeline = updatedTimeline)
            mutableTasks[index] = updated
            updated
        }
}

class MockNotificationService : NotificationService {
    override suspend fun getNotifications(readIds: Set<String>): Result<List<AppNotification>> =
        runCatching {
            delay(80)
            MockVanRakshakData.notifications.map { item ->
                item.copy(read = item.read || readIds.contains(item.id))
            }
        }
}

class MockDashboardService : DashboardService {
    override suspend fun getStats(): Result<DashboardStats> = runCatching {
        MockVanRakshakData.dashboardStats
    }

    override suspend fun getRecentActivity(): Result<List<ActivityItem>> = runCatching {
        MockVanRakshakData.activities
    }

    override suspend fun getMapZones(): Result<List<MapZone>> = runCatching {
        MockVanRakshakData.mapZones
    }

    override suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>> = runCatching {
        MockVanRakshakData.demoOfficers
    }

    override suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>> = runCatching {
        MockVanRakshakData.demoPendingApprovals
    }
}
