package com.picxy.download.manager.browser

import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class LinkInfo(
    val url: String,
    val fileName: String,
    val mime: String,
    val size: Long = -1L,
    val host: String = runCatching { java.net.URI(url).host ?: "" }.getOrDefault(""),
    val text: String = ""
) {
    val isMedia: Boolean
        get() = mime.startsWith("video/") || mime.startsWith("audio/")
}

/**
 * Reads the metadata a link sheet needs before the user commits: final URL after redirects,
 * file name from Content-Disposition, content type and length.
 */
object LinkProbe {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun probe(url: String, text: String = ""): LinkInfo = withContext(Dispatchers.IO) {
        val fallback = LinkInfo(
            url = url,
            fileName = UrlKit.guessName(url),
            mime = UrlKit.guessMime(UrlKit.guessName(url)),
            text = text
        )
        runCatching {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; PDM) AppleWebKit/537.36 Chrome/121.0 Mobile Safari/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use fallback
                val disposition = response.header("Content-Disposition")
                val name = disposition
                    ?.let { UrlKit.nameFromDisposition(it) }
                    ?: UrlKit.guessName(response.request.url.toString())
                val mime = response.header("Content-Type")?.substringBefore(';')?.trim()
                    ?: UrlKit.guessMime(name)
                val length = response.header("Content-Length")?.toLongOrNull() ?: -1L
                LinkInfo(
                    url = url,
                    fileName = UrlKit.sanitize(name),
                    mime = mime,
                    size = length,
                    host = response.request.url.host,
                    text = text
                )
            }
        }.getOrDefault(fallback)
    }
}
