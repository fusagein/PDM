package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.Fmt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDetailSheet(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRetry: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val running = item.status == DStatus.DOWNLOADING || item.status == DStatus.CONNECTING

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Pdm.Surface,
        scrimColor = Pdm.Ink.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .background(Pdm.Hair, RoundedCornerShape(2.dp))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(14.dp))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.ext.ifBlank { "FILE" },
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                        color = Pdm.Muted
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Pdm.Text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = statusLabel(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == DStatus.FAILED) Pdm.Danger else Pdm.Muted
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (item.status != DStatus.COMPLETED) {
                PdmProgress(
                    value = item.progress,
                    active = running,
                    failed = item.status == DStatus.FAILED,
                    height = 6.dp
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    Text(
                        text = "${Fmt.bytes(item.done)} / ${Fmt.bytes(item.total)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Faint,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Fmt.percent(item.progress),
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Text
                    )
                }
                Spacer(Modifier.height(18.dp))
            }

            InfoRow("Source", item.host)
            InfoRow("Size", Fmt.bytes(item.total))
            InfoRow("Connections", if (item.connections > 0) item.connections.toString() else item.segments.toString())
            InfoRow("Speed", if (running) Fmt.speed(item.speed) else "—")
            InfoRow("Retries", item.retries.toString())
            InfoRow("Started", Fmt.timeAgo(item.created))
            if (item.finishedAt > 0) InfoRow("Finished", Fmt.timeAgo(item.finishedAt))
            if (item.checksum != null) {
                InfoRow("SHA-256", item.checksum, mono = true)
            }
            if (item.status == DStatus.COMPLETED) InfoRow("Saved to", "Downloads/PDM")

            Spacer(Modifier.height(10.dp))

            Text("URL", style = MaterialTheme.typography.labelSmall, color = Pdm.Faint)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Pdm.Ink, RoundedCornerShape(12.dp))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.url,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    ),
                    color = Pdm.Muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconCircle(
                    icon = PdmIcons.Copy,
                    contentDescription = "Copy link",
                    onClick = { clipboard.setText(AnnotatedString(item.url)) },
                    size = 30.dp,
                    iconSize = 13.dp
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (item.status) {
                    DStatus.COMPLETED -> {
                        SheetButton("Open", PdmIcons.Folder, true, onOpen)
                        SheetButton("Share", PdmIcons.Share, false, onShare)
                        SheetButton("Delete", PdmIcons.Trash, false, onDelete)
                    }
                    DStatus.FAILED -> {
                        SheetButton("Retry", PdmIcons.Refresh, true, onRetry)
                        SheetButton("Remove", PdmIcons.Trash, false, onDelete)
                    }
                    DStatus.HELD, DStatus.PAUSED, DStatus.QUEUED -> {
                        SheetButton("Resume", PdmIcons.Play, true, onResume)
                        SheetButton("Cancel", PdmIcons.Close, false, onDelete)
                    }
                    else -> {
                        SheetButton("Pause", PdmIcons.Pause, true, onPause)
                        SheetButton("Cancel", PdmIcons.Close, false, onDelete)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, primary: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(44.dp)
            .background(if (primary) Pdm.White else Pdm.SurfaceAlt, RoundedCornerShape(13.dp))
            .then(if (primary) Modifier else Modifier.border(1.dp, Pdm.Hair, RoundedCornerShape(13.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = if (primary) Pdm.OnWhite else Pdm.Text
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (primary) Pdm.OnWhite else Pdm.Text
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                fontSize = if (mono) 9.5.sp else 11.5.sp
            ),
            color = Pdm.Text,
            maxLines = if (mono) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun statusLabel(item: DownloadItem): String = when (item.status) {
    DStatus.HELD -> "Queued — not started"
    DStatus.QUEUED -> "Waiting in the queue"
    DStatus.CONNECTING -> "Connecting…"
    DStatus.DOWNLOADING -> "Downloading"
    DStatus.PAUSED -> "Paused"
    DStatus.COMPLETED -> "Completed"
    DStatus.FAILED -> item.error ?: "Failed"
}
