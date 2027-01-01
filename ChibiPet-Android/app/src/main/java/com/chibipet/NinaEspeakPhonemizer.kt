package com.chibipet

import android.content.Context
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Offline eSpeak NG Indonesian G2P frontend for Nina v3.
 *
 * eSpeak is used only to produce IPA. Nina remains the speech synthesizer.
 * The phoneme data is packaged by the pinned-source CI build and extracted
 * into app-private storage on first use.
 */
class NinaEspeakPhonemizer(context: Context) {
    private val appContext = context.applicationContext

    fun phonemizeIndonesian(text: String): String {
        require(text.isNotBlank()) { "Teks untuk Nina tidak boleh kosong." }
        val dataRoot = ensureDataInstalled()
        val result = nativePhonemize(text.trim(), dataRoot.absolutePath)
        require(result.isNotBlank()) {
            "eSpeak NG gagal menghasilkan fonem bahasa Indonesia."
        }
        return result
    }

    @Synchronized
    private fun ensureDataInstalled(): File {
        val root = appContext.filesDir
        val dataDir = File(root, DATA_DIRECTORY)
        if (hasRequiredData(dataDir)) return root

        val resourceId = appContext.resources.getIdentifier(
            "espeakdata",
            "raw",
            appContext.packageName
        )
        require(resourceId != 0) {
            "Data fonem eSpeak belum tersedia di paket aplikasi ini."
        }

        val staging = File(root, "$DATA_DIRECTORY.installing")
        val stagedData = File(staging, DATA_DIRECTORY)
        val backup = File(root, "$DATA_DIRECTORY.backup")
        staging.deleteRecursively()
        check(staging.mkdirs()) { "Tidak dapat menyiapkan data fonem eSpeak." }

        try {
            var expandedBytes = 0L
            ZipInputStream(appContext.resources.openRawResource(resourceId)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val prefix = "$DATA_DIRECTORY/"
                    if (entry.name == DATA_DIRECTORY || entry.isDirectory && entry.name == "$DATA_DIRECTORY/") {
                        stagedData.mkdirs()
                    } else if (entry.name.startsWith(prefix) && !entry.name.contains("../")) {
                        val relative = entry.name.removePrefix(prefix)
                        if (relative.isNotBlank()) {
                            val output = File(stagedData, relative)
                            val canonicalRoot = stagedData.canonicalPath + File.separator
                            require(output.canonicalPath.startsWith(canonicalRoot)) {
                                "Arsip data fonem berisi jalur file yang tidak aman."
                            }
                            if (entry.isDirectory) {
                                output.mkdirs()
                            } else {
                                output.parentFile?.mkdirs()
                                output.outputStream().buffered().use { sink ->
                                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                    while (true) {
                                        val count = zip.read(buffer)
                                        if (count < 0) break
                                        expandedBytes += count
                                        require(expandedBytes <= MAX_EXPANDED_BYTES) {
                                            "Arsip data fonem terlalu besar."
                                        }
                                        sink.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }

            require(hasRequiredData(stagedData)) {
                "Arsip eSpeak tidak lengkap; data fonem bahasa Indonesia/Inggris tidak ditemukan."
            }
            backup.deleteRecursively()
            if (dataDir.exists()) {
                check(dataDir.renameTo(backup)) { "Tidak dapat mengamankan data eSpeak lama." }
            }
            if (!stagedData.renameTo(dataDir)) {
                if (backup.exists()) backup.renameTo(dataDir)
                error("Tidak dapat memasang data fonem eSpeak.")
            }
            backup.deleteRecursively()
            staging.deleteRecursively()
            return root
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!dataDir.exists() && backup.exists()) backup.renameTo(dataDir)
            throw IllegalStateException(
                "Pemasangan data fonem eSpeak gagal: ${error.message}",
                error
            )
        }
    }

    private fun hasRequiredData(directory: File): Boolean {
        val required = listOf("phondata", "phonindex", "phontab", "intonations", "id_dict", "en_dict")
        return directory.isDirectory && required.all { File(directory, it).isFile }
    }

    private external fun nativePhonemize(text: String, dataRoot: String): String

    companion object {
        private const val DATA_DIRECTORY = "espeak-ng-data"
        private const val MAX_EXPANDED_BYTES = 160L * 1024L * 1024L

        init {
            System.loadLibrary("chibiespeak")
        }
    }
}
