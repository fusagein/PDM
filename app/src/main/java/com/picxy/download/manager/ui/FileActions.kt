package com.picxy.download.manager.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.picxy.download.manager.data.DownloadItem
import java.io.File

/** Opens and shares finished downloads, converting file:// paths to content:// URIs. */
object FileActions {

    fun open(context: Context, item: DownloadItem) {
        val uri = uriFor(context, item) ?: return
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, item.mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun share(context: Context, item: DownloadItem) {
        val uri = uriFor(context, item) ?: return
        val intent = Intent(Intent.ACTION_SEND)
            .setType(item.mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(Intent.createChooser(intent, item.name)) }
    }

    private fun uriFor(context: Context, item: DownloadItem): Uri? {
        val saved = item.savedUri ?: return null
        val parsed = Uri.parse(saved)
        if (parsed.scheme != "file") return parsed
        val path = parsed.path ?: return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.files", File(path))
        }.getOrNull()
    }
}
