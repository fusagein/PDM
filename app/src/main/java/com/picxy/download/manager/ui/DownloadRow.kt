package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt

/**
 * A download as a list row, not a card: name, metadata, a hairline progress bar, one
 * contextual action. Everything else lives in the detail sheet.
 */
@Composable
fun DownloadRow(
    item: DownloadItem,
    compact: Boolean = false,
    showSpeed: Boolean = true,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val running = item.status == DStatus.DOWNLOADING || item.status == DStatus.CONNECTING
    var pressed by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (pressed) Pdm.Surface else Pdm.Ink)
            .clickable(
                onClick = {
                    pressed = false
                    onDetails()
                }
            )
            .padding(start = Space.page, end = Space.page, top = if (compact) 11.dp else 14.dp, bottom = 0.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Pdm.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = metaLine(item, showSpeed),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == DStatus.FAILED) Pdm.Danger else Pdm.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.status == DStatus.HELD || item.status == DStatus.QUEUED ||
                        item.status == DStatus.PAUSED
                    ) {
                        Spacer(Modifier.width(Space.sm))
                        StateMark(
                            text = when (item.status) {
                                DStatus.HELD -> "Queued"
                                DStatus.QUEUED -> "Waiting"
                                else -> "Paused"
                            },
                            color = Pdm.Faint
                        )
                    }
                }
            }
            Spacer(Modifier.width(Space.md))
            RowAction(item, running, onPause, onResume, onRetry)
        }

        Spacer(Modifier.height(if (compact) 9.dp else 11.dp))

        if (item.status == DStatus.COMPLETED) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
        } else {
            PdmProgress(
                value = item.progress,
                active = running,
                failed = item.status == DStatus.FAILED,
                height = 2.dp
            )
        }
    }
}

@Composable
private fun RowAction(
    item: DownloadItem,
    running: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit
) {
    when (item.status) {
        DStatus.COMPLETED -> Icon(
            imageVector = PdmIcons.Check,
            contentDescription = "Completed",
            modifier = Modifier.size(15.dp).padding(top = 3.dp),
            tint = Pdm.Faint
        )

        DStatus.FAILED -> Box(
            modifier = Modifier
                .size(30.dp)
                .background(Pdm.Danger.copy(alpha = 0.12f), CircleShape)
                .clickable(onClick = onRetry),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PdmIcons.Refresh,
                contentDescription = "Retry",
                modifier = Modifier.size(12.dp),
                tint = Pdm.Danger
            )
        }

        else -> Box(
            modifier = Modifier
                .size(30.dp)
                .background(Pdm.SurfaceAlt, CircleShape)
                .clickable { if (running) onPause() else onResume() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (running) PdmIcons.Pause else PdmIcons.Play,
                contentDescription = if (running) "Pause" else "Resume",
                modifier = Modifier.size(12.dp),
                tint = Pdm.Text
            )
        }
    }
}

private fun metaLine(item: DownloadItem, showSpeed: Boolean): String = when (item.status) {
    DStatus.DOWNLOADING -> buildString {
        append(Fmt.bytes(item.total))
        append("  ·  ").append(Fmt.percent(item.progress))
        if (showSpeed) {
            append("  ·  ").append(Fmt.speed(item.speed))
            if (item.speed > 0L && item.remaining > 0L) {
                append("  ·  ").append(Fmt.eta(item.remaining / item.speed)).append(" left")
            }
        }
    }
    DStatus.CONNECTING -> "Connecting to ${item.host}"
    DStatus.HELD -> "${item.host}  ·  queued, not started"
    DStatus.QUEUED -> "${item.host}  ·  ${Fmt.bytes(item.total)}"
    DStatus.PAUSED -> "${Fmt.bytes(item.done)} of ${Fmt.bytes(item.total)}  ·  ${Fmt.percent(item.progress)}"
    DStatus.COMPLETED -> "${Fmt.bytes(item.total)}  ·  ${Fmt.timeAgo(item.finishedAt)}  ·  Downloads/PDM"
    DStatus.FAILED -> item.error ?: "Failed"
}
