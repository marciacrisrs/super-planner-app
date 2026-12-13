package com.superplanner.app.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalRulesTest {
    private val health = LifeArea(id = "health", name = "Saúde", intent = LifeAreaIntent.EVOLVE)
    private val archived = LifeArea(id = "old", name = "Antiga", archived = true)

    private fun goal(id: String, priority: Priority = Priority.IMPORTANT, due: LocalDate? = null, area: String? = null) =
        Goal(GoalId(id), "Meta $id", priority = priority, dueDate = due, areaId = area)

    @Test
    fun `an existing goal keeps working without area or horizon`() {
        val goal = Goal(GoalId("g"), "Ler mais")

        assertNull(goal.areaId)
        assertNull(goal.horizon)
        assertEquals(0, goal.progress)
        assertFalse(goal.isDone)
    }

    @Test
    fun `quarter and semester horizons set the due date`() {
        val start = LocalDate.of(2026, 1, 15)

        assertEquals(LocalDate.of(2026, 4, 15), GoalHorizon.QUARTER.dueDateFrom(start))
        assertEquals(LocalDate.of(2026, 7, 15), GoalHorizon.SEMESTER.dueDateFrom(start))
    }

    @Test
    fun `a goal can be assigned to an active area`() {
        val assigned = GoalRules.assign(goal("g"), health)

        assertEquals("health", assigned.areaId)
    }

    @Test
    fun `assigning again moves the goal to a single new area`() {
        val work = LifeArea(id = "work", name = "Trabalho")

        val moved = GoalRules.assign(GoalRules.assign(goal("g"), health), work)

        assertEquals("work", moved.areaId)
    }

    @Test
    fun `archived or missing areas cannot receive goals`() {
        assertFalse(GoalRules.canAssign(archived))
        assertFalse(GoalRules.canAssign(null))
        assertTrue(GoalRules.canAssign(health))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `assign rejects an archived area`() {
        GoalRules.assign(goal("g"), archived)
    }

    @Test
    fun `an area may have no goals`() {
        assertTrue(GoalRules.goalsOf(health, listOf(goal("g", area = "work"))).isEmpty())
    }

    @Test
    fun `goals of an area come by priority then due date`() {
        val goals = listOf(
            goal("late", Priority.IMPORTANT, LocalDate.of(2026, 6, 1), "health"),
            goal("required", Priority.REQUIRED, LocalDate.of(2026, 9, 1), "health"),
            goal("soon", Priority.IMPORTANT, LocalDate.of(2026, 3, 1), "health"),
            goal("other", Priority.REQUIRED, null, "work"),
        )

        assertEquals(listOf("required", "soon", "late"), GoalRules.goalsOf(health, goals).map { it.id.value })
    }

    @Test
    fun `progress is clamped to 0 and 100`() {
        assertEquals(100, GoalRules.withProgress(goal("g"), 140).progress)
        assertEquals(0, GoalRules.withProgress(goal("g"), -5).progress)
        assertTrue(GoalRules.withProgress(goal("g"), 100).isDone)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `progress outside the range is rejected`() {
        Goal(GoalId("g"), "Meta", progress = 101)
    }
}
