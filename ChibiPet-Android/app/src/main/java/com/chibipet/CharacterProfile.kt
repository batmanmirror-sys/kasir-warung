package com.chibipet

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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
    val accentColor: Long,
    val originType: String = "starter",
    val traits: List<String> = emptyList(),
    val skinColor: Long = 0xFFFFE0CB,
    val outfitId: String = "default",
    val accessoryIds: List<String> = emptyList()
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("personality", personality)
        put("voiceId", voiceId); put("lifeStage", lifeStage); put("generation", generation)
        put("parentIds", JSONArray(parentIds)); put("relationship", relationship)
        put("memorySummary", memorySummary); put("hairColor", hairColor)
        put("outfitColor", outfitColor); put("accentColor", accentColor)
        put("originType", originType); put("traits", JSONArray(traits))
        put("skinColor", skinColor); put("outfitId", outfitId)
        put("accessoryIds", JSONArray(accessoryIds))
    }

    companion object {
        private fun readStrings(json: JSONObject, key: String): List<String> {
            val array = json.optJSONArray(key) ?: JSONArray()
            return (0 until array.length()).mapNotNull { i -> array.optString(i).takeIf { it.isNotBlank() } }
        }
        fun fromJson(json: JSONObject) = CharacterProfile(
            id=json.optString("id", UUID.randomUUID().toString()),
            name=json.optString("name", "Chibi"),
            personality=json.optString("personality", "Ramah dan ingin tahu"),
            voiceId=json.optString("voiceId", "default"),
            lifeStage=json.optString("lifeStage", "baby"),
            generation=json.optInt("generation", 0).coerceAtLeast(0),
            parentIds=readStrings(json, "parentIds"),
            relationship=json.optInt("relationship", 0).coerceIn(0,100),
            memorySummary=json.optString("memorySummary", ""),
            hairColor=json.optLong("hairColor", 0xFF493044),
            outfitColor=json.optLong("outfitColor", 0xFFF4A7C8),
            accentColor=json.optLong("accentColor", 0xFFE987B7),
            originType=json.optString("originType", "starter"),
            traits=readStrings(json, "traits"),
            skinColor=json.optLong("skinColor", 0xFFFFE0CB),
            outfitId=json.optString("outfitId", "default"),
            accessoryIds=readStrings(json, "accessoryIds")
        )
        fun shiranui() = CharacterProfile(
            id=UUID.randomUUID().toString(), name="Shiranui",
            personality="Anggun, percaya diri, hangat, sedikit jahil, dan menyukai tarian.",
            voiceId="shiranui_chibi", lifeStage="adult", generation=0,
            parentIds=emptyList(), relationship=10, memorySummary="",
            hairColor=0xFF8E263D, outfitColor=0xFFE84A55, accentColor=0xFFFFC66D,
            originType="onmyoji_shiranui", traits=listOf("penari", "api", "anggun"),
            skinColor=0xFFFFE0D0, outfitId="shiranui_kimono",
            accessoryIds=listOf("gold_hairpin", "ribbon")
        )

        fun starter(name:String="Chibi", generation:Int=0, parents:List<String> = emptyList()) =
            CharacterProfile(
                id=UUID.randomUUID().toString(), name=name,
                personality="Ramah, ceria, penyayang, dan ingin tahu",
                voiceId="default", lifeStage="baby", generation=generation,
                parentIds=parents, relationship=0, memorySummary="",
                hairColor=0xFF493044, outfitColor=0xFFF4A7C8, accentColor=0xFFE987B7,
                originType=if(parents.isEmpty()) "starter" else "breeding"
            )
    }
}
