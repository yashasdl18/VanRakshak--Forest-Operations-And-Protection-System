package com.example.ui.screens.reports.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.location.LocationFailureReason
import com.example.core.location.LocationPermissionStatus
import com.example.core.model.CitizenReportFormLimits
import com.example.core.model.CitizenReportValidationErrors
import com.example.core.model.IncidentCategory
import com.example.core.model.LocationSource
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.LocationStatusNoticeCard
import com.example.ui.screens.reports.CitizenReportUiState
import com.example.ui.theme.VanRakshakThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReportForm(
    uiState: CitizenReportUiState,
    onSelectCategory: (IncidentCategory) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onLocationAreaChange: (String) -> Unit,
    onLocalityChange: (String) -> Unit,
    onLandmarkChange: (String) -> Unit,
    onLocationNotesChange: (String) -> Unit,
    onDateTimeChange: (String) -> Unit,
    onAdditionalNotesChange: (String) -> Unit,
    onPickImageResult: (android.content.Context, android.net.Uri?) -> Unit,
    onUsePlaceholderEvidence: () -> Unit,
    onRemoveEvidence: () -> Unit,
    onUseCurrentGpsClick: () -> Unit,
    onSelectOnMapClick: () -> Unit,
    onRemoveCoordinatesClick: () -> Unit,
    onOpenAppSettingsClick: () -> Unit,
    onOpenDeviceLocationSettingsClick: () -> Unit,
    onRetryGpsPermissionClick: () -> Unit,
    onClearGpsError: () -> Unit,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extras = VanRakshakThemeExtras.colors
    val draft = uiState.draft
    val errors = uiState.validationErrors
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onPickImageResult(context, uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag("report_form_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DemoDisclaimerBanner(
                title = "DEMO DATA / LOCAL DEMO SUBMISSION",
                subtitle = AppConstants.DEMO_LOCAL_SUBMISSION_LABEL
            )
        }

        item {
            SectionCard {
                ReportCategorySelector(
                    selectedCategory = draft.selectedCategory,
                    onSelectCategory = onSelectCategory,
                    errorMessage = errors.categoryError
                )
            }
        }

        item {
            SectionCard {
                Text(
                    text = "2. Incident Details *",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { if (it.length <= CitizenReportFormLimits.TITLE_MAX_LENGTH + 10) onTitleChange(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_title_input"),
                    label = { Text("Incident Title *") },
                    placeholder = { Text("e.g., Smoke spotted near River Corridor ridge") },
                    isError = errors.titleError != null,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errors.titleError ?: "Clear, concise summary (min 5 chars)",
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (errors.titleError != null) Modifier.testTag("report_title_error")
                                        else Modifier
                                    )
                            )
                            Text("${draft.title.trim().length}/${CitizenReportFormLimits.TITLE_MAX_LENGTH}")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = draft.description,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.DESCRIPTION_MAX_LENGTH + 20) {
                            onDescriptionChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_description_input"),
                    label = { Text("Detailed Description *") },
                    placeholder = { Text("Describe what you observed, approximate scale, and any safety hazards…") },
                    isError = errors.descriptionError != null,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errors.descriptionError ?: "Include factual observations (min 15 chars)",
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (errors.descriptionError != null) Modifier.testTag("report_description_error")
                                        else Modifier
                                    )
                            )
                            Text("${draft.description.trim().length}/${CitizenReportFormLimits.DESCRIPTION_MAX_LENGTH}")
                        }
                    },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default
                    )
                )
            }
        }

        item {
            SectionCard {
                Text(
                    text = "3. Manual Location Details *",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Select a sample forest zone or enter the area manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MockVanRakshakData.mapZones.forEach { zone ->
                        FilterChip(
                            selected = draft.locationAreaOrZone.equals(zone.name, ignoreCase = true),
                            onClick = { onLocationAreaChange(zone.name) },
                            label = { Text(zone.name) },
                            modifier = Modifier.testTag("report_zone_chip_${zone.id.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = draft.locationAreaOrZone,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.LOCATION_AREA_MAX_LENGTH + 10) {
                            onLocationAreaChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_location_area_input"),
                    label = { Text("Forest Area or Zone *") },
                    placeholder = { Text("e.g., Forest Zone B or River Bend Sector") },
                    isError = errors.locationAreaError != null,
                    supportingText = {
                        Text(
                            text = errors.locationErrorOrHint(errors.locationAreaError),
                            modifier = if (errors.locationAreaError != null) {
                                Modifier.testTag("report_location_error")
                            } else Modifier
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = draft.villageOrLocality,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.LOCALITY_MAX_LENGTH + 10) {
                            onLocalityChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_locality_input"),
                    label = { Text("Village or Nearby Locality (Optional)") },
                    placeholder = { Text("e.g., Chandpur Border Hamlet") },
                    isError = errors.localityError != null,
                    supportingText = errors.localityError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = draft.landmark,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.LANDMARK_MAX_LENGTH + 10) {
                            onLandmarkChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_landmark_input"),
                    label = { Text("Nearby Landmark (Optional)") },
                    placeholder = { Text("e.g., Old Timber Watchtower / Culvert #4") },
                    isError = errors.landmarkError != null,
                    supportingText = errors.landmarkError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = draft.locationNotes,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.LOCATION_NOTES_MAX_LENGTH + 10) {
                            onLocationNotesChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_location_notes_input"),
                    label = { Text("Additional Location Description (Optional)") },
                    placeholder = { Text("e.g., 300m east of cattle crossing trail") },
                    isError = errors.locationNotesError != null,
                    supportingText = errors.locationNotesError?.let { msg -> { Text(msg) } },
                    minLines = 2,
                    maxLines = 3
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_gps_coordinates_card"),
                    color = MaterialTheme.colorScheme.background,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (draft.capturedLocation != null) {
                                    Icons.Outlined.GpsFixed
                                } else {
                                    Icons.Outlined.LocationOff
                                },
                                contentDescription = null,
                                tint = if (draft.capturedLocation != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GPS / Map Coordinates (Optional)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = AppConstants.DEMO_GPS_PRIVACY_LABEL,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (uiState.isCapturingGps) {
                            Row(
                                modifier = Modifier.testTag("report_gps_loading"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Reading device GPS coordinates…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val captured = draft.capturedLocation
                        if (captured != null && captured.isValid) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("report_captured_coordinates_summary"),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Coordinates: ${GeoCoordinateValidator.formatCoordinates(captured.latitude, captured.longitude)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val accuracyLine = if (captured.source == LocationSource.GPS) {
                                    val precisionTag = if (uiState.isApproximateGpsOnly) "Approximate" else "Precise"
                                    "Source: ${captured.source.label} ($precisionTag • ${GeoCoordinateValidator.formatAccuracy(captured.accuracyMeters)})"
                                } else {
                                    "Source: ${captured.source.label}"
                                }
                                Text(
                                    text = accuracyLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Captured: ${GeoCoordinateValidator.formatCapturedAt(captured.capturedAtEpochMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = AppConstants.DEMO_GPS_PLACEHOLDER_LABEL,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("report_gps_placeholder_card")
                            )
                        }

                        if (!errors.coordinateError.isNullOrBlank()) {
                            Text(
                                text = errors.coordinateError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("report_coordinate_error")
                            )
                        }

                        if (!uiState.gpsErrorMessage.isNullOrBlank()) {
                            val reason = uiState.gpsErrorReason
                            val primaryLabel = when {
                                uiState.gpsPermissionStatus == LocationPermissionStatus.PERMANENTLY_DENIED ->
                                    "Open App Settings"
                                reason == LocationFailureReason.GPS_DISABLED ->
                                    "Location Settings"
                                reason == LocationFailureReason.PERMISSION_DENIED ->
                                    "Allow Permission"
                                else -> "Retry GPS"
                            }
                            LocationStatusNoticeCard(
                                title = when (reason) {
                                    LocationFailureReason.PERMISSION_DENIED -> "GPS Permission Denied"
                                    LocationFailureReason.GPS_DISABLED -> "GPS / Location Services Off"
                                    LocationFailureReason.TIMEOUT -> "GPS Request Timed Out"
                                    LocationFailureReason.INVALID_COORDINATES -> "Invalid Coordinates"
                                    else -> "GPS Capture Unavailable"
                                },
                                message = uiState.gpsErrorMessage,
                                primaryActionLabel = primaryLabel,
                                onPrimaryAction = {
                                    when {
                                        uiState.gpsPermissionStatus == LocationPermissionStatus.PERMANENTLY_DENIED ->
                                            onOpenAppSettingsClick()
                                        reason == LocationFailureReason.GPS_DISABLED ->
                                            onOpenDeviceLocationSettingsClick()
                                        reason == LocationFailureReason.PERMISSION_DENIED ->
                                            onRetryGpsPermissionClick()
                                        else -> onUseCurrentGpsClick()
                                    }
                                },
                                secondaryActionLabel = "Dismiss",
                                onSecondaryAction = onClearGpsError,
                                testTag = "report_gps_error_card"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onUseCurrentGpsClick,
                                enabled = !uiState.isCapturingGps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag(
                                        if (captured == null) "report_use_gps_button"
                                        else "report_recapture_gps_button"
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (captured == null) "Use Current GPS" else "Recapture GPS")
                            }

                            OutlinedButton(
                                onClick = onSelectOnMapClick,
                                enabled = !uiState.isCapturingGps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("report_select_on_map_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddLocationAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Select on Map")
                            }
                        }

                        if (captured != null) {
                            OutlinedButton(
                                onClick = onRemoveCoordinatesClick,
                                enabled = !uiState.isCapturingGps,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("report_remove_coords_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove Coordinates")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard {
                Text(
                    text = "4. Date & Approximate Time *",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Just now", "Earlier today", "Yesterday evening").forEach { preset ->
                        FilterChip(
                            selected = draft.incidentDateTimeLabel == preset,
                            onClick = { onDateTimeChange(preset) },
                            label = { Text(preset) }
                        )
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Date")
                    }
                }

                OutlinedTextField(
                    value = draft.incidentDateTimeLabel,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.DATE_TIME_MAX_LENGTH + 10) {
                            onDateTimeChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_datetime_input"),
                    label = { Text("Date & Approximate Time *") },
                    placeholder = { Text("e.g., 04 Dec 2026, 09:30 AM") },
                    isError = errors.dateTimeError != null,
                    supportingText = errors.dateTimeError?.let { msg ->
                        { Text(msg, modifier = Modifier.testTag("report_datetime_error")) }
                    },
                    singleLine = true
                )
            }
        }

        item {
            SectionCard {
                Text(
                    text = "5. Additional Notes & Evidence (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = draft.additionalNotes,
                    onValueChange = {
                        if (it.length <= CitizenReportFormLimits.ADDITIONAL_NOTES_MAX_LENGTH + 10) {
                            onAdditionalNotesChange(it)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_notes_input"),
                    label = { Text("Optional Additional Notes") },
                    placeholder = { Text("Any safe observations (e.g., wind direction, trail condition)…") },
                    isError = errors.additionalNotesError != null,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errors.additionalNotesError ?: "Optional context",
                                modifier = Modifier.weight(1f)
                            )
                            Text("${draft.additionalNotes.trim().length}/${CitizenReportFormLimits.ADDITIONAL_NOTES_MAX_LENGTH}")
                        }
                    },
                    minLines = 2,
                    maxLines = 4
                )

                EvidencePreviewCard(
                    localFilePath = draft.evidence?.localFilePath,
                    displayName = draft.evidence?.displayName,
                    fallbackNote = "No photo attached. You may select an image from your device or attach a sample demo placeholder.",
                    isDemoPlaceholder = draft.evidence?.isDemoPlaceholder == true
                )

                if (!uiState.evidenceError.isNullOrBlank()) {
                    Text(
                        text = uiState.evidenceError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("report_evidence_error")
                    )
                }

                if (uiState.isImportingEvidence) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Preparing local image preview…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !uiState.isImportingEvidence,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_pick_evidence_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (draft.evidence == null) "Select Photo" else "Replace")
                    }

                    if (draft.evidence != null) {
                        OutlinedButton(
                            onClick = onRemoveEvidence,
                            enabled = !uiState.isImportingEvidence,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("report_remove_evidence_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove attached evidence",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUsePlaceholderEvidence,
                            enabled = !uiState.isImportingEvidence,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_placeholder_evidence_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Demo Placeholder")
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onReviewClick,
                enabled = !uiState.isImportingEvidence,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("report_review_button")
            ) {
                Text("Review Report")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val dateFormatted = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                                .format(Date(millis))
                            val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                .format(Date())
                            onDateTimeChange("$dateFormatted, $timeFormatted")
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Use Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun CitizenReportValidationErrors.locationErrorOrHint(error: String?): String =
    error ?: "Required: forest zone, range, or sector name"

@Composable
private fun SectionCard(
    content: @Composable () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}
