package com.example.core.service

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.DemoRole
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.vanRakshakDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vanrakshak_demo_prefs"
)

interface PreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit>
    suspend fun setDemoRole(role: DemoRole): Result<Unit>
    suspend fun setThemeMode(themeMode: ThemeMode): Result<Unit>
    suspend fun setNotificationsEnabled(enabled: Boolean): Result<Unit>
    suspend fun markNotificationRead(notificationId: String): Result<Unit>
    suspend fun markAllNotificationsRead(notificationIds: Collection<String>): Result<Unit>
    suspend fun resetDemoPreferences(): Result<Unit>
    fun clearStorageWarning()
}

class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEMO_ROLE = stringPreferencesKey("demo_role")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val READ_NOTIFICATION_IDS = stringSetPreferencesKey("read_notification_ids")
    }

    private val memoryFallback = MutableStateFlow(UserPreferences())
    private val storageWarning = MutableStateFlow<String?>(null)

    override val preferencesFlow: Flow<UserPreferences> = combine(
        context.vanRakshakDataStore.data
            .catch { exception ->
                if (exception is IOException || exception is CorruptionException) {
                    storageWarning.value =
                        "Local preferences could not be read. Using safe defaults."
                    emit(emptyPreferences())
                } else {
                    storageWarning.value =
                        "Local storage unavailable. Using in-memory session state."
                    emit(emptyPreferences())
                }
            }
            .map { prefs ->
                UserPreferences(
                    onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED]
                        ?: memoryFallback.value.onboardingCompleted,
                    demoRole = parseEnumOrDefault(
                        prefs[Keys.DEMO_ROLE],
                        memoryFallback.value.demoRole
                    ),
                    themeMode = parseEnumOrDefault(
                        prefs[Keys.THEME_MODE],
                        memoryFallback.value.themeMode
                    ),
                    notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED]
                        ?: memoryFallback.value.notificationsEnabled,
                    readNotificationIds = prefs[Keys.READ_NOTIFICATION_IDS]
                        ?: memoryFallback.value.readNotificationIds
                )
            },
        storageWarning
    ) { prefs, warning ->
        prefs.copy(storageErrorMessage = warning)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> =
        safeUpdate(
            updateMemory = { it.copy(onboardingCompleted = completed) },
            updateStore = { it[Keys.ONBOARDING_COMPLETED] = completed }
        )

    override suspend fun setDemoRole(role: DemoRole): Result<Unit> =
        safeUpdate(
            updateMemory = { it.copy(demoRole = role) },
            updateStore = { it[Keys.DEMO_ROLE] = role.name }
        )

    override suspend fun setThemeMode(themeMode: ThemeMode): Result<Unit> =
        safeUpdate(
            updateMemory = { it.copy(themeMode = themeMode) },
            updateStore = { it[Keys.THEME_MODE] = themeMode.name }
        )

    override suspend fun setNotificationsEnabled(enabled: Boolean): Result<Unit> =
        safeUpdate(
            updateMemory = { it.copy(notificationsEnabled = enabled) },
            updateStore = { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
        )

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        safeUpdate(
            updateMemory = {
                it.copy(readNotificationIds = it.readNotificationIds + notificationId)
            },
            updateStore = { prefs ->
                val current = prefs[Keys.READ_NOTIFICATION_IDS] ?: emptySet()
                prefs[Keys.READ_NOTIFICATION_IDS] = current + notificationId
            }
        )

    override suspend fun markAllNotificationsRead(notificationIds: Collection<String>): Result<Unit> =
        safeUpdate(
            updateMemory = {
                it.copy(readNotificationIds = it.readNotificationIds + notificationIds)
            },
            updateStore = { prefs ->
                val current = prefs[Keys.READ_NOTIFICATION_IDS] ?: emptySet()
                prefs[Keys.READ_NOTIFICATION_IDS] = current + notificationIds
            }
        )

    override suspend fun resetDemoPreferences(): Result<Unit> =
        safeUpdate(
            updateMemory = {
                UserPreferences(onboardingCompleted = false)
            },
            updateStore = { prefs ->
                prefs[Keys.ONBOARDING_COMPLETED] = false
                prefs[Keys.READ_NOTIFICATION_IDS] = emptySet()
            }
        )

    override fun clearStorageWarning() {
        storageWarning.value = null
    }

    private suspend fun safeUpdate(
        updateMemory: (UserPreferences) -> UserPreferences,
        updateStore: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ): Result<Unit> {
        memoryFallback.value = updateMemory(memoryFallback.value)
        return try {
            context.vanRakshakDataStore.edit { prefs ->
                updateStore(prefs)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            storageWarning.value =
                "Local preferences could not be saved. Using in-memory session state."
            Result.failure(e)
        }
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(
        rawValue: String?,
        defaultValue: T
    ): T {
        if (rawValue.isNullOrBlank()) return defaultValue
        return enumValues<T>().firstOrNull { it.name == rawValue } ?: defaultValue
    }
}
