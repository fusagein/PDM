package com.picxy.download.manager.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val connections: Int = 8,
    val speedLimitKb: Int = 0,
    val wifiOnly: Boolean = false,
    val notifications: Boolean = true
)

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("pdm.settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val value: AppSettings get() = _state.value

    fun connections(v: Int) = update { it.copy(connections = v.coerceIn(1, 16)) }

    fun speedLimit(kb: Int) = update { it.copy(speedLimitKb = kb.coerceAtLeast(0)) }

    fun wifiOnly(v: Boolean) = update { it.copy(wifiOnly = v) }

    fun notifications(v: Boolean) = update { it.copy(notifications = v) }

    private fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit()
            .putInt("connections", next.connections)
            .putInt("speed", next.speedLimitKb)
            .putBoolean("wifi", next.wifiOnly)
            .putBoolean("notif", next.notifications)
            .apply()
    }

    private fun load() = AppSettings(
        connections = prefs.getInt("connections", 8),
        speedLimitKb = prefs.getInt("speed", 0),
        wifiOnly = prefs.getBoolean("wifi", false),
        notifications = prefs.getBoolean("notif", true)
    )
}
