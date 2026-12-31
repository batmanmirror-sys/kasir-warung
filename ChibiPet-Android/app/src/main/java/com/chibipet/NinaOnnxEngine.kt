package com.chibipet

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File

/** Loads Nina's ONNX graph and checks its expected VITS tensor contract. */
object NinaOnnxEngine {
    data class Verification(
        val success: Boolean,
        val message: String,
        val inputNames: List<String> = emptyList(),
        val outputNames: List<String> = emptyList()
    )

    fun verify(modelFile: File, configFile: File): Verification {
        if (!modelFile.isFile || modelFile.length() < 1_000_000L) {
            return Verification(false, "File model Nina tidak ditemukan atau ukurannya tidak valid.")
        }
        if (!configFile.isFile || configFile.length() < 2L) {
            return Verification(false, "File konfigurasi Nina tidak ditemukan.")
        }

        return try {
            val config = JSONObject(configFile.readText(Charsets.UTF_8))
            val sampleRate = config.optJSONObject("audio")?.optInt("sample_rate", -1) ?: -1
            val phonemeType = config.optString("phoneme_type", "")
            val symbols = config.optInt("num_symbols", -1)
            require(sampleRate == 22050) { "Sample rate konfigurasi bukan 22.050 Hz." }
            require(phonemeType == "espeak") { "Jenis fonem konfigurasi tidak sesuai dengan Nina v3." }
            require(symbols == 256) { "Jumlah simbol fonem tidak sesuai dengan Nina v3." }
            require((config.optJSONObject("phoneme_id_map")?.length() ?: 0) > 100) {
                "Tabel ID fonem Nina tidak lengkap."
            }

            val environment = OrtEnvironment.getEnvironment()
            val options = OrtSession.SessionOptions()
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            val session = try {
                environment.createSession(modelFile.absolutePath, options)
            } finally {
                options.close()
            }
            try {
                val inputs = session.inputInfo.keys.toList()
                val outputs = session.outputInfo.keys.toList()
                val requiredInputs = setOf("input", "input_lengths", "scales")
                require(inputs.containsAll(requiredInputs)) {
                    "Input ONNX tidak cocok. Ditemukan: ${inputs.joinToString()}"
                }
                require("output" in outputs) {
                    "Output audio ONNX tidak ditemukan. Ditemukan: ${outputs.joinToString()}"
                }
                Verification(
                    true,
                    "Graf ONNX Nina berhasil dimuat dan kontrak tensor VITS cocok. Ini baru pemeriksaan mesin model; sintesis suara belum aktif karena frontend fonem eSpeak NG belum terhubung.",
                    inputs,
                    outputs
                )
            } finally {
                session.close()
            }
        } catch (error: Exception) {
            Verification(false, "Pemeriksaan ONNX Nina gagal: ${error.message ?: error.javaClass.simpleName}")
        }
    }
}
