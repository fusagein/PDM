package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt
import java.util.Calendar

@Composable
fun HomeTab(
    items: List<DownloadItem>,
    completed: List<DownloadItem>,
    history: List<Float>,
    clipboardName: String?,
    showClipboard: Boolean,
    onAddClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    onAdd: () -> Unit,
    onBrowse: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit
) {
    val active = items.filter { it.status != DStatus.COMPLETED }
    val running = active.filter {
        it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING
    }
    val speed = items.sumOf { it.speed }
    val savedBytes = completed.sumOf { if (it.total > 0) it.total else it.done }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = Space.page,
                end = Space.page,
                top = Space.xs,
                bottom = Space.xxl
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(greeting(), style = MaterialTheme.typography.displayLarge, color = Pdm.Text)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = buildString {
                                append(if (active.isEmpty()) "Nothing running" else "${active.size} active")
                                if (speed > 0) append("  ·  ").append(Fmt.speed(speed))
                                append("  ·  ").append(Fmt.bytes(savedBytes)).append(" saved")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Pdm.Muted
                        )
                    }
                    IconCircle(PdmIcons.Help, "Help", onHelp, size = 34.dp, iconSize = 16.dp, bordered = false)
                    IconCircle(PdmIcons.Gear, "Open settings", onSettings, size = 34.dp, iconSize = 16.dp, bordered = false)
                }
                Spacer(Modifier.height(Space.lg))
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(Pdm.Surface, RoundedCornerShape(Radius.md))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
                        .clickable(onClick = onAdd)
                        .padding(horizontal = Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Link, null, Modifier.size(14.dp), tint = Pdm.Faint)
                    Spacer(Modifier.width(Space.sm))
                    Text(
                        text = "Paste or type a link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Pdm.Faint,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .background(Pdm.White, RoundedCornerShape(Radius.sm))
                            .clickable(onClick = onAdd)
                            .padding(horizontal = Space.md, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(PdmIcons.Add, null, Modifier.size(12.dp), tint = Pdm.OnWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium, color = Pdm.OnWhite)
                    }
                }
                Spacer(Modifier.height(Space.md))
            }

            item {
                ThroughputChart(
                    samples = history,
                    label = "Throughput",
                    value = Fmt.speed(speed),
                    delta = if (speed > 0) "transferring now" else "idle",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Space.md))
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    StatCard(
                        label = "Active",
                        value = running.size.toString(),
                        unit = "files",
                        note = "${active.count { it.status == DStatus.HELD }} queued",
                        icon = PdmIcons.Download,
                        modifier = Modifier.width(140.dp)
                    )
                    StatCard(
                        label = "Downloaded",
                        value = Fmt.bytes(savedBytes).substringBefore(' '),
                        unit = Fmt.bytes(savedBytes).substringAfter(' ', ""),
                        note = "${completed.size} files",
                        icon = PdmIcons.Database,
                        modifier = Modifier.width(140.dp)
                    )
                    StatCard(
                        label = "Storage",
                        value = "Downloads/PDM",
                        note = "destination",
                        icon = PdmIcons.Folder,
                        modifier = Modifier.width(160.dp)
                    )
                }
                Spacer(Modifier.height(Space.xl))
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Active tasks")
                    Spacer(Modifier.width(Space.sm))
                    Text(active.size.toString(), style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = Pdm.Muted,
                        modifier = Modifier.clickable(onClick = onOpenDownloads)
                    )
                }
                Spacer(Modifier.height(Space.sm))
            }

            if (active.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = PdmIcons.Stack,
                        title = "Nothing in the queue",
                        body = "Paste a link, or browse inside PDM.",
                        primaryLabel = "Add a link",
                        onPrimary = onAdd,
                        secondaryLabel = "Browse",
                        onSecondary = onBrowse
                    )
                }
            } else {
                items(count = active.take(3).size) { index ->
                    val item = active[index]
                    DownloadRow(
                        item = item,
                        onPause = {},
                        onResume = {},
                        onRetry = {},
                        onDetails = { onOpenDownloads() },
                        showSpeed = true
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
                }
            }

            item {
                Spacer(Modifier.height(Space.xl))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Recent")
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Files",
                        style = MaterialTheme.typography.labelMedium,
                        color = Pdm.Muted,
                        modifier = Modifier.clickable(onClick = onOpenDownloads)
                    )
                }
                Spacer(Modifier.height(Space.sm))
            }

            items(count = completed.take(3).size) { index ->
                val item = completed[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDownloads() }
                        .padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.CircleCheck, null, Modifier.size(16.dp), tint = Pdm.Faint)
                    Spacer(Modifier.width(Space.md))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Pdm.Text,
                            maxLines = 1
                        )
                        Text(
                            text = "${Fmt.bytes(item.total)}  ·  ${Fmt.timeAgo(item.finishedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
            }
        }

        if (showClipboard && clipboardName != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(Space.md)
                    .fillMaxWidth()
                    .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.md))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
                    .padding(start = Space.lg, end = Space.sm, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Clipboard, null, Modifier.size(14.dp), tint = Pdm.Muted)
                Spacer(Modifier.width(Space.md))
                Text(
                    text = "PDM pasted from your clipboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Text,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelLarge,
                    color = Pdm.White,
                    modifier = Modifier
                        .clickable(onClick = onAddClipboard)
                        .padding(horizontal = Space.sm, vertical = Space.xs)
                )
                IconCircle(
                    PdmIcons.Close,
                    "Dismiss",
                    onDismissClipboard,
                    size = 28.dp,
                    iconSize = 12.dp,
                    bordered = false
                )
            }
        }
    }
}

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning."
        hour < 18 -> "Good afternoon."
        else -> "Good evening."
    }
}
