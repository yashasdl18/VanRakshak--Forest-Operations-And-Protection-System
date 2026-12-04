package com.example.core.model

import java.util.UUID

object CitizenReportFormLimits {
    const val TITLE_MIN_LENGTH = 5
    const val TITLE_MAX_LENGTH = 100
    const val DESCRIPTION_MIN_LENGTH = 15
    const val DESCRIPTION_MAX_LENGTH = 800
    const val LOCATION_AREA_MIN_LENGTH = 3
    const val LOCATION_AREA_MAX_LENGTH = 80
    const val LOCALITY_MAX_LENGTH = 80
    const val LANDMARK_MAX_LENGTH = 80
    const val LOCATION_NOTES_MAX_LENGTH = 200
    const val DATE_TIME_MIN_LENGTH = 3
    const val DATE_TIME_MAX_LENGTH = 60
    const val ADDITIONAL_NOTES_MAX_LENGTH = 300
    const val MAX_EVIDENCE_BYTES = 5 * 1024 * 1024L // 5 MB local demo cap
}

data class EvidenceAttachment(
    val localFilePath: String? = null,
    val displayName: String,
    val mimeType: String? = null,
    val isDemoPlaceholder: Boolean = false
)

data class CitizenReportDraft(
    val selectedCategory: IncidentCategory? = null,
    val title: String = "",
    val description: String = "",
    val locationAreaOrZone: String = "",
    val villageOrLocality: String = "",
    val landmark: String = "",
    val locationNotes: String = "",
    val incidentDateTimeLabel: String = "",
    val additionalNotes: String = "",
    val evidence: EvidenceAttachment? = null,
    val clientSubmissionToken: String = UUID.randomUUID().toString()
) {
    val hasAnyInput: Boolean
        get() = selectedCategory != null ||
            title.isNotBlank() ||
            description.isNotBlank() ||
            locationAreaOrZone.isNotBlank() ||
            villageOrLocality.isNotBlank() ||
            landmark.isNotBlank() ||
            locationNotes.isNotBlank() ||
            additionalNotes.isNotBlank() ||
            evidence != null
}

data class CitizenReportValidationErrors(
    val categoryError: String? = null,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val locationAreaError: String? = null,
    val localityError: String? = null,
    val landmarkError: String? = null,
    val locationNotesError: String? = null,
    val dateTimeError: String? = null,
    val additionalNotesError: String? = null
) {
    val isValid: Boolean
        get() = categoryError == null &&
            titleError == null &&
            descriptionError == null &&
            locationAreaError == null &&
            localityError == null &&
            landmarkError == null &&
            locationNotesError == null &&
            dateTimeError == null &&
            additionalNotesError == null
}

data class CitizenReportSubmission(
    val reporterUserId: String,
    val reporterDisplayName: String,
    val category: IncidentCategory,
    val title: String,
    val description: String,
    val locationAreaOrZone: String,
    val villageOrLocality: String,
    val landmark: String,
    val locationNotes: String,
    val incidentDateTimeLabel: String,
    val additionalNotes: String,
    val evidence: EvidenceAttachment?,
    val clientSubmissionToken: String
)

data class CitizenReportStats(
    val submittedCount: Int,
    val pendingCount: Int,
    val resolvedCount: Int
)
