package com.picxy.download.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.Fmt
import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

private enum class SortMode(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME("Name"),
    SIZE("Largest first")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdmRoot(pendingUrl: MutableStateFlow<String?>, onShowCrash: () -> Unit = {}) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val app = PdmApp.instance

    val items by app.store.items.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var tabs by remember { mutableIntStateOf(0) }
    var sort by remember { mutableStateOf(SortMode.NEWEST) }
    var sortOpen by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var clipboardLink by remember { mutableStateOf<String?>(null) }

    val pending by pendingUrl.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        val incoming = pending
        if (incoming != null) {
            draft = incoming
            showAdd = true
            pendingUrl.value = null
        }
    }

    LaunchedEffect(settings.clipboardWatch) {
        if (!settings.clipboardWatch) {
            clipboardLink = null
            return@LaunchedEffect
        }
        val text = runCatching { clipboard.getText()?.text }.getOrNull()
        val link = text?.let { Regex("https?://\\S+").find(it)?.value }
        val known = link != null && app.store.items.value.any { it.url == link }
        clipboardLink = if (link != null && !known) link else null
    }

    val active = items.filter { it.status != DStatus.COMPLETED }
    val completed = items.filter { it.status == DStatus.COMPLETED }
    val base = if (tabs == 0) active else completed

    val visible = base
        .filter { query.isBlank() || it.name.contains(query, true) || it.url.contains(query, true) }
        .let { list ->
            when (sort) {
                SortMode.NEWEST -> list.sortedByDescending { it.created }
                SortMode.OLDEST -> list.sortedBy { it.created }
                SortMode.NAME -> list.sortedBy { it.name.lowercase() }
                SortMode.SIZE -> list.sortedByDescending { it.total }
            }
        }

    val history = remember { mutableStateListOf<Float>() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420)
            history.add(app.store.items.value.sumOf { it.speed }.toFloat())
            while (history.size > 26) history.removeAt(0)
        }
    }

    BackHandler(enabled = showSettings || searching) {
        if (searching) {
            searching = false
            query = ""
        } else {
            showSettings = false
        }
    }

    Box(Modifier.fillMaxSize().background(Pdm.Ink)) {
        AnimatedContent(
            targetState = showSettings,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { -it / 8 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(280)) { -it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { it / 8 } + fadeOut(tween(160)))
                }
            },
            label = "screens"
        ) { settingsOpen ->
            if (settingsOpen) {
                SettingsScreen(
                    settings = settings,
                    stats = LibraryStats(
                        totalBytes = completed.sumOf { if (it.total > 0) it.total else it.done },
                        completed = completed.size,
                        active = active.count { it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING }
                    ),
                    onEdit = { block -> app.settings.edit(block) },
                    onClearCompleted = { app.store.clearFinished() },
                    onShowCrash = {
                        showSettings = false
                        onShowCrash()
                    },
                    onBack = { showSettings = false }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "PDM",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                                    color = Pdm.Text
                                )
                                Text(
                                    text = "DOWNLOAD MANAGER",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp),
                                    color = Pdm.Faint
                                )
                            }
                            SpeedMeter(history, items.sumOf { it.speed })
                            Spacer(Modifier.width(8.dp))
                            IconCircle(
                                icon = PdmIcons.Search,
                                contentDescription = "Search",
                                onClick = {
                                    searching = !searching
                                    if (!searching) query = ""
                                },
                                size = 40.dp,
                                iconSize = 17.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            IconCircle(
                                icon = PdmIcons.Tune,
                                contentDescription = "Settings",
                                onClick = { showSettings = true },
                                size = 40.dp,
                                iconSize = 17.dp
                            )
                        }

                        AnimatedVisibility(
                            visible = searching,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                        ) {
                            SearchField(
                                query = query,
                                onChange = { query = it },
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SegmentedTabs(
                                labels = listOf("Active", "Completed"),
                                counts = listOf(active.size, completed.size),
                                selected = tabs,
                                onSelect = { tabs = it },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box {
                                IconCircle(
                                    icon = PdmIcons.Sort,
                                    contentDescription = "Sort",
                                    onClick = { sortOpen = true },
                                    size = 40.dp,
                                    iconSize = 16.dp
                                )
                                DropdownMenu(
                                    expanded = sortOpen,
                                    onDismissRequest = { sortOpen = false },
                                    modifier = Modifier.background(Pdm.SurfaceAlt)
                                ) {
                                    SortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (mode == sort) Pdm.Text else Pdm.Muted
                                                )
                                            },
                                            onClick = {
                                                sort = mode
                                                sortOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (visible.isNotEmpty() && tabs == 0 && active.any { it.status == DStatus.QUEUED } &&
                            active.count { it.status == DStatus.DOWNLOADING } >= settings.maxConcurrent
                        ) {
                            Spacer(Modifier.height(10.dp))
                            QueueHint(settings.maxConcurrent)
                        }

                        Spacer(Modifier.height(14.dp))
                    }

                    clipboardLink?.let { link ->
                        if (!showAdd) {
                            Column(Modifier.padding(horizontal = 20.dp)) {
                                ClipboardHint(
                                    name = UrlKit.guessName(link),
                                    onAdd = {
                                        draft = link
                                        showAdd = true
                                        clipboardLink = null
                                    },
                                    onDismiss = { clipboardLink = null }
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }

                    Box(Modifier.weight(1f)) {
                        if (visible.isEmpty()) {
                            EmptyState(
                                tab = tabs,
                                searching = query.isNotBlank(),
                                onAdd = { showAdd = true }
                            )
                        } else {
                            LazyColumn(
                                state = rememberLazyListState(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 2.dp,
                                    bottom = 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items = visible, key = { it.id }) { item ->
                                    DownloadCard(
                                        item = item,
                                        onPause = { app.engine.pause(item.id) },
                                        onResume = { app.engine.start(item.id) },
                                        onCancel = { app.engine.remove(item.id) },
                                        onRetry = { app.engine.retry(item.id) },
                                        onDelete = { app.store.delete(item.id) },
                                        onOpen = { FileActions.open(context, item) },
                                        onShare = { FileActions.share(context, item) },
                                        onDetails = { detailId = item.id },
                                        modifier = Modifier.animateItemPlacement(
                                            spring(dampingRatio = 0.8f, stiffness = 380f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!showSettings) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 22.dp)
                    .size(58.dp)
                    .shadow(18.dp, CircleShape, clip = false)
                    .background(Pdm.White, CircleShape)
                    .clickable { showAdd = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PdmIcons.Add,
                    contentDescription = "New download",
                    modifier = Modifier.size(24.dp),
                    tint = Pdm.OnWhite
                )
            }
        }

        val detail = detailId?.let { id -> items.firstOrNull { it.id == id } }
        if (detail != null) {
            DownloadDetailSheet(
                item = detail,
                onDismiss = { detailId = null },
                onOpen = { FileActions.open(context, detail) },
                onShare = { FileActions.share(context, detail) },
                onRetry = { app.engine.retry(detail.id); detailId = null },
                onPause = { app.engine.pause(detail.id) },
                onResume = { app.engine.start(detail.id); detailId = null },
                onDelete = { app.engine.remove(detail.id); detailId = null }
            )
        }

        if (showAdd) {
            AddDownloadSheet(
                initialUrl = draft,
                defaultConnections = settings.connections,
                onDismiss = {
                    showAdd = false
                    draft = ""
                },
                onStart = { links, connections ->
                    links.forEach { app.engine.enqueue(it, null, connections) }
                    showAdd = false
                    draft = ""
                    clipboardLink = null
                    tabs = 0
                }
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Pdm.Surface, RoundedCornerShape(14.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(PdmIcons.Search, null, Modifier.size(15.dp), tint = Pdm.Faint)
        Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    "Search downloads",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Pdm.Faint
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = Pdm.Text
                ),
                cursorBrush = SolidColor(Pdm.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QueueHint(limit: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiveDot(active = true, size = 6.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Queue is waiting — running $limit at a time",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Muted
        )
    }
}

@Composable
private fun ClipboardHint(name: String, onAdd: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.White, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(PdmIcons.Clipboard, null, Modifier.size(15.dp), tint = Pdm.OnWhite)
        Spacer(Modifier.width(10.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.OnWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelLarge,
            color = Pdm.OnWhite,
            modifier = Modifier
                .clickable(onClick = onAdd)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
        Text(
            text = "✕",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.OnWhite.copy(alpha = 0.6f),
            modifier = Modifier
                .clickable(onClick = onDismiss)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SpeedMeter(history: List<Float>, speed: Long) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .background(Pdm.Surface, RoundedCornerShape(12.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpeedSpark(
            samples = history.toList(),
            modifier = Modifier.size(38.dp, 18.dp),
            color = if (speed > 0L) Pdm.White else Pdm.Faint
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = Fmt.speed(speed),
                style = MaterialTheme.typography.titleSmall,
                color = if (speed > 0L) Pdm.Text else Pdm.Faint
            )
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, letterSpacing = 1.4.sp),
                color = Pdm.Faint
            )
        }
    }
}

@Composable
private fun EmptyState(tab: Int, searching: Boolean, onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Halo(Modifier.size(230.dp), alpha = 0.05f)
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .background(Pdm.Surface, RoundedCornerShape(26.dp))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        searching -> PdmIcons.Search
                        tab == 0 -> PdmIcons.Download
                        else -> PdmIcons.Check
                    },
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = Pdm.Muted
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = when {
                searching -> "No matches"
                tab == 0 -> "No active downloads"
                else -> "Nothing here yet"
            },
            style = MaterialTheme.typography.titleLarge,
            color = Pdm.Text
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                searching -> "Nothing in this tab matches that search."
                tab == 0 -> "Paste a link and PDM will pull it down over up to 16 parallel connections."
                else -> "Finished files land in Downloads/PDM and stay listed here."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Pdm.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(268.dp)
        )
        if (!searching) {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .height(46.dp)
                    .background(Pdm.White, RoundedCornerShape(14.dp))
                    .clickable { onAdd() }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Add, null, Modifier.size(16.dp), tint = Pdm.OnWhite)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "New download",
                    style = MaterialTheme.typography.labelLarge,
                    color = Pdm.OnWhite
                )
            }
        }
    }
}
