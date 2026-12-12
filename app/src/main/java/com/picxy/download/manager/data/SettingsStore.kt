package com.picxy.download.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Everything the user can tune. Stored in SharedPreferences and exposed as a StateFlow so
 * the UI and the engine always read the same values.
 */
data class AppSettings(
    /** How many downloads may run at once. The rest wait in the queue. */
    val maxConcurrent: Int = 3,
    /** Parallel connections per file. */
    val connections: Int = 8,
    /** Global bandwidth cap in KB/s, 0 = unlimited. */
    val speedLimitKb: Int = 0,
    /** Only transfer while on Wi-Fi / Ethernet. */
    val wifiOnly: Boolean = false,
    /** Automatic retries before a download is marked failed. */
    val retries: Int = 2,
    /** Retry automatically when the connection comes back. */
    val autoRetry: Boolean = true,
    /** 0 = browser, 1 = desktop browser, 2 = Android app. */
    val userAgentMode: Int = 0,
    /** Show a live notification card. */
    val notifyProgress: Boolean = true,
    /** Play a sound when a download finishes. */
    val notifySound: Boolean = false,
    /** Suggest the clipboard link when the app comes to the foreground. */
    val clipboardWatch: Boolean = true,
    /** Replace an existing file instead of creating "name (1).ext". */
    val overwrite: Boolean = false,
    /** Compute a SHA-256 fingerprint when a download completes. */
    val checksums: Boolean = true
) {
    val userAgent: String
        get() = when (userAgentMode) {
            1 -> DESKTOP_UA
            2 -> ANDROID_UA
            else -> BROWSER_UA
        }

    companion object {
        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14; PDM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Mobile Safari/537.36"
        const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Safari/537.36"
        const val ANDROID_UA = "PDM/1.1 (Android) OkHttp"
    }
}

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("pdm.settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val value: AppSettings get() = _state.value

    fun edit(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit()
            .putInt("maxConcurrent", next.maxConcurrent)
            .putInt("connections", next.connections)
            .putInt("speed", next.speedLimitKb)
            .putBoolean("wifi", next.wifiOnly)
            .putInt("retries", next.retries)
            .putBoolean("autoRetry", next.autoRetry)
            .putInt("ua", next.userAgentMode)
            .putBoolean("notify", next.notifyProgress)
            .putBoolean("sound", next.notifySound)
            .putBoolean("clipboard", next.clipboardWatch)
            .putBoolean("overwrite", next.overwrite)
            .putBoolean("checksums", next.checksums)
            .apply()
    }

    fun maxConcurrent(v: Int) = edit { it.copy(maxConcurrent = v.coerceIn(1, 10)) }

    fun connections(v: Int) = edit { it.copy(connections = v.coerceIn(1, 16)) }

    fun speedLimit(v: Int) = edit { it.copy(speedLimitKb = v.coerceAtLeast(0)) }

    fun wifiOnly(v: Boolean) = edit { it.copy(wifiOnly = v) }

    fun retries(v: Int) = edit { it.copy(retries = v.coerceIn(0, 5)) }

    fun autoRetry(v: Boolean) = edit { it.copy(autoRetry = v) }

    fun userAgent(mode: Int) = edit { it.copy(userAgentMode = mode.coerceIn(0, 2)) }

    fun notifyProgress(v: Boolean) = edit { it.copy(notifyProgress = v) }

    fun notifySound(v: Boolean) = edit { it.copy(notifySound = v) }

    fun clipboardWatch(v: Boolean) = edit { it.copy(clipboardWatch = v) }

    fun overwrite(v: Boolean) = edit { it.copy(overwrite = v) }

    fun checksums(v: Boolean) = edit { it.copy(checksums = v) }

    private fun load() = AppSettings(
        maxConcurrent = prefs.getInt("maxConcurrent", 3),
        connections = prefs.getInt("connections", 8),
        speedLimitKb = prefs.getInt("speed", 0),
        wifiOnly = prefs.getBoolean("wifi", false),
        retries = prefs.getInt("retries", 2),
        autoRetry = prefs.getBoolean("autoRetry", true),
        userAgentMode = prefs.getInt("ua", 0),
        notifyProgress = prefs.getBoolean("notify", true),
        notifySound = prefs.getBoolean("sound", false),
        clipboardWatch = prefs.getBoolean("clipboard", true),
        overwrite = prefs.getBoolean("overwrite", false),
        checksums = prefs.getBoolean("checksums", true)
    )
}
