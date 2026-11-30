package com.example.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DemoDisclaimerBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    var infoTitle by remember { mutableStateOf<String?>(null) }
    var infoBody by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("System Settings (Demo)") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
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
                .testTag("settings_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    DemoDisclaimerBanner(
                        title = "Demo System Settings (Administrator)",
                        subtitle = "Settings persist safe demo preferences locally without external servers."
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
                            infoTitle = "About VanRakshak"
                            infoBody =
                                "VanRakshak (${AppConstants.APP_VERSION}) is an independent student prototype for a Forest Operations & Protection Management System. It is not affiliated with any government agency."
                        },
                        onShowPrivacy = {
                            infoTitle = "Privacy Information"
                            infoBody =
                                "No real personal data, location, camera, or plaintext passwords are stored in Phase 2."
                        },
                        onShowHelp = {
                            infoTitle = "Help & Support"
                            infoBody =
                                "Use Demo Role Switching on Profile to preview Citizen, Forest Officer, and Administrator permissions."
                        },
                        onRequestOnboardingReset = { showResetConfirm = true }
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        ConfirmationDialog(
            title = "Reset Onboarding?",
            message = "This will clear the local onboarding completion flag and show the onboarding walkthrough again.",
            confirmLabel = "Reset Onboarding",
            onConfirm = {
                showResetConfirm = false
                onResetOnboarding()
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (infoTitle != null && infoBody != null) {
        AlertDialog(
            onDismissRequest = {
                infoTitle = null
                infoBody = null
            },
            title = { Text(infoTitle!!) },
            text = { Text(infoBody!!) },
            confirmButton = {
                Button(
                    onClick = {
                        infoTitle = null
                        infoBody = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}
