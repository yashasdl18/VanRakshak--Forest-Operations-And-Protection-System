package com.example.core.util

import com.example.core.model.CitizenReportDraft
import com.example.core.model.CitizenReportFormLimits
import com.example.core.model.CitizenReportStats
import com.example.core.model.CitizenReportValidationErrors
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority

object CitizenReportValidator {

    fun validate(draft: CitizenReportDraft): CitizenReportValidationErrors {
        val categoryError = if (draft.selectedCategory == null) {
            "Please select an incident category."
        } else null

        val trimmedTitle = draft.title.trim()
        val titleError = when {
            trimmedTitle.isEmpty() -> "Incident title is required."
            trimmedTitle.length < CitizenReportFormLimits.TITLE_MIN_LENGTH ->
                "Title must be at least ${CitizenReportFormLimits.TITLE_MIN_LENGTH} characters."
            trimmedTitle.length > CitizenReportFormLimits.TITLE_MAX_LENGTH ->
                "Title cannot exceed ${CitizenReportFormLimits.TITLE_MAX_LENGTH} characters."
            else -> null
        }

        val trimmedDescription = draft.description.trim()
        val descriptionError = when {
            trimmedDescription.isEmpty() -> "Detailed description is required."
            trimmedDescription.length < CitizenReportFormLimits.DESCRIPTION_MIN_LENGTH ->
                "Description must be at least ${CitizenReportFormLimits.DESCRIPTION_MIN_LENGTH} characters."
            trimmedDescription.length > CitizenReportFormLimits.DESCRIPTION_MAX_LENGTH ->
                "Description cannot exceed ${CitizenReportFormLimits.DESCRIPTION_MAX_LENGTH} characters."
            else -> null
        }

        val trimmedLocation = draft.locationAreaOrZone.trim()
        val locationAreaError = when {
            trimmedLocation.isEmpty() -> "Forest area or zone is required."
            trimmedLocation.length < CitizenReportFormLimits.LOCATION_AREA_MIN_LENGTH ->
                "Location area must be at least ${CitizenReportFormLimits.LOCATION_AREA_MIN_LENGTH} characters."
            trimmedLocation.length > CitizenReportFormLimits.LOCATION_AREA_MAX_LENGTH ->
                "Location area cannot exceed ${CitizenReportFormLimits.LOCATION_AREA_MAX_LENGTH} characters."
            else -> null
        }

        val localityError = if (draft.villageOrLocality.trim().length > CitizenReportFormLimits.LOCALITY_MAX_LENGTH) {
            "Village or locality cannot exceed ${CitizenReportFormLimits.LOCALITY_MAX_LENGTH} characters."
        } else null

        val landmarkError = if (draft.landmark.trim().length > CitizenReportFormLimits.LANDMARK_MAX_LENGTH) {
            "Landmark cannot exceed ${CitizenReportFormLimits.LANDMARK_MAX_LENGTH} characters."
        } else null

        val locationNotesError = if (draft.locationNotes.trim().length > CitizenReportFormLimits.LOCATION_NOTES_MAX_LENGTH) {
            "Additional location description cannot exceed ${CitizenReportFormLimits.LOCATION_NOTES_MAX_LENGTH} characters."
        } else null

        val trimmedDateTime = draft.incidentDateTimeLabel.trim()
        val dateTimeError = when {
            trimmedDateTime.isEmpty() -> "Date and approximate time are required."
            trimmedDateTime.length < CitizenReportFormLimits.DATE_TIME_MIN_LENGTH ->
                "Enter a valid date and approximate time."
            trimmedDateTime.length > CitizenReportFormLimits.DATE_TIME_MAX_LENGTH ->
                "Date and time cannot exceed ${CitizenReportFormLimits.DATE_TIME_MAX_LENGTH} characters."
            else -> null
        }

        val additionalNotesError = if (draft.additionalNotes.trim().length > CitizenReportFormLimits.ADDITIONAL_NOTES_MAX_LENGTH) {
            "Additional notes cannot exceed ${CitizenReportFormLimits.ADDITIONAL_NOTES_MAX_LENGTH} characters."
        } else null

        val coordinateError = if (draft.capturedLocation != null && !draft.capturedLocation.isValid) {
            "Captured coordinates must be within valid latitude (-90 to 90) and longitude (-180 to 180) bounds."
        } else null

        return CitizenReportValidationErrors(
            categoryError = categoryError,
            titleError = titleError,
            descriptionError = descriptionError,
            locationAreaError = locationAreaError,
            localityError = localityError,
            landmarkError = landmarkError,
            locationNotesError = locationNotesError,
            dateTimeError = dateTimeError,
            additionalNotesError = additionalNotesError,
            coordinateError = coordinateError
        )
    }

    fun defaultPriorityFor(category: IncidentCategory): Priority = when (category) {
        IncidentCategory.FOREST_FIRE -> Priority.HIGH
        IncidentCategory.WILDLIFE_CONFLICT,
        IncidentCategory.POACHING_SUSPICION,
        IncidentCategory.ILLEGAL_LOGGING -> Priority.MEDIUM
        IncidentCategory.ENCROACHMENT,
        IncidentCategory.OTHER -> Priority.LOW
    }

    fun computeCitizenStats(
        incidents: List<Incident>,
        userId: String
    ): CitizenReportStats {
        if (userId.isBlank()) return CitizenReportStats(0, 0, 0)
        val own = incidents.filter { it.reporterUserId == userId }
        val pendingCount = own.count {
            it.status == IncidentStatus.SUBMITTED ||
                it.status == IncidentStatus.PENDING ||
                it.status == IncidentStatus.ASSIGNED ||
                it.status == IncidentStatus.UNDER_INVESTIGATION
        }
        val resolvedCount = own.count { it.status == IncidentStatus.RESOLVED }
        return CitizenReportStats(
            submittedCount = own.size,
            pendingCount = pendingCount,
            resolvedCount = resolvedCount
        )
    }

    fun formatFullLocationSummary(
        areaOrZone: String,
        locality: String,
        landmark: String,
        locationNotes: String
    ): String {
        val parts = buildList {
            if (areaOrZone.isNotBlank()) add(areaOrZone.trim())
            if (locality.isNotBlank()) add(locality.trim())
            if (landmark.isNotBlank()) add("Near ${landmark.trim()}")
            if (locationNotes.isNotBlank()) add(locationNotes.trim())
        }
        return parts.joinToString(" • ")
    }
}
