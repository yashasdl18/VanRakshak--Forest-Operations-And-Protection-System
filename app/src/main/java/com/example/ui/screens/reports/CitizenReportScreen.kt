package com.example.ui.screens.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.constants.NavRoutes
import com.example.core.location.LocationPermissionStatus
import com.example.core.model.SessionState
import com.example.core.service.PermissionService
import com.example.core.util.GeoCoordinateValidator
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.LocationPermissionRationaleDialog
import com.example.ui.components.openAppLocationSettings
import com.example.ui.components.openDeviceLocationSettings
import com.example.ui.components.rememberLocationPermissionRequester
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.screens.reports.components.ReportForm

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitizenReportScreen(
    viewModel: CitizenReportViewModel,
    authSession: SessionState.Authenticated,
    onNavigateToReview: () -> Unit,
    onNavigateToMapPicker: () -> Unit,
    onBack: () -> Unit,
    onReturnDashboard: () -> Unit
) {
    if (!PermissionService.canCreateCitizenReport(authSession.effectiveRole)) {
        AccessDeniedScreen(
            attemptedRoute = NavRoutes.CITIZEN_REPORT,
            activeRole = authSession.effectiveRole,
            onReturnDashboard = onReturnDashboard
        )
        return
    }

    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showGpsRationaleDialog by remember { mutableStateOf(false) }

    val permissionRequester = rememberLocationPermissionRequester(context) { status ->
        viewModel.onGpsPermissionResult(status, captureOnGrant = true)
    }

    val onUseCurrentGpsClick: () -> Unit = {
        val status = viewModel.refreshGpsPermissionStatus()
        when (status) {
            LocationPermissionStatus.GRANTED_PRECISE,
            LocationPermissionStatus.GRANTED_APPROXIMATE -> {
                viewModel.captureCurrentGpsLocation(
                    preferPrecise = status == LocationPermissionStatus.GRANTED_PRECISE
                )
            }
            LocationPermissionStatus.PERMANENTLY_DENIED -> {
                viewModel.onGpsPermissionResult(LocationPermissionStatus.PERMANENTLY_DENIED)
            }
            LocationPermissionStatus.DENIED_CAN_RETRY,
            LocationPermissionStatus.UNKNOWN -> {
                if (permissionRequester.shouldShowRationale(true)) {
                    showGpsRationaleDialog = true
                } else {
                    permissionRequester.launchRequest(true)
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        if (uiState.draft.hasAnyInput) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = uiState.draft.hasAnyInput) {
        showDiscardDialog = true
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "New Incident Report",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("citizen_report_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("citizen_report_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            ReportForm(
                uiState = uiState,
                onSelectCategory = viewModel::selectCategory,
                onTitleChange = viewModel::updateTitle,
                onDescriptionChange = viewModel::updateDescription,
                onLocationAreaChange = viewModel::updateLocationAreaOrZone,
                onLocalityChange = viewModel::updateVillageOrLocality,
                onLandmarkChange = viewModel::updateLandmark,
                onLocationNotesChange = viewModel::updateLocationNotes,
                onDateTimeChange = viewModel::updateDateTimeLabel,
                onAdditionalNotesChange = viewModel::updateAdditionalNotes,
                onPickImageResult = viewModel::attachPickedEvidence,
                onUsePlaceholderEvidence = viewModel::attachDemoPlaceholderEvidence,
                onRemoveEvidence = viewModel::removeEvidence,
                onUseCurrentGpsClick = onUseCurrentGpsClick,
                onSelectOnMapClick = onNavigateToMapPicker,
                onRemoveCoordinatesClick = viewModel::removeCapturedLocation,
                onOpenAppSettingsClick = { openAppLocationSettings(context) },
                onOpenDeviceLocationSettingsClick = { openDeviceLocationSettings(context) },
                onRetryGpsPermissionClick = { permissionRequester.launchRequest(true) },
                onClearGpsError = viewModel::clearGpsError,
                onReviewClick = {
                    if (viewModel.validateAndProceedToReview()) {
                        onNavigateToReview()
                    }
                }
            )
        }
    }

    if (showGpsRationaleDialog) {
        LocationPermissionRationaleDialog(
            title = "Attach GPS Location to Report?",
            message = "VanRakshak only accesses device location while you are actively submitting a report to attach coordinates. You can decline and continue with manual location entry.",
            onContinue = {
                showGpsRationaleDialog = false
                permissionRequester.launchRequest(true)
            },
            onDismiss = {
                showGpsRationaleDialog = false
                viewModel.onGpsPermissionResult(LocationPermissionStatus.DENIED_CAN_RETRY, captureOnGrant = false)
            }
        )
    }

    val pendingReplacement = uiState.pendingCoordinateReplacement
    if (pendingReplacement != null) {
        val currentCoords = uiState.draft.capturedLocation?.let {
            GeoCoordinateValidator.formatCoordinates(it.latitude, it.longitude)
        } ?: "Existing coordinates"
        val newCoords = GeoCoordinateValidator.formatCoordinates(
            pendingReplacement.latitude,
            pendingReplacement.longitude
        )
        ConfirmationDialog(
            title = "Replace Existing Coordinates?",
            message = "Replace $currentCoords with $newCoords (${pendingReplacement.source.label})?",
            confirmLabel = "Replace Coordinates",
            dismissLabel = "Keep Existing",
            confirmTestTag = "confirm_replace_coords_button",
            onConfirm = viewModel::confirmPendingCoordinateReplacement,
            onDismiss = viewModel::dismissPendingCoordinateReplacement
        )
    }

    if (showDiscardDialog) {
        ConfirmationDialog(
            title = "Leave Incident Report?",
            message = "Your current draft entries will be discarded if you leave without saving.",
            confirmLabel = "Leave Form",
            dismissLabel = "Continue Editing",
            confirmTestTag = "confirm_discard_report_button",
            onConfirm = {
                showDiscardDialog = false
                viewModel.startNewDraft(null)
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
}
