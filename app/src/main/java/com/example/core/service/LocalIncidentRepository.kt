package com.example.core.service

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.TimelineEntry
import com.example.core.util.CitizenReportValidator
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

private val Context.citizenReportsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vanrakshak_citizen_reports"
)

/**
 * Local DataStore-backed demonstration incident repository.
 * - Preserves base MockVanRakshakData.incidents untouched.
 * - Persists citizen-submitted report metadata safely as JSON across restarts.
 * - Never stores binary image bytes in DataStore (only app-private file paths/metadata).
 * - Deduplicates submissions by clientSubmissionToken to prevent repeated tap duplicates.
 */
class LocalIncidentRepository(
    private val context: Context,
    private val baseIncidents: List<Incident> = MockVanRakshakData.incidents
) : IncidentService {

    private object Keys {
        val CITIZEN_REPORTS_JSON = stringPreferencesKey("citizen_reports_json")
        val NEXT_REPORT_SEQUENCE = intPreferencesKey("next_report_sequence")
    }

    private val mutex = Mutex()
    private val inMemorySubmitted = MutableStateFlow<List<Incident>>(emptyList())

    private val persistedReportsFlow: Flow<List<Incident>> = context.citizenReportsDataStore.data
        .catch { exception ->
            if (exception is IOException || exception is CorruptionException) {
                emit(emptyPreferences())
            } else {
                emit(emptyPreferences())
            }
        }
        .map { prefs ->
            parseIncidentsJson(prefs[Keys.CITIZEN_REPORTS_JSON])
        }

    override val incidentsFlow: Flow<List<Incident>> = combine(
        persistedReportsFlow,
        inMemorySubmitted
    ) { persisted, memory ->
        mergeIncidents(persisted = persisted, memory = memory)
    }

    override suspend fun getIncidents(): Result<List<Incident>> = runCatching {
        val persisted = runCatching { persistedReportsFlow.first() }.getOrElse { emptyList() }
        mergeIncidents(persisted = persisted, memory = inMemorySubmitted.value)
    }

    override suspend fun getIncidentById(id: String): Result<Incident?> = runCatching {
        val all = getIncidents().getOrThrow()
        all.firstOrNull { it.id == id }
    }

    override suspend fun getCitizenReports(userId: String): Result<List<Incident>> = runCatching {
        if (userId.isBlank()) return@runCatching emptyList()
        getIncidents().getOrThrow().filter { it.reporterUserId == userId }
    }

    override suspend fun submitCitizenReport(
        submission: CitizenReportSubmission
    ): Result<Incident> = mutex.withLock {
        runCatching {
            val cleanTitle = submission.title.trim()
            val cleanDesc = submission.description.trim()
            val cleanArea = submission.locationAreaOrZone.trim()
            require(submission.reporterUserId.isNotBlank()) { "Authenticated citizen ID is required." }
            require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty() && cleanArea.isNotEmpty()) {
                "Category, title, description, and location are required."
            }

            val currentPersisted = runCatching { persistedReportsFlow.first() }.getOrElse { emptyList() }
            val allExisting = mergeIncidents(persisted = currentPersisted, memory = inMemorySubmitted.value)

            // Idempotency guard against accidental duplicate taps / retries
            val existingByToken = allExisting.firstOrNull {
                !it.clientSubmissionToken.isNullOrBlank() &&
                    it.clientSubmissionToken == submission.clientSubmissionToken
            }
            if (existingByToken != null) {
                return@runCatching existingByToken
            }

            val nowMillis = System.currentTimeMillis()
            val reportedAtLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                .format(Date(nowMillis))
            val existingIds = allExisting.mapTo(HashSet()) { it.id }

            var seq = runCatching {
                context.citizenReportsDataStore.data.first()[Keys.NEXT_REPORT_SEQUENCE] ?: 101
            }.getOrElse { 101 }.coerceAtLeast(101)

            var candidateId: String
            do {
                candidateId = "VR-2026-C$seq"
                seq++
            } while (existingIds.contains(candidateId))

            val zoneId = resolveZoneId(cleanArea)
            val fullLocation = CitizenReportValidator.formatFullLocationSummary(
                areaOrZone = cleanArea,
                locality = submission.villageOrLocality,
                landmark = submission.landmark,
                locationNotes = submission.locationNotes
            ).ifBlank { cleanArea }

            val evidenceNote = when {
                submission.evidence == null ->
                    "No photo attached. Local demo placeholder recorded — evidence upload to government servers is not active in Phase 3."
                submission.evidence.isDemoPlaceholder ->
                    "Demo evidence placeholder attached (${submission.evidence.displayName}). No files uploaded to any external server."
                else ->
                    "Local device photo attached (${submission.evidence.displayName}) for demonstration preview only. Not uploaded to any server."
            }

            val newIncident = Incident(
                id = candidateId,
                title = cleanTitle,
                category = submission.category,
                description = cleanDesc,
                priority = CitizenReportValidator.defaultPriorityFor(submission.category),
                status = IncidentStatus.SUBMITTED,
                locationName = fullLocation,
                zoneId = zoneId,
                mapXFraction = zoneCenterX(zoneId),
                mapYFraction = zoneCenterY(zoneId),
                reportedAt = reportedAtLabel,
                reportedEpochMillis = nowMillis,
                reporterType = "Citizen (Demo)",
                reporterUserId = submission.reporterUserId,
                assignedOfficer = "Unassigned — Awaiting Range Review (Demo)",
                isPublicVisible = false,
                evidencePlaceholderNote = evidenceNote,
                timeline = listOf(
                    TimelineEntry(
                        id = "TL-${candidateId}-1",
                        title = "Report Submitted (Local Demo)",
                        description = "Submitted by ${submission.reporterDisplayName} and saved locally on device. Officer assignment planned for future phases.",
                        timestampLabel = reportedAtLabel,
                        actorLabel = "${submission.reporterDisplayName} (Citizen Demo)"
                    )
                ),
                villageOrLocality = submission.villageOrLocality.trim(),
                landmark = submission.landmark.trim(),
                locationNotes = submission.locationNotes.trim(),
                incidentDateTimeLabel = submission.incidentDateTimeLabel.trim().ifBlank { reportedAtLabel },
                additionalNotes = submission.additionalNotes.trim(),
                evidenceLocalPath = submission.evidence?.localFilePath,
                evidenceDisplayName = submission.evidence?.displayName,
                evidenceMimeType = submission.evidence?.mimeType,
                clientSubmissionToken = submission.clientSubmissionToken
            )

            val updatedPersisted = (listOf(newIncident) + currentPersisted).distinctBy { it.id }
            inMemorySubmitted.value = (listOf(newIncident) + inMemorySubmitted.value).distinctBy { it.id }

            context.citizenReportsDataStore.edit { prefs ->
                prefs[Keys.CITIZEN_REPORTS_JSON] = serializeIncidentsJson(updatedPersisted)
                prefs[Keys.NEXT_REPORT_SEQUENCE] = seq
            }

            newIncident
        }
    }

    private fun mergeIncidents(
        persisted: List<Incident>,
        memory: List<Incident>
    ): List<Incident> {
        val byId = LinkedHashMap<String, Incident>()
        // Persisted and in-memory citizen reports never overwrite base mock incidents
        val baseIds = baseIncidents.mapTo(HashSet()) { it.id }
        persisted.forEach { if (!baseIds.contains(it.id)) byId[it.id] = it }
        memory.forEach { if (!baseIds.contains(it.id) && !byId.containsKey(it.id)) byId[it.id] = it }
        baseIncidents.forEach { byId[it.id] = it }
        return byId.values.sortedByDescending { it.reportedEpochMillis }
    }

    private fun resolveZoneId(area: String): String {
        val lower = area.lowercase()
        return when {
            lower.contains("zone a") || lower.contains("timber") -> "ZONE_A"
            lower.contains("zone b") || lower.contains("river") -> "ZONE_B"
            lower.contains("zone c") || lower.contains("grassland") -> "ZONE_C"
            lower.contains("zone d") || lower.contains("perimeter") || lower.contains("buffer") -> "ZONE_D"
            else -> "ZONE_CITIZEN"
        }
    }

    private fun zoneCenterX(zoneId: String): Float = when (zoneId) {
        "ZONE_A" -> 0.27f
        "ZONE_B" -> 0.72f
        "ZONE_C" -> 0.34f
        "ZONE_D" -> 0.75f
        else -> 0.50f
    }

    private fun zoneCenterY(zoneId: String): Float = when (zoneId) {
        "ZONE_A" -> 0.30f
        "ZONE_B" -> 0.28f
        "ZONE_C" -> 0.71f
        "ZONE_D" -> 0.72f
        else -> 0.50f
    }

    companion object {
        internal fun serializeIncidentsJson(incidents: List<Incident>): String {
            val array = JSONArray()
            incidents.forEach { incident ->
                val obj = JSONObject().apply {
                    put("id", incident.id)
                    put("title", incident.title)
                    put("category", incident.category.name)
                    put("description", incident.description)
                    put("priority", incident.priority.name)
                    put("status", incident.status.name)
                    put("locationName", incident.locationName)
                    put("zoneId", incident.zoneId)
                    put("mapXFraction", incident.mapXFraction.toDouble())
                    put("mapYFraction", incident.mapYFraction.toDouble())
                    put("reportedAt", incident.reportedAt)
                    put("reportedEpochMillis", incident.reportedEpochMillis)
                    put("reporterType", incident.reporterType)
                    put("reporterUserId", incident.reporterUserId)
                    put("assignedOfficer", incident.assignedOfficer)
                    put("isPublicVisible", incident.isPublicVisible)
                    put("evidencePlaceholderNote", incident.evidencePlaceholderNote)
                    put("villageOrLocality", incident.villageOrLocality)
                    put("landmark", incident.landmark)
                    put("locationNotes", incident.locationNotes)
                    put("incidentDateTimeLabel", incident.incidentDateTimeLabel)
                    put("additionalNotes", incident.additionalNotes)
                    put("evidenceLocalPath", incident.evidenceLocalPath ?: JSONObject.NULL)
                    put("evidenceDisplayName", incident.evidenceDisplayName ?: JSONObject.NULL)
                    put("evidenceMimeType", incident.evidenceMimeType ?: JSONObject.NULL)
                    put("clientSubmissionToken", incident.clientSubmissionToken ?: JSONObject.NULL)
                    val timelineArray = JSONArray()
                    incident.timeline.forEach { tl ->
                        timelineArray.put(
                            JSONObject().apply {
                                put("id", tl.id)
                                put("title", tl.title)
                                put("description", tl.description)
                                put("timestampLabel", tl.timestampLabel)
                                put("actorLabel", tl.actorLabel)
                            }
                        )
                    }
                    put("timeline", timelineArray)
                }
                array.put(obj)
            }
            return array.toString()
        }

        internal fun parseIncidentsJson(rawJson: String?): List<Incident> {
            if (rawJson.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(rawJson)
                buildList {
                    for (i in 0 until array.length()) {
                        runCatching {
                            val obj = array.getJSONObject(i)
                            val id = obj.optString("id").trim()
                            val title = obj.optString("title").trim()
                            val description = obj.optString("description").trim()
                            val reporterUserId = obj.optString("reporterUserId").trim()
                            if (id.isEmpty() || title.isEmpty() || description.isEmpty() || reporterUserId.isEmpty()) {
                                return@runCatching
                            }
                            val category = enumValues<IncidentCategory>()
                                .firstOrNull { it.name == obj.optString("category") }
                                ?: IncidentCategory.OTHER
                            val priority = enumValues<Priority>()
                                .firstOrNull { it.name == obj.optString("priority") }
                                ?: Priority.MEDIUM
                            val status = enumValues<IncidentStatus>()
                                .firstOrNull { it.name == obj.optString("status") }
                                ?: IncidentStatus.SUBMITTED
                            val timelineArray = obj.optJSONArray("timeline") ?: JSONArray()
                            val timeline = buildList {
                                for (j in 0 until timelineArray.length()) {
                                    val tObj = timelineArray.optJSONObject(j) ?: continue
                                    add(
                                        TimelineEntry(
                                            id = tObj.optString("id", "TL-$id-${j + 1}"),
                                            title = tObj.optString("title", "Report Submitted"),
                                            description = tObj.optString("description", ""),
                                            timestampLabel = tObj.optString("timestampLabel", ""),
                                            actorLabel = tObj.optString("actorLabel", "Citizen (Demo)")
                                        )
                                    )
                                }
                            }
                            add(
                                Incident(
                                    id = id,
                                    title = title,
                                    category = category,
                                    description = description,
                                    priority = priority,
                                    status = status,
                                    locationName = obj.optString("locationName", "Forest Zone"),
                                    zoneId = obj.optString("zoneId", "ZONE_CITIZEN"),
                                    mapXFraction = obj.optDouble("mapXFraction", 0.5).toFloat(),
                                    mapYFraction = obj.optDouble("mapYFraction", 0.5).toFloat(),
                                    reportedAt = obj.optString("reportedAt", ""),
                                    reportedEpochMillis = obj.optLong("reportedEpochMillis", 0L),
                                    reporterType = obj.optString("reporterType", "Citizen (Demo)"),
                                    reporterUserId = reporterUserId,
                                    assignedOfficer = obj.optString(
                                        "assignedOfficer",
                                        "Unassigned — Awaiting Range Review (Demo)"
                                    ),
                                    isPublicVisible = obj.optBoolean("isPublicVisible", false),
                                    evidencePlaceholderNote = obj.optString("evidencePlaceholderNote", ""),
                                    timeline = timeline,
                                    villageOrLocality = obj.optString("villageOrLocality", ""),
                                    landmark = obj.optString("landmark", ""),
                                    locationNotes = obj.optString("locationNotes", ""),
                                    incidentDateTimeLabel = obj.optString(
                                        "incidentDateTimeLabel",
                                        obj.optString("reportedAt", "")
                                    ),
                                    additionalNotes = obj.optString("additionalNotes", ""),
                                    evidenceLocalPath = obj.optString("evidenceLocalPath").takeIf {
                                        it.isNotBlank() && it != "null"
                                    },
                                    evidenceDisplayName = obj.optString("evidenceDisplayName").takeIf {
                                        it.isNotBlank() && it != "null"
                                    },
                                    evidenceMimeType = obj.optString("evidenceMimeType").takeIf {
                                        it.isNotBlank() && it != "null"
                                    },
                                    clientSubmissionToken = obj.optString("clientSubmissionToken").takeIf {
                                        it.isNotBlank() && it != "null"
                                    }
                                )
                            )
                        }
                    }
                }
            }.getOrElse { emptyList() }
        }
    }
}
