package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.core.model.AuthState
import com.example.core.model.DemoSession
import com.example.core.model.DemoUser
import com.example.core.model.Permission
import com.example.core.service.PermissionService
import com.example.ui.screens.auth.AccessDeniedScreen

@Composable
fun ProtectedRoute(
    authState: AuthState,
    route: String,
    attemptedArea: String,
    requiredRoleSummary: String,
    requiredPermission: Permission? = null,
    onRequireAuth: () -> Unit,
    onReturnToDashboard: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    content: @Composable (user: DemoUser, session: DemoSession) -> Unit
) {
    when (authState) {
        is AuthState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateView(message = "Checking demo session…")
            }
        }

        is AuthState.Unauthenticated -> {
            LaunchedEffect(authState) {
                onRequireAuth()
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateView(message = "Redirecting to sign in…")
            }
        }

        is AuthState.Authenticated -> {
            val routeAllowed = PermissionService.canAccessRoute(authState.user, route)
            val permAllowed = requiredPermission == null ||
                PermissionService.hasPermission(authState.user, requiredPermission)

            if (routeAllowed && permAllowed) {
                content(authState.user, authState.session)
            } else {
                AccessDeniedScreen(
                    user = authState.user,
                    attemptedArea = attemptedArea,
                    requiredRoleSummary = requiredRoleSummary,
                    onReturnToDashboard = onReturnToDashboard,
                    onNavigateBack = onNavigateBack
                )
            }
        }
    }
}
