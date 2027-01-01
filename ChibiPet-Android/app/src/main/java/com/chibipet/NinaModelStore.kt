package com.chibipet

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

/** Stores user-selected Nina model files outside the APK in app-private storage. */
class NinaModelStore(context: Context) {
    data class Status(
        val modelInstalled: Boolean,
        val configInstalled: Boolean,
        val ready: Boolean
    )

    data class SpeechSynthesis(
        val ipa: String,
        val audio: NinaOnnxEngine.AudioResult
    )

    private val appContext = context.applicationContext
    private val contextResolver = appContext.contentResolver
    private val directory = File(appContext.filesDir, "voice-models/nina-v3")
    private val modelFile = File(directory, "nina-v3.onnx")
    private val configFile = File(directory, "nina-v3.json")

    @Synchronized
    fun status(): Status {
        val modelOk = modelFile.isFile && modelFile.length() >= MIN_MODEL_BYTES
        val configOk = configFile.isFile && configFile.length() > 1L
        return Status(modelOk, configOk, modelOk && configOk)
    }

    @Synchronized
    fun install(uri: Uri, isModel: Boolean) {
        val target = if (isModel) modelFile else configFile
        val temporary = File(directory, target.name + ".part")
        val backup = File(directory, target.name + ".bak")
        directory.mkdirs()
        try {
            val input = contextResolver.openInputStream(uri)
                ?: error("Android tidak dapat membaca file yang dipilih.")
            input.use { source ->
                FileOutputStream(temporary).use { output -> source.copyTo(output) }
            }

            if (isModel) {
                require(temporary.length() in MIN_MODEL_BYTES..MAX_MODEL_BYTES) {
                    "Ukuran model tidak wajar. Pastikan yang dipilih adalah file Nina v3 .onnx, bukan halaman web atau file teks."
                }
                require(sha256(temporary) == NINA_MODEL_SHA256) {
                    "Checksum model tidak cocok dengan rilis resmi Nina v3. File mungkin tidak lengkap atau bukan model yang benar."
                }
            } else {
                require(temporary.length() in 2L..MAX_CONFIG_BYTES) {
                    "Ukuran konfigurasi tidak wajar. Pilih file konfigurasi Nina v3 .json."
                }
                val jsonText = temporary.readText(Charsets.UTF_8)
                val config = JSONObject(jsonText)
                require(config.optInt("num_symbols", -1) == 256 &&
                    config.optString("phoneme_type", "") == "espeak" &&
                    config.optJSONObject("audio")?.optInt("sample_rate", -1) == 22050) {
                    "Konfigurasi bukan konfigurasi Nina v3 yang sesuai."
                }
                require(sha256(temporary) == NINA_CONFIG_SHA256) {
                    "Checksum konfigurasi tidak cocok dengan rilis resmi Nina v3."
                }
            }

            // Release ONNX before replacing its backing file. The engine serializes this
            // with inference, so an active synthesis finishes before the file is renamed.
            if (isModel) NinaOnnxEngine.release()

            if (backup.exists()) check(backup.delete()) {
                "Tidak dapat membersihkan cadangan file lama."
            }
            if (target.exists()) check(target.renameTo(backup)) {
                "Tidak dapat mengamankan file Nina yang sebelumnya terpasang."
            }
            if (!temporary.renameTo(target)) {
                if (backup.exists()) backup.renameTo(target)
                error("Tidak dapat menyimpan file ke penyimpanan internal aplikasi.")
            }
            backup.delete()
        } catch (error: Exception) {
            temporary.delete()
            if (!target.exists() && backup.exists()) backup.renameTo(target)
            throw IllegalArgumentException(
                if (isModel) "Model Nina gagal dipasang: ${error.message}"
                else "Konfigurasi Nina gagal dipasang: ${error.message}",
                error
            )
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        BufferedInputStream(FileInputStream(file)).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Synchronized
    fun verifyRuntime(): NinaOnnxEngine.Verification =
        NinaOnnxEngine.verify(modelFile, configFile)

    /**
     * Full offline synthesis path for callers running on a worker thread:
     * Indonesian text -> eSpeak IPA -> Nina token IDs -> ONNX PCM.
     * The overlay service uses this path for character dialogue and its viseme track.
     */
    @Synchronized
    fun synthesizeIndonesianWithPhonemes(text: String): SpeechSynthesis {
        require(status().ready) {
            "Model Nina belum lengkap. Pasang file ONNX dan konfigurasi JSON terlebih dahulu."
        }
        val ipa = NinaEspeakPhonemizer(appContext).phonemizeIndonesian(text)
        val phonemeIds = NinaPhonemeEncoder.encodeIpa(ipa, configFile)
        val audio = NinaOnnxEngine.synthesizePcm(modelFile, phonemeIds)
        return SpeechSynthesis(ipa, audio)
    }

    @Synchronized
    fun synthesizeIndonesian(text: String): NinaOnnxEngine.AudioResult =
        synthesizeIndonesianWithPhonemes(text).audio

    @Synchronized
    fun delete() {
        // Close the cached ONNX session before removing the model directory.
        NinaOnnxEngine.release()
        directory.deleteRecursively()
    }

    companion object {
        private const val MIN_MODEL_BYTES = 1_000_000L
        private const val MAX_MODEL_BYTES = 512L * 1024L * 1024L
        private const val MAX_CONFIG_BYTES = 2L * 1024L * 1024L

        // Official ArboTTS Nina v3.0 release checksums.
        private const val NINA_MODEL_SHA256 =
            "27c8d32d25c6ac85aad9e924533ba3d2fde307f9ac380ec43b47f2027b312e68"
        private const val NINA_CONFIG_SHA256 =
            "47c6130b488d67a73d9e3fe07c46f6909f8eb49973b1eb462b46d3a70474e456"
    }
}
