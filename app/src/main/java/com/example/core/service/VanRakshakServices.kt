package com.example.core.service

import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.ActivityItem
import com.example.core.model.AppNotification
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.MapZone
import kotlinx.coroutines.delay

interface IncidentService {
    suspend fun getIncidents(): Result<List<Incident>>
    suspend fun getIncidentById(id: String): Result<Incident?>
}

interface TaskService {
    suspend fun getTasks(): Result<List<FieldTask>>
    suspend fun getTaskById(id: String): Result<FieldTask?>
}

interface NotificationService {
    suspend fun getNotifications(readIds: Set<String>): Result<List<AppNotification>>
}

interface DashboardService {
    suspend fun getStats(): Result<DashboardStats>
    suspend fun getRecentActivity(): Result<List<ActivityItem>>
    suspend fun getMapZones(): Result<List<MapZone>>
    suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>>
    suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>>
}

class MockIncidentService : IncidentService {
    override suspend fun getIncidents(): Result<List<Incident>> = runCatching {
        delay(120)
        MockVanRakshakData.incidents
    }

    override suspend fun getIncidentById(id: String): Result<Incident?> = runCatching {
        delay(60)
        MockVanRakshakData.incidents.firstOrNull { it.id == id }
    }
}

class MockTaskService : TaskService {
    override suspend fun getTasks(): Result<List<FieldTask>> = runCatching {
        delay(100)
        MockVanRakshakData.tasks
    }

    override suspend fun getTaskById(id: String): Result<FieldTask?> = runCatching {
        delay(60)
        MockVanRakshakData.tasks.firstOrNull { it.id == id }
    }
}

class MockNotificationService : NotificationService {
    override suspend fun getNotifications(readIds: Set<String>): Result<List<AppNotification>> =
        runCatching {
            delay(80)
            MockVanRakshakData.notifications.map { item ->
                item.copy(read = item.read || readIds.contains(item.id))
            }
        }
}

class MockDashboardService : DashboardService {
    override suspend fun getStats(): Result<DashboardStats> = runCatching {
        MockVanRakshakData.dashboardStats
    }

    override suspend fun getRecentActivity(): Result<List<ActivityItem>> = runCatching {
        MockVanRakshakData.activities
    }

    override suspend fun getMapZones(): Result<List<MapZone>> = runCatching {
        MockVanRakshakData.mapZones
    }

    override suspend fun getDemoOfficers(): Result<List<DemoOfficerOverview>> = runCatching {
        MockVanRakshakData.demoOfficers
    }

    override suspend fun getDemoPendingApprovals(): Result<List<DemoPendingApproval>> = runCatching {
        MockVanRakshakData.demoPendingApprovals
    }
}
