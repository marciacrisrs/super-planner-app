package com.superplanner.app.data

import com.superplanner.app.data.local.HabitCompletionDao
import com.superplanner.app.data.local.HabitCompletionEntity
import com.superplanner.app.data.local.HabitDao
import com.superplanner.app.data.local.HabitEntryDao
import com.superplanner.app.data.local.HabitEntryEntity
import com.superplanner.app.data.mapper.toDomain
import com.superplanner.app.data.mapper.toEntity
import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitEntry
import com.superplanner.app.domain.model.HabitId
import com.superplanner.app.domain.port.HabitRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val completionDao: HabitCompletionDao,
    private val entryDao: HabitEntryDao,
) : HabitRepository {
    override fun observeAll(): Flow<List<Habit>> =
        habitDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: HabitId): Habit? = habitDao.getById(id.value)?.toDomain()

    override suspend fun save(habit: Habit) {
        habitDao.upsert(habit.toEntity())
    }

    override suspend fun delete(id: HabitId) {
        completionDao.deleteForHabit(id.value)
        entryDao.deleteForHabit(id.value)
        habitDao.delete(id.value)
    }

    override fun observeCompletions(date: LocalDate): Flow<Map<HabitId, Instant>> =
        completionDao.observeByDay(date.toEpochDay()).map { rows ->
            rows.associate { HabitId(it.habitId) to Instant.ofEpochMilli(it.completedAtEpochMilli) }
        }

    override suspend fun setCompleted(id: HabitId, date: LocalDate, completedAt: Instant?) {
        if (completedAt == null) {
            completionDao.delete(id.value, date.toEpochDay())
        } else {
            completionDao.upsert(
                HabitCompletionEntity(
                    habitId = id.value,
                    epochDay = date.toEpochDay(),
                    completedAtEpochMilli = completedAt.toEpochMilli(),
                ),
            )
        }
    }

    override fun observeEntries(from: LocalDate): Flow<List<HabitEntry>> =
        combine(entryDao.observeSince(from.toEpochDay()), completionDao.observeSince(from.toEpochDay())) { measured, done ->
            measured.mapNotNull { row ->
                row.value.toBigDecimalOrNull()?.takeIf { it.signum() >= 0 }?.let {
                    HabitEntry(HabitId(row.habitId), LocalDate.ofEpochDay(row.epochDay), it)
                }
            } + done.map { HabitEntry(HabitId(it.habitId), LocalDate.ofEpochDay(it.epochDay)) }
        }

    override suspend fun addEntry(entry: HabitEntry, recordedAt: Instant) {
        entryDao.insert(
            HabitEntryEntity(
                habitId = entry.habitId.value,
                epochDay = entry.date.toEpochDay(),
                value = entry.value.toPlainString(),
                createdAtEpochMilli = recordedAt.toEpochMilli(),
            ),
        )
    }

    override suspend fun undoLastEntry(id: HabitId, date: LocalDate): Boolean =
        entryDao.deleteLatest(id.value, date.toEpochDay()) > 0
}
