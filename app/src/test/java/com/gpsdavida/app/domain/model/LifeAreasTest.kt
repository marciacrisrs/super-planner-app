package com.superplanner.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeAreasTest {
    private fun area(id: String, order: Int, archived: Boolean = false) =
        LifeArea(id = id, name = id.uppercase(), order = order, archived = archived)

    @Test
    fun `defaults offer the eight standard areas in order`() {
        val names = LifeAreas.defaults.map { it.name }

        assertEquals(
            listOf("Saúde", "Trabalho", "Estudos", "Finanças", "Casa", "Relacionamentos", "Lazer", "Projetos pessoais"),
            names,
        )
        assertEquals((0..7).toList(), LifeAreas.defaults.map { it.order })
        assertEquals(8, LifeAreas.defaults.map { it.id }.toSet().size)
    }

    @Test
    fun `a new area defaults to maintain`() {
        assertEquals(LifeAreaIntent.MAINTAIN, LifeArea(id = "a", name = "A").intent)
    }

    @Test
    fun `active hides archived areas and follows the user order`() {
        val areas = listOf(area("b", 1), area("a", 0), area("c", 2, archived = true))

        assertEquals(listOf("a", "b"), LifeAreas.active(areas).map { it.id })
    }

    @Test
    fun `reorder moves an area and renumbers the active ones`() {
        val areas = listOf(area("a", 0), area("b", 1), area("c", 2))

        val result = LifeAreas.active(LifeAreas.reorder(areas, "c", 0))

        assertEquals(listOf("c", "a", "b"), result.map { it.id })
        assertEquals(listOf(0, 1, 2), result.map { it.order })
    }

    @Test
    fun `reorder clamps an index past the end`() {
        val areas = listOf(area("a", 0), area("b", 1))

        val result = LifeAreas.active(LifeAreas.reorder(areas, "a", 99))

        assertEquals(listOf("b", "a"), result.map { it.id })
    }

    @Test
    fun `reorder leaves archived areas untouched`() {
        val archived = area("z", 7, archived = true)
        val areas = listOf(area("a", 0), area("b", 1), archived)

        val result = LifeAreas.reorder(areas, "b", 0)

        assertEquals(archived, result.single { it.id == "z" })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `reorder rejects an archived area`() {
        LifeAreas.reorder(listOf(area("a", 0, archived = true)), "a", 0)
    }

    @Test
    fun `archive keeps the area but hides it`() {
        val result = LifeAreas.archive(listOf(area("a", 0), area("b", 1)), "a")

        assertEquals(2, result.size)
        assertTrue(result.single { it.id == "a" }.archived)
        assertFalse(result.single { it.id == "b" }.archived)
    }

    @Test
    fun `setIntent changes only the chosen area`() {
        val result = LifeAreas.setIntent(listOf(area("a", 0), area("b", 1)), "b", LifeAreaIntent.EVOLVE)

        assertEquals(LifeAreaIntent.MAINTAIN, result.single { it.id == "a" }.intent)
        assertEquals(LifeAreaIntent.EVOLVE, result.single { it.id == "b" }.intent)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `setIntent rejects an unknown area`() {
        LifeAreas.setIntent(listOf(area("a", 0)), "x", LifeAreaIntent.RECOVER)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `order cannot be negative`() {
        LifeArea(id = "a", name = "A", order = -1)
    }
}
