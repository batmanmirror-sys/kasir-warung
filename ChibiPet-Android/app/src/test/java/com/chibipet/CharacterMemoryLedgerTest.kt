package com.chibipet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterMemoryLedgerTest {
    private fun entry(
        id: String,
        characterId: String = "bibi",
        at: Long,
        text: String = "event"
    ) = CharacterMemoryEntry(id, characterId, "interaction", text, at)

    @Test
    fun appendKeepsMemoriesIsolatedByCharacter() {
        val other = entry("other", characterId = "nilla", at = 1)
        val added = CharacterMemoryLedger.append(listOf(other), entry("bibi-1", at = 2))
        assertEquals(listOf("bibi-1"), added.map { it.id })
        assertTrue(added.all { it.characterId == "bibi" })
    }

    @Test
    fun appendTrimsOldestEntriesToRetentionLimit() {
        val existing = (1L..4L).map { entry("m$it", at = it) }
        val added = CharacterMemoryLedger.append(existing, entry("m5", at = 5), limit = 3)
        assertEquals(listOf("m3", "m4", "m5"), added.map { it.id })
    }

    @Test
    fun recentReturnsNewestFirstForRequestedCharacterOnly() {
        val entries = listOf(
            entry("a", at = 1),
            entry("b", at = 3),
            entry("n", characterId = "nilla", at = 9),
            entry("c", at = 2)
        )
        val recent = CharacterMemoryLedger.recent(entries, "bibi", 2)
        assertEquals(listOf("b", "c"), recent.map { it.id })
    }

    @Test
    fun blankMemoryIsIgnoredAndTextIsBounded() {
        val blank = CharacterMemoryLedger.append(emptyList(), entry("blank", at = 1, text = "  "))
        assertTrue(blank.isEmpty())

        val longText = "x".repeat(250)
        val bounded = CharacterMemoryLedger.append(emptyList(), entry("long", at = 2, text = longText))
        assertEquals(CharacterMemoryLedger.MAX_TEXT_LENGTH, bounded.single().text.length)
    }
}
