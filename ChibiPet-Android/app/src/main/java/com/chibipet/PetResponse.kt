package com.chibipet

/** One coordinated event describes what the companion says, shows, and does. */
enum class PetAction { NONE, OPEN_APP_PICKER, OPEN_VOICE_ASSISTANT, LAUNCH_APP, START_DANCE, STOP_DANCE }

data class PetResponse(
    val speech: String,
    val expression: ChibiCharacterView.Expression,
    val restingExpression: ChibiCharacterView.Expression = ChibiCharacterView.Expression.IDLE,
    val action: PetAction = PetAction.NONE,
    val priority: Int = 0
)

object PetResponses {
    fun touch(profile: CharacterProfile? = null): PetResponse {
        val archetype = profile?.let(CharacterPersonality::resolve) ?: CharacterArchetype.CURIOUS
        val lines = when (archetype) {
            CharacterArchetype.SHY -> listOf(
                "E-eh, kamu menyentuhku? Hehe…",
                "Aku di sini kok. Temani aku sebentar, ya.",
                "Hihi, jadi malu kalau diperhatikan terus."
            )
            CharacterArchetype.COOL -> listOf(
                "Hm? Ada apa? Aku siap menemanimu.",
                "Aku di sini. Ada yang ingin kamu lakukan?",
                "Heh, jangan kira aku tidak memperhatikanmu."
            )
            CharacterArchetype.ENERGETIC -> listOf(
                "Heh! Siap! Ada apa?!",
                "Wah! Kaget aku! Mau bertualang?",
                "Ayo! Aku siap melakukan sesuatu!"
            )
            CharacterArchetype.ELEGANT -> listOf(
                "Hmm? Sedang mencariku, ya?",
                "Hehe, ingin menarik perhatianku rupanya.",
                "Aku di sini, jangan sungkan menyapaku."
            )
            CharacterArchetype.WARM -> listOf(
                "Hai! Senang kamu menyapaku lagi.",
                "Aku di sini menemanimu. Ada cerita hari ini?",
                "Hehe, sentuhan kecil darimu bikin aku senang."
            )
            CharacterArchetype.CURIOUS -> listOf(
                "Oh? Ada sesuatu yang ingin kamu tunjukkan?",
                "Aku penasaran, hari ini kita mau apa?",
                "Hehe, kamu memanggilku? Aku siap!"
            )
        }
        val expression = when (archetype) {
            CharacterArchetype.COOL -> ChibiCharacterView.Expression.SURPRISED
            CharacterArchetype.SHY, CharacterArchetype.ELEGANT,
            CharacterArchetype.WARM, CharacterArchetype.ENERGETIC,
            CharacterArchetype.CURIOUS -> ChibiCharacterView.Expression.HAPPY
        }
        return PetResponse(lines.random(), expression,
            ChibiCharacterView.Expression.IDLE, priority = 2)
    }

    fun appPicker(): PetResponse = PetResponse(
        "Mau main apa hari ini? Pilih aplikasi atau game, ya! ♡",
        ChibiCharacterView.Expression.HAPPY, action = PetAction.OPEN_APP_PICKER, priority = 2
    )

    fun appLaunched(label: String): PetResponse = PetResponse(
        "Yeay, kita buka $label! ♡", ChibiCharacterView.Expression.HAPPY,
        action = PetAction.LAUNCH_APP, priority = 3
    )

    fun appLaunchFailed(label: String): PetResponse = PetResponse(
        "Maaf, aku belum berhasil membuka $label.", ChibiCharacterView.Expression.SAD,
        priority = 3
    )

    fun voiceAssistant(): PetResponse = PetResponse(
        "Aku siap mendengarkanmu.", ChibiCharacterView.Expression.HAPPY,
        action = PetAction.OPEN_VOICE_ASSISTANT, priority = 4
    )
}
