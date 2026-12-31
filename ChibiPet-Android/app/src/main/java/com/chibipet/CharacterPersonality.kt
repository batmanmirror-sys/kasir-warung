package com.chibipet

import java.util.Locale

/** Small deterministic personality layer: no network or generated profile data is required. */
enum class CharacterArchetype {
    SHY, COOL, ENERGETIC, ELEGANT, WARM, CURIOUS
}

data class CharacterVoiceStyle(
    val pitch: Float,
    val speechRate: Float
)

object CharacterPersonality {
    fun resolve(profile: CharacterProfile): CharacterArchetype {
        val description = (profile.personality + " " + profile.traits.joinToString(" "))
            .lowercase(Locale.ROOT)
        return when {
            hasAny(description, "pemalu", "malu", "pendiam") -> CharacterArchetype.SHY
            hasAny(description, "agresif", "spontan", "berisik", "berani", "semangat") ->
                CharacterArchetype.ENERGETIC
            hasAny(description, "serius", "cuek", "tenang", "dingin", "disiplin") ->
                CharacterArchetype.COOL
            hasAny(description, "anggun", "elegan", "percaya diri", "penari") ->
                CharacterArchetype.ELEGANT
            hasAny(description, "ceria", "hangat", "ramah", "penyayang") ->
                CharacterArchetype.WARM
            hasAny(description, "lembut", "manis") -> CharacterArchetype.SHY
            else -> CharacterArchetype.CURIOUS
        }
    }

    fun voiceStyle(profile: CharacterProfile): CharacterVoiceStyle = when (resolve(profile)) {
        CharacterArchetype.SHY -> CharacterVoiceStyle(1.20f, 0.88f)
        CharacterArchetype.COOL -> CharacterVoiceStyle(0.96f, 0.93f)
        CharacterArchetype.ENERGETIC -> CharacterVoiceStyle(1.24f, 1.04f)
        CharacterArchetype.ELEGANT -> CharacterVoiceStyle(1.10f, 0.90f)
        CharacterArchetype.WARM -> CharacterVoiceStyle(1.14f, 0.96f)
        CharacterArchetype.CURIOUS -> CharacterVoiceStyle(1.18f, 1.00f)
    }

    private fun hasAny(text: String, vararg words: String): Boolean =
        words.any { it in text }
}
