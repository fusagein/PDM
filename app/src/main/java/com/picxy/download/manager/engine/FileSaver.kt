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

/**
 * Moves finished part files into the public Downloads/PDM folder.
 * Uses MediaStore on Android 10+, plain file IO before that.
 */
object FileSaver {

    private const val FOLDER = "PDM"
    private const val BUFFER = 256 * 1024

    fun saveParts(context: Context, parts: List<File>, name: String, mime: String): String {
        if (parts.isEmpty()) throw IOException("Nothing to save")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, parts, name, mime)
        } else {
            saveLegacy(parts, name)
        }
    }

    private fun saveViaMediaStore(context: Context, parts: List<File>, name: String, mime: String): String {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create destination file")
        try {
            val out = resolver.openOutputStream(uri, "w") ?: throw IOException("Could not open destination")
            out.use { stream ->
                parts.forEach { part ->
                    part.inputStream().use { it.copyTo(stream, BUFFER) }
                }
                stream.flush()
            }
            val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, ready, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
        return uri.toString()
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(parts: List<File>, name: String): String {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Cannot create Downloads folder")
        val dest = unique(dir, name)
        FileOutputStream(dest).use { out ->
            parts.forEach { part ->
                part.inputStream().use { it.copyTo(out, BUFFER) }
            }
            out.flush()
        }
        return Uri.fromFile(dest).toString()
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
