package com.chibipet

import android.content.Context
import org.json.JSONArray
import org.json.JSONException

/** Local-first roster. Every character has an independent identity and memory record. */
class CharacterRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chibi_pet_characters_v1", Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<CharacterProfile> {
        val raw = prefs.getString(KEY_ROSTER, null) ?: return seed()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                try { CharacterProfile.fromJson(array.getJSONObject(index)) }
                catch (_: JSONException) { null }
            }.ifEmpty { seed() }
        } catch (_: JSONException) { seed() }
    }

    @Synchronized
    fun active(): CharacterProfile {
        val roster = all()
        val selectedId = prefs.getString(KEY_ACTIVE, null)
        return roster.firstOrNull { it.id == selectedId } ?: roster.first()
    }

    @Synchronized
    fun select(id: String): Boolean {
        if (all().none { it.id == id }) return false
        prefs.edit().putString(KEY_ACTIVE, id).apply()
        return true
    }

    @Synchronized
    fun create(name: String): CharacterProfile {
        val roster = all().toMutableList()
        val safeName = name.trim().take(24).ifBlank { "Chibi ${roster.size + 1}" }
        val profile = CharacterProfile.starter(safeName)
        roster.add(profile)
        save(roster)
        prefs.edit().putString(KEY_ACTIVE, profile.id).apply()
        return profile
    }

    @Synchronized
    fun update(profile: CharacterProfile) {
        val roster = all().map { if (it.id == profile.id) profile else it }
        if (roster.any { it.id == profile.id }) save(roster)
    }

    private fun seed(): List<CharacterProfile> {
        val initial = listOf(CharacterProfile.starter())
        save(initial)
        prefs.edit().putString(KEY_ACTIVE, initial.first().id).apply()
        return initial
    }

    private fun save(roster: List<CharacterProfile>) {
        val array = JSONArray()
        roster.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_ROSTER, array.toString()).apply()
    }

    companion object {
        private const val KEY_ROSTER = "roster_json"
        private const val KEY_ACTIVE = "active_character_id"
    }
}
