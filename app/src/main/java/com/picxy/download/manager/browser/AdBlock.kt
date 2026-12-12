package com.picxy.download.manager.browser

import android.content.Context
import java.io.File
import java.net.URI
import java.util.zip.GZIPInputStream

/**
 * Network-level ad blocker.
 *
 * Ships a compressed hosts list (87k domains, merged from the StevenBlack consolidated
 * list — MIT) inside the APK and blocks any request whose host matches an entry or a
 * parent domain of an entry. This is the same mechanism a hosts-file blocker uses on a
 * desktop, applied to every request the in-app browser makes.
 */
object AdBlock {

    @Volatile
    private var domains: Set<String> = emptySet()

    @Volatile
    var isLoaded: Boolean = false
        private set

    val size: Int get() = domains.size

    /** Rough number of rules rejected since the app started. */
    @Volatile
    var blockedCount: Int = 0
        private set

    fun load(context: Context) {
        if (isLoaded) return
        synchronized(this) {
            if (isLoaded) return
            val set = HashSet<String>(128_000)
            runCatching {
                openList(context)?.bufferedReader()?.useLines { lines ->
                    lines.forEach { line ->
                        val domain = line.trim()
                        if (domain.isNotEmpty() && !domain.startsWith("#")) set.add(domain)
                    }
                }
            }
            domains = set
            // Only report "loaded" when the list is actually usable.
            isLoaded = set.isNotEmpty()
        }
    }

    /**
     * The list ships gzipped inside the APK, but some packaging paths (unit tests, asset
     * merging) expose it already inflated and without the suffix - accept both.
     */
    private fun openList(context: Context): java.io.InputStream? {
        val gz = runCatching { context.assets.open(ASSET) }.getOrNull()
        if (gz != null) {
            val inflated = runCatching { GZIPInputStream(gz) }.getOrNull()
            if (inflated != null) return inflated
        }
        return runCatching { context.assets.open(ASSET_PLAIN) }.getOrNull()
    }

    fun shouldBlock(url: String): Boolean {
        if (!isLoaded || domains.isEmpty()) return false
        val host = hostOf(url) ?: return false
        var candidate = host
        while (candidate.contains('.')) {
            if (domains.contains(candidate)) {
                blockedCount++
                return true
            }
            candidate = candidate.substringAfter('.')
        }
        return false
    }

    fun resetCounters() {
        blockedCount = 0
    }

    private fun hostOf(url: String): String? = runCatching {
        URI(url).host?.lowercase()?.removePrefix("www.")
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /** Extracts the packed list once, for diagnostics in settings. */
    fun unpackTo(context: Context): File? = runCatching {
        val out = File(context.cacheDir, "pdm/blocklist.txt")
        out.parentFile?.mkdirs()
        context.assets.open(ASSET).use { raw ->
            GZIPInputStream(raw).copyTo(out.outputStream())
        }
        out
    }.getOrNull()

    private const val ASSET = "blocklist.txt.gz"
    private const val ASSET_PLAIN = "blocklist.txt"
}
