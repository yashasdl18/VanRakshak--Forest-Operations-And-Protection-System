package com.example.core.service

import com.example.core.constants.AppConstants
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.AuthSession
import com.example.core.model.DemoUser
import com.example.core.model.SessionState
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import kotlinx.coroutines.delay

sealed interface AuthError {
    data class ValidationError(val message: String) : AuthError
    data class InvalidCredentials(val message: String) : AuthError
}

data class DemoCredentialEntry(
    val user: DemoUser,
    val demoUsername: String,
    val demoPasswordHint: String
)

interface AuthService {
    fun getDemoCredentialEntries(): List<DemoCredentialEntry>
    fun getDemoUserDirectory(): List<DemoUser>
    fun getUserById(userId: String): DemoUser?
    fun getUserForRole(role: UserRole): DemoUser
    suspend fun login(
        usernameOrEmail: String,
        password: String,
        rememberSession: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<AuthSession>

    fun quickDemoLogin(
        role: UserRole,
        rememberSession: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): AuthSession

    fun resolveSessionState(
        preferences: UserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): SessionState
}

/**
 * In-memory demonstration authentication service.
 * Passwords are checked in memory only and NEVER written to persistent storage.
 */
class MockAuthService(
    private val simulatedDelayMillis: Long = 220L
) : AuthService {

    private val demoUsersById: Map<String, DemoUser> =
        MockVanRakshakData.primaryAuthDemoUsers.associateBy { it.id }

    // Demo-only in-memory credential table (never persisted)
    private val credentialSecrets: Map<String, String> = mapOf(
        "citizen" to "Citizen@123",
        "officer" to "Officer@123",
        "admin" to "Admin@123"
    )

    override fun getDemoCredentialEntries(): List<DemoCredentialEntry> = listOf(
        DemoCredentialEntry(
            user = MockVanRakshakData.citizenDemoUser,
            demoUsername = "citizen",
            demoPasswordHint = "Citizen@123"
        ),
        DemoCredentialEntry(
            user = MockVanRakshakData.officerDemoUser,
            demoUsername = "officer",
            demoPasswordHint = "Officer@123"
        ),
        DemoCredentialEntry(
            user = MockVanRakshakData.adminDemoUser,
            demoUsername = "admin",
            demoPasswordHint = "Admin@123"
        )
    )

    override fun getDemoUserDirectory(): List<DemoUser> =
        MockVanRakshakData.demoUsersDirectory

    override fun getUserById(userId: String): DemoUser? = demoUsersById[userId]

    override fun getUserForRole(role: UserRole): DemoUser = when (role) {
        UserRole.CITIZEN -> MockVanRakshakData.citizenDemoUser
        UserRole.FOREST_OFFICER -> MockVanRakshakData.officerDemoUser
        UserRole.ADMINISTRATOR -> MockVanRakshakData.adminDemoUser
    }

    override suspend fun login(
        usernameOrEmail: String,
        password: String,
        rememberSession: Boolean,
        nowMillis: Long
    ): Result<AuthSession> {
        val normalizedUser = usernameOrEmail.trim().lowercase()
        if (normalizedUser.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your demo username."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        if (simulatedDelayMillis > 0L) {
            delay(simulatedDelayMillis)
        }

        val expectedPassword = credentialSecrets[normalizedUser]
        if (expectedPassword == null || expectedPassword != password) {
            return Result.failure(
                IllegalAccessException("Invalid demo credentials. Check username and password or use Demo Access.")
            )
        }

        val user = MockVanRakshakData.primaryAuthDemoUsers.first { it.username == normalizedUser }
        return Result.success(
            AuthSession(
                userId = user.id,
                activeRole = user.role,
                originalUserId = user.id,
                rememberSession = rememberSession,
                issuedAtEpochMillis = nowMillis,
                expiresAtEpochMillis = nowMillis + AppConstants.SESSION_DURATION_MILLIS
            )
        )
    }

    override fun quickDemoLogin(
        role: UserRole,
        rememberSession: Boolean,
        nowMillis: Long
    ): AuthSession {
        val user = getUserForRole(role)
        return AuthSession(
            userId = user.id,
            activeRole = user.role,
            originalUserId = user.id,
            rememberSession = rememberSession,
            issuedAtEpochMillis = nowMillis,
            expiresAtEpochMillis = nowMillis + AppConstants.SESSION_DURATION_MILLIS
        )
    }

    override fun resolveSessionState(
        preferences: UserPreferences,
        nowMillis: Long
    ): SessionState {
        val userId = preferences.persistedUserId
        val activeRole = preferences.persistedActiveRole
        val originalUserId = preferences.persistedOriginalUserId

        if (userId.isNullOrBlank() || activeRole == null || originalUserId.isNullOrBlank()) {
            return SessionState.Unauthenticated
        }

        val baseUser = getUserById(userId)
        val baseOriginalUser = getUserById(originalUserId)
        if (baseUser == null || baseOriginalUser == null) {
            return SessionState.Unauthenticated
        }

        val session = AuthSession(
            userId = userId,
            activeRole = activeRole,
            originalUserId = originalUserId,
            rememberSession = preferences.persistedRememberSession,
            issuedAtEpochMillis = preferences.persistedIssuedAtMillis,
            expiresAtEpochMillis = preferences.persistedExpiresAtMillis
        )

        if (session.expiresAtEpochMillis > 0L && session.isExpired(nowMillis)) {
            return SessionState.Expired(lastUsername = baseUser.username)
        }

        val customizedUser = applyCustomDisplayName(baseUser, preferences.customDisplayNames)
        val customizedOriginal = applyCustomDisplayName(baseOriginalUser, preferences.customDisplayNames)
        return SessionState.Authenticated(
            user = customizedUser,
            originalUser = customizedOriginal,
            session = session
        )
    }

    private fun applyCustomDisplayName(
        user: DemoUser,
        customNames: Map<String, String>
    ): DemoUser {
        val customName = customNames[user.id]?.trim()
        if (customName.isNullOrEmpty()) return user
        val initials = customName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { user.initials }
        return user.copy(fullName = customName, initials = initials)
    }
}
