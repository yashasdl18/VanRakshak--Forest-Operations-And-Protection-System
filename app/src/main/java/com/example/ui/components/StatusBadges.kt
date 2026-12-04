package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.TaskStatus
import com.example.ui.theme.VanRakshakThemeExtras

fun categoryIcon(category: IncidentCategory): ImageVector = when (category) {
    IncidentCategory.FOREST_FIRE -> Icons.Outlined.LocalFireDepartment
    IncidentCategory.WILDLIFE_CONFLICT -> Icons.Outlined.Pets
    IncidentCategory.ILLEGAL_LOGGING -> Icons.Outlined.Forest
    IncidentCategory.POACHING_SUSPICION -> Icons.Outlined.Shield
    IncidentCategory.ENCROACHMENT -> Icons.Outlined.Gavel
    IncidentCategory.OTHER -> Icons.AutoMirrored.Outlined.HelpOutline
}

@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val extras = VanRakshakThemeExtras.colors
    val (bg, fg, icon) = when (priority) {
        Priority.CRITICAL -> Triple(extras.dangerContainer, extras.onDangerContainer, Icons.Outlined.Dangerous)
        Priority.HIGH -> Triple(extras.warningContainer, extras.onWarningContainer, Icons.Outlined.WarningAmber)
        Priority.MEDIUM -> Triple(extras.infoContainer, extras.onInfoContainer, Icons.Outlined.ReportProblem)
        Priority.LOW -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.Schedule)
    }
    SemanticBadge(label = priority.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun IncidentStatusBadge(status: IncidentStatus, modifier: Modifier = Modifier) {
    val extras = VanRakshakThemeExtras.colors
    val (bg, fg, icon) = when (status) {
        IncidentStatus.SUBMITTED -> Triple(extras.infoContainer, extras.onInfoContainer, Icons.Outlined.Schedule)
        IncidentStatus.PENDING -> Triple(extras.warningContainer, extras.onWarningContainer, Icons.Outlined.HourglassTop)
        IncidentStatus.ASSIGNED -> Triple(extras.infoContainer, extras.onInfoContainer, Icons.Outlined.AssignmentInd)
        IncidentStatus.UNDER_INVESTIGATION -> Triple(extras.warningContainer, extras.onWarningContainer, Icons.Outlined.Search)
        IncidentStatus.RESOLVED -> Triple(extras.successContainer, extras.onSuccessContainer, Icons.Outlined.CheckCircle)
        IncidentStatus.REJECTED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.Close)
    }
    SemanticBadge(label = status.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun TaskStatusBadge(status: TaskStatus, modifier: Modifier = Modifier) {
    val extras = VanRakshakThemeExtras.colors
    val (bg, fg, icon) = when (status) {
        TaskStatus.PENDING -> Triple(extras.warningContainer, extras.onWarningContainer, Icons.Outlined.HourglassTop)
        TaskStatus.IN_PROGRESS -> Triple(extras.infoContainer, extras.onInfoContainer, Icons.Outlined.Sync)
        TaskStatus.ASSIGNED -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Outlined.AssignmentInd)
        TaskStatus.COMPLETED -> Triple(extras.successContainer, extras.onSuccessContainer, Icons.Outlined.Verified)
    }
    SemanticBadge(label = status.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun SemanticBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.extraSmall,
        border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
