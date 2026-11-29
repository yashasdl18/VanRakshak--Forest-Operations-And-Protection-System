package com.example.core.data.mock

import com.example.core.model.ActivityItem
import com.example.core.model.ActivityType
import com.example.core.model.AppNotification
import com.example.core.model.DashboardStats
import com.example.core.model.DemoOfficerOverview
import com.example.core.model.DemoPendingApproval
import com.example.core.model.FieldTask
import com.example.core.model.Incident
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.MapZone
import com.example.core.model.NotificationType
import com.example.core.model.Priority
import com.example.core.model.TaskStatus
import com.example.core.model.TimelineEntry

object MockVanRakshakData {

    val mapZones: List<MapZone> = listOf(
        MapZone(
            id = "ZONE_A",
            name = "Forest Zone A",
            shortLabel = "Zone A • Timber Ridge",
            terrainNote = "Dense teak & sal canopy (sample region)",
            centerX = 0.27f,
            centerY = 0.30f,
            radiusFraction = 0.17f
        ),
        MapZone(
            id = "ZONE_B",
            name = "Forest Zone B",
            shortLabel = "Zone B • River Corridor",
            terrainNote = "Riparian wildlife passage (sample region)",
            centerX = 0.72f,
            centerY = 0.28f,
            radiusFraction = 0.16f
        ),
        MapZone(
            id = "ZONE_C",
            name = "Forest Zone C",
            shortLabel = "Zone C • Dry Grasslands",
            terrainNote = "Seasonal fire-watch sector (sample region)",
            centerX = 0.34f,
            centerY = 0.71f,
            radiusFraction = 0.18f
        ),
        MapZone(
            id = "ZONE_D",
            name = "Forest Zone D",
            shortLabel = "Zone D • Perimeter Buffer",
            terrainNote = "Boundary & farmland interface (sample region)",
            centerX = 0.75f,
            centerY = 0.72f,
            radiusFraction = 0.16f
        )
    )

