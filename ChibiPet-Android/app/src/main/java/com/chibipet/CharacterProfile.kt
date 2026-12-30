package com.chibipet

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Stable character identity and progression data shared by future game systems. */
data class CharacterProfile(
    val id: String,
    val name: String,
    val personality: String,
    val voiceId: String,
    val lifeStage: String,
    val generation: Int,
    val parentIds: List<String>,
    val relationship: Int,
    val memorySummary: String,
    val hairColor: Long,
    val outfitColor: Long,
    val accentColor: Long
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("personality", personality)
        put("voiceId", voiceId); put("lifeStage", lifeStage); put("generation", generation)
        put("parentIds", JSONArray(parentIds)); put("relationship", relationship)
        put("memorySummary", memorySummary); put("hairColor", hairColor)
        put("outfitColor", outfitColor); put("accentColor", accentColor)
    }

    companion object {
        fun fromJson(json: JSONObject): CharacterProfile {
            val parents = json.optJSONArray("parentIds") ?: JSONArray()
            return CharacterProfile(
                id = json.optString("id", UUID.randomUUID().toString()),
                name = json.optString("name", "Chibi"),
                personality = json.optString("personality", "Ramah dan ingin tahu"),
                voiceId = json.optString("voiceId", "default"),
                lifeStage = json.optString("lifeStage", "baby"),
                generation = json.optInt("generation", 0),
                parentIds = (0 until parents.length()).mapNotNull { i ->
                    parents.optString(i).takeIf { it.isNotBlank() }
                },
                relationship = json.optInt("relationship", 0).coerceIn(0, 100),
                memorySummary = json.optString("memorySummary", ""),
                hairColor = json.optLong("hairColor", 0xFF493044),
                outfitColor = json.optLong("outfitColor", 0xFFF4A7C8),
                accentColor = json.optLong("accentColor", 0xFFE987B7)
            )
        }

        fun starter(name: String = "Mimi", generation: Int = 0, parents: List<String> = emptyList()) =
            CharacterProfile(
                id = UUID.randomUUID().toString(), name = name,
                personality = "Ramah, ceria, penyayang, dan ingin tahu",
                voiceId = "default", lifeStage = "baby", generation = generation,
                parentIds = parents, relationship = 0, memorySummary = "",
                hairColor = 0xFF493044, outfitColor = 0xFFF4A7C8, accentColor = 0xFFE987B7
            )
    }
}
