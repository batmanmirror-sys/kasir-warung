package com.chibipet

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** Stores user-selected Nina model files outside the APK in app-private storage. */
class NinaModelStore(context: Context) {
    data class Status(
        val modelInstalled: Boolean,
        val configInstalled: Boolean,
        val ready: Boolean
    )

    private val contextResolver = context.contentResolver
    private val directory = File(context.filesDir, "voice-models/nina-v3")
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
            } else {
                require(temporary.length() in 2L..MAX_CONFIG_BYTES) {
                    "Ukuran konfigurasi tidak wajar. Pilih file konfigurasi Nina v3 .json."
                }
                val jsonText = temporary.readText(Charsets.UTF_8)
                JSONObject(jsonText)
            }
            if (target.exists()) target.delete()
            check(temporary.renameTo(target)) { "Tidak dapat menyimpan file ke penyimpanan internal aplikasi." }
        } catch (error: Exception) {
            temporary.delete()
            throw IllegalArgumentException(
                if (isModel) "Model Nina gagal dipasang: ${error.message}"
                else "Konfigurasi Nina gagal dipasang: ${error.message}",
                error
            )
        }
    }

    @Synchronized
    fun verifyRuntime(): NinaOnnxEngine.Verification =
        NinaOnnxEngine.verify(modelFile, configFile)

    @Synchronized
    fun delete() {
        directory.deleteRecursively()
    }

    companion object {
        private const val MIN_MODEL_BYTES = 1_000_000L
        private const val MAX_MODEL_BYTES = 512L * 1024L * 1024L
        private const val MAX_CONFIG_BYTES = 2L * 1024L * 1024L
    }
}
