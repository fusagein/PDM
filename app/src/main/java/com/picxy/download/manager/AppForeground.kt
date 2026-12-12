package com.picxy.download.manager

/**
 * Tracks whether any activity is visible. The engine must never call
 * startForegroundService() while the app is in the background: Android throws
 * ForegroundServiceDidNotStartInTimeException if the service cannot promote itself
 * within a few seconds, which crashes the process on the main thread.
 */
object AppForeground {
    @Volatile
    var visible: Boolean = false
}
