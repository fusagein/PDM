package com.picxy.download.manager.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import java.io.File

/**
 * Export helpers: the download list and the settings can be written to a file and
 * shared, the way a desktop download manager does it.
 */
object Export {

    fun downloadsJson(context: Context, items: List<DownloadItem>): String {
        val array = JSONArray()
        items.forEach { array.put(it.toJson()) }
        return JSONObjectPretty.pretty(array)
    }

    fun writeAndShare(context: Context, fileName: String, payload: String) {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(payload)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Export").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

private object JSONObjectPretty {
    fun pretty(array: JSONArray): String = runCatching {
        array.toString(2)
    }.getOrDefault(array.toString())
}
