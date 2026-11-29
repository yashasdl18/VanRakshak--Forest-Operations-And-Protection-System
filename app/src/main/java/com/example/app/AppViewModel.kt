package com.example.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.DemoRole
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.service.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val unreadNotificationCount: StateFlow<Int> = preferences
        .map { prefs ->
            MockVanRakshakData.notifications.count { notification ->
                !notification.read && !prefs.readNotificationIds.contains(notification.id)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MockVanRakshakData.notifications.count { !it.read }
        )

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setDemoRole(role: DemoRole) {
        viewModelScope.launch {
            preferencesRepository.setDemoRole(role)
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
        viewModelScope.launch {
            val allIds = MockVanRakshakData.notifications.map { it.id }
            preferencesRepository.markAllNotificationsRead(allIds)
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
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(preferencesRepository) as T
        }
    }
}
