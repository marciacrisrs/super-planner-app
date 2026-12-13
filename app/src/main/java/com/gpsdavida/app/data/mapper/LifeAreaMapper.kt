package com.superplanner.app.data.mapper

import com.superplanner.app.data.local.LifeAreaEntity
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent

fun LifeAreaEntity.toDomain(): LifeArea =
    LifeArea(
        id = id,
        name = name,
        colorKey = colorKey,
        intent = LifeAreaIntent.entries.firstOrNull { it.name == intent } ?: LifeAreaIntent.MAINTAIN,
        order = sortOrder.coerceAtLeast(0),
        archived = archived,
    )

fun LifeArea.toEntity(): LifeAreaEntity =
    LifeAreaEntity(
        id = id,
        name = name,
        colorKey = colorKey,
        intent = intent.name,
        sortOrder = order,
        archived = archived,
    )
