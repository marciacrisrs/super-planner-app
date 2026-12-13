package com.superplanner.app.ui.contexto

import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.GoalId
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent
import com.superplanner.app.domain.model.LifeAreas
import com.superplanner.app.domain.port.GoalRepository
import com.superplanner.app.domain.port.LifeAreaRepository
import java.time.Clock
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LifeAreaViewModelTest {
    private val repo = FakeLifeAreaRepository()
    private val goals = FakeGoalRepository()
    private val clock = Clock.fixed(Instant.parse("2026-12-13T12:00:00Z"), ZoneOffset.UTC)

    private fun viewModel() = LifeAreaViewModel(repo, goals, clock)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun useSuggestedAreasAddsTheEightDefaultsOnce() {
        val viewModel = viewModel()

        viewModel.useSuggestedAreas()
        viewModel.useSuggestedAreas()

        assertEquals(LifeAreas.defaults, repo.stored())
    }

    @Test
    fun newAreaGoesToTheEndOfTheList() {
        repo.seed(LifeArea("a", "A", order = 0), LifeArea("b", "B", order = 1))
        val viewModel = viewModel()

        viewModel.add("  Música ")

        val added = repo.stored().single { it.name == "Música" }
        assertEquals(2, added.order)
    }

    @Test
    fun blankNameIsIgnored() {
        val viewModel = viewModel()

        viewModel.add("   ")
        viewModel.rename("missing", "   ")

        assertTrue(repo.stored().isEmpty())
    }

    @Test
    fun setIntentChangesOnlyThatArea() {
        repo.seed(LifeArea("a", "A"), LifeArea("b", "B", order = 1))
        val viewModel = viewModel()

        viewModel.setIntent("b", LifeAreaIntent.EVOLVE)

        assertEquals(LifeAreaIntent.MAINTAIN, repo.byId("a").intent)
        assertEquals(LifeAreaIntent.EVOLVE, repo.byId("b").intent)
    }

    @Test
    fun renameTrimsTheNewName() {
        repo.seed(LifeArea("a", "A"))
        val viewModel = viewModel()

        viewModel.rename("a", " Saúde ")

        assertEquals("Saúde", repo.byId("a").name)
    }

    @Test
    fun archivedAreasLeaveTheVisibleList() {
        repo.seed(LifeArea("a", "A"), LifeArea("b", "B", order = 1))
        val viewModel = viewModel()

        viewModel.archive("a")

        assertTrue(repo.byId("a").archived)
        assertEquals(listOf("b"), viewModel.visible().map { it.id })
    }

    @Test
    fun moveUpSwapsWithThePreviousArea() {
        repo.seed(LifeArea("a", "A", order = 0), LifeArea("b", "B", order = 1), LifeArea("c", "C", order = 2))
        val viewModel = viewModel()

        viewModel.move("c", -1)

        assertEquals(listOf("a", "c", "b"), viewModel.visible().map { it.id })
    }

    @Test
    fun moveBeyondTheEdgesKeepsTheOrder() {
        repo.seed(LifeArea("a", "A", order = 0), LifeArea("b", "B", order = 1))
        val viewModel = viewModel()

        viewModel.move("a", -1)
        viewModel.move("b", 1)

        assertEquals(listOf("a", "b"), viewModel.visible().map { it.id })
    }

    @Test
    fun quarterGoalIsLinkedToTheAreaAndDueInThreeMonths() {
        repo.seed(LifeArea("saude", "Saúde"))
        val viewModel = viewModel()

        viewModel.addGoal("saude", " Correr 5 km ", GoalHorizon.QUARTER)

        val goal = goals.stored().single()
        assertEquals("Correr 5 km", goal.title)
        assertEquals("saude", goal.areaId)
        assertEquals(GoalHorizon.QUARTER, goal.horizon)
        assertEquals(LocalDate.of(2027, 3, 13), goal.dueDate)
    }

    @Test
    fun goalForAnArchivedOrMissingAreaIsRejected() {
        repo.seed(LifeArea("old", "Old", archived = true))
        val viewModel = viewModel()

        viewModel.addGoal("old", "X", GoalHorizon.SEMESTER)
        viewModel.addGoal("missing", "X", GoalHorizon.SEMESTER)
        viewModel.addGoal("old", "  ", GoalHorizon.SEMESTER)

        assertTrue(goals.stored().isEmpty())
    }

    @Test
    fun goalsAreGroupedUnderTheirArea() {
        repo.seed(LifeArea("a", "A"), LifeArea("b", "B", order = 1))
        goals.seed(Goal(GoalId("g1"), "G1", areaId = "a"), Goal(GoalId("g2"), "G2", areaId = "b"), Goal(GoalId("g3"), "G3"))
        val viewModel = viewModel()

        assertEquals(listOf("g1"), viewModel.goalsByArea.value["a"]?.map { it.id.value })
        assertEquals(listOf("g2"), viewModel.goalsByArea.value["b"]?.map { it.id.value })
    }

    @Test
    fun progressIsClampedBetweenZeroAndOneHundred() {
        goals.seed(Goal(GoalId("g1"), "G1", areaId = "a"))
        val viewModel = viewModel()

        viewModel.setProgress("g1", 130)

        assertEquals(100, goals.stored().single().progress)
    }
}

private class FakeLifeAreaRepository : LifeAreaRepository {
    private val state = MutableStateFlow<Map<String, LifeArea>>(emptyMap())

    fun seed(vararg areas: LifeArea) {
        state.value = areas.associateBy { it.id }
    }

    fun stored(): List<LifeArea> = state.value.values.sortedBy { it.order }

    fun byId(id: String): LifeArea = state.value.getValue(id)

    override fun observeAll(): Flow<List<LifeArea>> = state.map { it.values.toList() }

    override suspend fun save(area: LifeArea) {
        state.value = state.value + (area.id to area)
    }

    override suspend fun saveAll(areas: List<LifeArea>) {
        state.value = state.value + areas.associateBy { it.id }
    }

    override suspend fun delete(id: String) {
        state.value = state.value - id
    }
}

private class FakeGoalRepository : GoalRepository {
    private val state = MutableStateFlow<Map<String, Goal>>(emptyMap())

    fun seed(vararg goals: Goal) {
        state.value = goals.associateBy { it.id.value }
    }

    fun stored(): List<Goal> = state.value.values.toList()

    override fun observeAll(): Flow<List<Goal>> = state.map { it.values.toList() }

    override suspend fun getById(id: GoalId): Goal? = state.value[id.value]

    override suspend fun save(goal: Goal) {
        state.value = state.value + (goal.id.value to goal)
    }

    override suspend fun delete(id: GoalId) {
        state.value = state.value - id.value
    }
}
