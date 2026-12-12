package com.picxy.download.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Everything the user can tune. Serialised as one JSON blob so adding a field never
 * needs a new SharedPreferences key.
 */
data class AppSettings(
    // Downloading
    val maxConcurrent: Int = 3,
    val connections: Int = 8,
    val saveTree: String? = null,
    val categorize: Boolean = true,
    // Bandwidth
    val speedLimitKb: Int = 0,
    // Network
    val wifiOnly: Boolean = false,
    val retries: Int = 2,
    val autoRetry: Boolean = true,
    val userAgentMode: Int = 0,
    // Notifications
    val notifyProgress: Boolean = true,
    val notifySound: Boolean = false,
    val vibrate: Boolean = false,
    // Automation
    val autoResume: Boolean = true,
    val autoStopService: Boolean = true,
    // Scheduler
    val scheduleEnabled: Boolean = false,
    val startHour: Int = 1,
    val stopHour: Int = 7,
    // Interface
    val compactRows: Boolean = false,
    val showSpeed: Boolean = true,
    // Behaviour
    val clipboardWatch: Boolean = true,
    val overwrite: Boolean = false,
    val checksums: Boolean = true,
    // Browser
    val adBlock: Boolean = true,
    val desktopMode: Boolean = false
) {
    val userAgent: String
        get() = when (userAgentMode) {
            1 -> DESKTOP_UA
            2 -> ANDROID_UA
            else -> BROWSER_UA
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("maxConcurrent", maxConcurrent)
        put("connections", connections)
        put("saveTree", saveTree ?: JSONObject.NULL)
        put("categorize", categorize)
        put("speedLimitKb", speedLimitKb)
        put("wifiOnly", wifiOnly)
        put("retries", retries)
        put("autoRetry", autoRetry)
        put("userAgentMode", userAgentMode)
        put("notifyProgress", notifyProgress)
        put("notifySound", notifySound)
        put("vibrate", vibrate)
        put("autoResume", autoResume)
        put("autoStopService", autoStopService)
        put("scheduleEnabled", scheduleEnabled)
        put("startHour", startHour)
        put("stopHour", stopHour)
        put("compactRows", compactRows)
        put("showSpeed", showSpeed)
        put("clipboardWatch", clipboardWatch)
        put("overwrite", overwrite)
        put("checksums", checksums)
        put("adBlock", adBlock)
        put("desktopMode", desktopMode)
    }

    companion object {
        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14; PDM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Mobile Safari/537.36"
        const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Safari/537.36"
        const val ANDROID_UA = "PDM/1.2 (Android) OkHttp"

        fun fromJson(o: JSONObject, base: AppSettings = AppSettings()): AppSettings = AppSettings(
            maxConcurrent = o.optInt("maxConcurrent", base.maxConcurrent),
            connections = o.optInt("connections", base.connections),
            saveTree = if (o.isNull("saveTree")) null else o.optString("saveTree").takeIf { it.isNotBlank() },
            categorize = o.optBoolean("categorize", base.categorize),
            speedLimitKb = o.optInt("speedLimitKb", base.speedLimitKb),
            wifiOnly = o.optBoolean("wifiOnly", base.wifiOnly),
            retries = o.optInt("retries", base.retries),
            autoRetry = o.optBoolean("autoRetry", base.autoRetry),
            userAgentMode = o.optInt("userAgentMode", base.userAgentMode),
            notifyProgress = o.optBoolean("notifyProgress", base.notifyProgress),
            notifySound = o.optBoolean("notifySound", base.notifySound),
            vibrate = o.optBoolean("vibrate", base.vibrate),
            autoResume = o.optBoolean("autoResume", base.autoResume),
            autoStopService = o.optBoolean("autoStopService", base.autoStopService),
            scheduleEnabled = o.optBoolean("scheduleEnabled", base.scheduleEnabled),
            startHour = o.optInt("startHour", base.startHour),
            stopHour = o.optInt("stopHour", base.stopHour),
            compactRows = o.optBoolean("compactRows", base.compactRows),
            showSpeed = o.optBoolean("showSpeed", base.showSpeed),
            clipboardWatch = o.optBoolean("clipboardWatch", base.clipboardWatch),
            overwrite = o.optBoolean("overwrite", base.overwrite),
            checksums = o.optBoolean("checksums", base.checksums),
            adBlock = o.optBoolean("adBlock", base.adBlock),
            desktopMode = o.optBoolean("desktopMode", base.desktopMode)
        )
    }
}

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("pdm.settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val value: AppSettings get() = _state.value

    fun edit(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit().putString(KEY, next.toJson().toString()).apply()
    }

    fun reset() {
        _state.value = AppSettings()
        prefs.edit().remove(KEY).apply()
    }

    fun import(json: String): Boolean {
        val parsed = runCatching { JSONObject(json) }.getOrNull() ?: return false
        edit { AppSettings.fromJson(parsed, it) }
        return true
    }

    fun exportJson(): String = _state.value.toJson().toString(2)

    private fun read(): AppSettings {
        val raw = prefs.getString(KEY, null) ?: return AppSettings()
        return runCatching { AppSettings.fromJson(JSONObject(raw)) }.getOrDefault(AppSettings())
    }

    private companion object {
        const val KEY = "settings_json"
    }
}
