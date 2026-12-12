package com.picxy.download.manager.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

/**
 * Result of publishing a finished download.
 */
data class SavedFile(
    val uri: String,
    val size: Long,
    val sha256: String?
)

/**
 * Moves finished part files into the public Downloads/PDM folder.
 * Uses MediaStore on Android 10+, plain file IO before that.
 */
object FileSaver {

    private const val FOLDER = "PDM"
    private const val BUFFER = 256 * 1024

    fun saveParts(
        context: Context,
        parts: List<File>,
        name: String,
        mime: String,
        overwrite: Boolean,
        checksum: Boolean
    ): SavedFile {
        if (parts.isEmpty()) throw IOException("Nothing to save")
        val digest = if (checksum) MessageDigest.getInstance("SHA-256") else null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, parts, name, mime, overwrite, digest)
        } else {
            saveLegacy(parts, name, overwrite, digest)
        }
    }

    private fun digestOf(digest: MessageDigest?): String? =
        digest?.digest()?.joinToString("") { "%02x".format(it) }

    private fun saveViaMediaStore(
        context: Context,
        parts: List<File>,
        name: String,
        mime: String,
        overwrite: Boolean,
        digest: MessageDigest?
    ): SavedFile {
        val resolver = context.contentResolver
        val relative = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER

        if (overwrite) {
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                    arrayOf(name, "$relative/")
                )
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
            put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create destination file")

        var size = 0L
        try {
            val out = resolver.openOutputStream(uri, "w") ?: throw IOException("Could not open destination")
            out.use { stream ->
                size = copyInto(parts, stream, digest)
                stream.flush()
            }
            val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, ready, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
        return SavedFile(uri.toString(), size, digestOf(digest))
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(
        parts: List<File>,
        name: String,
        overwrite: Boolean,
        digest: MessageDigest?
    ): SavedFile {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Cannot create Downloads folder")
        val dest = if (overwrite) File(dir, name) else unique(dir, name)
        if (overwrite && dest.exists()) dest.delete()
        var size = 0L
        FileOutputStream(dest).use { out ->
            size = copyInto(parts, out, digest)
            out.flush()
        }
        return SavedFile(Uri.fromFile(dest).toString(), size, digestOf(digest))
    }

    private fun copyInto(parts: List<File>, out: java.io.OutputStream, digest: MessageDigest?): Long {
        var total = 0L
        val buffer = ByteArray(BUFFER)
        parts.forEach { part ->
            part.inputStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    digest?.update(buffer, 0, read)
                    total += read
                }
            }
        }
        return total
    }

    private fun unique(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext")
            i++
        }
        return candidate
    }
}
