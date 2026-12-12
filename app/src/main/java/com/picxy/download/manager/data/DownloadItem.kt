package com.picxy.download.manager.data

import org.json.JSONObject

/**
 * Lifecycle states of a single download task.
 */
enum class DStatus {
    /** Added by the user but explicitly not started yet. */
    HELD,
    QUEUED,
    CONNECTING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED;

    val isRunning: Boolean
        get() = this == DOWNLOADING || this == CONNECTING || this == QUEUED
}

/**
 * Immutable description of a download. The engine mutates it through [DownloadStore].
 * [total] is -1 when the server does not report a size (unknown length).
 */
data class DownloadItem(
    val id: String,
    val url: String,
    val name: String,
    val mime: String,
    val total: Long = -1L,
    val done: Long = 0L,
    val status: DStatus = DStatus.QUEUED,
    val created: Long = System.currentTimeMillis(),
    val speed: Long = 0L,
    val segments: Int = 8,
    val error: String? = null,
    val savedUri: String? = null,
    val resumable: Boolean = false,
    val etag: String? = null,
    val connections: Int = 0,
    val retries: Int = 0,
    val checksum: String? = null,
    val finishedAt: Long = 0L
) {
    val progress: Float
        get() = if (total > 0L) (done.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f

    val remaining: Long
        get() = if (total > 0L) (total - done).coerceAtLeast(0L) else -1L

    val ext: String
        get() = name.substringAfterLast('.', "").uppercase().take(4)

    val host: String
        get() = runCatching { java.net.URI(url).host ?: url }.getOrDefault(url).removePrefix("www.")

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("url", url)
        put("name", name)
        put("mime", mime)
        put("total", total)
        put("done", done)
        put("status", status.name)
        put("created", created)
        put("segments", segments)
        put("error", error ?: JSONObject.NULL)
        put("savedUri", savedUri ?: JSONObject.NULL)
        put("resumable", resumable)
        put("etag", etag ?: JSONObject.NULL)
        put("connections", connections)
        put("retries", retries)
        put("checksum", checksum ?: JSONObject.NULL)
        put("finishedAt", finishedAt)
    }

    companion object {
        fun fromJson(o: JSONObject): DownloadItem {
            fun str(key: String): String? =
                if (!o.has(key) || o.isNull(key)) null
                else o.optString(key).takeIf { it.isNotBlank() && it != "null" }

            return DownloadItem(
                id = o.optString("id"),
                url = o.optString("url"),
                name = o.optString("name"),
                mime = o.optString("mime", "application/octet-stream"),
                total = o.optLong("total", -1L),
                done = o.optLong("done", 0L),
                status = runCatching { DStatus.valueOf(o.optString("status", "PAUSED")) }
                    .getOrDefault(DStatus.PAUSED),
                created = o.optLong("created", System.currentTimeMillis()),
                segments = o.optInt("segments", 8),
                error = str("error"),
                savedUri = str("savedUri"),
                resumable = o.optBoolean("resumable", false),
                etag = str("etag"),
                connections = o.optInt("connections", 0),
                retries = o.optInt("retries", 0),
                checksum = str("checksum"),
                finishedAt = o.optLong("finishedAt", 0L)
            )
        }
    }
}
