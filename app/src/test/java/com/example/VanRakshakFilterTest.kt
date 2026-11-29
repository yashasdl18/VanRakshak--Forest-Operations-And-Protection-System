package com.example

import com.example.core.data.mock.MockVanRakshakData
import com.example.core.model.IncidentCategory
import com.example.core.model.IncidentStatus
import com.example.core.model.Priority
import com.example.core.model.TaskStatus
import com.example.core.util.IncidentFilter
import com.example.core.util.TaskFilterOption
import com.example.core.util.filterIncidents
import com.example.core.util.filterTasks
import com.example.core.util.timeOfDayGreeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VanRakshakFilterTest {

    @Test
    fun `search incidents matches id title and location`() {
        val all = MockVanRakshakData.incidents
        assertEquals(1, filterIncidents(all, IncidentFilter(query = "VR-2026-003")).size)
        assertEquals(1, filterIncidents(all, IncidentFilter(query = "snare")).size)
        assertEquals(2, filterIncidents(all, IncidentFilter(query = "Zone C")).size)
    }

    @Test
    fun `category status and priority filters combine accurately`() {
        val all = MockVanRakshakData.incidents
        val result = filterIncidents(
            all,
            IncidentFilter(
                category = IncidentCategory.FOREST_FIRE,
                status = IncidentStatus.RESOLVED,
                priority = Priority.MEDIUM
            )
        )
        assertEquals(1, result.size)
        assertEquals("VR-2026-007", result.first().id)
    }

    @Test
    fun `empty search returns empty list and sort toggles newest oldest`() {
        val all = MockVanRakshakData.incidents
        val empty = filterIncidents(all, IncidentFilter(query = "nonexistent_xyz"))
        assertTrue(empty.isEmpty())

        val newestFirst = filterIncidents(all, IncidentFilter(sortNewestFirst = true))
        val oldestFirst = filterIncidents(all, IncidentFilter(sortNewestFirst = false))
        assertEquals(newestFirst.first().id, oldestFirst.last().id)
    }

    @Test
    fun `task status filter works for all filter options`() {
        val all = MockVanRakshakData.tasks
        assertEquals(all.size, filterTasks(all, TaskFilterOption.ALL).size)
        assertTrue(filterTasks(all, TaskFilterOption.PENDING).all { it.status == TaskStatus.PENDING })
        assertTrue(filterTasks(all, TaskFilterOption.IN_PROGRESS).all { it.status == TaskStatus.IN_PROGRESS })
        assertTrue(filterTasks(all, TaskFilterOption.COMPLETED).all { it.status == TaskStatus.COMPLETED })
    }

    @Test
    fun `greeting helper returns expected time of day greeting`() {
        assertEquals("Good Morning", timeOfDayGreeting(8))
        assertEquals("Good Afternoon", timeOfDayGreeting(14))
        assertEquals("Good Evening", timeOfDayGreeting(19))
        assertEquals("Good Night", timeOfDayGreeting(23))
    }
}
