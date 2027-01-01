package com.chibipet

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File
import java.nio.FloatBuffer

/**
 * Nina v3 VITS ONNX inference.
 *
 * Text-to-IPA is intentionally kept outside this class: callers must provide
 * IDs produced by the matching ArboTTS frontend and Nina phoneme_id_map.
 */
object NinaOnnxEngine {
    data class Verification(
        val success: Boolean,
        val message: String,
        val inputNames: List<String> = emptyList(),
        val outputNames: List<String> = emptyList()
    )

    data class AudioResult(
        val pcmFloat: FloatArray,
        val sampleRate: Int = SAMPLE_RATE
    )

    private val environment: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }
    private var cachedSession: OrtSession? = null
    private var cachedModelPath: String? = null
    private var cachedModelLength: Long = -1L
    private var cachedModelModified: Long = -1L

    @Synchronized
    private fun sessionFor(modelFile: File): OrtSession {
        require(modelFile.isFile && modelFile.length() >= MIN_MODEL_BYTES) {
            "File model Nina tidak ditemukan atau ukurannya tidak valid."
        }
        val path = modelFile.absolutePath
        val length = modelFile.length()
        val modified = modelFile.lastModified()
        val existing = cachedSession
        if (existing != null && cachedModelPath == path &&
            cachedModelLength == length && cachedModelModified == modified) {
            return existing
        }

        existing?.close()
        cachedSession = null
        cachedModelPath = null

        val options = OrtSession.SessionOptions()
        val created = try {
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            environment.createSession(path, options)
        } finally {
            options.close()
        }
        cachedSession = created
        cachedModelPath = path
        cachedModelLength = length
        cachedModelModified = modified
        return created
    }

    fun verify(modelFile: File, configFile: File): Verification {
        if (!modelFile.isFile || modelFile.length() < MIN_MODEL_BYTES) {
            return Verification(false, "File model Nina tidak ditemukan atau ukurannya tidak valid.")
        }
        if (!configFile.isFile || configFile.length() < 2L) {
            return Verification(false, "File konfigurasi Nina tidak ditemukan.")
        }

        return try {
            val config = JSONObject(configFile.readText(Charsets.UTF_8))
            validateConfig(config)
            val session = sessionFor(modelFile)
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
                "Graf ONNX Nina berhasil dimuat. Mesin inferensi siap menerima ID fonem; frontend teks-ke-fonem dan pemutar audio masih perlu disambungkan.",
                inputs,
                outputs
            )
        } catch (error: Exception) {
            Verification(false, "Pemeriksaan ONNX Nina gagal: ${error.message ?: error.javaClass.simpleName}")
        }
    }

    /**
     * Runs one VITS inference chunk. Input IDs must already include BOS/PAD/EOS
     * exactly as emitted by the official ArboTTS frontend.
     */
    @Synchronized
    fun synthesizePcm(
        modelFile: File,
        phonemeIds: LongArray,
        speed: Float = 1.0f,
        noiseScale: Float = 0.45f,
        noiseW: Float = 0.65f
    ): AudioResult {
        require(phonemeIds.size in 3..MAX_PHONEME_IDS) { "Panjang urutan fonem Nina tidak valid." }
        require(phonemeIds.first() == BOS_ID && phonemeIds.last() == EOS_ID) {
            "Urutan fonem harus diawali BOS dan diakhiri EOS."
        }
        require(speed in 0.5f..2.0f) { "Kecepatan suara di luar batas aman." }
        require(noiseScale in 0.0f..1.0f && noiseW in 0.0f..1.0f) {
            "Parameter variasi suara tidak valid."
        }

        val session = sessionFor(modelFile)
        val inputTensor = OnnxTensor.createTensor(environment, arrayOf(phonemeIds))
        val lengthTensor = OnnxTensor.createTensor(environment, longArrayOf(phonemeIds.size.toLong()))
        val scalesTensor = OnnxTensor.createTensor(
            environment,
            floatArrayOf(noiseScale, 1.0f / speed.coerceAtLeast(0.1f), noiseW)
        )

        try {
            val inputs = linkedMapOf(
                "input" to inputTensor,
                "input_lengths" to lengthTensor,
                "scales" to scalesTensor
            )
            session.run(inputs).use { result ->
                val output = result.get("output").orElseThrow {
                    IllegalStateException("Tensor output tidak ditemukan pada hasil Nina.")
                } as? OnnxTensor ?: error("Output Nina bukan tensor audio.")
                val buffer: FloatBuffer = output.floatBuffer
                    ?: error("Output Nina tidak memiliki data float.")
                val pcm = FloatArray(buffer.remaining())
                buffer.get(pcm)
                require(pcm.isNotEmpty()) { "Nina menghasilkan audio kosong." }

                var peak = 0.0f
                for (sample in pcm) {
                    if (!sample.isFinite()) error("Nina menghasilkan sampel audio tidak valid.")
                    peak = maxOf(peak, kotlin.math.abs(sample))
                }
                if (peak > 1.0f) {
                    for (i in pcm.indices) pcm[i] /= peak
                } else if (peak > 0.01f) {
                    for (i in pcm.indices) pcm[i] *= 0.95f
                }
                return AudioResult(pcm)
            }
        } finally {
            inputTensor.close()
            lengthTensor.close()
            scalesTensor.close()
        }
    }

    @Synchronized
    fun release() {
        cachedSession?.close()
        cachedSession = null
        cachedModelPath = null
        cachedModelLength = -1L
        cachedModelModified = -1L
    }

    private fun validateConfig(config: JSONObject) {
        val sampleRate = config.optJSONObject("audio")?.optInt("sample_rate", -1) ?: -1
        val phonemeType = config.optString("phoneme_type", "")
        val symbols = config.optInt("num_symbols", -1)
        require(sampleRate == SAMPLE_RATE) { "Sample rate konfigurasi bukan 22.050 Hz." }
        require(phonemeType == "espeak") { "Jenis fonem konfigurasi tidak sesuai dengan Nina v3." }
        require(symbols == 256) { "Jumlah simbol fonem tidak sesuai dengan Nina v3." }
        require((config.optJSONObject("phoneme_id_map")?.length() ?: 0) > 100) {
            "Tabel ID fonem Nina tidak lengkap."
        }
    }

    const val SAMPLE_RATE = 22050
    private const val MIN_MODEL_BYTES = 1_000_000L
    private const val MAX_PHONEME_IDS = 4096
    private const val BOS_ID = 1L
    private const val EOS_ID = 2L
}
