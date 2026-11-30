package com.example

import com.example.app.AppContainer
import com.example.core.constants.AppConstants
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.ActivityItem
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.DemoSession
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.MapZone
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.AuthService
import com.example.core.service.DashboardService
import com.example.core.service.DemoAuthDirectory
import com.example.core.service.IncidentService
import com.example.core.service.MockAuthService
import com.example.core.service.PreferencesRepository
import com.example.core.service.TaskService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(isLoaded = true, onboardingCompleted = true)
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferencesFlow: Flow<UserPreferences> = state

    val current: UserPreferences get() = state.value
    var lastSavedPersistedSessionJsonFlag: Boolean? = null

    override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> {
        state.value = state.value.copy(onboardingCompleted = completed)
        return Result.success(Unit)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode): Result<Unit> {
        state.value = state.value.copy(themeMode = themeMode)
        return Result.success(Unit)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean): Result<Unit> {
        state.value = state.value.copy(notificationsEnabled = enabled)
        return Result.success(Unit)
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        state.value = state.value.copy(
            readNotificationIds = state.value.readNotificationIds + notificationId
        )
        return Result.success(Unit)
    }

    override suspend fun markAllNotificationsRead(notificationIds: Collection<String>): Result<Unit> {
        state.value = state.value.copy(
            readNotificationIds = state.value.readNotificationIds + notificationIds
        )
        return Result.success(Unit)
    }

    override suspend fun saveSession(session: DemoSession): Result<Unit> {
        lastSavedPersistedSessionJsonFlag = session.rememberSession
        state.value = state.value.copy(persistedSession = session)
        return Result.success(Unit)
    }

    override suspend fun clearSession(): Result<Unit> {
        state.value = state.value.copy(persistedSession = null)
        return Result.success(Unit)
    }

    override suspend fun saveCustomDisplayName(userId: String, displayName: String?): Result<Unit> {
        val next = state.value.customDisplayNames.toMutableMap()
        val trimmed = displayName?.trim()
        if (trimmed.isNullOrBlank()) {
            next.remove(userId)
        } else {
            next[userId] = trimmed
        }
        state.value = state.value.copy(customDisplayNames = next)
        return Result.success(Unit)
    }

    override suspend fun resetDemoPreferences(): Result<Unit> {
        state.value = state.value.copy(
            onboardingCompleted = false,
            readNotificationIds = emptySet()
        )
        return Result.success(Unit)
    }

    override fun clearStorageWarning() {
        state.value = state.value.copy(storageErrorMessage = null)
    }
}

class ImmediateIncidentService : IncidentService {
    override suspend fun getIncidents(): Result<List<Incident>> =
        Result.success(MockVanRakshakData.incidents)

    override suspend fun getIncidentById(id: String): Result<Incident?> =
        Result.success(MockVanRakshakData.incidents.firstOrNull { it.id == id })
}

class ImmediateTaskService : TaskService {
    override suspend fun getTasks(): Result<List<FieldTask>> =
        Result.success(MockVanRakshakData.tasks)

    override suspend fun getTaskById(id: String): Result<FieldTask?> =
        Result.success(MockVanRakshakData.tasks.firstOrNull { it.id == id })
}

class ImmediateDashboardService : DashboardService {
    override suspend fun getStats(): Result<DashboardStats> =
        Result.success(MockVanRakshakData.dashboardStats)

    override suspend fun getRecentActivity(): Result<List<ActivityItem>> =
        Result.success(MockVanRakshakData.activities)

    override suspend fun getMapZones(): Result<List<MapZone>> =
        Result.success(MockVanRakshakData.mapZones)

    override suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>> =
        Result.success(MockVanRakshakData.demoOfficers)

    override suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>> =
        Result.success(MockVanRakshakData.demoPendingApprovals)
}

class TestAppContainer(
    override val preferencesRepository: PreferencesRepository,
    override val authService: AuthService = MockAuthService(simulatedDelayMillis = 0L)
) : AppContainer {
    override val incidentService: IncidentService = ImmediateIncidentService()
    override val taskService: TaskService = ImmediateTaskService()
    override val dashboardService: DashboardService = ImmediateDashboardService()
}

fun activeSessionFor(
    role: UserRole,
    rememberSession: Boolean = true
): DemoSession {
    val spec = DemoAuthDirectory.findByRole(role)
    val now = System.currentTimeMillis()
    return DemoSession(
        userId = spec.user.userId,
        username = spec.user.username,
        role = spec.user.role,
        rememberSession = rememberSession,
        loginTimestampMillis = now,
        expiresAtMillis = now + AppConstants.SESSION_DURATION_MILLIS,
        originalUserId = spec.user.userId,
        isRolePreviewOverride = false
    )
}
