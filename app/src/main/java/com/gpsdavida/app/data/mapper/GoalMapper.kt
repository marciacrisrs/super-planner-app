package com.superplanner.app.data.mapper

import com.superplanner.app.data.local.GoalEntity
import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.GoalId
import com.superplanner.app.domain.model.Priority
import java.time.LocalDate

fun GoalEntity.toDomain(): Goal =
    Goal(
        id = GoalId(id),
        title = title,
        description = description,
        areaId = areaId,
        horizon = GoalHorizon.entries.firstOrNull { it.name == horizon },
        dueDate = dueEpochDay?.let(LocalDate::ofEpochDay),
        priority = Priority.entries.firstOrNull { it.name == priority } ?: Priority.IMPORTANT,
        progress = progress.coerceIn(0, Goal.MAX_PROGRESS),
    )

fun Goal.toEntity(): GoalEntity =
    GoalEntity(
        id = id.value,
        title = title,
        description = description,
        areaId = areaId,
        horizon = horizon?.name,
        dueEpochDay = dueDate?.toEpochDay(),
        priority = priority.name,
        progress = progress,
    )
