package com.superplanner.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** One measured record of a habit. The value is kept as exact decimal text. */
@Entity(tableName = "habit_entries", indices = [Index(value = ["habitId", "epochDay"])])
data class HabitEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: String,
    val epochDay: Long,
    val value: String,
    val createdAtEpochMilli: Long,
)

@Dao
interface HabitEntryDao {
    @Query("SELECT * FROM habit_entries WHERE epochDay >= :fromEpochDay ORDER BY epochDay, id")
    fun observeSince(fromEpochDay: Long): Flow<List<HabitEntryEntity>>

    @Insert
    suspend fun insert(entity: HabitEntryEntity): Long

    /** Removes the latest record of the habit on that day, to undo a mistaken tap. */
    @Query(
        "DELETE FROM habit_entries WHERE id = " +
            "(SELECT id FROM habit_entries WHERE habitId = :habitId AND epochDay = :epochDay ORDER BY id DESC LIMIT 1)",
    )
    suspend fun deleteLatest(habitId: String, epochDay: Long): Int

    @Query("DELETE FROM habit_entries WHERE habitId = :habitId")
    suspend fun deleteForHabit(habitId: String)
}
