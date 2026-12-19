package com.superplanner.app.data

import com.superplanner.app.data.local.LifeAreaDao
import com.superplanner.app.data.mapper.toDomain
import com.superplanner.app.data.mapper.toEntity
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.port.LifeAreaRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomLifeAreaRepository @Inject constructor(private val dao: LifeAreaDao) : LifeAreaRepository {
    override fun observeAll(): Flow<List<LifeArea>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }
    override suspend fun save(area: LifeArea) = dao.upsert(area.toEntity())
    override suspend fun saveAll(areas: List<LifeArea>) = dao.upsertAll(areas.map { it.toEntity() })
    override suspend fun delete(id: String) = dao.delete(id)
}
