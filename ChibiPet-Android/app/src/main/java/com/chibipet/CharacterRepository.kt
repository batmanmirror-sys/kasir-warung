package com.chibipet

import android.content.Context
import org.json.JSONArray
import org.json.JSONException

/** Local-first roster. Every character has an independent identity and memory record. */
class CharacterRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chibi_pet_characters_v1", Context.MODE_PRIVATE)
    private var storageDamaged = false

    @Synchronized
    fun all(): List<CharacterProfile> {
        val raw = prefs.getString(KEY_ROSTER, null) ?: return seed()
        return try {
            val parsed = parseRoster(raw).ifEmpty { seed() }
            val migrated = if (parsed.size == 1 && parsed.first().name == "Mimi" &&
                parsed.first().originType == "starter" && parsed.first().generation == 0) {
                listOf(CharacterProfile.shiranui())
            } else parsed
            val withTemporaryAvatars = migrated.toMutableList().apply {
                if (none { it.avatarModelId == "akane" }) add(CharacterProfile.akane())
                if (none { it.avatarModelId == "nilla" }) add(CharacterProfile.nilla())
                if (none { it.avatarModelId == "bibi" }) add(CharacterProfile.bibi())
            }
            if (withTemporaryAvatars.size != migrated.size) {
                save(withTemporaryAvatars)
                val selectedId = prefs.getString(KEY_ACTIVE, null)
                val selectedProfile = migrated.firstOrNull { it.id == selectedId }
                if (selectedProfile == null || selectedProfile.avatarModelId == "akane") {
                    prefs.edit().putString(KEY_ACTIVE, withTemporaryAvatars.first { it.avatarModelId == "bibi" }.id).apply()
                }
            }
            withTemporaryAvatars.also { storageDamaged = false }
        } catch (_: JSONException) {
            val backup = prefs.getString(KEY_ROSTER_BACKUP, null)
            if (backup != null) {
                try {
                    val recovered = parseRoster(backup)
                    if (recovered.isNotEmpty()) {
                        storageDamaged = false
                        prefs.edit().putString(KEY_ROSTER, backup).apply()
                        return recovered
                    }
                } catch (_: JSONException) {
                    // Keep both invalid payloads untouched for manual recovery.
                }
            }
            // Preserve the damaged payload rather than silently replacing it.
            storageDamaged = true
            listOf(CharacterProfile.starter("Pemulihan"))
        }
    }

    private fun parseRoster(raw: String): List<CharacterProfile> {
        val array = JSONArray(raw)
        // Do not silently discard a damaged entry: doing so could permanently lose a character
        // the next time the roster is saved. Fail the whole parse so the known-good backup is tried.
        return (0 until array.length()).map { index ->
            CharacterProfile.fromJson(array.getJSONObject(index))
        }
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
        if (storageDamaged) {
            throw IllegalStateException("Data karakter perlu dipulihkan sebelum bisa diubah.")
        }
        val safeName = name.trim().take(24).ifBlank { "Chibi ${roster.size + 1}" }
        val profile = CharacterProfile.starter(safeName)
        roster.add(profile)
        save(roster)
        prefs.edit().putString(KEY_ACTIVE, profile.id).apply()
        return profile
    }

    @Synchronized
    fun breed(firstId: String, secondId: String, name: String): CharacterProfile {
        val roster = all()
        check(!storageDamaged) { "Data karakter perlu dipulihkan sebelum bisa diubah." }
        val first = roster.firstOrNull { it.id == firstId } ?: error("Karakter pertama tidak ditemukan.")
        val second = roster.firstOrNull { it.id == secondId } ?: error("Karakter kedua tidak ditemukan.")
        val child = CharacterCreationEngine.breed(first, second, name, System.nanoTime().toInt())
        save(roster + child)
        prefs.edit().putString(KEY_ACTIVE, child.id).apply()
        return child
    }

    @Synchronized
    fun jogress(firstId: String, secondId: String, name: String): CharacterProfile {
        val roster = all()
        check(!storageDamaged) { "Data karakter perlu dipulihkan sebelum bisa diubah." }
        val first = roster.firstOrNull { it.id == firstId } ?: error("Karakter pertama tidak ditemukan.")
        val second = roster.firstOrNull { it.id == secondId } ?: error("Karakter kedua tidak ditemukan.")
        val result = CharacterCreationEngine.jogress(first, second, name, System.nanoTime().toInt())
        save(roster + result)
        prefs.edit().putString(KEY_ACTIVE, result.id).apply()
        return result
    }

    @Synchronized
    fun update(profile: CharacterProfile) {
        val current = all()
        check(!storageDamaged) { "Data karakter perlu dipulihkan sebelum bisa diubah." }
        val roster = current.map { if (it.id == profile.id) profile else it }
        if (roster.any { it.id == profile.id }) save(roster)
    }

    private fun seed(): List<CharacterProfile> {
        val initial = listOf(CharacterProfile.shiranui(), CharacterProfile.bibi(), CharacterProfile.akane(), CharacterProfile.nilla())
        save(initial)
        prefs.edit().putString(KEY_ACTIVE, initial.first { it.avatarModelId == "bibi" }.id).apply()
        return initial
    }

    private fun save(roster: List<CharacterProfile>) {
        val array = JSONArray()
        roster.forEach { array.put(it.toJson()) }
        val previous = prefs.getString(KEY_ROSTER, null)
        if (previous != null) {
            try {
                parseRoster(previous)
                prefs.edit().putString(KEY_ROSTER_BACKUP, previous).apply()
            } catch (_: JSONException) {
                // Never replace the last known-good backup with malformed data.
            }
        }
        prefs.edit().putString(KEY_ROSTER, array.toString()).apply()
    }

    companion object {
        private const val KEY_ROSTER = "roster_json"
        private const val KEY_ROSTER_BACKUP = "roster_backup_json"
        private const val KEY_ACTIVE = "active_character_id"
    }
}
