package com.picxy.download.manager.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest

data class SavedFile(
    val uri: String,
    val size: Long,
    val sha256: String?,
    val location: String
)

/**
 * Publishes finished part files to Downloads/PDM, optionally into per-category folders
 * or into a folder the user picked through the Storage Access Framework.
 */
object FileSaver {

    private const val FOLDER = "PDM"
    private const val BUFFER = 256 * 1024

    fun categoryOf(mime: String, name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            mime.startsWith("video/") -> "Video"
            mime.startsWith("audio/") -> "Music"
            mime.startsWith("image/") -> "Images"
            ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso") -> "Archives"
            ext in setOf("apk", "apks", "xapk", "exe", "msi", "dmg") -> "Programs"
            mime.startsWith("text/") || ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "pptx", "ppt", "epub", "srt") -> "Documents"
            else -> "Other"
        }
    }

    fun saveParts(
        context: Context,
        parts: List<File>,
        name: String,
        mime: String,
        overwrite: Boolean,
        checksum: Boolean,
        saveTree: String?,
        categorize: Boolean
    ): SavedFile {
        if (parts.isEmpty()) throw IOException("Nothing to save")
        val digest = if (checksum) MessageDigest.getInstance("SHA-256") else null
        val category = if (categorize) categoryOf(mime, name) else null

        return when {
            !saveTree.isNullOrBlank() -> saveToTree(context, saveTree, parts, name, mime, category, digest)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                saveViaMediaStore(context, parts, name, mime, overwrite, category, digest)
            else -> saveLegacy(parts, name, overwrite, category, digest)
        }
    }

    private fun digestOf(digest: MessageDigest?): String? =
        digest?.digest()?.joinToString("") { "%02x".format(it) }

    // ---------------------------------------------------------------- SAF folder

    private fun saveToTree(
        context: Context,
        treeUri: String,
        parts: List<File>,
        name: String,
        mime: String,
        category: String?,
        digest: MessageDigest?
    ): SavedFile {
        val resolver = context.contentResolver
        val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUri))
            ?: throw IOException("Folder is no longer available")
        val target = if (category != null) {
            tree.findFile(category) ?: tree.createDirectory(category) ?: tree
        } else tree

        val type = mime.ifBlank { "application/octet-stream" }
        val existing = target.findFile(name)
        existing?.delete()
        val file = target.createFile(type, name) ?: throw IOException("Could not create file")
        var size = 0L
        try {
            val out: OutputStream = resolver.openOutputStream(file.uri) ?: throw IOException("Could not open file")
            out.use { size = copyInto(parts, it, digest) }
        } catch (t: Throwable) {
            runCatching { file.delete() }
            throw t
        }
        val shown = name.substringBeforeLast('.')
        if (file.name != null && shown.isNotBlank() && file.name != name) {
            runCatching { file.renameTo(name) }
        }
        return SavedFile(file.uri.toString(), size, digestOf(digest), "selected folder")
    }

    // ---------------------------------------------------------------- MediaStore

    private fun saveViaMediaStore(
        context: Context,
        parts: List<File>,
        name: String,
        mime: String,
        overwrite: Boolean,
        category: String?,
        digest: MessageDigest?
    ): SavedFile {
        val resolver = context.contentResolver
        val relative = buildString {
            append(Environment.DIRECTORY_DOWNLOADS).append('/').append(FOLDER)
            if (category != null) append('/').append(category)
        }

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
        return SavedFile(uri.toString(), size, digestOf(digest), "Downloads/PDM")
    }

    // ---------------------------------------------------------------- legacy

    @Suppress("DEPRECATION")
    private fun saveLegacy(
        parts: List<File>,
        name: String,
        overwrite: Boolean,
        category: String?,
        digest: MessageDigest?
    ): SavedFile {
        val base = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        val dir = if (category != null) File(base, category) else base
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Cannot create Downloads folder")
        val dest = if (overwrite) File(dir, name) else unique(dir, name)
        if (overwrite && dest.exists()) dest.delete()
        var size = 0L
        FileOutputStream(dest).use { out ->
            size = copyInto(parts, out, digest)
            out.flush()
        }
        return SavedFile(Uri.fromFile(dest).toString(), size, digestOf(digest), "Downloads/PDM")
    }

    private fun copyInto(parts: List<File>, out: OutputStream, digest: MessageDigest?): Long {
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
