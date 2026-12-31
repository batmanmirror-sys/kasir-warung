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
        val personality = profile?.personality.orEmpty().lowercase()
        val lines = when {
            "pemalu" in personality || "lembut" in personality -> listOf(
                "E-eh, kamu menyentuhku? Hehe…",
                "Aku di sini kok. Temani aku sebentar, ya.",
                "Hihi, jadi malu kalau diperhatikan terus."
            )
            "serius" in personality || "cuek" in personality -> listOf(
                "Hm? Ada apa? Aku siap menemanimu.",
                "Aku di sini. Ada yang ingin kamu lakukan?",
                "Heh, jangan kira aku tidak memperhatikanmu."
            )
            "agresif" in personality || "spontan" in personality -> listOf(
                "Heh! Siap! Ada apa?!",
                "Wah! Kaget aku! Mau bertualang?",
                "Ayo! Aku siap melakukan sesuatu!"
            )
            "anggun" in personality || "jahil" in personality -> listOf(
                "Hmm? Sedang mencariku, ya?",
                "Hehe, ingin menarik perhatianku rupanya.",
                "Aku di sini, jangan sungkan menyapaku."
            )
            else -> listOf(
                "Hehe, geli! Jangan tiba-tiba begitu dong~",
                "Iya, iya, aku di sini menemanimu! ♡",
                "Hihi, kamu mau mengajakku bermain?",
                "Senang kamu datang lagi!"
            )
        }
        return PetResponse(lines.random(), ChibiCharacterView.Expression.HAPPY,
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
