package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.model.SessionState
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.VanRakshakBrandMark
import com.example.ui.theme.VanRakshakThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    authSession: SessionState.Authenticated,
    preferences: UserPreferences,
    canAccessSystemSettings: Boolean,
    onSwitchDemoRole: (UserRole) -> Unit,
    onRestoreOriginalUser: () -> Unit,
    onUpdateDisplayName: (String) -> Result<Unit>,
    onResetProfile: () -> Unit,
    onSimulateSessionExpiration: () -> Unit,
    onLogout: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenSettings: () -> Unit,
    onResetOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    val user = authSession.user
    val effectiveRole = authSession.effectiveRole

    var editedName by remember(user.id) { mutableStateOf(user.fullName) }
    var nameError by remember(user.id) { mutableStateOf<String?>(null) }
    var nameFeedback by remember(user.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(user.id, user.fullName) {
        editedName = user.fullName
    }

    var showResetOnboardingConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("profile_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VanRakshakBrandMark(size = 32.dp)
                        Text(
                            text = "Profile & Demo Identity",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (canAccessSystemSettings) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSettings)
                                .testTag("profile_open_settings_button"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, extras.border)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Open system settings",
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            item {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(58.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = user.initials,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = user.fullName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("profile_full_name")
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = user.accountType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(effectiveRole.displayName)
                                        if (!user.designation.isNullOrBlank()) {
                                            append(" • ")
                                            append(user.designation)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = user.department,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = extras.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "@${user.username} • ${user.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = user.accountStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.success
                            )
                        }
                    }
                }
            }

            item {
                EditDemoProfileCard(
                    editedName = editedName,
                    nameError = nameError,
                    nameFeedback = nameFeedback,
                    onNameChange = {
                        editedName = it
                        nameError = null
                        nameFeedback = null
                    },
                    onSaveName = {
                        onUpdateDisplayName(editedName).fold(
                            onSuccess = {
                                nameError = null
                                nameFeedback = "Display name updated for this demo account."
                            },
                            onFailure = { err ->
                                nameError = err.message ?: "Invalid display name."
                                nameFeedback = null
                            }
                        )
                    },
                    onResetProfile = {
                        onResetProfile()
                        nameError = null
                        nameFeedback = "Profile reset to original demo values."
                    }
                )
            }

            item {
                SessionStatusCard(
                    authSession = authSession,
                    onSimulateExpiration = onSimulateSessionExpiration
                )
            }

            item {
                DemoRoleSwitcherCard(
                    authSession = authSession,
                    onSwitchDemoRole = onSwitchDemoRole,
                    onRestoreOriginalUser = onRestoreOriginalUser
                )
            }

            item {
                PreferencesCard(
                    preferences = preferences,
                    onToggleNotifications = onToggleNotifications,
                    onSelectThemeMode = onSelectThemeMode
                )
            }

            item {
                InfoControlsCard(
                    onShowAbout = {
                        infoDialogTitle = "About VanRakshak"
                        infoDialogBody =
                            "VanRakshak (${AppConstants.APP_VERSION}) is an independent Computer Science student prototype demonstrating workflows for a Forest Operations & Protection Management System.\n\nIt is NOT affiliated with or endorsed by any government organization."
                    },
                    onShowPrivacy = {
                        infoDialogTitle = "Privacy Information"
                        infoDialogBody =
                            "Phase 2 collects zero real personal data and never stores plaintext passwords.\n\nOnly non-sensitive local demo preferences and simulated session identifiers are persisted in DataStore."
                    },
                    onShowHelp = {
                        infoDialogTitle = "Help & Support"
                        infoDialogBody =
                            "Phase 2 adds demonstration authentication, role-based access control (Citizen, Forest Officer, Administrator), route guards, and per-user demo profile editing.\n\nReal backend APIs and live reporting are planned for Phase 3."
                    },
                    onRequestOnboardingReset = { showResetOnboardingConfirm = true }
                )
            }

            item {
                Button(
                    onClick = { showLogoutConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.danger,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Log Out of Demo Session")
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showLogoutConfirm) {
        ConfirmationDialog(
            title = "Log Out?",
            message = "This will end your current demonstration session and return you to the login screen.",
            confirmLabel = "Log Out",
            confirmTestTag = "confirm_logout_button",
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }

    if (showResetOnboardingConfirm) {
        ConfirmationDialog(
            title = "Reset Onboarding?",
            message = "This will clear the local onboarding completion flag and return you to the onboarding slides.",
            confirmLabel = "Reset Onboarding",
            confirmTestTag = "confirm_reset_onboarding_button",
            onConfirm = {
                showResetOnboardingConfirm = false
                onResetOnboarding()
            },
            onDismiss = { showResetOnboardingConfirm = false }
        )
    }

    if (infoDialogTitle != null && infoDialogBody != null) {
        AlertDialog(
            onDismissRequest = {
                infoDialogTitle = null
                infoDialogBody = null
            },
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody!!) },
            confirmButton = {
                Button(
                    onClick = {
                        infoDialogTitle = null
                        infoDialogBody = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun EditDemoProfileCard(
    editedName: String,
    nameError: String?,
    nameFeedback: String?,
    onNameChange: (String) -> Unit,
    onSaveName: () -> Unit,
    onResetProfile: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Edit Own Profile (Demo Only)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Customizes display name for the active demo account only without affecting other demo users.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = editedName,
                onValueChange = onNameChange,
                label = { Text("Display Name") },
                isError = nameError != null,
                supportingText = nameError?.let { msg ->
                    { Text(msg, modifier = Modifier.testTag("profile_name_error")) }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_display_name_input")
            )
            if (!nameFeedback.isNullOrBlank()) {
                Text(
                    text = nameFeedback,
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.success,
                    modifier = Modifier.testTag("profile_name_feedback")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSaveName,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("profile_save_name_button")
                ) {
                    Text("Save Name")
                }
                OutlinedButton(
                    onClick = onResetProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("profile_reset_button")
                ) {
                    Text("Reset Demo Values")
                }
            }
        }
    }
}

@Composable
private fun SessionStatusCard(
    authSession: SessionState.Authenticated,
    onSimulateExpiration: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val formatter = remember { SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()) }
    val issuedLabel = remember(authSession.session.issuedAtEpochMillis) {
        formatter.format(Date(authSession.session.issuedAtEpochMillis))
    }
    val expiresLabel = remember(authSession.session.expiresAtEpochMillis) {
        formatter.format(Date(authSession.session.expiresAtEpochMillis))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Demo Session Information",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Persistence: ${if (authSession.session.rememberSession) "Remembered locally (no password stored)" else "In-memory session only"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Signed in: $issuedLabel • Expires: $expiresLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onSimulateExpiration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("simulate_session_expired_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.HourglassBottom,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simulate Session Expiration")
            }
        }
    }
}

@Composable
private fun DemoRoleSwitcherCard(
    authSession: SessionState.Authenticated,
    onSwitchDemoRole: (UserRole) -> Unit,
    onRestoreOriginalUser: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val activeRole = authSession.effectiveRole

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = AppConstants.DEMO_ROLE_SWITCH_LABEL,
                style = MaterialTheme.typography.labelSmall,
                color = extras.warning
            )
            Text(
                text = "Demo Role Switcher",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            DemoDisclaimerBanner(
                title = "Centralized RBAC Demo Preview",
                subtitle = "Updates active role permissions, dashboard experience, and navigation menus dynamically."
            )

            UserRole.entries.forEach { role ->
                val selected = role == activeRole
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSwitchDemoRole(role) }
                        .testTag("role_option_${role.name.lowercase()}"),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.background,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else extras.border
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSwitchDemoRole(role) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = role.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = role.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (authSession.isRoleSwitched) {
                OutlinedButton(
                    onClick = onRestoreOriginalUser,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("restore_original_user_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return to Original User (${authSession.originalUser.role.displayName})")
                }
            }
        }
    }
}

