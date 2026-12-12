package com.picxy.download.manager.engine

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.data.DownloadStore
import com.picxy.download.manager.data.SettingsStore
import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Multi-threaded, resumable HTTP(S) download engine with a concurrency queue.
 *
 * Every download is split into N byte ranges when the server supports it. Each range is
 * written to its own part file, so progress survives process death and pause/resume costs
 * nothing. [pump] keeps at most `maxConcurrent` jobs alive at any moment.
 */
class DownloadEngine(
    private val context: Context,
    private val store: DownloadStore,
    private val settings: SettingsStore
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val live = ConcurrentHashMap<String, CopyOnWriteArrayList<Call>>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    init {
        watchNetwork()
    }

    // ---------------------------------------------------------------- public API

    fun enqueue(
        rawUrl: String,
        name: String? = null,
        connections: Int? = null,
        startNow: Boolean = true
    ): String? {
        val url = normalise(rawUrl) ?: return null
        val duplicate = store.items.value.firstOrNull { it.url == url && it.status != DStatus.FAILED }
        if (duplicate != null && duplicate.status != DStatus.COMPLETED) {
            if (startNow && duplicate.status == DStatus.HELD) start(duplicate.id)
            else pump()
            return duplicate.id
        }
        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val fileName = UrlKit.sanitize(name ?: UrlKit.guessName(url))
        val item = DownloadItem(
            id = id,
            url = url,
            name = fileName,
            mime = UrlKit.guessMime(fileName),
            segments = (connections ?: settings.value.connections).coerceIn(1, 16),
            status = if (startNow) DStatus.QUEUED else DStatus.HELD
        )
        store.upsert(item)
        pump()
        return id
    }

    fun start(id: String) {
        val item = store.get(id) ?: return
        if (item.status == DStatus.COMPLETED) return
        if (item.status == DStatus.FAILED) {
            retry(id)
            return
        }
        store.mutateAndPersist(id) { it.copy(status = DStatus.QUEUED, error = null, retries = 0) }
        pump()
    }

    fun pause(id: String) {
        kill(id)
        store.mutateAndPersist(id) { it.copy(status = DStatus.PAUSED, speed = 0L) }
        pump()
        DownloadService.nudge(context)
    }

    fun retry(id: String) {
        kill(id)
        store.clearParts(id)
        store.mutateAndPersist(id) {
            it.copy(
                status = DStatus.QUEUED,
                error = null,
                done = 0L,
                total = -1L,
                speed = 0L,
                retries = 0,
                checksum = null
            )
        }
        pump()
    }

    fun remove(id: String) {
        kill(id)
        store.delete(id)
        pump()
        DownloadService.nudge(context)
    }

    fun pauseAll() {
        store.items.value.filter { it.status.isRunning }.forEach { pause(it.id) }
    }

    fun resumeAll() {
        store.items.value.filter { it.status == DStatus.PAUSED }.forEach { start(it.id) }
    }

    fun isRunning(id: String): Boolean = jobs[id]?.isActive == true

    fun activeCount(): Int = jobs.values.count { it.isActive }

    /**
     * Starts queued downloads until [AppSettings.maxConcurrent] is reached.
     * Safe to call from anywhere, as often as needed.
     */
    @Synchronized
    fun pump() {
        val config = settings.value
        var active = jobs.values.count { it.isActive }
        if (active >= config.maxConcurrent) return

        val blocked = when {
            !scheduleAllows() -> WAITING_FOR_SCHEDULE
            !networkAllows() -> WAITING_FOR_WIFI
            else -> null
        }
        if (blocked != null) {
            store.items.value.filter { it.status == DStatus.QUEUED }.forEach { item ->
                if (item.error != blocked) store.mutate(item.id) { it.copy(error = blocked) }
            }
            return
        }

        val queue = store.items.value
            .filter { it.status == DStatus.QUEUED && jobs[it.id]?.isActive != true }
            .sortedBy { it.created }

        for (item in queue) {
            if (active >= config.maxConcurrent) break
            store.mutate(item.id) { it.copy(error = null) }
            launchJob(item.id)
            active++
        }
    }

    // ---------------------------------------------------------------- job control

    private fun launchJob(id: String) {
        if (jobs[id]?.isActive == true) return
        jobs[id] = scope.launch {
            try {
                run(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                handleFailure(id, failure)
            } finally {
                jobs.remove(id)
                pump()
                DownloadService.nudge(context)
            }
        }
        DownloadService.nudge(context)
    }

    private suspend fun handleFailure(id: String, failure: Throwable) {
        val item = store.get(id) ?: return
        if (item.status == DStatus.PAUSED) return
        val message = friendly(failure)
        val config = settings.value
        if (config.autoRetry && item.retries < config.retries) {
            store.mutateAndPersist(id) {
                it.copy(status = DStatus.QUEUED, retries = it.retries + 1, error = message, speed = 0L)
            }
            delay(1200L * (item.retries + 1))
        } else {
            store.mutateAndPersist(id) {
                it.copy(status = DStatus.FAILED, speed = 0L, error = message)
            }
        }
    }

    // ---------------------------------------------------------------- job body

    private suspend fun run(id: String) = withContext(Dispatchers.IO) {
        val snapshot = store.get(id) ?: return@withContext
        if (!scheduleAllows()) {
            store.mutateAndPersist(id) { it.copy(status = DStatus.QUEUED, error = WAITING_FOR_SCHEDULE) }
            return@withContext
        }
        if (!networkAllows()) {
            store.mutateAndPersist(id) { it.copy(status = DStatus.QUEUED, error = WAITING_FOR_WIFI) }
            return@withContext
        }

        store.mutateAndPersist(id) { it.copy(status = DStatus.CONNECTING, speed = 0L, error = null) }
        DownloadService.nudge(context)

        val meta = try {
            probe(snapshot.url)
        } catch (t: Throwable) {
            currentCoroutineContext().ensureActive()
            throw t
        }

        val total = meta.length
        val ranged = meta.ranges && total > 0L
        val workers = if (ranged) {
            val bySize = (total / MIN_SEGMENT).toInt().coerceAtLeast(1)
            minOf(snapshot.segments, bySize, MAX_CONNECTIONS)
        } else 1

        if (snapshot.total > 0L && total > 0L && snapshot.total != total) store.clearParts(id)
        if (snapshot.etag != null && meta.etag != null && snapshot.etag != meta.etag) store.clearParts(id)
        if (!ranged) store.clearParts(id)

        val name = UrlKit.sanitize(meta.name ?: snapshot.name)
        val mime = meta.mime?.takeIf { it.isNotBlank() } ?: UrlKit.guessMime(name)
        val segments = segmentsOf(total, ranged, workers)
        val done = AtomicLong(if (ranged) segments.indices.sumOf { store.partFile(id, it).length() } else 0L)

        store.mutateAndPersist(id) {
            it.copy(
                name = name,
                mime = mime,
                total = if (total > 0L) total else -1L,
                done = done.get(),
                status = DStatus.DOWNLOADING,
                resumable = ranged,
                segments = segments.size,
                etag = meta.etag,
                speed = 0L,
                connections = segments.size
            )
        }

        coroutineScope {
            val ticker = launch { tickerLoop(id, done) }
            try {
                coroutineScope {
                    segments.forEach { segment ->
                        launch { transfer(id, snapshot.url, segment, ranged, segments.size, done) }
                    }
                }
            } finally {
                ticker.cancel()
            }
        }

        // Every byte is on disk: assemble, checksum and publish.
        val parts = segments.indices.map { store.partFile(id, it) }
        val config = settings.value
        val saved = FileSaver.saveParts(
            context, parts, name, mime,
            config.overwrite, config.checksums, config.saveTree, config.categorize
        )
        parts.forEach { runCatching { it.delete() } }

        store.mutateAndPersist(id) {
            it.copy(
                status = DStatus.COMPLETED,
                done = if (total > 0L) total else done.get(),
                total = if (total > 0L) total else saved.size,
                speed = 0L,
                savedUri = saved.uri,
                checksum = saved.sha256,
                error = null,
                retries = 0,
                finishedAt = System.currentTimeMillis()
            )
        }
    }

    private suspend fun tickerLoop(id: String, done: AtomicLong) {
        var lastBytes = done.get()
        var lastTime = System.currentTimeMillis()
        var ticks = 0
        while (true) {
            delay(TICK_MS)
            val nowBytes = done.get()
            val now = System.currentTimeMillis()
            val delta = (now - lastTime).coerceAtLeast(1L)
            val instant = ((nowBytes - lastBytes).coerceAtLeast(0L) * 1000L) / delta
            val previous = store.get(id)?.speed ?: 0L
            val smooth = if (previous <= 0L) instant else (previous * 2L + instant) / 3L
            lastBytes = nowBytes
            lastTime = now
            store.mutate(id) { it.copy(done = nowBytes, speed = smooth) }
            if (++ticks % 4 == 0) store.persist()
        }
    }

    // ---------------------------------------------------------------- transfer

    private suspend fun transfer(
        id: String,
        url: String,
        seg: Segment,
        ranged: Boolean,
        workerCount: Int,
        done: AtomicLong
    ) {
        val part = store.partFile(id, seg.index)
        if (!ranged) runCatching { part.delete() }
        var attempt = 0

        while (true) {
            val offset = if (ranged) part.length() else 0L
            if (ranged && seg.start + offset > seg.end) return
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", settings.value.userAgent)
                    .header("Accept-Encoding", "identity")
                    .apply { if (ranged) header("Range", "bytes=${seg.start + offset}-${seg.end}") }
                    .build()

                val call = client.newCall(request)
                register(id, call)
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                        if (ranged && response.code == 200) throw IOException("Server ignored range request")
                        val throttle = Throttle(perConnectionLimit(workerCount))
                        val body = response.body ?: throw IOException("Empty response body")
                        val input = body.byteStream()
                        FileOutputStream(part, offset > 0).use { out ->
                            val buffer = ByteArray(BUFFER)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                done.addAndGet(read.toLong())
                                throttle.consume(read)
                            }
                            out.flush()
                        }
                        runCatching { input.close() }
                    }
                } finally {
                    unregister(id, call)
                }
                return
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                if (t is CancellationException) throw t
                attempt++
                if (!ranged || attempt > MAX_RETRIES) throw t
                delay(500L * attempt)
            }
        }
    }

    private fun perConnectionLimit(workers: Int): Long {
        val kb = settings.value.speedLimitKb
        if (kb <= 0) return 0L
        return kb * 1024L / workers.coerceAtLeast(1)
    }

    // ---------------------------------------------------------------- probing

    private data class Meta(
        val length: Long,
        val ranges: Boolean,
        val name: String?,
        val mime: String?,
        val etag: String?
    )

    private fun probe(url: String): Meta {
        val head = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", settings.value.userAgent)
            .header("Accept-Encoding", "identity")
            .build()

        var response: Response? = runCatching { client.newCall(head).execute() }.getOrNull()
        if (response == null || !response.isSuccessful || response.header("Content-Length") == null) {
            response?.close()
            val get = Request.Builder()
                .url(url)
                .header("User-Agent", settings.value.userAgent)
                .header("Accept-Encoding", "identity")
                .header("Range", "bytes=0-0")
                .build()
            response = client.newCall(get).execute()
        }

        val r = response
        if (r == null) throw IOException("No response from server")
        try {
            if (!r.isSuccessful && r.code != 206) throw IOException("HTTP ${r.code}")
            var length = r.header("Content-Length")?.toLongOrNull() ?: -1L
            val contentRange = r.header("Content-Range")
            if (contentRange != null) {
                length = contentRange.substringAfterLast('/', "").toLongOrNull() ?: length
            }
            val ranges = r.code == 206 || r.header("Accept-Ranges")?.contains("bytes", true) == true
            val disposition = r.header("Content-Disposition")
            return Meta(
                length = length,
                ranges = ranges && length > 0L,
                name = disposition?.let { UrlKit.nameFromDisposition(it) },
                mime = r.header("Content-Type")?.substringBefore(';')?.trim(),
                etag = r.header("ETag")
            )
        } finally {
            runCatching { r.close() }
        }
    }

    // ---------------------------------------------------------------- helpers

    private data class Segment(val index: Int, val start: Long, val end: Long)

    private fun segmentsOf(total: Long, ranged: Boolean, workers: Int): List<Segment> {
        if (!ranged || total <= 0L) return listOf(Segment(0, 0L, -1L))
        val n = workers.coerceAtLeast(1)
        return (0 until n).map { i ->
            Segment(i, total * i / n, total * (i + 1) / n - 1)
        }
    }

    private fun normalise(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http", true)) trimmed else "https://$trimmed"
        return runCatching {
            val uri = java.net.URI(withScheme)
            if (uri.host.isNullOrBlank()) null else withScheme
        }.getOrNull()
    }

    /** Honours the scheduler window, including windows that cross midnight. */
    private fun scheduleAllows(): Boolean {
        val config = settings.value
        if (!config.scheduleEnabled) return true
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val start = config.startHour.coerceIn(0, 23)
        val stop = config.stopHour.coerceIn(1, 24)
        return if (start < stop) hour in start until stop else (hour >= start || hour < stop)
    }

    private fun networkAllows(): Boolean {
        if (!settings.value.wifiOnly) return true
        return runCatching {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }.getOrDefault(true)
    }

    private fun watchNetwork() {
        runCatching {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch { pump() }
                }
            })
        }
    }

    private fun register(id: String, call: Call) {
        live.getOrPut(id) { CopyOnWriteArrayList() }.add(call)
    }

    private fun unregister(id: String, call: Call) {
        live[id]?.remove(call)
    }

    private fun kill(id: String) {
        jobs.remove(id)?.cancel()
        live.remove(id)?.forEach { runCatching { it.cancel() } }
    }

    private fun friendly(t: Throwable): String = when (t) {
        is UnknownHostException -> "No internet connection"
        is SocketTimeoutException -> "Server timed out"
        else -> t.message?.take(140) ?: "Download failed"
    }

    /** Token bucket that paces a single connection to the requested speed. */
    private class Throttle(private val bytesPerSecond: Long) {
        private var windowStart = android.os.SystemClock.elapsedRealtime()
        private var used = 0L

        suspend fun consume(bytes: Int) {
            if (bytesPerSecond <= 0L) return
            used += bytes
            val elapsed = android.os.SystemClock.elapsedRealtime() - windowStart
            val allowance = bytesPerSecond * elapsed / 1000L
            if (used > allowance) {
                val waitMs = ((used - allowance) * 1000L / bytesPerSecond).coerceIn(1L, 400L)
                delay(waitMs)
            }
            if (elapsed > 3000L) {
                windowStart = android.os.SystemClock.elapsedRealtime()
                used = 0L
            }
        }
    }

    companion object {
        const val WAITING_FOR_WIFI = "Waiting for Wi-Fi"
        const val WAITING_FOR_SCHEDULE = "Waiting for the scheduled window"
        private const val MIN_SEGMENT = 1024L * 1024L
        private const val MAX_CONNECTIONS = 16
        private const val MAX_RETRIES = 3
        private const val BUFFER = 64 * 1024
        private const val TICK_MS = 400L
    }
}
