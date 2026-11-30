package com.example.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.AuthSession
import com.example.core.model.Permission
import com.example.core.model.SessionState
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.AuthService
import com.example.core.service.DemoCredentialEntry
import com.example.core.service.PermissionService
import com.example.core.service.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AppViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val authService: AuthService
) : ViewModel() {

    private val inMemorySession = MutableStateFlow<AuthSession?>(null)

    private val _loginUiState = MutableStateFlow(LoginUiState())
    val loginUiState: StateFlow<LoginUiState> = _loginUiState.asStateFlow()

    val demoCredentialEntries: List<DemoCredentialEntry> =
        authService.getDemoCredentialEntries()

    private val _isSessionInitialized = MutableStateFlow(false)
    val isSessionInitialized: StateFlow<Boolean> = _isSessionInitialized.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val sessionState: StateFlow<SessionState> = combine(
        preferencesRepository.preferencesFlow,
        inMemorySession
    ) { prefs, memorySession ->
        _isSessionInitialized.value = true
        val effectivePrefs = if (memorySession != null) {
            prefs.copy(
                persistedUserId = memorySession.userId,
                persistedActiveRole = memorySession.activeRole,
                persistedOriginalUserId = memorySession.originalUserId,
                persistedRememberSession = memorySession.rememberSession,
                persistedIssuedAtMillis = memorySession.issuedAtEpochMillis,
                persistedExpiresAtMillis = memorySession.expiresAtEpochMillis
            )
        } else {
            prefs
        }
        authService.resolveSessionState(effectivePrefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SessionState.Unauthenticated
    )

    val unreadNotificationCount: StateFlow<Int> = combine(
        preferences,
        sessionState
    ) { prefs, session ->
        val role = (session as? SessionState.Authenticated)?.effectiveRole
        PermissionService.visibleNotificationsFor(MockVanRakshakData.notifications, role)
            .count { notification ->
                !notification.read && !prefs.readNotificationIds.contains(notification.id)
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    fun login(
        usernameOrEmail: String,
        password: String,
        rememberSession: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (_loginUiState.value.isLoading) return
        viewModelScope.launch {
            _loginUiState.value = LoginUiState(isLoading = true, errorMessage = null)
            val result = authService.login(
                usernameOrEmail = usernameOrEmail,
                password = password,
                rememberSession = rememberSession
            )
            result.fold(
                onSuccess = { session ->
                    inMemorySession.value = session
                    if (rememberSession) {
                        preferencesRepository.saveSession(session)
                    } else {
                        preferencesRepository.clearSessionOnly()
                    }
                    _loginUiState.value = LoginUiState(isLoading = false, errorMessage = null)
                    onSuccess()
                },
                onFailure = { err ->
                    _loginUiState.value = LoginUiState(
                        isLoading = false,
                        errorMessage = err.message ?: "Unable to sign in with those demo credentials."
                    )
                }
            )
        }
    }

    fun quickDemoLogin(
        role: UserRole,
        rememberSession: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _loginUiState.value = LoginUiState(isLoading = false, errorMessage = null)
            val session = authService.quickDemoLogin(
                role = role,
                rememberSession = rememberSession
            )
            inMemorySession.value = session
            if (rememberSession) {
                preferencesRepository.saveSession(session)
            } else {
                preferencesRepository.clearSessionOnly()
            }
            onSuccess()
        }
    }

    fun clearLoginError() {
        if (_loginUiState.value.errorMessage != null) {
            _loginUiState.value = _loginUiState.value.copy(errorMessage = null)
        }
    }

    fun logout() {
        viewModelScope.launch {
            inMemorySession.value = null
            _loginUiState.value = LoginUiState()
            preferencesRepository.clearSessionOnly()
        }
    }

    fun switchDemoRole(targetRole: UserRole) {
        val current = sessionState.value as? SessionState.Authenticated ?: return
        val targetUser = authService.getUserForRole(targetRole)
        val updatedSession = current.session.copy(
            userId = targetUser.id,
            activeRole = targetRole
        )
        viewModelScope.launch {
            inMemorySession.value = updatedSession
            if (updatedSession.rememberSession) {
                preferencesRepository.saveSession(updatedSession)
            }
        }
    }

    fun restoreOriginalDemoUser() {
        val current = sessionState.value as? SessionState.Authenticated ?: return
        val restoredSession = current.session.copy(
            userId = current.originalUser.id,
            activeRole = current.originalUser.role
        )
        viewModelScope.launch {
            inMemorySession.value = restoredSession
            if (restoredSession.rememberSession) {
                preferencesRepository.saveSession(restoredSession)
            }
        }
    }

    fun simulateSessionExpiration() {
        val current = sessionState.value as? SessionState.Authenticated ?: return
        val expiredSession = current.session.copy(
            expiresAtEpochMillis = System.currentTimeMillis() - 1_000L
        )
        viewModelScope.launch {
            inMemorySession.value = expiredSession
            if (expiredSession.rememberSession) {
                preferencesRepository.saveSession(expiredSession)
            }
        }
    }

    fun updateOwnDisplayName(newName: String): Result<Unit> {
        val current = sessionState.value as? SessionState.Authenticated
            ?: return Result.failure(IllegalStateException("No active demo session."))
        val trimmed = newName.trim()
        if (trimmed.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        viewModelScope.launch {
            preferencesRepository.setCustomDisplayName(current.user.id, trimmed)
        }
        return Result.success(Unit)
    }

    fun resetOwnProfile() {
        val current = sessionState.value as? SessionState.Authenticated ?: return
        viewModelScope.launch {
            preferencesRepository.resetCustomDisplayName(current.user.id)
        }
    }

    fun hasPermission(permission: Permission): Boolean {
        val role = (sessionState.value as? SessionState.Authenticated)?.effectiveRole
        return PermissionService.hasPermission(role, permission)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            preferencesRepository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        val role = (sessionState.value as? SessionState.Authenticated)?.effectiveRole
        val visibleIds = PermissionService.visibleNotificationsFor(
            MockVanRakshakData.notifications,
            role
        ).map { it.id }
        viewModelScope.launch {
            preferencesRepository.markAllNotificationsRead(visibleIds)
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun clearStorageWarning() {
        preferencesRepository.clearStorageWarning()
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val authService: AuthService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(preferencesRepository, authService) as T
        }
    }
}