@Composable
fun PreferencesCard(
    preferences: UserPreferences,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit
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
            Text(
                text = "App Preferences",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Demo Notifications Preference",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Local preference only (no push service)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = preferences.notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    modifier = Modifier.testTag("settings_notifications_switch")
                )
            }

            HorizontalDivider(color = extras.border)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Theme Preference",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = preferences.themeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectThemeMode(mode) }
                                .testTag("theme_mode_${mode.name.lowercase()}"),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else extras.border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (mode) {
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                        ThemeMode.SYSTEM -> "System"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfoControlsCard(
    onShowAbout: () -> Unit,
    onShowPrivacy: () -> Unit,
    onShowHelp: () -> Unit,
    onRequestOnboardingReset: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Information & Controls",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            SettingsRowItem(
                icon = Icons.Outlined.Info,
                title = "About VanRakshak",
                subtitle = "Project context & non-affiliation notice",
                onClick = onShowAbout
            )
            SettingsRowItem(
                icon = Icons.Outlined.PrivacyTip,
                title = "Privacy Information",
                subtitle = "Local demo storage & zero passwords persisted",
                onClick = onShowPrivacy
            )
            SettingsRowItem(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = "Help & Support",
                subtitle = "Phase 2 demo auth & RBAC prototype notes",
                onClick = onShowHelp
            )
            SettingsRowItem(
                icon = Icons.Outlined.RestartAlt,
                title = "Reset Onboarding",
                subtitle = "Replay the 3-slide welcome walkthrough",
                onClick = onRequestOnboardingReset,
                modifier = Modifier.testTag("reset_onboarding_button")
            )

            HorizontalDivider(color = extras.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "App Version",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = AppConstants.APP_VERSION,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
