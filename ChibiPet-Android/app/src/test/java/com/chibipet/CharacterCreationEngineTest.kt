package com.chibipet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterCreationEngineTest {
    private fun parent(name: String, generation: Int, traits: List<String>) =
        CharacterProfile.starter(name, generation).copy(traits = traits)

    @Test
    fun breedingCreatesEggAndKeepsBothParentsInLineage() {
        val first = parent("Mimi", 2, listOf("ceria", "setia"))
        val second = parent("Koko", 4, listOf("tenang", "pemberani"))
        val child = CharacterCreationEngine.breed(first, second, "Anak Mimi", 1234)
        assertNotEquals(first.id, child.id)
        assertEquals("breeding", child.originType)
        assertEquals("egg", child.lifeStage)
        assertEquals(5, child.generation)
        assertEquals(listOf(first.id, second.id), child.parentIds)
        assertTrue(child.traits.isNotEmpty())
    }

    @Test
    fun jogressCreatesAdultFusionAndKeepsBothSources() {
        val first = parent("Mimi", 2, listOf("ceria", "setia"))
        val second = parent("Koko", 4, listOf("tenang", "pemberani"))
        val fusion = CharacterCreationEngine.jogress(first, second, "Mikoko", 5678)
        assertNotEquals(first.id, fusion.id)
        assertEquals("jogress", fusion.originType)
        assertEquals("adult", fusion.lifeStage)
        assertEquals(4, fusion.generation)
        assertEquals(listOf(first.id, second.id), fusion.parentIds)
        assertTrue(fusion.traits.isNotEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun breedingRejectsSameCharacterTwice() {
        val only = parent("Mimi", 0, listOf("ceria"))
        CharacterCreationEngine.breed(only, only, "Invalid", 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun jogressRejectsSameCharacterTwice() {
        val only = parent("Mimi", 0, listOf("ceria"))
        CharacterCreationEngine.jogress(only, only, "Invalid", 1)
    }
}