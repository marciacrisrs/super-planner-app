package com.superplanner.app.ui.contexto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.GoalId
import com.superplanner.app.domain.model.GoalRules
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent
import com.superplanner.app.domain.model.LifeAreas
import com.superplanner.app.domain.port.GoalRepository
import com.superplanner.app.domain.port.LifeAreaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LifeAreaViewModel @Inject constructor(
    private val repo: LifeAreaRepository,
    private val goals: GoalRepository,
    private val clock: Clock,
) : ViewModel() {
    private val all: StateFlow<List<LifeArea>> = repo.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Active areas in the user's order; archived areas are hidden. */
    val areas: StateFlow<List<LifeArea>> = all.map(LifeAreas::active).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val allGoals: StateFlow<List<Goal>> = goals.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Goals of each active area, keyed by area id, in priority and due date order. */
    val goalsByArea: StateFlow<Map<String, List<Goal>>> =
        combine(areas, allGoals) { visibleAreas, goalList ->
            visibleAreas.associate { area -> area.id to GoalRules.goalsOf(area, goalList) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    internal fun visible(): List<LifeArea> = LifeAreas.active(all.value)

    fun useSuggestedAreas() {
        val existing = all.value.map { it.id }.toSet()
        val missing = LifeAreas.defaults.filterNot { it.id in existing }
        if (missing.isEmpty()) return
        viewModelScope.launch { repo.saveAll(missing) }
    }

    fun add(name: String) {
        if (name.isBlank()) return
        val nextOrder = visible().maxOfOrNull { it.order + 1 } ?: 0
        viewModelScope.launch { repo.save(LifeArea(UUID.randomUUID().toString(), name.trim(), order = nextOrder)) }
    }

    fun rename(id: String, name: String) {
        if (name.isBlank()) return
        val area = all.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { repo.save(area.copy(name = name.trim())) }
    }

    fun setIntent(id: String, intent: LifeAreaIntent) = saveChanged(LifeAreas.setIntent(all.value, id, intent))

    fun archive(id: String) = saveChanged(LifeAreas.archive(all.value, id))

    /** Moves the area [delta] positions in the visible list; moves past the edges do nothing. */
    fun move(id: String, delta: Int) {
        val ordered = visible()
        val index = ordered.indexOfFirst { it.id == id }
        if (index < 0 || index + delta !in ordered.indices) return
        saveChanged(LifeAreas.reorder(all.value, id, index + delta))
    }

    private fun saveChanged(updated: List<LifeArea>) {
        val before = all.value.associateBy { it.id }
        val changed = updated.filter { before[it.id] != it }
        if (changed.isEmpty()) return
        viewModelScope.launch { repo.saveAll(changed) }
    }

    /** Creates a goal in the area [areaId], due at the end of [horizon] from today. */
    fun addGoal(areaId: String, title: String, horizon: GoalHorizon) {
        if (title.isBlank()) return
        val area = all.value.firstOrNull { it.id == areaId }
        if (!GoalRules.canAssign(area)) return
        val today = LocalDate.now(clock)
        val goal = Goal(
            id = GoalId(UUID.randomUUID().toString()),
            title = title.trim(),
            horizon = horizon,
            dueDate = horizon.dueDateFrom(today),
        )
        viewModelScope.launch { goals.save(GoalRules.assign(goal, checkNotNull(area))) }
    }

    fun setProgress(goalId: String, progress: Int) {
        val goal = allGoals.value.firstOrNull { it.id.value == goalId } ?: return
        viewModelScope.launch { goals.save(GoalRules.withProgress(goal, progress)) }
    }
}
