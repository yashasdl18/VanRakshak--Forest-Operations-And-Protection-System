package com.example.core.service

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AuthSession
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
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
    suspend fun setThemeMode(themeMode: ThemeMode): Result<Unit>
    suspend fun setNotificationsEnabled(enabled: Boolean): Result<Unit>
    suspend fun markNotificationRead(notificationId: String): Result<Unit>
    suspend fun markAllNotificationsRead(notificationIds: Collection<String>): Result<Unit>
    suspend fun saveSession(session: AuthSession?): Result<Unit>
    suspend fun clearSessionOnly(): Result<Unit>
    suspend fun setCustomDisplayName(userId: String, displayName: String): Result<Unit>
    suspend fun resetCustomDisplayName(userId: String): Result<Unit>
    suspend fun resetDemoPreferences(): Result<Unit>
    fun clearStorageWarning()
}

/**
 * Local DataStore repository for non-sensitive preferences and DEMO session metadata.
 * NEVER stores passwords or real credentials.
 */
class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val READ_NOTIFICATION_IDS = stringSetPreferencesKey("read_notification_ids")
        val CUSTOM_DISPLAY_NAMES = stringSetPreferencesKey("custom_display_names")

        // Demo session metadata only (passwords are NEVER persisted)
        val SESSION_USER_ID = stringPreferencesKey("session_user_id")
        val SESSION_ACTIVE_ROLE = stringPreferencesKey("session_active_role")
        val SESSION_ORIGINAL_USER_ID = stringPreferencesKey("session_original_user_id")
        val SESSION_REMEMBER = booleanPreferencesKey("session_remember")
        val SESSION_ISSUED_AT = longPreferencesKey("session_issued_at")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at")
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
                    themeMode = parseEnumOrDefault(
                        prefs[Keys.THEME_MODE],
                        memoryFallback.value.themeMode
                    ),
                    notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED]
                        ?: memoryFallback.value.notificationsEnabled,
                    readNotificationIds = prefs[Keys.READ_NOTIFICATION_IDS]
                        ?: memoryFallback.value.readNotificationIds,
                    customDisplayNames = parseDisplayNameMap(prefs[Keys.CUSTOM_DISPLAY_NAMES])
                        .ifEmpty { memoryFallback.value.customDisplayNames },
                    persistedUserId = prefs[Keys.SESSION_USER_ID],
                    persistedActiveRole = parseNullableEnum<UserRole>(prefs[Keys.SESSION_ACTIVE_ROLE]),
                    persistedOriginalUserId = prefs[Keys.SESSION_ORIGINAL_USER_ID],
                    persistedRememberSession = prefs[Keys.SESSION_REMEMBER] ?: true,
                    persistedIssuedAtMillis = prefs[Keys.SESSION_ISSUED_AT] ?: 0L,
                    persistedExpiresAtMillis = prefs[Keys.SESSION_EXPIRES_AT] ?: 0L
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

    override suspend fun saveSession(session: AuthSession?): Result<Unit> {
        if (session == null || !session.rememberSession) {
            return clearSessionOnly()
        }
        return safeUpdate(
            updateMemory = {
                it.copy(
                    persistedUserId = session.userId,
                    persistedActiveRole = session.activeRole,
                    persistedOriginalUserId = session.originalUserId,
                    persistedRememberSession = session.rememberSession,
                    persistedIssuedAtMillis = session.issuedAtEpochMillis,
                    persistedExpiresAtMillis = session.expiresAtEpochMillis
                )
            },
            updateStore = { prefs ->
                prefs[Keys.SESSION_USER_ID] = session.userId
                prefs[Keys.SESSION_ACTIVE_ROLE] = session.activeRole.name
                prefs[Keys.SESSION_ORIGINAL_USER_ID] = session.originalUserId
                prefs[Keys.SESSION_REMEMBER] = session.rememberSession
                prefs[Keys.SESSION_ISSUED_AT] = session.issuedAtEpochMillis
                prefs[Keys.SESSION_EXPIRES_AT] = session.expiresAtEpochMillis
            }
        )
    }

    override suspend fun clearSessionOnly(): Result<Unit> =
        safeUpdate(
            updateMemory = {
                it.copy(
                    persistedUserId = null,
                    persistedActiveRole = null,
                    persistedOriginalUserId = null,
                    persistedIssuedAtMillis = 0L,
                    persistedExpiresAtMillis = 0L
                )
            },
            updateStore = { prefs ->
                prefs.remove(Keys.SESSION_USER_ID)
                prefs.remove(Keys.SESSION_ACTIVE_ROLE)
                prefs.remove(Keys.SESSION_ORIGINAL_USER_ID)
                prefs.remove(Keys.SESSION_REMEMBER)
                prefs.remove(Keys.SESSION_ISSUED_AT)
                prefs.remove(Keys.SESSION_EXPIRES_AT)
            }
        )

    override suspend fun setCustomDisplayName(userId: String, displayName: String): Result<Unit> {
        val cleaned = displayName.trim()
        if (cleaned.isEmpty()) return resetCustomDisplayName(userId)
        return safeUpdate(
            updateMemory = {
                it.copy(customDisplayNames = it.customDisplayNames + (userId to cleaned))
            },
            updateStore = { prefs ->
                val map = parseDisplayNameMap(prefs[Keys.CUSTOM_DISPLAY_NAMES]).toMutableMap()
                map[userId] = cleaned
                prefs[Keys.CUSTOM_DISPLAY_NAMES] = serializeDisplayNameMap(map)
            }
        )
    }

    override suspend fun resetCustomDisplayName(userId: String): Result<Unit> =
        safeUpdate(
            updateMemory = {
                it.copy(customDisplayNames = it.customDisplayNames - userId)
            },
            updateStore = { prefs ->
                val map = parseDisplayNameMap(prefs[Keys.CUSTOM_DISPLAY_NAMES]).toMutableMap()
                map.remove(userId)
                prefs[Keys.CUSTOM_DISPLAY_NAMES] = serializeDisplayNameMap(map)
            }
        )

    override suspend fun resetDemoPreferences(): Result<Unit> =
        safeUpdate(
            updateMemory = {
                UserPreferences(onboardingCompleted = false)
            },
            updateStore = { prefs ->
                prefs.clear()
                prefs[Keys.ONBOARDING_COMPLETED] = false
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

    private fun parseDisplayNameMap(rawSet: Set<String>?): Map<String, String> {
        if (rawSet.isNullOrEmpty()) return emptyMap()
        val result = mutableMapOf<String, String>()
        rawSet.forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.length - 1) {
                val key = entry.substring(0, idx).trim()
                val value = entry.substring(idx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    result[key] = value
                }
            }
        }
        return result
    }

    private fun serializeDisplayNameMap(map: Map<String, String>): Set<String> =
        map.entries.map { (k, v) -> "$k=$v" }.toSet()

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(
        rawValue: String?,
        defaultValue: T
    ): T {
        if (rawValue.isNullOrBlank()) return defaultValue
        return enumValues<T>().firstOrNull { it.name == rawValue } ?: defaultValue
    }

    private inline fun <reified T : Enum<T>> parseNullableEnum(rawValue: String?): T? {
        if (rawValue.isNullOrBlank()) return null
        return enumValues<T>().firstOrNull { it.name == rawValue }
    }
}
