package com.chibipet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A small, private, per-character event record. It is not a transcript of microphone audio. */
data class CharacterMemoryEntry(
    val id: String,
    val characterId: String,
    val kind: String,
    val text: String,
    val createdAtEpochMillis: Long
) {
    fun toJson() = JSONObject().apply {
        put("id", id)
        put("characterId", characterId)
        put("kind", kind)
        put("text", text)
        put("createdAtEpochMillis", createdAtEpochMillis)
    }

    companion object {
        fun fromJson(json: JSONObject) = CharacterMemoryEntry(
            id = json.optString("id"),
            characterId = json.optString("characterId"),
            kind = json.optString("kind", "note"),
            text = json.optString("text"),
            createdAtEpochMillis = json.optLong("createdAtEpochMillis")
        )
    }
}

/** Pure ledger rules, kept separate so ordering and retention can be unit-tested. */
object CharacterMemoryLedger {
    const val MAX_ENTRIES_PER_CHARACTER = 100
    const val MAX_TEXT_LENGTH = 180

    fun append(
        existing: List<CharacterMemoryEntry>,
        entry: CharacterMemoryEntry,
        limit: Int = MAX_ENTRIES_PER_CHARACTER
    ): List<CharacterMemoryEntry> {
        val safeLimit = limit.coerceAtLeast(1)
        val safeText = entry.text.trim().take(MAX_TEXT_LENGTH)
        if (entry.characterId.isBlank() || safeText.isBlank()) return existing
        val safeEntry = entry.copy(
            kind = entry.kind.trim().take(32).ifBlank { "note" },
            text = safeText
        )
        return (existing.filterNot { it.id == safeEntry.id } + safeEntry)
            .filter { it.characterId == safeEntry.characterId }
            .sortedWith(compareBy<CharacterMemoryEntry> { it.createdAtEpochMillis }.thenBy { it.id })
            .takeLast(safeLimit)
    }

    fun recent(
        entries: List<CharacterMemoryEntry>,
        characterId: String,
        limit: Int = 20
    ): List<CharacterMemoryEntry> = entries
        .filter { it.characterId == characterId }
        .sortedWith(compareByDescending<CharacterMemoryEntry> { it.createdAtEpochMillis }
            .thenByDescending { it.id })
        .take(limit.coerceAtLeast(0))
}

/** Local-only storage, keyed by character ID so one character never reads another's memories. */
class CharacterMemoryRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chibi_pet_character_memory_v1", Context.MODE_PRIVATE)

    @Synchronized
    fun recent(characterId: String, limit: Int = 20): List<CharacterMemoryEntry> {
        if (characterId.isBlank()) return emptyList()
        val raw = prefs.getString(key(characterId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val parsed = (0 until array.length()).map { CharacterMemoryEntry.fromJson(array.getJSONObject(it)) }
            CharacterMemoryLedger.recent(parsed, characterId, limit)
        } catch (_: Exception) {
            // Keep damaged bytes untouched; a later write must not erase them silently.
            emptyList()
        }
    }

    @Synchronized
    fun remember(characterId: String, kind: String, text: String): Boolean {
        if (characterId.isBlank() || text.isBlank()) return false
        val storageKey = key(characterId)
        val raw = prefs.getString(storageKey, null)
        val existing = if (raw == null) emptyList() else try {
            val array = JSONArray(raw)
            (0 until array.length()).map { CharacterMemoryEntry.fromJson(array.getJSONObject(it)) }
        } catch (_: Exception) {
            return false
        }
        val entry = CharacterMemoryEntry(
            id = UUID.randomUUID().toString(),
            characterId = characterId,
            kind = kind,
            text = text,
            createdAtEpochMillis = System.currentTimeMillis()
        )
        val next = CharacterMemoryLedger.append(existing, entry)
        val array = JSONArray()
        next.forEach { array.put(it.toJson()) }
        return prefs.edit().putString(storageKey, array.toString()).commit()
    }

    private fun key(characterId: String) = "character_$characterId"
}
