package com.picxy.download.manager.crash

import android.content.Context
import android.os.Build
import com.picxy.download.manager.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

/**
 * Writes the last uncaught exception to disk so the next launch can show it.
 * Without this there is no way to diagnose a "keeps stopping" report from a user.
 */
object CrashHandler {

    private const val DIR = "crash"
    private const val FILE = "last_crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { write(app, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun read(context: Context): String? = file(context).takeIf { it.exists() }?.readText()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun file(context: Context) = File(File(context.filesDir, DIR), FILE)

    private fun write(context: Context, thread: Thread, throwable: Throwable) {
        val trace = StringWriter()
        throwable.printStackTrace(PrintWriter(trace))
        val report = buildString {
            appendLine("PDM crash report")
            appendLine("time     : ${Date()}")
            appendLine("version  : ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("device   : ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("android  : ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("thread   : ${thread.name}")
            appendLine("---------")
            append(trace.toString())
        }
        val dir = File(context.filesDir, DIR)
        if (!dir.exists()) dir.mkdirs()
        file(context).writeText(report)
    }
}
