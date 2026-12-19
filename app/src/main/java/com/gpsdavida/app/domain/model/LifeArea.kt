package com.superplanner.app.domain.model

/** What the user wants from a life area over the next 3 to 6 months. */
enum class LifeAreaIntent {
    /** Grow: the area gets goals and deliberate progress. */
    EVOLVE,

    /** Keep the current level with minimum effort. */
    MAINTAIN,

    /** Bring the area back after a period of neglect. */
    RECOVER,
}

data class LifeArea(
    val id: String,
    val name: String,
    val colorKey: String = "default",
    val intent: LifeAreaIntent = LifeAreaIntent.MAINTAIN,
    val order: Int = 0,
    val archived: Boolean = false,
) {
    init {
        require(order >= 0) { "Life area order must not be negative" }
    }
}

/** Pure rules for the user's list of life areas. */
object LifeAreas {
    /** The areas offered when the user has none yet. */
    val defaults: List<LifeArea> = listOf(
        "health" to "Saúde",
        "work" to "Trabalho",
        "studies" to "Estudos",
        "finances" to "Finanças",
        "home" to "Casa",
        "relationships" to "Relacionamentos",
        "leisure" to "Lazer",
        "personal-projects" to "Projetos pessoais",
    ).mapIndexed { index, (id, name) -> LifeArea(id = id, name = name, colorKey = id, order = index) }

    /** Active areas in the user's order. */
    fun active(areas: List<LifeArea>): List<LifeArea> =
        areas.filterNot { it.archived }.sortedWith(compareBy({ it.order }, { it.name }))

    /**
     * Moves the active area [id] to [newIndex] among the active areas and renumbers
     * them 0..n-1. Archived areas keep their values.
     */
    fun reorder(areas: List<LifeArea>, id: String, newIndex: Int): List<LifeArea> {
        val ordered = active(areas).toMutableList()
        val current = ordered.indexOfFirst { it.id == id }
        require(current >= 0) { "Unknown or archived life area: $id" }
        val moved = ordered.removeAt(current)
        ordered.add(newIndex.coerceIn(0, ordered.size), moved)
        val renumbered = ordered.mapIndexed { index, area -> area.copy(order = index) }.associateBy { it.id }
        return areas.map { renumbered[it.id] ?: it }
    }

    fun archive(areas: List<LifeArea>, id: String): List<LifeArea> {
        require(areas.any { it.id == id }) { "Unknown life area: $id" }
        return areas.map { if (it.id == id) it.copy(archived = true) else it }
    }

    fun setIntent(areas: List<LifeArea>, id: String, intent: LifeAreaIntent): List<LifeArea> {
        require(areas.any { it.id == id }) { "Unknown life area: $id" }
        return areas.map { if (it.id == id) it.copy(intent = intent) else it }
    }
}
