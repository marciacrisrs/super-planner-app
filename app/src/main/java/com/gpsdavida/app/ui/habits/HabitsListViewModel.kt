package com.superplanner.app.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitEntry
import com.superplanner.app.domain.model.HabitId
import com.superplanner.app.domain.model.HabitProgress
import com.superplanner.app.domain.model.HabitValues
import com.superplanner.app.domain.model.HabitWeek
import com.superplanner.app.domain.port.HabitRepository
import com.superplanner.app.domain.usecase.ObserveHabits
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A habit with how it is going: today, this week, the streak and the last weeks (oldest first). */
data class HabitProgressRow(
    val habit: Habit,
    val today: BigDecimal,
    val doneToday: Boolean,
    val week: HabitWeek,
    val streak: Int,
    val lastWeeks: List<HabitWeek>,
)

@HiltViewModel
class HabitsListViewModel @Inject constructor(
    observeHabits: ObserveHabits,
    private val repository: HabitRepository,
    private val clock: Clock,
) : ViewModel() {

    val rows: StateFlow<List<HabitProgressRow>> =
        combine(observeHabits(), repository.observeEntries(today().minusWeeks(HISTORY_WEEKS.toLong()))) { list, entries ->
            val day = today()
            list.sortedBy { !it.active }.map { habit -> row(habit, entries, day) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val habits: StateFlow<List<Habit>> =
        rows.map { list -> list.map { it.habit } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Records today. A measured habit takes the typed [amount] ("1,5" or "1.5");
     * a yes/no habit is marked done, the same way the day screen does it.
     * Returns false when the amount cannot be read.
     */
    fun record(id: HabitId, amount: String): Boolean {
        val habit = rows.value.firstOrNull { it.habit.id == id }?.habit ?: return false
        val day = today()
        if (!habit.isMeasured) {
            viewModelScope.launch { repository.setCompleted(id, day, clock.instant()) }
            return true
        }
        val value = HabitValues.parse(amount) ?: return false
        viewModelScope.launch { repository.addEntry(HabitEntry(id, day, value), clock.instant()) }
        return true
    }

    /** Takes back today's last record of the habit. */
    fun undo(id: HabitId) {
        val habit = rows.value.firstOrNull { it.habit.id == id }?.habit ?: return
        val day = today()
        viewModelScope.launch {
            if (habit.isMeasured) repository.undoLastEntry(id, day) else repository.setCompleted(id, day, null)
        }
    }

    private fun row(habit: Habit, entries: List<HabitEntry>, day: LocalDate) = HabitProgressRow(
        habit = habit,
        today = HabitProgress.dayTotal(habit, entries, day),
        doneToday = HabitProgress.isDayComplete(habit, entries, day),
        week = HabitProgress.week(habit, entries, day),
        streak = HabitProgress.currentStreak(habit, entries, day),
        lastWeeks = HabitProgress.lastWeeks(habit, entries, day, HISTORY_WEEKS),
    )

    private fun today(): LocalDate = LocalDate.now(clock)

    private val Habit.isMeasured: Boolean get() = !unit.isNullOrBlank() || dailyTarget != null

    companion object {
        /** Weeks of history kept on screen; the streak also looks back this far. */
        const val HISTORY_WEEKS = 12
    }
}
