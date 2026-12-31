package com.chibipet

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Public temporary VRM assets. Files are cached privately in app storage and never
 * replaced with a Canvas drawing if download or rendering fails. The renderer performs
 * the deeper VRM structure check after this inexpensive container-header validation.
 */
object AvatarModelCatalog {
    data class Model(val id: String, val fileName: String, val downloadUrl: String)

    private val models = mapOf(
        "akane" to Model(
            id = "akane",
            fileName = "akane-vrm1.vrm",
            downloadUrl = "https://mint.gg/paper-files/dec505/akane-vrm1.vrm"
        ),
        "nilla" to Model(
            id = "nilla",
            fileName = "nilla-vrm1.vrm",
            downloadUrl = "https://mint.gg/paper-files/dec505/nilla-vrm1.vrm"
        ),
        // Bibi: VRoid Project CC0 sample model; VRM 0.x binary inspected before registration.
        "bibi" to Model(
            id = "bibi",
            fileName = "bibi-vrm0.vrm",
            downloadUrl = "https://handy.moe/3d/files/bibi.vrm"
        )
    )

    fun model(id: String): Model? = models[id]

    fun cachedFile(context: Context, model: Model): File =
        File(File(context.filesDir, "avatar-models"), model.fileName)

    /** Blocking operation: call from a worker thread, then load the returned file on main. */
    fun obtain(
        context: Context,
        model: Model,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): File {
        val target = cachedFile(context, model)
        if (isValidVrm(target)) return target
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, target.name + ".part")
        val connection = (URL(model.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ChibiPet-Android/0.1")
        }
        try {
            connection.connect()
            check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "Server model mengembalikan HTTP ${connection.responseCode}"
            }
            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            connection.inputStream.use { input ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloadedBytes += count
                        onProgress(downloadedBytes, totalBytes)
                    }
                }
            }
            check(isValidVrm(temporary)) { "File unduhan bukan VRM/GLB yang valid." }
            if (target.exists()) target.delete()
            check(temporary.renameTo(target)) { "Tidak bisa menyimpan model ke penyimpanan aplikasi." }
            return target
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun isValidVrm(file: File): Boolean {
        if (!file.isFile || file.length() !in 16_384L..20_000_000L) return false
        return try {
            file.inputStream().use { input ->
                val magic = ByteArray(4)
                input.read(magic) == 4 &&
                    magic[0] == 'g'.code.toByte() &&
                    magic[1] == 'l'.code.toByte() &&
                    magic[2] == 'T'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }
}
