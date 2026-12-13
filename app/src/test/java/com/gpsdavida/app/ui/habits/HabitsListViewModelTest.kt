package com.superplanner.app.ui.habits

import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitEntry
import com.superplanner.app.domain.model.HabitId
import com.superplanner.app.domain.port.HabitRepository
import com.superplanner.app.domain.usecase.ObserveHabits
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitsListViewModelTest {
    // Sunday 2026-12-13, so the week runs from Monday 2026-12-07.
    private val clock = Clock.fixed(Instant.parse("2026-12-13T12:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 13)
    private val repo = FakeHabitRepository()

    private val water = Habit(
        id = HabitId("agua"),
        title = "Beber água",
        plannedDuration = Duration.ofMinutes(1),
        daysOfWeek = emptySet(),
        unit = "l",
        dailyTarget = BigDecimal("2"),
    )
    private val reading = Habit(id = HabitId("ler"), title = "Ler", plannedDuration = Duration.ofMinutes(20), daysOfWeek = emptySet())

    private fun viewModel() = HabitsListViewModel(ObserveHabits(repo), repo, clock)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rowsShowTodayTotalAgainstTarget() {
        repo.habits.value = listOf(water)
        repo.entries.value = listOf(HabitEntry(water.id, today, BigDecimal("0.5")), HabitEntry(water.id, today, BigDecimal("1")))

        val row = viewModel().rows.value.single()

        assertEquals(0, BigDecimal("1.5").compareTo(row.today))
        assertFalse(row.doneToday)
    }

    @Test
    fun recordingATypedAmountAddsAnEntryForToday() {
        repo.habits.value = listOf(water)
        val viewModel = viewModel()

        assertTrue(viewModel.record(water.id, "0,5"))

        assertEquals(listOf(HabitEntry(water.id, today, BigDecimal("0.5"))), repo.entries.value)
        assertEquals(0, BigDecimal("0.5").compareTo(viewModel.rows.value.single().today))
    }

    @Test
    fun anUnreadableAmountRecordsNothing() {
        repo.habits.value = listOf(water)
        val viewModel = viewModel()

        assertFalse(viewModel.record(water.id, "meio litro"))

        assertTrue(repo.entries.value.isEmpty())
    }

    @Test
    fun yesNoHabitIsMarkedDoneLikeTheDayScreen() {
        repo.habits.value = listOf(reading)
        val viewModel = viewModel()

        viewModel.record(reading.id, "")

        assertEquals(clock.instant(), repo.completions[reading.id to today])
        assertTrue(viewModel.rows.value.single().doneToday)
    }

    @Test
    fun undoRemovesTheLastMeasuredRecord() {
        repo.habits.value = listOf(water)
        val viewModel = viewModel()
        viewModel.record(water.id, "1")
        viewModel.record(water.id, "0,3")

        viewModel.undo(water.id)

        assertEquals(listOf(HabitEntry(water.id, today, BigDecimal("1"))), repo.entries.value)
    }

    @Test
    fun undoOnAYesNoHabitClearsToday() {
        repo.habits.value = listOf(reading)
        val viewModel = viewModel()
        viewModel.record(reading.id, "")

        viewModel.undo(reading.id)

        assertFalse(viewModel.rows.value.single().doneToday)
    }

    @Test
    fun rowsCarryWeekAndStreak() {
        repo.habits.value = listOf(reading)
        repo.entries.value = listOf(today.minusDays(1), today.minusDays(2), today.minusDays(9)).map { HabitEntry(reading.id, it) }

        val row = viewModel().rows.value.single()

        assertEquals(2, row.week.completedDays)
        assertEquals(7, row.week.scheduledDays)
        assertEquals(2, row.streak)
        assertEquals(HabitsListViewModel.HISTORY_WEEKS, row.lastWeeks.size)
        assertEquals(1, row.lastWeeks[row.lastWeeks.size - 2].completedDays)
    }

    @Test
    fun inactiveHabitsAreListedAfterActiveOnes() {
        repo.habits.value = listOf(reading.copy(active = false), water)

        assertEquals(listOf(water.id, reading.id), viewModel().rows.value.map { it.habit.id })
    }
}

private class FakeHabitRepository : HabitRepository {
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val entries = MutableStateFlow<List<HabitEntry>>(emptyList())
    private val completionsFlow = MutableStateFlow<Map<Pair<HabitId, LocalDate>, Instant>>(emptyMap())
    val completions: Map<Pair<HabitId, LocalDate>, Instant> get() = completionsFlow.value

    override fun observeAll(): Flow<List<Habit>> = habits
    override suspend fun getById(id: HabitId): Habit? = habits.value.firstOrNull { it.id == id }
    override suspend fun save(habit: Habit) {
        habits.value = habits.value.filterNot { it.id == habit.id } + habit
    }
    override suspend fun delete(id: HabitId) {
        habits.value = habits.value.filterNot { it.id == id }
    }
    override fun observeCompletions(date: LocalDate): Flow<Map<HabitId, Instant>> =
        completionsFlow.map { all -> all.filterKeys { it.second == date }.mapKeys { it.key.first } }
    override suspend fun setCompleted(id: HabitId, date: LocalDate, completedAt: Instant?) {
        completionsFlow.value = if (completedAt == null) completionsFlow.value - (id to date)
        else completionsFlow.value + ((id to date) to completedAt)
    }
    override fun observeEntries(from: LocalDate): Flow<List<HabitEntry>> =
        kotlinx.coroutines.flow.combine(entries, completionsFlow) { measured, done ->
            measured.filter { it.date >= from } + done.keys.filter { it.second >= from }.map { HabitEntry(it.first, it.second) }
        }
    override suspend fun addEntry(entry: HabitEntry, recordedAt: Instant) {
        entries.value = entries.value + entry
    }
    override suspend fun undoLastEntry(id: HabitId, date: LocalDate): Boolean {
        val last = entries.value.lastOrNull { it.habitId == id && it.date == date } ?: return false
        val index = entries.value.lastIndexOf(last)
        entries.value = entries.value.filterIndexed { i, _ -> i != index }
        return true
    }
}
