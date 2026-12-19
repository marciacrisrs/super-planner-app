package com.superplanner.app.data.mapper

import com.superplanner.app.data.local.GoalEntity
import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.GoalId
import com.superplanner.app.domain.model.Priority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalMapperTest {
    @Test
    fun roundTripKeepsEveryField() {
        val goal = Goal(
            id = GoalId("g1"),
            title = "Correr 5 km",
            description = "Sem parar",
            areaId = "saude",
            horizon = GoalHorizon.QUARTER,
            dueDate = LocalDate.of(2027, 3, 31),
            priority = Priority.REQUIRED,
            progress = 40,
        )

        assertEquals(goal, goal.toEntity().toDomain())
    }

    @Test
    fun goalWithoutOptionalFieldsRoundTrips() {
        val goal = Goal(GoalId("g2"), "Ler mais")

        val entity = goal.toEntity()

        assertNull(entity.areaId)
        assertNull(entity.horizon)
        assertNull(entity.dueEpochDay)
        assertEquals(goal, entity.toDomain())
    }

    @Test
    fun dueDateIsStoredAsEpochDay() {
        val entity = Goal(GoalId("g3"), "X", dueDate = LocalDate.of(1970, 1, 11)).toEntity()

        assertEquals(10L, entity.dueEpochDay)
    }

    @Test
    fun unknownStoredValuesFallBackToSafeDefaults() {
        val entity = GoalEntity(
            id = "g4",
            title = "X",
            description = "",
            areaId = null,
            horizon = "DECADE",
            dueEpochDay = null,
            priority = "URGENTISSIMO",
            progress = 0,
        )

        val goal = entity.toDomain()

        assertNull(goal.horizon)
        assertEquals(Priority.IMPORTANT, goal.priority)
    }

    @Test
    fun outOfRangeStoredProgressIsClamped() {
        val entity = GoalEntity("g5", "X", "", null, null, null, "IMPORTANT", progress = 150)

        assertEquals(100, entity.toDomain().progress)
    }
}
