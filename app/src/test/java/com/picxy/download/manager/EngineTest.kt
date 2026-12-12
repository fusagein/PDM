package com.picxy.download.manager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.data.DownloadStore
import com.picxy.download.manager.data.SettingsStore
import com.picxy.download.manager.engine.DownloadEngine
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.security.MessageDigest

/**
 * End-to-end test of the real engine against a real HTTP server: range negotiation,
 * segment assembly, checksum computation and publishing to Downloads/PDM.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class EngineTest {

    private lateinit var server: MockWebServer
    private val payload = ByteArray(3 * 1024 * 1024 + 137) { ((it * 31) % 251).toByte() }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                // HEAD is refused so the engine exercises its ranged-probe fallback.
                if (request.method.equals("HEAD", true)) {
                    return MockResponse().setResponseCode(405)
                }
                val total = payload.size
                val range = request.getHeader("Range")
                if (range != null && range.startsWith("bytes=")) {
                    val spec = range.removePrefix("bytes=")
                    val start = spec.substringBefore('-').toIntOrNull() ?: 0
                    val end = spec.substringAfter('-').toIntOrNull() ?: (total - 1)
                    val last = minOf(end, total - 1)
                    val body = payload.copyOfRange(start, last + 1)
                    return MockResponse()
                        .setResponseCode(206)
                        .addHeader("Accept-Ranges", "bytes")
                        .addHeader("Content-Range", "bytes $start-$last/$total")
                        .addHeader("Content-Type", "application/octet-stream")
                        .setBody(Buffer().write(body))
                }
                return MockResponse()
                    .setResponseCode(200)
                    .addHeader("Accept-Ranges", "bytes")
                    .addHeader("Content-Type", "application/octet-stream")
                    .setBody(Buffer().write(payload))
            }
        }
        server.start()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun await(store: DownloadStore, id: String, timeoutMs: Long = 30_000): DownloadItem {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val item = store.get(id)
            if (item != null && (item.status == DStatus.COMPLETED || item.status == DStatus.FAILED)) return item
            Thread.sleep(50)
        }
        return store.get(id) ?: error("download disappeared")
    }

    @Test
    fun downloads_segmented_file_and_publishes_it() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = DownloadStore(context)
        val settings = SettingsStore(context)
        val engine = DownloadEngine(context, store, settings)

        val url = server.url("/file.bin").toString()
        val id = engine.enqueue(url, "file.bin", 4) ?: error("enqueue failed")
        val item = await(store, id)

        assertEquals("status: ${item.error}", DStatus.COMPLETED, item.status)
        assertEquals(payload.size.toLong(), item.total)
        assertEquals(payload.size.toLong(), item.done)
        // A 3 MB file is split into one segment per MB, so 3 connections are used.
        assertTrue("expected parallel segments, got ${item.connections}", item.connections >= 2)
        assertEquals(sha256(payload), item.checksum)
        assertTrue("saved uri missing", item.savedUri != null)
    }

    @Test
    fun queued_links_do_not_start_until_asked() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = DownloadStore(context)
        val settings = SettingsStore(context)
        val engine = DownloadEngine(context, store, settings)

        val url = server.url("/file.bin").toString()
        // "Queue": added to the list, but must not transfer anything.
        val id = engine.enqueue(url, "held.bin", 4, startNow = false) ?: error("enqueue failed")
        Thread.sleep(900)
        val held = store.get(id)!!
        assertEquals(DStatus.HELD, held.status)
        assertEquals(0L, held.done)

        // "Start": now it runs to completion.
        engine.start(id)
        val done = await(store, id)
        assertEquals(DStatus.COMPLETED, done.status)
        assertEquals(sha256(payload), done.checksum)
    }

    @Test
    fun rejects_invalid_urls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = DownloadStore(context)
        val settings = SettingsStore(context)
        val engine = DownloadEngine(context, store, settings)
        assertEquals(null, engine.enqueue("   ", null, 4))
        assertEquals(null, engine.enqueue("not a url", null, 4))
    }
}
