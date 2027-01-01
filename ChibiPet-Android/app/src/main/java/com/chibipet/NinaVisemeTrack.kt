package com.chibipet

/**
 * Lightweight IPA-to-VRM-viseme timing estimate for Nina playback.
 *
 * eSpeak supplies the phoneme sequence, while VITS supplies only the final PCM
 * waveform. Since this model does not expose per-phoneme timestamps, durations
 * are estimated by phoneme class and normalized to the actual clip duration.
 */
internal object NinaVisemeTrack {
    data class Frame(
        val expression: String,
        val durationMs: Long,
        val weight: Float = 0.9f
    )

    fun build(ipa: String, sampleCount: Int, sampleRate: Int): List<Frame> {
        if (ipa.isBlank() || sampleCount <= 0 || sampleRate <= 0) return emptyList()
        val symbols = ipa.filterNot { it.isWhitespace() || it in "ˈˌːˑ͜͡" }
        if (symbols.isEmpty()) return emptyList()

        val raw = symbols.map { symbol ->
            val expression = when (symbol.lowercaseChar()) {
                'a', 'ɑ', 'ɐ', 'ʌ', 'æ' -> "aa"
                'i', 'ɪ', 'y', 'ɨ' -> "ih"
                'u', 'ʊ', 'w' -> "ou"
                'e', 'ɛ', 'ə', 'ɜ' -> "ee"
                'o', 'ɔ', 'ɒ' -> "oh"
                else -> "aa"
            }
            val weight = when (symbol) {
                'a', 'ɑ', 'ɐ', 'ʌ', 'æ', 'i', 'ɪ', 'y', 'ɨ',
                'u', 'ʊ', 'w', 'e', 'ɛ', 'ə', 'ɜ', 'o', 'ɔ', 'ɒ' -> 1.0
                else -> 0.55
            }
            Triple(expression, weight, symbol)
        }
        val totalWeight = raw.sumOf { it.second }.coerceAtLeast(1.0)
        val clipDurationMs = sampleCount * 1000.0 / sampleRate
        var assigned = 0L
        return raw.mapIndexed { index, item ->
            val duration = if (index == raw.lastIndex) {
                (clipDurationMs.roundToLong() - assigned).coerceAtLeast(1L)
            } else {
                (clipDurationMs * item.second / totalWeight).roundToLong().coerceAtLeast(1L)
            }
            assigned += duration
            Frame(item.first, duration)
        }
    }

    private fun Double.roundToLong(): Long = kotlin.math.round(this).toLong()
}
