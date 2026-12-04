package com.example.ui.screens.reports

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.CitizenReportDraft
import com.example.core.model.CitizenReportSubmission
import com.example.core.model.CitizenReportValidationErrors
import com.example.core.model.EvidenceAttachment
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.SessionState
import com.example.core.service.IncidentService
import com.example.core.service.PermissionService
import com.example.core.util.CitizenReportValidator
import com.example.core.util.EvidenceStorageHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CitizenReportUiState(
    val draft: CitizenReportDraft = CitizenReportDraft(),
    val validationErrors: CitizenReportValidationErrors = CitizenReportValidationErrors(),
    val hasAttemptedReview: Boolean = false,
    val isImportingEvidence: Boolean = false,
    val evidenceError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val lastSubmittedIncident: Incident? = null
)

class CitizenReportViewModel(
    private val incidentService: IncidentService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CitizenReportUiState(
            draft = CitizenReportDraft(incidentDateTimeLabel = defaultCurrentDateTimeLabel())
        )
    )
    val uiState: StateFlow<CitizenReportUiState> = _uiState.asStateFlow()

    fun startNewDraft(initialCategoryLabel: String? = null) {
        val previousTempPath = _uiState.value.draft.evidence?.localFilePath
        if (!previousTempPath.isNullOrBlank() &&
            _uiState.value.lastSubmittedIncident?.evidenceLocalPath != previousTempPath
        ) {
            EvidenceStorageHelper.deleteLocalEvidenceFile(previousTempPath)
        }
        val matchedCategory = initialCategoryLabel?.let { raw ->
            IncidentCategory.entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            }
        }
        _uiState.value = CitizenReportUiState(
            draft = CitizenReportDraft(
                selectedCategory = matchedCategory,
                incidentDateTimeLabel = defaultCurrentDateTimeLabel()
            )
        )
    }

    fun selectCategory(category: IncidentCategory) {
        updateDraft { it.copy(selectedCategory = category) }
    }

    fun updateTitle(value: String) {
        updateDraft { it.copy(title = value) }
    }

    fun updateDescription(value: String) {
        updateDraft { it.copy(description = value) }
    }

    fun updateLocationAreaOrZone(value: String) {
        updateDraft { it.copy(locationAreaOrZone = value) }
    }

    fun updateVillageOrLocality(value: String) {
        updateDraft { it.copy(villageOrLocality = value) }
    }

    fun updateLandmark(value: String) {
        updateDraft { it.copy(landmark = value) }
    }

    fun updateLocationNotes(value: String) {
        updateDraft { it.copy(locationNotes = value) }
    }

    fun updateDateTimeLabel(value: String) {
        updateDraft { it.copy(incidentDateTimeLabel = value) }
    }

    fun updateAdditionalNotes(value: String) {
        updateDraft { it.copy(additionalNotes = value) }
    }

    fun attachPickedEvidence(context: Context, uri: Uri?) {
        if (uri == null) {
            // Cancelled selection — preserve existing form state silently
            return
        }
        if (_uiState.value.isImportingEvidence) return

        val previousPath = _uiState.value.draft.evidence?.localFilePath
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isImportingEvidence = true,
                evidenceError = null
            )
            val result = EvidenceStorageHelper.importPickedImage(context, uri)
            result.fold(
                onSuccess = { attachment ->
                    if (!previousPath.isNullOrBlank() && previousPath != attachment.localFilePath) {
                        EvidenceStorageHelper.deleteLocalEvidenceFile(previousPath)
                    }
                    _uiState.value = _uiState.value.copy(
                        draft = _uiState.value.draft.copy(evidence = attachment),
                        isImportingEvidence = false,
                        evidenceError = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isImportingEvidence = false,
                        evidenceError = error.message
                            ?: "Could not attach selected file. Please choose another image."
                    )
                }
            )
        }
    }

    fun attachDemoPlaceholderEvidence() {
        val previousPath = _uiState.value.draft.evidence?.localFilePath
        if (!previousPath.isNullOrBlank()) {
            EvidenceStorageHelper.deleteLocalEvidenceFile(previousPath)
        }
        _uiState.value = _uiState.value.copy(
            draft = _uiState.value.draft.copy(
                evidence = EvidenceAttachment(
                    localFilePath = null,
                    displayName = "Demo_Field_Photo_Placeholder.jpg",
                    mimeType = "image/jpeg",
                    isDemoPlaceholder = true
                )
            ),
            evidenceError = null
        )
    }

    fun removeEvidence() {
        val previousPath = _uiState.value.draft.evidence?.localFilePath
        if (!previousPath.isNullOrBlank()) {
            EvidenceStorageHelper.deleteLocalEvidenceFile(previousPath)
        }
        _uiState.value = _uiState.value.copy(
            draft = _uiState.value.draft.copy(evidence = null),
            evidenceError = null
        )
    }

    fun validateAndProceedToReview(): Boolean {
        val current = _uiState.value
        val errors = CitizenReportValidator.validate(current.draft)
        _uiState.value = current.copy(
            validationErrors = errors,
            hasAttemptedReview = true,
            submitError = null
        )
        return errors.isValid
    }

    fun submitConfirmedReport(
        authSession: SessionState.Authenticated,
        onSubmitted: (Incident) -> Unit
    ) {
        val current = _uiState.value
        if (current.isSubmitting) return

        if (!PermissionService.canCreateCitizenReport(authSession.effectiveRole)) {
            _uiState.value = current.copy(
                submitError = "Access denied: Only authenticated Citizens may submit citizen reports."
            )
            return
        }

        val errors = CitizenReportValidator.validate(current.draft)
        if (!errors.isValid || current.draft.selectedCategory == null) {
            _uiState.value = current.copy(
                validationErrors = errors,
                hasAttemptedReview = true,
                submitError = "Please complete all required report fields before submitting."
            )
            return
        }

        val submission = CitizenReportSubmission(
            reporterUserId = authSession.user.id,
            reporterDisplayName = authSession.user.fullName,
            category = current.draft.selectedCategory,
            title = current.draft.title.trim(),
            description = current.draft.description.trim(),
            locationAreaOrZone = current.draft.locationAreaOrZone.trim(),
            villageOrLocality = current.draft.villageOrLocality.trim(),
            landmark = current.draft.landmark.trim(),
            locationNotes = current.draft.locationNotes.trim(),
            incidentDateTimeLabel = current.draft.incidentDateTimeLabel.trim(),
            additionalNotes = current.draft.additionalNotes.trim(),
            evidence = current.draft.evidence,
            clientSubmissionToken = current.draft.clientSubmissionToken
        )

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, submitError = null)
            val result = incidentService.submitCitizenReport(submission)
            result.fold(
                onSuccess = { created ->
                    _uiState.value = CitizenReportUiState(
                        draft = CitizenReportDraft(incidentDateTimeLabel = defaultCurrentDateTimeLabel()),
                        validationErrors = CitizenReportValidationErrors(),
                        hasAttemptedReview = false,
                        isSubmitting = false,
                        submitError = null,
                        lastSubmittedIncident = created
                    )
                    onSubmitted(created)
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        submitError = err.message ?: "Could not save demo report locally. Please try again."
                    )
                }
            )
        }
    }

    fun clearSubmitError() {
        if (_uiState.value.submitError != null) {
            _uiState.value = _uiState.value.copy(submitError = null)
        }
    }

    private fun updateDraft(transform: (CitizenReportDraft) -> CitizenReportDraft) {
        val current = _uiState.value
        val updatedDraft = transform(current.draft)
        val updatedErrors = if (current.hasAttemptedReview) {
            CitizenReportValidator.validate(updatedDraft)
        } else {
            current.validationErrors
        }
        _uiState.value = current.copy(
            draft = updatedDraft,
            validationErrors = updatedErrors,
            submitError = null
        )
    }

    companion object {
        fun defaultCurrentDateTimeLabel(nowMillis: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(nowMillis))
    }

    class Factory(
        private val incidentService: IncidentService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CitizenReportViewModel(incidentService) as T
        }
    }
}
