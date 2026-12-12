package com.picxy.download.manager.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt

private enum class DFilter(val label: String) {
    ALL("All"),
    DOWNLOADING("Downloading"),
    QUEUED("Queued"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    SCHEDULED("Scheduled")
}

private enum class DSort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("Name"),
    SIZE("Size")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadsTab(
    items: List<DownloadItem>,
    onAdd: () -> Unit,
    onDetails: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
    onShare: (String) -> Unit,
    onBulkResume: (List<String>) -> Unit,
    onBulkPause: (List<String>) -> Unit,
    onBulkRemove: (List<String>) -> Unit
) {
    var filter by remember { mutableStateOf(DFilter.ALL) }
    var sort by remember { mutableStateOf(DSort.NEWEST) }
    var sortOpen by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    fun matches(item: DownloadItem, f: DFilter): Boolean = when (f) {
        DFilter.ALL -> true
        DFilter.DOWNLOADING -> item.status == DStatus.DOWNLOADING || item.status == DStatus.CONNECTING
        DFilter.QUEUED -> item.status == DStatus.HELD || item.status == DStatus.QUEUED
        DFilter.PAUSED -> item.status == DStatus.PAUSED
        DFilter.COMPLETED -> item.status == DStatus.COMPLETED
        DFilter.FAILED -> item.status == DStatus.FAILED
        DFilter.SCHEDULED -> item.error?.contains("scheduled", true) == true
    }

    val visible = items
        .filter { matches(it, filter) }
        .filter { query.isBlank() || it.name.contains(query, true) || it.url.contains(query, true) }
        .let { list ->
            when (sort) {
                DSort.NEWEST -> list.sortedByDescending { it.created }
                DSort.OLDEST -> list.sortedBy { it.created }
                DSort.NAME -> list.sortedBy { it.name.lowercase() }
                DSort.SIZE -> list.sortedByDescending { it.total }
            }
        }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Downloads",
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 21.sp),
                        color = Pdm.Text
                    )
                    Text(
                        text = "${items.size} items · ${visible.size} shown",
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Faint
                    )
                }
                IconCircle(
                    PdmIcons.Search, "Search",
                    { searching = !searching; if (!searching) query = "" },
                    size = 34.dp, iconSize = 16.dp, bordered = false
                )
                IconCircle(
                    icon = if (grid) PdmIcons.List else PdmIcons.Grid,
                    contentDescription = if (grid) "List view" else "Grid view",
                    onClick = { grid = !grid },
                    size = 34.dp, iconSize = 16.dp, bordered = false
                )
                Box {
                    IconCircle(
                        PdmIcons.Sort, "Sort", { sortOpen = true },
                        size = 34.dp, iconSize = 16.dp, bordered = false
                    )
                    DropdownMenu(
                        expanded = sortOpen,
                        onDismissRequest = { },
                        modifier = Modifier.background(Pdm.SurfaceAlt)
                    ) {
                        DSort.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (mode == sort) Pdm.Text else Pdm.Muted
                                    )
                                },
                                onClick = { sort = mode; sortOpen = false }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = searching,
                enter = expandVertically(tween(160)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(110))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.page)
                        .padding(bottom = Space.md)
                        .height(38.dp)
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.sm))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                        .padding(horizontal = Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Search, null, Modifier.size(13.dp), tint = Pdm.Faint)
                    Spacer(Modifier.width(Space.sm))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search name or URL", style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = Pdm.Text),
                            cursorBrush = SolidColor(Pdm.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Space.page),
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                DFilter.entries.forEach { entry ->
                    ChoiceChip(
                        label = entry.label,
                        selected = entry == filter,
                        onClick = { filter = entry }
                    )
                }
            }

            if (selected.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.md)
                        .background(Pdm.SurfaceAlt)
                        .padding(horizontal = Space.md, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconCircle(
                        PdmIcons.Close, "Clear selection",
                        { selected.clear() },
                        size = 30.dp, iconSize = 13.dp, bordered = false
                    )
                    Spacer(Modifier.width(Space.md))
                    Text(
                        text = "${selected.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = Pdm.Text,
                        modifier = Modifier.weight(1f)
                    )
                    IconCircle(PdmIcons.Play, "Resume", { onBulkResume(selected.toList()); selected.clear() }, size = 30.dp, iconSize = 13.dp, bordered = false)
                    IconCircle(PdmIcons.Pause, "Pause", { onBulkPause(selected.toList()); selected.clear() }, size = 30.dp, iconSize = 13.dp, bordered = false)
                    IconCircle(PdmIcons.Trash, "Remove", { onBulkRemove(selected.toList()); selected.clear() }, size = 30.dp, iconSize = 13.dp, bordered = false)
                }
            }

            Spacer(Modifier.height(Space.sm))

            if (visible.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(top = Space.xl)) {
                    EmptyStateCard(
                        icon = PdmIcons.Stack,
                        title = if (query.isNotBlank()) "No matches" else "Nothing here",
                        body = if (query.isNotBlank()) "Try a different name or URL."
                        else "Downloads you add appear here.",
                        primaryLabel = "Add a link",
                        onPrimary = onAdd
                    )
                }
            } else if (grid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = Space.page, end = Space.page, top = 4.dp, bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    verticalArrangement = Arrangement.spacedBy(Space.sm),
                    modifier = Modifier.fillMaxSize()
                ) {
                    gridItems(items = visible, key = { it.id }) { item ->
                        GravityCard(
                            item = item,
                            selected = item.id in selected,
                            onClick = { if (selected.isEmpty()) onDetails(item.id) else selected.toggle(item.id) },
                            onLongClick = { selected.toggle(item.id) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = visible, key = { it.id }) { item ->
                        SelectableRow(
                            item = item,
                            selectionMode = selected.isNotEmpty(),
                            checked = item.id in selected,
                            onClick = { if (selected.isEmpty()) onDetails(item.id) else selected.toggle(item.id) },
                            onLongClick = { selected.toggle(item.id) },
                            onPause = { onPause(item.id) },
                            onResume = { onResume(item.id) },
                            onRetry = { onRetry(item.id) }
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Space.page)
                .size(52.dp)
                .background(Pdm.White, CircleShape)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(PdmIcons.Add, "New download", Modifier.size(22.dp), tint = Pdm.OnWhite)
        }
    }
}

private fun MutableList<String>.toggle(id: String) {
    if (contains(id)) remove(id) else add(id)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectableRow(
    item: DownloadItem,
    selectionMode: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (checked) Pdm.Surface else Pdm.Ink)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = Space.page, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
                    .background(if (checked) Pdm.White else Color.Transparent, RoundedCornerShape(5.dp))
                    .border(1.dp, if (checked) Pdm.White else Pdm.Hair, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(PdmIcons.Check, null, Modifier.size(11.dp), tint = Pdm.OnWhite)
                }
            }
            Spacer(Modifier.width(Space.md))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleLarge,
                color = Pdm.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle(item),
                style = MaterialTheme.typography.bodySmall,
                color = if (item.status == DStatus.FAILED) Pdm.Danger else Pdm.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.status != DStatus.COMPLETED) {
                Spacer(Modifier.height(9.dp))
                PdmProgress(
                    value = item.progress,
                    active = item.status == DStatus.DOWNLOADING || item.status == DStatus.CONNECTING,
                    failed = item.status == DStatus.FAILED,
                    height = 2.dp
                )
            }
        }
        if (!selectionMode) {
            Spacer(Modifier.width(Space.md))
            when (item.status) {
                DStatus.DOWNLOADING, DStatus.CONNECTING -> RowActionButton(PdmIcons.Pause, "Pause", onPause)
                DStatus.PAUSED, DStatus.QUEUED, DStatus.HELD -> RowActionButton(PdmIcons.Play, "Resume", onResume)
                DStatus.FAILED -> RowActionButton(PdmIcons.Refresh, "Retry", onRetry)
                else -> Icon(PdmIcons.CircleCheck, null, Modifier.size(16.dp), tint = Pdm.Faint)
            }
        }
    }
}

