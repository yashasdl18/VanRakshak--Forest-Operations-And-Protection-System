package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.app.LoginUiState
import com.example.core.constants.AppConstants
import com.example.core.model.UserRole
import com.example.core.service.DemoCredentialEntry
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.VanRakshakBrandMark
import com.example.ui.theme.VanRakshakThemeExtras

@Composable
fun LoginScreen(
    loginUiState: LoginUiState,
    demoEntries: List<DemoCredentialEntry>,
    isSessionExpired: Boolean,
    expiredUsername: String?,
    onLoginSubmit: (username: String, password: String, rememberSession: Boolean) -> Unit,
    onQuickDemoLogin: (role: UserRole, rememberSession: Boolean) -> Unit,
    onClearAuthError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = VanRakshakThemeExtras.colors
    var username by rememberSaveable { mutableStateOf(expiredUsername.orEmpty()) }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var rememberSession by rememberSaveable { mutableStateOf(true) }
    var usernameValidation by remember { mutableStateOf<String?>(null) }
    var passwordValidation by remember { mutableStateOf<String?>(null) }

    fun attemptLogin() {
        val trimmedUser = username.trim()
        var valid = true
        if (trimmedUser.isEmpty()) {
            usernameValidation = "Username is required."
            valid = false
        } else {
            usernameValidation = null
        }
        if (password.isEmpty()) {
            passwordValidation = "Password is required."
            valid = false
        } else {
            passwordValidation = null
        }
        if (valid) {
            onLoginSubmit(trimmedUser, password, rememberSession)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("login_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .testTag("login_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    LoginBrandHeader()
                }

                item {
                    DemoDisclaimerBanner(
                        title = "DEMO MODE • Portfolio Authentication Prototype",
                        subtitle = AppConstants.DEMO_AUTH_DISCLAIMER
                    )
                }

                if (isSessionExpired) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_expired_banner"),
                            color = extras.warningContainer,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = extras.onWarningContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Demo Session Expired",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = extras.onWarningContainer
                                    )
                                    Text(
                                        text = "Your simulated demo session timed out. Sign in again or use Demo Access below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.onWarningContainer
                                    )
                                }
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
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Sign In (Demo Mode)",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Enter a demonstration username and password, or select a role below to autofill.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    usernameValidation = null
                                    onClearAuthError()
                                },
                                label = { Text("Username or Email") },
                                placeholder = { Text("e.g. citizen, officer, or admin") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null
                                    )
                                },
                                isError = usernameValidation != null,
                                supportingText = usernameValidation?.let { msg ->
                                    {
                                        Text(
                                            text = msg,
                                            modifier = Modifier.testTag("login_username_error")
                                        )
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_username_field")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    passwordValidation = null
                                    onClearAuthError()
                                },
                                label = { Text("Password") },
                                placeholder = { Text("Enter demo password") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.testTag("login_password_visibility_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Outlined.Visibility
                                            },
                                            contentDescription = if (passwordVisible) {
                                                "Hide password"
                                            } else {
                                                "Show password"
                                            }
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                isError = passwordValidation != null,
                                supportingText = passwordValidation?.let { msg ->
                                    {
                                        Text(
                                            text = msg,
                                            modifier = Modifier.testTag("login_password_error")
                                        )
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { attemptLogin() }
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_field")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rememberSession,
                                    onCheckedChange = { rememberSession = it },
                                    modifier = Modifier.testTag("login_remember_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Remember demo session",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Stores session status locally (passwords are never saved).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!loginUiState.errorMessage.isNullOrBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_error_banner"),
                                    color = extras.dangerContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, extras.danger.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = extras.onDangerContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = loginUiState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extras.onDangerContainer
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { attemptLogin() },
                                enabled = !loginUiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (loginUiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Signing In…")
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign In to Demo Workspace")
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Demo Access",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Select a predefined demonstration account to autofill credentials or enter directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(demoEntries, key = { it.user.id }) { entry ->
                    DemoAccountAccessCard(
                        entry = entry,
                        onAutofill = {
                            username = entry.demoUsername
                            password = entry.demoPasswordHint
                            usernameValidation = null
                            passwordValidation = null
                            onClearAuthError()
                        },
                        onQuickEnter = {
                            onQuickDemoLogin(entry.user.role, rememberSession)
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun LoginBrandHeader() {
    val deepForest = VanRakshakThemeExtras.colors.deepForest
    val secondaryGreen = VanRakshakThemeExtras.colors.secondaryGreen
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = deepForest
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.medium
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    VanRakshakBrandMark(
                        size = 42.dp,
                        shieldColor = secondaryGreen,
                        leafColor = Color(0xFFA7F3D0),
                        accentColor = Color.White
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = AppConstants.APP_NAME,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "DEMO MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = AppConstants.APP_DESCRIPTION,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }
    }
}

@Composable
private fun DemoAccountAccessCard(
    entry: DemoCredentialEntry,
    onAutofill: () -> Unit,
    onQuickEnter: () -> Unit
) {
    val extras = VanRakshakThemeExtras.colors
    val user = entry.user
    val roleIcon = when (user.role) {
        UserRole.CITIZEN -> Icons.Outlined.Forest
        UserRole.FOREST_OFFICER -> Icons.Outlined.Shield
        UserRole.ADMINISTRATOR -> Icons.Outlined.AdminPanelSettings
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("demo_account_card_${user.role.name.lowercase()}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = roleIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.role.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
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
                            append(user.fullName)
                            if (!user.designation.isNullOrBlank()) {
                                append(" • ")
                                append(user.designation)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, extras.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "User: ${entry.demoUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Pass: ${entry.demoPasswordHint}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAutofill,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("demo_autofill_${user.role.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Autofill")
                }
                Button(
                    onClick = onQuickEnter,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("demo_quick_enter_${user.role.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quick Enter")
                }
            }
        }
    }
}
