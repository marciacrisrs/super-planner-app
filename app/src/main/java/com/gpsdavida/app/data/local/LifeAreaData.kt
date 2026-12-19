package com.superplanner.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "life_areas")
data class LifeAreaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorKey: String,
    @ColumnInfo(defaultValue = "MAINTAIN") val intent: String,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int,
    @ColumnInfo(defaultValue = "0") val archived: Boolean,
)

@Dao
interface LifeAreaDao {
    @androidx.room.Query("SELECT * FROM life_areas ORDER BY sortOrder, name") fun observeAll(): Flow<List<LifeAreaEntity>>
    @androidx.room.Upsert suspend fun upsert(entity: LifeAreaEntity)
    @androidx.room.Upsert suspend fun upsertAll(entities: List<LifeAreaEntity>)
    @androidx.room.Query("DELETE FROM life_areas WHERE id = :id") suspend fun delete(id: String)
}
