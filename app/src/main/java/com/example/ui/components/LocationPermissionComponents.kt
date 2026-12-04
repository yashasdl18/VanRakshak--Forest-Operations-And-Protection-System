package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.core.location.LocationPermissionStatus
import com.example.ui.theme.VanRakshakThemeExtras

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun openAppLocationSettings(context: Context): Boolean = runCatching {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
}.getOrDefault(false)

fun openDeviceLocationSettings(context: Context): Boolean = runCatching {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
}.getOrDefault(false)

class LocationPermissionRequestState(
    val launchRequest: (preferPrecise: Boolean) -> Unit,
    val shouldShowRationale: (preferPrecise: Boolean) -> Boolean
)

@Composable
fun rememberLocationPermissionRequester(
    context: Context,
    onResult: (LocationPermissionStatus) -> Unit
): LocationPermissionRequestState {
    val activity = remember(context) { context.findActivity() }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val status = when {
            fineGranted -> LocationPermissionStatus.GRANTED_PRECISE
            coarseGranted -> LocationPermissionStatus.GRANTED_APPROXIMATE
            else -> {
                val canRetryCoarse = activity?.let {
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        it,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                } ?: false
                val canRetryFine = activity?.let {
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        it,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                } ?: false
                if (canRetryCoarse || canRetryFine) {
                    LocationPermissionStatus.DENIED_CAN_RETRY
                } else {
                    LocationPermissionStatus.PERMANENTLY_DENIED
                }
            }
        }
        onResult(status)
    }

    return remember(launcher, activity) {
        LocationPermissionRequestState(
            launchRequest = { preferPrecise ->
                val permissions = if (preferPrecise) {
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                } else {
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                launcher.launch(permissions)
            },
            shouldShowRationale = { preferPrecise ->
                val target = activity ?: return@LocationPermissionRequestState false
                if (preferPrecise) {
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        target,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) || ActivityCompat.shouldShowRequestPermissionRationale(
                        target,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                } else {
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        target,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                }
            }
        )
    }
}

@Composable
fun LocationPermissionRationaleDialog(
    title: String,
    message: String,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            Button(
                onClick = onContinue,
                modifier = Modifier.testTag("location_rationale_continue_button")
            ) {
                Text("Allow While Using App")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("location_rationale_dismiss_button")
            ) {
                Text("Use Manual Entry")
            }
        }
    )
}

@Composable
fun LocationStatusNoticeCard(
    title: String,
    message: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    isErrorTone: Boolean = true,
    testTag: String = "location_status_notice_card"
) {
    val extras = VanRakshakThemeExtras.colors
    val bgColor = if (isErrorTone) extras.warningContainer else MaterialTheme.colorScheme.secondaryContainer
    val fgColor = if (isErrorTone) extras.onWarningContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val borderColor = if (isErrorTone) extras.warning.copy(alpha = 0.4f) else extras.border

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GpsOff,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = fgColor
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = fgColor
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPrimaryAction,
                        modifier = Modifier.testTag("${testTag}_primary_action")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(primaryActionLabel)
                    }
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        TextButton(
                            onClick = onSecondaryAction,
                            modifier = Modifier.testTag("${testTag}_secondary_action")
                        ) {
                            Text(secondaryActionLabel)
                        }
                    }
                }
            }
        }
    }
}
