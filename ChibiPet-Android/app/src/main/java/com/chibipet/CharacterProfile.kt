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
    val accessoryIds: List<String> = emptyList(),
    val avatarModelId: String? = null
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
        if (avatarModelId != null) put("avatarModelId", avatarModelId)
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
            accessoryIds=readStrings(json, "accessoryIds"),
            avatarModelId=json.optString("avatarModelId").takeIf { it.isNotBlank() && it != "null" }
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


        /** Temporary original VRM avatars used to validate the real 3D pipeline. */
        fun akane() = CharacterProfile(
            id=UUID.nameUUIDFromBytes("chibi-pet-temp-akane-v1".toByteArray()).toString(),
            name="Akane",
            personality="Ceria, hangat, sedikit usil, dan penuh rasa ingin tahu. Gadis rubah yang suka menemani.",
            voiceId="akane", lifeStage="adult", generation=0,
            parentIds=emptyList(), relationship=10, memorySummary="",
            hairColor=0xFFB85D38, outfitColor=0xFF8F3346, accentColor=0xFFFFC66D,
            originType="temporary_vrm", traits=listOf("gadis rubah", "ceria", "hangat"),
            skinColor=0xFFFFE0D0, outfitId="mint_akane_vrm",
            accessoryIds=listOf("fox_ears", "fox_tail"), avatarModelId="akane"
        )

        fun nilla() = CharacterProfile(
            id=UUID.nameUUIDFromBytes("chibi-pet-temp-nilla-v1".toByteArray()).toString(),
            name="Nilla",
            personality="Lembut, manis, pemalu, dan suka memperhatikan hal-hal kecil. Gadis kucing yang setia menemani.",
            voiceId="nilla", lifeStage="adult", generation=0,
            parentIds=emptyList(), relationship=10, memorySummary="",
            hairColor=0xFFE9D6B9, outfitColor=0xFFB7A5D0, accentColor=0xFFF4C9D9,
            originType="temporary_vrm", traits=listOf("gadis kucing", "lembut", "manis"),
            skinColor=0xFFFFE5D7, outfitId="mint_nilla_vrm",
            accessoryIds=listOf("cat_ears"), avatarModelId="nilla"
        )

        /** Verified VRoid Project CC0 sample used for the first real VRM pipeline test. */
        fun bibi() = CharacterProfile(
            id=UUID.nameUUIDFromBytes("chibi-pet-temp-bibi-v1".toByteArray()).toString(),
            name="Bibi",
            personality="Ramah, ceria, lembut, dan ingin tahu.",
            voiceId="default", lifeStage="adult", generation=0,
            parentIds=emptyList(), relationship=10, memorySummary="",
            hairColor=0xFF6B4938, outfitColor=0xFF6E9A78, accentColor=0xFFE8C88C,
            originType="temporary_vrm", traits=listOf("ramah", "ceria", "lembut"),
            skinColor=0xFFFFE0CB, outfitId="vroid_bibi_vrm", avatarModelId="bibi"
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
