package com.chibipet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetResponsesTest {
    @Test fun touchResponseHasSpeechAndEmotion() {
        val response = PetResponses.touch()
        assertTrue(response.speech.isNotBlank())
        assertEquals(ChibiCharacterView.Expression.HAPPY, response.expression)
        assertEquals(2, response.priority)
    }

    @Test fun touchResponseReflectsCharacterPersonality() {
        val shy = PetResponses.touch(CharacterProfile.starter().copy(
            personality = "Lembut dan pemalu"
        ))
        val bold = PetResponses.touch(CharacterProfile.starter().copy(
            personality = "Agresif dan spontan"
        ))
        assertTrue(shy.speech in listOf(
            "E-eh, kamu menyentuhku? Hehe…",
            "Aku di sini kok. Temani aku sebentar, ya.",
            "Hihi, jadi malu kalau diperhatikan terus."
        ))
        assertTrue(bold.speech in listOf(
            "Heh! Siap! Ada apa?!",
            "Wah! Kaget aku! Mau bertualang?",
            "Ayo! Aku siap melakukan sesuatu!"
        ))
        assertEquals(ChibiCharacterView.Expression.HAPPY, shy.expression)
        assertEquals(ChibiCharacterView.Expression.HAPPY, bold.expression)
    }

    @Test fun appPickerCarriesItsActionAndInvitation() {
        val response = PetResponses.appPicker()
        assertEquals(PetAction.OPEN_APP_PICKER, response.action)
        assertTrue(response.speech.contains("Pilih aplikasi"))
    }

    @Test fun launchResultNamesTheTargetAndUsesDistinctOutcome() {
        val success = PetResponses.appLaunched("YouTube")
        val failure = PetResponses.appLaunchFailed("YouTube")
        assertTrue(success.speech.contains("YouTube"))
        assertTrue(failure.speech.contains("YouTube"))
        assertEquals(PetAction.LAUNCH_APP, success.action)
        assertEquals(ChibiCharacterView.Expression.SAD, failure.expression)
    }

    @Test fun voiceAssistantResponseHasHigherPriority() {
        assertTrue(PetResponses.voiceAssistant().priority > PetResponses.touch().priority)
    }
}