    val incidents: List<Incident> = listOf(
        Incident(
            id = "VR-2026-003",
            title = "Forest fire smoke report",
            category = IncidentCategory.FOREST_FIRE,
            description = "Demo record: Smoke plume spotted near dry scrub ridge on the southern fireline. Field verification and containment readiness requested.",
            priority = Priority.CRITICAL,
            status = IncidentStatus.UNDER_INVESTIGATION,
            locationName = "Forest Zone C",
            zoneId = "ZONE_C",
            mapXFraction = 0.36f,
            mapYFraction = 0.68f,
            reportedAt = "Today, 08:15 AM",
            reportedEpochMillis = 1_764_404_100_000L,
            reporterType = "Watchtower Observer (Demo)",
            assignedOfficer = "Officer R. Kulkarni (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Geo-tagged field photos and thermal attachments will be supported in Phase 2/3.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-301",
                    title = "Report Submitted",
                    description = "Initial smoke sighting logged in demonstration queue.",
                    timestampLabel = "Today, 08:15 AM",
                    actorLabel = "Watchtower Observer (Demo)"
                ),
                TimelineEntry(
                    id = "TL-302",
                    title = "Assigned to Beat Team",
                    description = "Escalated as Critical priority for rapid fireline check.",
                    timestampLabel = "Today, 08:22 AM",
                    actorLabel = "Range Desk (Demo)"
                ),
                TimelineEntry(
                    id = "TL-303",
                    title = "Under Investigation",
                    description = "Demo inspection task TASK-001 created for ground verification.",
                    timestampLabel = "Today, 08:30 AM",
                    actorLabel = "Officer R. Kulkarni (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-001",
            title = "Suspected illegal logging",
            category = IncidentCategory.ILLEGAL_LOGGING,
            description = "Demo record: Freshly cut timber marks and drag tracks observed along an unmarked access path inside Forest Zone A.",
            priority = Priority.HIGH,
            status = IncidentStatus.UNDER_INVESTIGATION,
            locationName = "Forest Zone A",
            zoneId = "ZONE_A",
            mapXFraction = 0.25f,
            mapYFraction = 0.28f,
            reportedAt = "Today, 06:50 AM",
            reportedEpochMillis = 1_764_399_000_000L,
            reporterType = "Beat Patrol Log (Demo)",
            assignedOfficer = "Officer S. Patil (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Stump measurements and photo evidence capture planned for a future phase.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-101",
                    title = "Report Submitted",
                    description = "Suspected felling trail logged during morning beat sweep.",
                    timestampLabel = "Today, 06:50 AM",
                    actorLabel = "Patrol Unit 2 (Demo)"
                ),
                TimelineEntry(
                    id = "TL-102",
                    title = "Under Investigation",
                    description = "Case assigned for perimeter sweep and timber count.",
                    timestampLabel = "Today, 07:15 AM",
                    actorLabel = "Range Desk (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-002",
            title = "Wildlife sighting",
            category = IncidentCategory.WILDLIFE_CONFLICT,
            description = "Demo record: Large carnivore pugmarks and livestock movement reported near the river corridor crossing adjacent to village grazing trails.",
            priority = Priority.MEDIUM,
            status = IncidentStatus.ASSIGNED,
            locationName = "Forest Zone B",
            zoneId = "ZONE_B",
            mapXFraction = 0.70f,
            mapYFraction = 0.30f,
            reportedAt = "Yesterday, 05:40 PM",
            reportedEpochMillis = 1_764_351_600_000L,
            reporterType = "Citizen Report (Demo)",
            assignedOfficer = "Officer R. Kulkarni (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Wildlife track photos and advisory alerts planned for future phases.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-201",
                    title = "Citizen Report Logged",
                    description = "Community member submitted sighting near river crossing.",
                    timestampLabel = "Yesterday, 05:40 PM",
                    actorLabel = "Citizen Portal (Demo)"
                ),
                TimelineEntry(
                    id = "TL-202",
                    title = "Assigned for Verification",
                    description = "Assigned to River Corridor beat officer for track verification.",
                    timestampLabel = "Yesterday, 06:05 PM",
                    actorLabel = "Range Desk (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-004",
            title = "Boundary encroachment",
            category = IncidentCategory.ENCROACHMENT,
            description = "Demo record: Temporary fencing stakes noticed beyond buffer boundary pillar #14 in Forest Zone D.",
            priority = Priority.LOW,
            status = IncidentStatus.PENDING,
            locationName = "Forest Zone D",
            zoneId = "ZONE_D",
            mapXFraction = 0.76f,
            mapYFraction = 0.74f,
            reportedAt = "Yesterday, 02:10 PM",
            reportedEpochMillis = 1_764_339_000_000L,
            reporterType = "Survey Assistant (Demo)",
            assignedOfficer = "Officer N. Deshpande (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Boundary survey sketch & pillar geotag planned for a future phase.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-401",
                    title = "Report Submitted",
                    description = "Boundary irregularity queued for survey confirmation.",
                    timestampLabel = "Yesterday, 02:10 PM",
                    actorLabel = "Survey Unit (Demo)"
                ),
                TimelineEntry(
                    id = "TL-402",
                    title = "Pending Review",
                    description = "Awaiting boundary map comparison and scheduled inspection.",
                    timestampLabel = "Yesterday, 03:00 PM",
                    actorLabel = "Range Desk (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-005",
            title = "Suspected wire snare cluster",
            category = IncidentCategory.POACHING_SUSPICION,
            description = "Demo record: Abandoned wire loops discovered near seasonal waterhole trail in Forest Zone B.",
            priority = Priority.HIGH,
            status = IncidentStatus.ASSIGNED,
            locationName = "Forest Zone B",
            zoneId = "ZONE_B",
            mapXFraction = 0.64f,
            mapYFraction = 0.39f,
            reportedAt = "2 days ago, 09:25 AM",
            reportedEpochMillis = 1_764_235_500_000L,
            reporterType = "Anti-Poaching Sweep (Demo)",
            assignedOfficer = "Officer K. Rathod (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Seizure inventory and evidence log planned for Phase 2/3.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-501",
                    title = "Submitted",
                    description = "Snare material documented during waterhole patrol.",
                    timestampLabel = "2 days ago, 09:25 AM",
                    actorLabel = "Patrol Unit 4 (Demo)"
                ),
                TimelineEntry(
                    id = "TL-502",
                    title = "Assigned",
                    description = "Follow-up sweep scheduled with wildlife protection team.",
                    timestampLabel = "2 days ago, 10:10 AM",
                    actorLabel = "Range Desk (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-006",
            title = "Blocked culvert on patrol track",
            category = IncidentCategory.OTHER,
            description = "Demo record: Fallen branches and washed-out gravel restricting rapid vehicle access on North Ridge track.",
            priority = Priority.LOW,
            status = IncidentStatus.RESOLVED,
            locationName = "Forest Zone A",
            zoneId = "ZONE_A",
            mapXFraction = 0.33f,
            mapYFraction = 0.21f,
            reportedAt = "3 days ago, 11:00 AM",
            reportedEpochMillis = 1_764_154_800_000L,
            reporterType = "Beat Patrol Log (Demo)",
            assignedOfficer = "Officer S. Patil (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Clearance verification photo planned for future phases.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-601",
                    title = "Submitted",
                    description = "Access track blockage reported.",
                    timestampLabel = "3 days ago, 11:00 AM",
                    actorLabel = "Patrol Unit 1 (Demo)"
                ),
                TimelineEntry(
                    id = "TL-602",
                    title = "Resolved",
                    description = "Track cleared and culvert reopened for routine patrol.",
                    timestampLabel = "2 days ago, 04:30 PM",
                    actorLabel = "Officer S. Patil (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-007",
            title = "Brush fire near boundary road",
            category = IncidentCategory.FOREST_FIRE,
            description = "Demo record: Small roadside dry leaf ignition reported and contained before reaching core tree line.",
            priority = Priority.MEDIUM,
            status = IncidentStatus.RESOLVED,
            locationName = "Forest Zone C",
            zoneId = "ZONE_C",
            mapXFraction = 0.24f,
            mapYFraction = 0.77f,
            reportedAt = "4 days ago, 03:45 PM",
            reportedEpochMillis = 1_764_085_500_000L,
            reporterType = "Citizen Report (Demo)",
            assignedOfficer = "Officer R. Kulkarni (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Post-containment inspection record.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-701",
                    title = "Submitted",
                    description = "Roadside smoke reported by passing commuter.",
                    timestampLabel = "4 days ago, 03:45 PM",
                    actorLabel = "Citizen Portal (Demo)"
                ),
                TimelineEntry(
                    id = "TL-702",
                    title = "Resolved",
                    description = "Fireline beat team extinguished embers and confirmed cooling.",
                    timestampLabel = "4 days ago, 05:10 PM",
                    actorLabel = "Officer R. Kulkarni (Demo)"
                )
            )
        ),
        Incident(
            id = "VR-2026-008",
            title = "Unverified night vehicle light report",
            category = IncidentCategory.OTHER,
            description = "Demo record: Headlight beams reported near closed buffer gate; checked and confirmed as permitted maintenance convoy.",
            priority = Priority.LOW,
            status = IncidentStatus.REJECTED,
            locationName = "Forest Zone D",
            zoneId = "ZONE_D",
            mapXFraction = 0.80f,
            mapYFraction = 0.62f,
            reportedAt = "5 days ago, 10:20 PM",
            reportedEpochMillis = 1_764_022_800_000L,
            reporterType = "Citizen Report (Demo)",
            assignedOfficer = "Officer N. Deshpande (Demo)",
            evidencePlaceholderNote = "Phase 1 placeholder: Gate log cross-reference record.",
            timeline = listOf(
                TimelineEntry(
                    id = "TL-801",
                    title = "Submitted",
                    description = "Report received for night movement near gate.",
                    timestampLabel = "5 days ago, 10:20 PM",
                    actorLabel = "Citizen Portal (Demo)"
                ),
                TimelineEntry(
                    id = "TL-802",
                    title = "Closed / Not Violation",
                    description = "Verified as authorized emergency utility maintenance.",
                    timestampLabel = "5 days ago, 11:05 PM",
                    actorLabel = "Officer N. Deshpande (Demo)"
                )
            )
        )
    )

    val tasks: List<FieldTask> = listOf(
        FieldTask(
            id = "TASK-001",
            title = "Inspect forest fire report",
            description = "Demo task: Reach southern fireline lookout in Forest Zone C, assess smoke source, and document perimeter clearance.",
            priority = Priority.CRITICAL,
            status = TaskStatus.PENDING,
            locationName = "Forest Zone C",
            assignedOfficer = "Officer R. Kulkarni (Demo)",
            dueDate = "Today, 11:00 AM",
            relatedIncidentId = "VR-2026-003",
            timeline = listOf(
                TimelineEntry(
                    id = "TT-101",
                    title = "Task Created",
                    description = "Auto-queued from demo incident VR-2026-003.",
                    timestampLabel = "Today, 08:25 AM",
                    actorLabel = "Range Command (Demo)"
                ),
                TimelineEntry(
                    id = "TT-102",
                    title = "Pending Dispatch",
                    description = "Field inspection status tracking will be interactive in Phase 2.",
                    timestampLabel = "Today, 08:30 AM",
                    actorLabel = "Officer R. Kulkarni (Demo)"
                )
            )
        ),
        FieldTask(
            id = "TASK-002",
            title = "Verify wildlife sighting",
            description = "Demo task: Inspect river corridor crossing in Forest Zone B for carnivore pugmarks and issue community caution notice if active.",
            priority = Priority.HIGH,
            status = TaskStatus.IN_PROGRESS,
            locationName = "Forest Zone B",
            assignedOfficer = "Officer R. Kulkarni (Demo)",
            dueDate = "Today, 04:00 PM",
            relatedIncidentId = "VR-2026-002",
            timeline = listOf(
                TimelineEntry(
                    id = "TT-201",
                    title = "Task Assigned",
                    description = "Assigned to River Corridor beat officer.",
                    timestampLabel = "Yesterday, 06:10 PM",
                    actorLabel = "Range Command (Demo)"
                ),
                TimelineEntry(
                    id = "TT-202",
                    title = "In Progress",
                    description = "Field team inspecting trail markers along river bend.",
                    timestampLabel = "Today, 07:45 AM",
                    actorLabel = "Officer R. Kulkarni (Demo)"
                )
            )
        ),
        FieldTask(
            id = "TASK-003",
            title = "Conduct boundary inspection",
            description = "Demo task: Inspect boundary pillars #12 through #18 in Forest Zone D and verify buffer demarcation signage.",
            priority = Priority.MEDIUM,
            status = TaskStatus.ASSIGNED,
            locationName = "Forest Zone D",
            assignedOfficer = "Officer N. Deshpande (Demo)",
            dueDate = "Tomorrow, 10:30 AM",
            relatedIncidentId = "VR-2026-004",
            timeline = listOf(
                TimelineEntry(
                    id = "TT-301",
                    title = "Scheduled",
                    description = "Scheduled for morning perimeter verification.",
                    timestampLabel = "Yesterday, 03:15 PM",
                    actorLabel = "Range Command (Demo)"
                )
            )
        ),
        FieldTask(
            id = "TASK-004",
            title = "Submit patrol report",
            description = "Demo task: Complete weekly Zone A ridge patrol summary and culvert clearance verification.",
            priority = Priority.LOW,
            status = TaskStatus.COMPLETED,
            locationName = "Forest Zone A",
            assignedOfficer = "Officer S. Patil (Demo)",
            dueDate = "Yesterday, 06:00 PM",
            relatedIncidentId = "VR-2026-006",
            timeline = listOf(
                TimelineEntry(
                    id = "TT-401",
                    title = "Task Assigned",
                    description = "Weekly beat report assigned.",
                    timestampLabel = "3 days ago",
                    actorLabel = "Range Command (Demo)"
                ),
                TimelineEntry(
                    id = "TT-402",
                    title = "Completed",
                    description = "Demo patrol log archived for review.",
                    timestampLabel = "Yesterday, 05:20 PM",
                    actorLabel = "Officer S. Patil (Demo)"
                )
            )
        ),
        FieldTask(
            id = "TASK-005",
            title = "Sweep waterhole perimeter for snares",
            description = "Demo task: Conduct anti-poaching foot sweep around seasonal waterhole #3 in Forest Zone B.",
            priority = Priority.HIGH,
            status = TaskStatus.PENDING,
            locationName = "Forest Zone B",
            assignedOfficer = "Officer K. Rathod (Demo)",
            dueDate = "Tomorrow, 07:00 AM",
            relatedIncidentId = "VR-2026-005",
            timeline = listOf(
                TimelineEntry(
                    id = "TT-501",
                    title = "Task Created",
                    description = "Follow-up sweep queued after snare report VR-2026-005.",
                    timestampLabel = "2 days ago",
                    actorLabel = "Range Command (Demo)"
                )
            )
        )
    )

    val notifications: List<AppNotification> = listOf(
        AppNotification(
            id = "NOTIF-001",
            title = "Critical forest fire report received",
            message = "Demo alert: Smoke sighting VR-2026-003 logged in Forest Zone C.",
            type = NotificationType.CRITICAL_ALERT,
            createdAt = "25m ago",
            read = false,
            targetIncidentId = "VR-2026-003"
        ),
        AppNotification(
            id = "NOTIF-002",
            title = "New incident received",
            message = "Demo notice: Suspected illegal logging VR-2026-001 logged in Forest Zone A.",
            type = NotificationType.INCIDENT_RECEIVED,
            createdAt = "1h ago",
            read = false,
            targetIncidentId = "VR-2026-001"
        ),
        AppNotification(
            id = "NOTIF-003",
            title = "Inspection scheduled",
            message = "Demo schedule: Boundary inspection TASK-003 set for Forest Zone D.",
            type = NotificationType.INSPECTION_SCHEDULED,
            createdAt = "3h ago",
            read = false,
            targetTaskId = "TASK-003"
        ),
        AppNotification(
            id = "NOTIF-004",
            title = "Task due tomorrow",
            message = "Demo reminder: Waterhole perimeter sweep TASK-005 due tomorrow morning.",
            type = NotificationType.TASK_DUE,
            createdAt = "Yesterday",
            read = true,
            targetTaskId = "TASK-005"
        ),
        AppNotification(
            id = "NOTIF-005",
            title = "Case status updated",
            message = "Demo update: Patrol track culvert report VR-2026-006 marked Resolved.",
            type = NotificationType.STATUS_UPDATED,
            createdAt = "2 days ago",
            read = true,
            targetIncidentId = "VR-2026-006"
        )
    )

    val activities: List<ActivityItem> = listOf(
        ActivityItem(
            id = "ACT-001",
            activityType = ActivityType.REPORT_SUBMITTED,
            title = "A report was submitted (Demo)",
            description = "VR-2026-003 Forest fire smoke report queued in Forest Zone C.",
            timestamp = "Today, 08:15 AM"
        ),
        ActivityItem(
            id = "ACT-002",
            activityType = ActivityType.CASE_ASSIGNED,
            title = "A case was assigned (Demo)",
            description = "VR-2026-001 assigned to Officer S. Patil for timber ridge check.",
            timestamp = "Today, 07:15 AM"
        ),
        ActivityItem(
            id = "ACT-003",
            activityType = ActivityType.INSPECTION_COMPLETED,
            title = "A field inspection was completed (Demo)",
            description = "TASK-004 Zone A ridge patrol summary marked completed.",
            timestamp = "Yesterday, 05:20 PM"
        ),
        ActivityItem(
            id = "ACT-004",
            activityType = ActivityType.STATUS_UPDATED,
            title = "A status was updated (Demo)",
            description = "VR-2026-006 access track blockage transitioned to Resolved.",
            timestamp = "2 days ago, 04:30 PM"
        )
    )

    val dashboardStats = DashboardStats(
        activeIncidents = 5,
        pendingReports = 2,
        resolvedCases = 2,
        fieldInspections = 4
    )

    val demoOfficers: List<DemoOfficerOverview> = listOf(
        DemoOfficerOverview("OFF-01", "Rohan Kulkarni (Demo)", "Forest Zone B / C", 2, "On Field Duty"),
        DemoOfficerOverview("OFF-02", "Sneha Patil (Demo)", "Forest Zone A", 1, "Patrol Complete"),
        DemoOfficerOverview("OFF-03", "Nikhil Deshpande (Demo)", "Forest Zone D", 1, "Scheduled"),
        DemoOfficerOverview("OFF-04", "Kiran Rathod (Demo)", "Forest Zone B", 1, "Standby")
    )

    val demoPendingApprovals: List<DemoPendingApproval> = listOf(
        DemoPendingApproval("APR-101", "Zone C Fireline Advisory (Demo)", "Forest Zone C", "R. Kulkarni"),
        DemoPendingApproval("APR-102", "Zone D Boundary Survey Closure (Demo)", "Forest Zone D", "N. Deshpande")
    )
}