@Composable
private fun RowActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .background(Pdm.SurfaceAlt, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, Modifier.size(12.dp), tint = Pdm.Text)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GravityCard(
    item: DownloadItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) Pdm.SurfaceAlt else Pdm.Surface, RoundedCornerShape(Radius.md))
            .border(1.dp, if (selected) Pdm.Text else Pdm.Hair, RoundedCornerShape(Radius.md))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (item.status == DStatus.COMPLETED) PdmIcons.CircleCheck else PdmIcons.Download,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (item.status == DStatus.FAILED) Pdm.Danger else Pdm.Muted
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (item.total > 0) Fmt.percent(item.progress) else "—",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                color = Pdm.Faint
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${Fmt.bytes(item.total)}  ·  ${item.ext.ifBlank { "file" }}",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        PdmProgress(
            value = item.progress,
            active = item.status == DStatus.DOWNLOADING,
            failed = item.status == DStatus.FAILED,
            height = 2.dp
        )
    }
}

private fun subtitle(item: DownloadItem): String = when (item.status) {
    DStatus.DOWNLOADING -> "${Fmt.bytes(item.done)} of ${Fmt.bytes(item.total)}  ·  " +
        "${Fmt.speed(item.speed)}  ·  ${Fmt.percent(item.progress)}"

    DStatus.CONNECTING -> "Connecting to ${item.host}"
    DStatus.HELD -> "${item.host}  ·  queued, not started"
    DStatus.QUEUED -> "${item.host}  ·  waiting for a slot"
    DStatus.PAUSED -> "${Fmt.bytes(item.done)} of ${Fmt.bytes(item.total)}  ·  paused"
    DStatus.COMPLETED -> "${Fmt.bytes(item.total)}  ·  ${Fmt.timeAgo(item.finishedAt)}  ·  Downloads/PDM"
    DStatus.FAILED -> item.error ?: "Failed"
}
