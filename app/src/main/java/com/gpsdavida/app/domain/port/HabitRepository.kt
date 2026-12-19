package com.superplanner.app.domain.port

import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitEntry
import com.superplanner.app.domain.model.HabitId
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun observeAll(): Flow<List<Habit>>
    suspend fun getById(id: HabitId): Habit?
    suspend fun save(habit: Habit)
    suspend fun delete(id: HabitId)
    fun observeCompletions(date: LocalDate): Flow<Map<HabitId, Instant>>
    suspend fun setCompleted(id: HabitId, date: LocalDate, completedAt: Instant?)

    /** Every record from [from] on: measured entries plus yes/no completions (as 1). */
    fun observeEntries(from: LocalDate): Flow<List<HabitEntry>>
    suspend fun addEntry(entry: HabitEntry, recordedAt: Instant)

    /** Removes the latest measured record of the habit on [date]; false when there was none. */
    suspend fun undoLastEntry(id: HabitId, date: LocalDate): Boolean
}
