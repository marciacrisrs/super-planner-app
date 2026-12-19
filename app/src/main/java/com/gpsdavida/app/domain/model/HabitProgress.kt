package com.superplanner.app.domain.model

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One record of a habit on a day. A yes/no habit records 1; a measured one records the exact amount. */
data class HabitEntry(
    val habitId: HabitId,
    val date: LocalDate,
    val value: BigDecimal = BigDecimal.ONE,
) {
    init {
        require(value.signum() >= 0) { "Habit entry value must not be negative" }
    }
}

/** How a habit went in one week, Monday to Sunday. */
data class HabitWeek(
    val weekStart: LocalDate,
    val scheduledDays: Int,
    val completedDays: Int,
    val total: BigDecimal,
) {
    val adherencePercent: Int
        get() = if (scheduledDays == 0) 0 else completedDays * PERCENT / scheduledDays

    private companion object {
        const val PERCENT = 100
    }
}

/** Pure calculations of weekly progress, streaks and history for a habit. */
object HabitProgress {
    private const val DAYS_IN_WEEK = 7L
    private const val MAX_STREAK_LOOKBACK_DAYS = 3_660

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun dayTotal(habit: Habit, entries: List<HabitEntry>, date: LocalDate): BigDecimal =
        entries.asSequence()
            .filter { it.habitId == habit.id && it.date == date }
            .fold(BigDecimal.ZERO) { sum, entry -> sum + entry.value }

    /** A day is complete when something was recorded and, for a measured habit, the daily target was reached. */
    fun isDayComplete(habit: Habit, entries: List<HabitEntry>, date: LocalDate): Boolean {
        val total = dayTotal(habit, entries, date)
        if (total.signum() == 0) return false
        val target = habit.dailyTarget ?: return true
        return total >= target
    }

    /** The week (Monday to Sunday) that contains [date]. */
    fun week(habit: Habit, entries: List<HabitEntry>, date: LocalDate): HabitWeek {
        val start = weekStart(date)
        val days = (0 until DAYS_IN_WEEK).map { start.plusDays(it) }
        val scheduled = days.filter(habit::occursOn)
        return HabitWeek(
            weekStart = start,
            scheduledDays = scheduled.size,
            completedDays = scheduled.count { isDayComplete(habit, entries, it) },
            total = days.fold(BigDecimal.ZERO) { sum, day -> sum + dayTotal(habit, entries, day) },
        )
    }

    /**
     * Consecutive completed scheduled days up to [today]. Today only counts once done,
     * so a habit not yet done today keeps yesterday's streak.
     */
    fun currentStreak(habit: Habit, entries: List<HabitEntry>, today: LocalDate): Int {
        var streak = 0
        for (offset in 0 until MAX_STREAK_LOOKBACK_DAYS) {
            val day = today.minusDays(offset.toLong())
            if (!habit.occursOn(day)) continue
            if (isDayComplete(habit, entries, day)) {
                streak++
            } else if (day != today) {
                break
            }
        }
        return streak
    }

    /** The last [count] weeks, oldest first, ending with the week of [today]. */
    fun lastWeeks(habit: Habit, entries: List<HabitEntry>, today: LocalDate, count: Int): List<HabitWeek> {
        require(count > 0) { "count must be positive" }
        return (count - 1 downTo 0).map { week(habit, entries, today.minusWeeks(it.toLong())) }
    }
}

/** Shows a recorded amount exactly as entered, with a decimal comma and its unit. */
object HabitValues {
    fun format(value: BigDecimal, unit: String?): String {
        val number = value.stripTrailingZeros().toPlainString().replace('.', ',')
        return if (unit.isNullOrBlank()) number else "$number ${unit.trim()}"
    }

    /** Reads a typed amount such as "1,5" or "1.5". Returns null unless it is a single positive number. */
    fun parse(text: String): BigDecimal? {
        val cleaned = text.trim()
        if (cleaned.count { it == ',' || it == '.' } > 1) return null
        return cleaned.replace(',', '.').toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
    }
}
