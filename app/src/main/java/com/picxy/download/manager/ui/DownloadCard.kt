package com.picxy.download.manager.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.Fmt
import java.io.File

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

@Composable
fun DownloadCard(
    item: DownloadItem,
    compact: Boolean = false,
    showSpeed: Boolean = true,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.986f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 800f),
        label = "cardPress"
    )
    val running = item.status == DStatus.DOWNLOADING || item.status == DStatus.CONNECTING
    val percent by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "percent"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(Pdm.Surface, RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = if (running) Pdm.Hair.copy(alpha = 1f) else Pdm.Hair.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onDetails
            )
            .padding(if (compact) 11.dp else 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FileBadge(item.ext, item.status, compact)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Pdm.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${item.host} · ${Fmt.bytes(item.total)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            StatusCorner(item, percent, running)
        }

        if (item.status != DStatus.COMPLETED) {
            Spacer(Modifier.height(12.dp))
            PdmProgress(
                value = percent,
                active = running,
                failed = item.status == DStatus.FAILED,
                height = 5.dp
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = describe(item, showSpeed),
                style = MaterialTheme.typography.bodySmall,
                color = if (item.status == DStatus.FAILED) Pdm.Danger else Pdm.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                when (item.status) {
                    DStatus.DOWNLOADING, DStatus.CONNECTING -> {
                        IconCircle(PdmIcons.Pause, "Pause", onPause, size = 32.dp, iconSize = 13.dp)
                        IconCircle(PdmIcons.Close, "Cancel", onCancel, size = 32.dp, iconSize = 13.dp)
                    }
                    DStatus.QUEUED -> {
                        IconCircle(PdmIcons.Close, "Cancel", onCancel, size = 32.dp, iconSize = 13.dp)
                    }
                    DStatus.PAUSED -> {
                        IconCircle(PdmIcons.Play, "Resume", onResume, size = 32.dp, iconSize = 13.dp, filled = true)
                        IconCircle(PdmIcons.Close, "Cancel", onCancel, size = 32.dp, iconSize = 13.dp)
                    }
                    DStatus.FAILED -> {
                        IconCircle(PdmIcons.Refresh, "Retry", onRetry, size = 32.dp, iconSize = 13.dp)
                        IconCircle(PdmIcons.Trash, "Remove", onDelete, size = 32.dp, iconSize = 13.dp)
                    }
                    DStatus.COMPLETED -> {
                        IconCircle(PdmIcons.Folder, "Open", onOpen, size = 32.dp, iconSize = 13.dp)
                        IconCircle(PdmIcons.Share, "Share", onShare, size = 32.dp, iconSize = 13.dp)
                        IconCircle(PdmIcons.Trash, "Delete", onDelete, size = 32.dp, iconSize = 13.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCorner(item: DownloadItem, percent: Float, running: Boolean) {
    when (item.status) {
        DStatus.COMPLETED -> Box(
            modifier = Modifier
                .size(28.dp)
                .background(Pdm.White, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(PdmIcons.Check, "Completed", Modifier.size(15.dp), tint = Pdm.OnWhite)
        }

        DStatus.FAILED -> Icon(PdmIcons.Alert, "Failed", Modifier.size(20.dp), tint = Pdm.Danger)

        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            if (running) {
                LiveDot(active = true, size = 6.dp)
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = if (item.total > 0L) Fmt.percent(percent) else "··",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 15.sp,
                    letterSpacing = (-0.3).sp
                ),
                color = if (item.status == DStatus.PAUSED) Pdm.Muted else Pdm.Text
            )
        }
    }
}

@Composable
private fun FileBadge(ext: String, status: DStatus, compact: Boolean) {
    Box(
        modifier = Modifier
            .size(if (compact) 40.dp else 46.dp)
            .background(
                color = if (status == DStatus.COMPLETED) Pdm.Elevated else Pdm.SurfaceAlt,
                shape = RoundedCornerShape(14.dp)
            )
            .border(1.dp, Pdm.Hair, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ext.ifBlank { "FILE" }.take(4),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.4.sp,
                fontSize = 9.5.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            ),
            color = if (status == DStatus.COMPLETED) Pdm.Text else Pdm.Muted
        )
    }
}

private fun describe(item: DownloadItem, showSpeed: Boolean): String = when (item.status) {
    DStatus.DOWNLOADING -> buildString {
        if (showSpeed) append(Fmt.speed(item.speed)) else append(Fmt.bytes(item.done))
        if (showSpeed && item.speed > 0L && item.remaining > 0L) {
            append("  ·  ")
            append(Fmt.eta(item.remaining / item.speed.coerceAtLeast(1L)))
            append(" left")
        }
        if (item.connections > 1) append("  ·  ${item.connections} connections")
    }
    DStatus.CONNECTING -> "Connecting to server…"
    DStatus.QUEUED -> "Waiting in queue"
    DStatus.PAUSED -> buildString {
        append("Paused")
        append("  ·  ")
        append(Fmt.bytes(item.remaining))
        append(" left")
    }
    DStatus.COMPLETED -> "${Fmt.bytes(item.total)}  ·  Downloads/PDM"
    DStatus.FAILED -> item.error ?: "Download failed"
}
