package com.picxy.download.manager.util

import java.net.URLDecoder
import java.text.DecimalFormat
import java.util.Locale

object Fmt {

    private val oneDecimal = DecimalFormat("0.0")
    private val noDecimal = DecimalFormat("0")

    fun bytes(value: Long): String {
        if (value < 0) return "—"
        if (value < 1024) return "$value B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var v = value.toDouble() / 1024.0
        var i = 0
        while (v >= 1024.0 && i < units.lastIndex) {
            v /= 1024.0
            i++
        }
        val n = if (v >= 100) noDecimal.format(v) else oneDecimal.format(v)
        return "$n ${units[i]}"
    }

    fun speed(bps: Long): String = if (bps <= 0) "—" else bytes(bps) + "/s"

    fun eta(seconds: Long): String {
        if (seconds <= 0) return "—"
        if (seconds < 60) return "${seconds}s"
        val m = seconds / 60
        val s = seconds % 60
        if (m < 60) return if (s == 0L) "${m}m" else "${m}m ${s}s"
        val h = m / 60
        return "${h}h ${m % 60}m"
    }

    fun percent(fraction: Float): String =
        (fraction * 100f).toInt().coerceIn(0, 100).toString() + "%"

    fun count(n: Int): String =
        if (n == 1) "1 item" else "$n items"

    fun timeAgo(ms: Long): String {
        val diff = (System.currentTimeMillis() - ms) / 1000L
        return when {
            diff < 60 -> "just now"
            diff < 3600 -> "${diff / 60}m ago"
            diff < 86400 -> "${diff / 3600}h ago"
            diff < 604800 -> "${diff / 86400}d ago"
            else -> java.text.SimpleDateFormat("d MMM", Locale.US).format(java.util.Date(ms))
        }
    }
}

object UrlKit {

    private val illegal = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")

    fun guessName(url: String): String {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val last = path.substringAfterLast('/').substringBefore('?')
        val decoded = runCatching { URLDecoder.decode(last, "UTF-8") }.getOrDefault(last)
        return if (decoded.isBlank() || !decoded.contains('.')) {
            "download_${System.currentTimeMillis()}.bin"
        } else sanitize(decoded)
    }

    fun sanitize(name: String): String {
        val cleaned = illegal.replace(name, "_").trim().trimEnd('.').ifBlank { "file" }
        if (cleaned.length <= 140) return cleaned
        val dot = cleaned.lastIndexOf('.')
        return if (dot > 0) cleaned.take(100) + cleaned.substring(dot) else cleaned.take(140)
    }

    fun nameFromDisposition(header: String): String? {
        val star = Regex("filename\\*\\s*=\\s*([^']*)'[^']*'([^;]+)", RegexOption.IGNORE_CASE)
            .find(header)
        if (star != null) {
            val value = star.groupValues[2].trim().trim('"')
            return runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
        }
        val plain = Regex("filename\\s*=\\s*(\"[^\"]+\"|[^;]+)", RegexOption.IGNORE_CASE).find(header)
        return plain?.groupValues?.get(1)?.trim()?.trim('"')
    }

    private val mimes = mapOf(
        "mp4" to "video/mp4", "mkv" to "video/x-matroska", "webm" to "video/webm",
        "avi" to "video/x-msvideo", "mov" to "video/quicktime", "flv" to "video/x-flv",
        "mp3" to "audio/mpeg", "m4a" to "audio/mp4", "aac" to "audio/aac",
        "flac" to "audio/flac", "wav" to "audio/wav", "ogg" to "audio/ogg",
        "opus" to "audio/opus",
        "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "png" to "image/png",
        "webp" to "image/webp", "gif" to "image/gif", "svg" to "image/svg+xml",
        "pdf" to "application/pdf", "apk" to "application/vnd.android.package-archive",
        "apks" to "application/octet-stream", "xapk" to "application/octet-stream",
        "zip" to "application/zip", "rar" to "application/vnd.rar",
        "7z" to "application/x-7z-compressed", "tar" to "application/x-tar",
        "gz" to "application/gzip", "iso" to "application/x-iso9660-image",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "txt" to "text/plain", "srt" to "application/x-subrip",
        "epub" to "application/epub+zip", "exe" to "application/vnd.microsoft.portable-executable",
        "bin" to "application/octet-stream", "torrent" to "application/x-bittorrent"
    )

    fun guessMime(name: String): String =
        mimes[name.substringAfterLast('.', "").lowercase(Locale.US)] ?: "application/octet-stream"

    fun isPlayable(mime: String): Boolean = mime.startsWith("video/") || mime.startsWith("audio/")
}
