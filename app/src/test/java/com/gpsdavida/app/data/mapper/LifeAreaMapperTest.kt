package com.superplanner.app.data.mapper

import com.superplanner.app.data.local.LifeAreaEntity
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent
import org.junit.Assert.assertEquals
import org.junit.Test

class LifeAreaMapperTest {
    @Test
    fun roundTripKeepsIntentOrderAndArchived() {
        val area = LifeArea("saude", "Saúde", "green", LifeAreaIntent.EVOLVE, order = 3, archived = true)

        assertEquals(area, area.toEntity().toDomain())
    }

    @Test
    fun entityStoresIntentByName() {
        val entity = LifeArea("casa", "Casa", "blue", LifeAreaIntent.RECOVER).toEntity()

        assertEquals("RECOVER", entity.intent)
    }

    @Test
    fun unknownIntentFallsBackToMaintain() {
        val entity = LifeAreaEntity("x", "X", "gray", intent = "SOMETHING_ELSE", sortOrder = 0, archived = false)

        assertEquals(LifeAreaIntent.MAINTAIN, entity.toDomain().intent)
    }

    @Test
    fun negativeStoredOrderIsClampedToZero() {
        val entity = LifeAreaEntity("x", "X", "gray", intent = "MAINTAIN", sortOrder = -2, archived = false)

        assertEquals(0, entity.toDomain().order)
    }
}
