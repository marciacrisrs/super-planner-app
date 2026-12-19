package com.superplanner.app.domain.model

import java.time.LocalDate

/** Time frame of a goal. */
enum class GoalHorizon(val months: Long) {
    QUARTER(3),
    SEMESTER(6),
    ;

    fun dueDateFrom(start: LocalDate): LocalDate = start.plusMonths(months)
}

/** Pure rules that tie goals to life areas. */
object GoalRules {
    /**
     * A new goal may only point to an area that exists and is not archived.
     * A goal belongs to at most one area, which the model enforces with a single [Goal.areaId].
     */
    fun canAssign(area: LifeArea?): Boolean = area != null && !area.archived

    fun assign(goal: Goal, area: LifeArea): Goal {
        require(canAssign(area)) { "Cannot assign a goal to archived life area ${area.id}" }
        return goal.copy(areaId = area.id)
    }

    fun goalsOf(area: LifeArea, goals: List<Goal>): List<Goal> =
        goals.filter { it.areaId == area.id }.sortedWith(compareBy({ it.priority.weight }, { it.dueDate }))

    fun withProgress(goal: Goal, progress: Int): Goal = goal.copy(progress = progress.coerceIn(0, Goal.MAX_PROGRESS))
}
