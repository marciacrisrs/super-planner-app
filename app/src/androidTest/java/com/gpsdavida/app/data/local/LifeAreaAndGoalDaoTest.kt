package com.superplanner.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.superplanner.app.data.mapper.toDomain
import com.superplanner.app.data.mapper.toEntity
import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.GoalId
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent
import com.superplanner.app.domain.model.Priority
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LifeAreaAndGoalDaoTest {
    private lateinit var database: SuperPlannerDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SuperPlannerDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun lifeAreasComeBackInTheirSavedOrder() = runTest {
        val areas = listOf(
            LifeArea("b", "B", "blue", LifeAreaIntent.EVOLVE, order = 1),
            LifeArea("a", "A", "red", LifeAreaIntent.RECOVER, order = 0, archived = true),
        )

        database.lifeAreaDao().upsertAll(areas.map { it.toEntity() })
        val loaded = database.lifeAreaDao().observeAll().first().map { it.toDomain() }

        assertEquals(areas.sortedBy { it.order }, loaded)
    }

    @Test
    fun goalDetailsSurviveDaoRoundTrip() = runTest {
        val goal = Goal(
            id = GoalId("g1"),
            title = "Correr 5 km",
            description = "Sem parar",
            areaId = "saude",
            horizon = GoalHorizon.SEMESTER,
            dueDate = LocalDate.of(2027, 6, 30),
            priority = Priority.REQUIRED,
            progress = 25,
        )

        database.goalDao().upsert(goal.toEntity())

        assertEquals(goal, database.goalDao().getById("g1")?.toDomain())
    }
}
