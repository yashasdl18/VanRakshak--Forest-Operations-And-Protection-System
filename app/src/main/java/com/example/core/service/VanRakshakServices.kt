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
import com.example.core.model.TaskStatus
import com.example.core.model.TimelineEntry
import kotlinx.coroutines.delay

interface IncidentService {
    suspend fun getIncidents(): Result<List<Incident>>
    suspend fun getIncidentById(id: String): Result<Incident?>
}

interface TaskService {
    suspend fun getTasks(): Result<List<FieldTask>>
    suspend fun getTaskById(id: String): Result<FieldTask?>
    suspend fun updateTaskStatus(taskId: String, newStatus: TaskStatus): Result<FieldTask>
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
    private val mutableTasks: MutableList<FieldTask> = MockVanRakshakData.tasks.toMutableList()

    override suspend fun getTasks(): Result<List<FieldTask>> = runCatching {
        delay(100)
        mutableTasks.toList()
    }

    override suspend fun getTaskById(id: String): Result<FieldTask?> = runCatching {
        delay(60)
        mutableTasks.firstOrNull { it.id == id }
    }

    override suspend fun updateTaskStatus(taskId: String, newStatus: TaskStatus): Result<FieldTask> =
        runCatching {
            delay(80)
            val index = mutableTasks.indexOfFirst { it.id == taskId }
            require(index >= 0) { "Demo task $taskId not found." }
            val current = mutableTasks[index]
            val updatedTimeline = current.timeline + TimelineEntry(
                id = "TT-MOCK-${current.timeline.size + 1}",
                title = "Status Updated (Demo): ${newStatus.label}",
                description = "In-memory demonstration status update applied by Forest Officer.",
                timestampLabel = "Just now",
                actorLabel = "Raghavendra Kumar (Demo)"
            )
            val updated = current.copy(status = newStatus, timeline = updatedTimeline)
            mutableTasks[index] = updated
            updated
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
