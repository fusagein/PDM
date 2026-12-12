package com.picxy.download.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.io.File

/**
 * Single source of truth for the download list.
 * Persisted as a small JSON document; part files live next to it so downloads survive
 * an app restart and can be resumed byte-exactly.
 */
class DownloadStore(context: Context) {

    private val root: File = File(context.filesDir, "pdm").apply { mkdirs() }
    private val registry: File = File(root, "downloads.json")
    private val partsDir: File = File(root, "parts").apply { mkdirs() }

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    init {
        load()
    }

    fun partFile(id: String, index: Int): File = File(partsDir, "$id.$index.part")

    fun get(id: String): DownloadItem? = _items.value.firstOrNull { it.id == id }

    @Synchronized
    fun upsert(item: DownloadItem) {
        val list = _items.value.toMutableList()
        val i = list.indexOfFirst { it.id == item.id }
        if (i >= 0) list[i] = item else list.add(0, item)
        _items.value = list
        persist()
    }

    /** Cheap in-memory change, no disk write. Used for high frequency progress ticks. */
    @Synchronized
    fun mutate(id: String, block: (DownloadItem) -> DownloadItem) {
        val list = _items.value.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = block(list[i])
        _items.value = list
    }

    @Synchronized
    fun mutateAndPersist(id: String, block: (DownloadItem) -> DownloadItem) {
        mutate(id, block)
        persist()
    }

    @Synchronized
    fun delete(id: String) {
        _items.value = _items.value.filterNot { it.id == id }
        clearParts(id)
        persist()
    }

    /**
     * Removes finished items. When [all] is false only completed entries are dropped.
     */
    @Synchronized
    fun clearFinished(all: Boolean = false) {
        _items.value = _items.value.filterNot { all || it.status == DStatus.COMPLETED }
        persist()
    }

    fun clearParts(id: String) {
        partsDir.listFiles { f -> f.name.startsWith("$id.") }?.forEach { runCatching { it.delete() } }
    }

    fun partBytes(id: String, count: Int): Long =
        (0 until count).sumOf { partFile(id, it).length() }

    @Synchronized
    fun persist() {
        val array = JSONArray()
        _items.value.forEach { array.put(it.toJson()) }
        val payload = array.toString()
        runCatching {
            val tmp = File(root, "downloads.json.tmp")
            tmp.writeText(payload)
            if (!tmp.renameTo(registry)) {
                registry.writeText(payload)
                tmp.delete()
            }
        }
    }

    private fun load() {
        if (!registry.exists()) return
        runCatching {
            val array = JSONArray(registry.readText())
            val list = (0 until array.length()).mapNotNull {
                runCatching { DownloadItem.fromJson(array.getJSONObject(it)) }.getOrNull()
            }.map {
                // Nothing can be downloading while the process is dead.
                if (it.status.isRunning) it.copy(status = DStatus.PAUSED, speed = 0L) else it
            }.sortedByDescending { it.created }
            _items.value = list
        }
    }
}
