package com.chibipet

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NinaPhonemeEncoderTest {
    @Test
    fun addsBosPadAndEosAroundMappedNfdCharacters() {
        val config = configFile("""{"num_symbols":256,"phoneme_id_map":{"a":[10],"b":[11]}}""")
        try {
            assertArrayEquals(
                longArrayOf(1, 0, 10, 0, 11, 0, 2),
                NinaPhonemeEncoder.encodeIpa("ab", config)
            )
        } finally {
            config.delete()
        }
    }

    @Test
    fun normalizesIpaToNfdBeforeMapping() {
        val config = configFile("""{"num_symbols":256,"phoneme_id_map":{"e":[12],"\u0301":[13]}}""")
        try {
            assertArrayEquals(
                longArrayOf(1, 0, 12, 0, 13, 0, 2),
                NinaPhonemeEncoder.encodeIpa("é", config)
            )
        } finally {
            config.delete()
        }
    }

    @Test
    fun rejectsUnmappedNonWhitespaceIpaInsteadOfSilentlyDroppingIt() {
        val config = configFile("""{"num_symbols":256,"phoneme_id_map":{"a":[10]}}""")
        try {
            try {
                NinaPhonemeEncoder.encodeIpa("aʔ", config)
                throw AssertionError("Expected an unmapped IPA symbol to be rejected.")
            } catch (expected: IllegalArgumentException) {
                assertTrue(expected.message?.contains("tidak tersedia") == true)
            }
        } finally {
            config.delete()
        }
    }

    private fun configFile(json: String): File =
        File.createTempFile("nina-config", ".json").apply { writeText(json) }
}
