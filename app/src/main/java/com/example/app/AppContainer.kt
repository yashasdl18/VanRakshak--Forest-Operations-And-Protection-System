package com.example.app

import android.content.Context
import com.example.core.service.AuthService
import com.example.core.service.DashboardService
import com.example.core.service.DataStorePreferencesRepository
import com.example.core.service.IncidentService
import com.example.core.service.MockAuthService
import com.example.core.service.MockDashboardService
import com.example.core.service.MockIncidentService
import com.example.core.service.MockTaskService
import com.example.core.service.PreferencesRepository
import com.example.core.service.TaskService

interface AppContainer {
    val authService: AuthService
    val incidentService: IncidentService
    val taskService: TaskService
    val dashboardService: DashboardService
    val preferencesRepository: PreferencesRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    override val authService: AuthService by lazy { MockAuthService() }
    override val incidentService: IncidentService by lazy { MockIncidentService() }
    override val taskService: TaskService by lazy { MockTaskService() }
    override val dashboardService: DashboardService by lazy { MockDashboardService() }
    override val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(context.applicationContext)
    }
}
