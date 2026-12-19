package com.superplanner.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val plannedDurationMinutes: Long,
    val daysOfWeek: String,
    val windowStartMinute: Int?,
    val windowEndMinute: Int?,
    val priority: String,
    val goalId: String?,
    val areaId: String? = null,
    val unit: String? = null,
    /** Exact decimal as text, so 0.1 stays 0.1. */
    val dailyTarget: String? = null,
    @ColumnInfo(defaultValue = "1") val active: Boolean = true,
)
