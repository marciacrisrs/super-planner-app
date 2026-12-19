package com.superplanner.app.domain.model

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Duration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitProgressTest {
    // 2026-12-07 is a Monday.
    private val monday = LocalDate.of(2026, 12, 7)

    private fun habit(days: Set<DayOfWeek> = emptySet(), target: String? = null, unit: String? = null) = Habit(
        id = HabitId("h"),
        title = "Água",
        plannedDuration = Duration.ofMinutes(5),
        daysOfWeek = days,
        unit = unit,
        dailyTarget = target?.let(::BigDecimal),
    )

    private fun entry(date: LocalDate, value: String = "1") = HabitEntry(HabitId("h"), date, BigDecimal(value))

    @Test
    fun weekStartsOnMonday() {
        assertEquals(monday, HabitProgress.weekStart(monday.plusDays(6)))
        assertEquals(monday, HabitProgress.weekStart(monday))
    }

    @Test
    fun binaryHabitDayIsCompleteWithAnyEntry() {
        val h = habit()

        assertTrue(HabitProgress.isDayComplete(h, listOf(entry(monday)), monday))
        assertFalse(HabitProgress.isDayComplete(h, emptyList(), monday))
    }

    @Test
    fun measuredHabitNeedsTheDailyTarget() {
        val h = habit(target = "2000", unit = "ml")
        val entries = listOf(entry(monday, "750"), entry(monday, "750.5"))

        assertEquals(BigDecimal("1500.5"), HabitProgress.dayTotal(h, entries, monday))
        assertFalse(HabitProgress.isDayComplete(h, entries, monday))
        assertTrue(HabitProgress.isDayComplete(h, entries + entry(monday, "499.5"), monday))
    }

    @Test
    fun entriesOfOtherHabitsAreIgnored() {
        val other = HabitEntry(HabitId("other"), monday, BigDecimal.TEN)

        assertEquals(BigDecimal.ZERO, HabitProgress.dayTotal(habit(), listOf(other), monday))
    }

    @Test
    fun weekCountsOnlyScheduledDays() {
        val h = habit(days = setOf(MONDAY, WEDNESDAY, FRIDAY))
        val entries = listOf(entry(monday), entry(monday.plusDays(2)), entry(monday.plusDays(1)))

        val week = HabitProgress.week(h, entries, monday.plusDays(3))

        assertEquals(monday, week.weekStart)
        assertEquals(3, week.scheduledDays)
        assertEquals(2, week.completedDays)
        assertEquals(66, week.adherencePercent)
        assertEquals(BigDecimal("3"), week.total)
    }

    @Test
    fun dailyHabitIsScheduledEveryDayOfTheWeek() {
        val week = HabitProgress.week(habit(), emptyList(), monday)

        assertEquals(7, week.scheduledDays)
        assertEquals(0, week.adherencePercent)
    }

    @Test
    fun streakCountsConsecutiveCompletedScheduledDays() {
        val h = habit(days = setOf(MONDAY, WEDNESDAY, FRIDAY))
        val entries = listOf(entry(monday), entry(monday.plusDays(2)), entry(monday.plusDays(4)), entry(monday.minusDays(3)))

        // Friday the 11th: Fri, Wed, Mon this week and Fri the 4th before it.
        assertEquals(4, HabitProgress.currentStreak(h, entries, monday.plusDays(4)))
    }

    @Test
    fun todayNotDoneYetDoesNotBreakTheStreak() {
        val h = habit()
        val entries = listOf(entry(monday), entry(monday.plusDays(1)))

        assertEquals(2, HabitProgress.currentStreak(h, entries, monday.plusDays(2)))
    }

    @Test
    fun missedScheduledDayBreaksTheStreak() {
        val h = habit()
        val entries = listOf(entry(monday), entry(monday.plusDays(2)))

        assertEquals(1, HabitProgress.currentStreak(h, entries, monday.plusDays(2)))
        assertEquals(0, HabitProgress.currentStreak(h, entries, monday.plusDays(4)))
    }

    @Test
    fun lastWeeksAreOldestFirstAndEndWithTheCurrentWeek() {
        val h = habit()
        val entries = listOf(entry(monday.minusWeeks(1)), entry(monday))

        val weeks = HabitProgress.lastWeeks(h, entries, monday.plusDays(1), count = 3)

        assertEquals(listOf(monday.minusWeeks(2), monday.minusWeeks(1), monday), weeks.map { it.weekStart })
        assertEquals(listOf(0, 1, 1), weeks.map { it.completedDays })
    }

    @Test
    fun valuesKeepTheirExactDigitsAndUnit() {
        assertEquals("1500,5 ml", HabitValues.format(BigDecimal("1500.50"), "ml"))
        assertEquals("100 g", HabitValues.format(BigDecimal("100.000"), "g"))
        assertEquals("0,25", HabitValues.format(BigDecimal("0.25"), null))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeEntriesAreRejected() {
        entry(monday, "-1")
    }

    @Test
    fun typedAmountsAcceptCommaOrPoint() {
        assertEquals(BigDecimal("1.5"), HabitValues.parse("1,5"))
        assertEquals(BigDecimal("1.5"), HabitValues.parse(" 1.5 "))
        assertEquals(BigDecimal("200"), HabitValues.parse("200"))
    }

    @Test
    fun typedAmountsThatAreNotPositiveNumbersAreRejected() {
        assertNull(HabitValues.parse(""))
        assertNull(HabitValues.parse("abc"))
        assertNull(HabitValues.parse("0"))
        assertNull(HabitValues.parse("-1"))
        assertNull(HabitValues.parse("1.000,5"))
    }
}
