package com.superplanner.app.data.mapper

import com.superplanner.app.data.local.HabitEntity
import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitId
import com.superplanner.app.domain.model.Priority
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitMapperTest {
    private fun entity(dailyTarget: String?) = HabitEntity(
        id = "h1",
        title = "Beber água",
        plannedDurationMinutes = 1,
        daysOfWeek = "MONDAY,FRIDAY",
        windowStartMinute = null,
        windowEndMinute = null,
        priority = Priority.IMPORTANT.name,
        goalId = null,
        unit = "l",
        dailyTarget = dailyTarget,
    )

    @Test
    fun roundTripKeepsMeasureFields() {
        val habit = Habit(
            id = HabitId("h1"),
            title = "Beber água",
            plannedDuration = Duration.ofMinutes(1),
            daysOfWeek = setOf(DayOfWeek.MONDAY),
            areaId = "saude",
            unit = "l",
            dailyTarget = BigDecimal("1.5"),
            active = false,
        )

        val back = habit.toEntity().toDomain()

        assertEquals("saude", back.areaId)
        assertEquals("l", back.unit)
        assertEquals(0, BigDecimal("1.5").compareTo(back.dailyTarget))
        assertEquals(false, back.active)
    }

    @Test
    fun decimalTargetIsStoredAsExactText() {
        val habit = entity("0.1").toDomain()

        assertEquals("0.1", habit.toEntity().dailyTarget)
    }

    @Test
    fun unreadableOrNonPositiveTargetBecomesNoTarget() {
        assertNull(entity("abc").toDomain().dailyTarget)
        assertNull(entity("0").toDomain().dailyTarget)
        assertNull(entity("-2").toDomain().dailyTarget)
    }
}
