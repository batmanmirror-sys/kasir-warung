package com.chibipet

import org.json.JSONObject
import java.io.File
import java.text.Normalizer

/**
 * Converts an IPA string from the configured eSpeak frontend into Nina token IDs.
 * Mirrors ArboTTS v3's NFD character mapping and BOS/PAD/EOS sequence.
 */
object NinaPhonemeEncoder {
    fun encodeIpa(ipa: String, configFile: File): LongArray {
        require(ipa.isNotBlank()) { "Hasil fonem kosong." }
        require(configFile.isFile) { "Konfigurasi Nina belum terpasang." }

        val config = JSONObject(configFile.readText(Charsets.UTF_8))
        require(config.optInt("num_symbols", -1) == 256) {
            "Konfigurasi bukan konfigurasi Nina v3."
        }
        val rawMap = config.optJSONObject("phoneme_id_map")
            ?: error("Tabel ID fonem Nina tidak ditemukan.")

        val idsBySymbol = HashMap<String, Long>(rawMap.length())
        val keys = rawMap.keys()
        while (keys.hasNext()) {
            val symbol = keys.next()
            val values = rawMap.optJSONArray(symbol) ?: continue
            if (values.length() > 0 && !values.isNull(0)) {
                idsBySymbol[symbol] = values.optLong(0, -1L)
            }
        }

        val normalized = Normalizer.normalize(ipa, Normalizer.Form.NFD)
        val output = ArrayList<Long>(normalized.length * 2 + 2)
        output.add(BOS_ID)
        output.add(PAD_ID)
        for (symbol in normalized) {
            val tokenId = idsBySymbol[symbol.toString()]
            if (tokenId == null) {
                // Never silently drop an unknown IPA character: doing so can turn
                // a valid-looking utterance into incorrectly pronounced speech.
                require(symbol.isWhitespace()) {
                    "Fonem '$symbol' tidak tersedia pada tabel Nina v3."
                }
                continue
            }
            require(tokenId >= 0L) { "ID fonem Nina tidak valid untuk '$symbol'." }
            output.add(tokenId)
            output.add(PAD_ID)
        }
        output.add(EOS_ID)

        require(output.size > 3) { "Tidak ada fonem yang cocok dengan tabel ID Nina." }
        require(output.size <= MAX_SEQUENCE_SIZE) { "Teks terlalu panjang untuk satu potongan suara Nina." }
        return output.toLongArray()
    }

    private const val PAD_ID = 0L
    private const val BOS_ID = 1L
    private const val EOS_ID = 2L
    private const val MAX_SEQUENCE_SIZE = 4096
}
