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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.browser.BrowserScreen
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.Export
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt
import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

private enum class Screen { HOME, BROWSER, SETTINGS }

private enum class SortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("Name"),
    SIZE("Size")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdmRoot(
    pendingUrl: MutableStateFlow<String?>,
    onShowCrash: () -> Unit = {},
    onPickFolder: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val app = PdmApp.instance

    val items by app.store.items.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()

    var screen by remember { mutableStateOf(Screen.HOME) }
    var showAdd by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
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
            screen = Screen.HOME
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

    BackHandler(enabled = screen != Screen.HOME) {
        screen = Screen.HOME
    }
    BackHandler(enabled = screen == Screen.HOME && searching) {
        searching = false
        query = ""
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            if (forward) {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(200)) { -it / 10 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(260)) { -it / 4 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(200)) { it / 10 } + fadeOut(tween(140)))
            }
        },
        label = "screens"
    ) { current ->
        when (current) {
            Screen.BROWSER -> BrowserScreen(
                adBlockEnabled = settings.adBlock,
                desktopMode = settings.desktopMode,
                defaultConnections = settings.connections,
                onExit = { screen = Screen.HOME },
                onEnqueue = { urls, connections ->
                    urls.forEach { app.engine.enqueue(it, null, connections) }
                    tabs = 0
                    screen = Screen.HOME
                },
                onOpenDownloads = { screen = Screen.HOME }
            )

            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                stats = LibraryStats(
                    totalBytes = completed.sumOf { if (it.total > 0) it.total else it.done },
                    completed = completed.size,
                    active = active.count { it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING },
                    cacheBytes = dirSize(File(context.cacheDir, "pdm"))
                ),
                folderLabel = if (settings.saveTree == null) {
                    if (settings.categorize) "Downloads/PDM/*" else "Downloads/PDM"
                } else "Selected folder",
                onEdit = { block -> app.settings.edit(block) },
                onPickFolder = onPickFolder,
                onExportDownloads = {
                    Export.writeAndShare(context, "pdm-downloads.json", Export.downloadsJson(context, items))
                },
                onExportSettings = {
                    Export.writeAndShare(context, "pdm-settings.json", app.settings.exportJson())
                },
                onResetSettings = { app.settings.reset() },
                onClearCache = { runCatching { File(context.cacheDir, "pdm").deleteRecursively() } },
                onClearCompleted = { app.store.clearFinished() },
                onShowCrash = onShowCrash,
                onBack = { screen = Screen.HOME }
            )

            Screen.HOME -> Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
                HomeHeader(
                    activeCount = active.size,
                    speed = items.sumOf { it.speed },
                    history = history,
                    searching = searching,
                    query = query,
                    onQuery = { query = it },
                    onSearchToggle = {
                        searching = !searching
                        if (!searching) query = ""
                    },
                    onSettings = { screen = Screen.SETTINGS },
                    onHelp = { showHelp = true }
                )

                SummaryStrip(
                    tab = tabs,
                    visible = visible,
                    sort = sort,
                    onSort = { sortOpen = !sortOpen },
                    sortOpen = sortOpen,
                    onPickSort = {
                        sort = it
                        sortOpen = false
                    }
                )

                clipboardLink?.let { link ->
                    if (!showAdd && screen == Screen.HOME) {
                        ClipboardBanner(
                            name = UrlKit.guessName(link),
                            onAdd = {
                                draft = link
                                showAdd = true
                                clipboardLink = null
                            },
                            onDismiss = { clipboardLink = null }
                        )
                    }
                }

                Box(Modifier.weight(1f)) {
                    if (visible.isEmpty()) {
                        EmptyState(
                            tab = tabs,
                            searching = query.isNotBlank(),
                            onAdd = { showAdd = true },
                            onBrowse = { screen = Screen.BROWSER }
                        )
                    } else {
                        LazyColumn(
                            state = rememberLazyListState(),
                            contentPadding = PaddingValues(bottom = Space.lg),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items = visible, key = { it.id }) { item ->
                                DownloadRow(
                                    item = item,
                                    compact = settings.compactRows,
                                    showSpeed = settings.showSpeed,
                                    onPause = { app.engine.pause(item.id) },
                                    onResume = {
                                        if (item.status == DStatus.FAILED) app.engine.retry(item.id)
                                        else app.engine.start(item.id)
                                    },
                                    onRetry = { app.engine.retry(item.id) },
                                    onDetails = { detailId = item.id },
                                    modifier = Modifier.animateItemPlacement(
                                        spring(dampingRatio = 0.85f, stiffness = 420f)
                                    )
                                )
                                if (item.status != DStatus.COMPLETED) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
                                }
                            }
                        }
                    }
                }

                BottomBar(
                    tabs = tabs,
                    activeCount = active.size,
                    completedCount = completed.size,
                    anyRunning = active.any {
                        it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING
                    },
                    onTabs = { tabs = it },
                    onPauseAll = {
                        if (active.any {
                                it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING
                            }
                        ) app.engine.pauseAll() else app.engine.resumeAll()
                    },
                    onAdd = { showAdd = true },
                    onBrowser = { screen = Screen.BROWSER }
                )
            }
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

    if (showHelp) HelpSheet(onDismiss = { showHelp = false })
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

/* ------------------------------------------------------------------ header */

@Composable
private fun HomeHeader(
    activeCount: Int,
    speed: Long,
    history: List<Float>,
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onSearchToggle: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit
) {
    Column(Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = Space.page),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "PDM",
                    style = MaterialTheme.typography.displayMedium,
                    color = Pdm.Text
                )
                Text(
                    text = if (activeCount == 0) "NO ACTIVE DOWNLOADS" else "$activeCount ACTIVE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                    color = Pdm.Faint
                )
            }

            SpeedSpark(
                samples = history.toList().ifEmpty { listOf(0f, 0f) },
                modifier = Modifier.size(46.dp, 20.dp),
                color = if (speed > 0L) Pdm.Text else Pdm.Faint
            )
            Spacer(Modifier.width(Space.sm))
            Text(
                text = Fmt.speed(speed),
                style = MaterialTheme.typography.titleSmall,
                color = if (speed > 0L) Pdm.Text else Pdm.Faint
            )

            Spacer(Modifier.width(Space.md))
            IconCircle(PdmIcons.Search, "Search", onSearchToggle, size = 34.dp, iconSize = 15.dp)
            Spacer(Modifier.width(Space.sm))
            IconCircle(PdmIcons.Help, "Help", onHelp, size = 34.dp, iconSize = 15.dp)
            Spacer(Modifier.width(Space.sm))
            IconCircle(PdmIcons.Gear, "Settings", onSettings, size = 34.dp, iconSize = 15.dp)
        }

        AnimatedVisibility(
            visible = searching,
            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page)
                    .padding(bottom = Space.md)
                    .height(38.dp)
                    .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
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
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = Pdm.Text),
                        cursorBrush = SolidColor(Pdm.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        Hairline()
    }
}

@Composable
private fun SummaryStrip(
    tab: Int,
    visible: List<com.picxy.download.manager.data.DownloadItem>,
    sort: SortMode,
    sortOpen: Boolean,
    onSort: () -> Unit,
    onPickSort: (SortMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(horizontal = Space.page),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (tab == 0) "QUEUE" else "FINISHED",
            style = MaterialTheme.typography.labelSmall,
            color = Pdm.Muted
        )
        Spacer(Modifier.width(Space.md))
        Text(
            text = buildString {
                append(visible.size)
                val bytes = visible.sumOf { if (it.total > 0) it.total else it.done }
                if (bytes > 0) append("  ·  ").append(Fmt.bytes(bytes))
            },
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint,
            modifier = Modifier.weight(1f)
        )
        Box {
            Row(
                modifier = Modifier
                    .clickable(onClick = onSort)
                    .padding(Space.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Sort, null, Modifier.size(12.dp), tint = Pdm.Faint)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = sort.label,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = Pdm.Faint
                )
            }
            DropdownMenu(
                expanded = sortOpen,
                onDismissRequest = { },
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
                        onClick = { onPickSort(mode) }
                    )
                }
            }
        }
    }
    Hairline()
}

@Composable
private fun ClipboardBanner(name: String, onAdd: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.Surface)
            .padding(horizontal = Space.page, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(PdmIcons.Clipboard, null, Modifier.size(14.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Link in clipboard",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = Pdm.Faint
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelLarge,
            color = Pdm.White,
            modifier = Modifier.clickable(onClick = onAdd).padding(Space.sm)
        )
        Text(
            text = "Dismiss",
            style = MaterialTheme.typography.labelMedium,
            color = Pdm.Faint,
            modifier = Modifier.clickable(onClick = onDismiss).padding(Space.sm)
        )
    }
    Hairline()
}

/* ------------------------------------------------------------------ bottom bar */

@Composable
private fun BottomBar(
    tabs: Int,
    activeCount: Int,
    completedCount: Int,
    anyRunning: Boolean,
    onTabs: (Int) -> Unit,
    onPauseAll: () -> Unit,
    onAdd: () -> Unit,
    onBrowser: () -> Unit
) {
    Column {
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Pdm.Surface)
                .navigationBarsPadding()
                .padding(horizontal = Space.md, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BarItem(
                icon = if (anyRunning) PdmIcons.Pause else PdmIcons.Play,
                label = if (anyRunning) "Pause" else "Resume",
                onClick = onPauseAll
            )
            BarItem(
                icon = PdmIcons.Stack,
                label = "Queue",
                badge = activeCount,
                selected = tabs == 0,
                onClick = { onTabs(0) }
            )

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(Pdm.White, CircleShape)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(PdmIcons.Add, "New download", Modifier.size(22.dp), tint = Pdm.OnWhite)
            }

            BarItem(
                icon = PdmIcons.Check,
                label = "Finished",
                badge = completedCount,
                selected = tabs == 1,
                onClick = { onTabs(1) }
            )
            BarItem(
                icon = PdmIcons.Link,
                label = "Browser",
                onClick = onBrowser
            )
        }
    }
}

@Composable
private fun BarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    badge: Int = 0,
    selected: Boolean = false
) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (selected) Pdm.Text else Pdm.Faint
            )
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .background(if (selected) Pdm.White else Pdm.SurfaceAlt, CircleShape)
                        .border(1.dp, if (selected) Pdm.White else Pdm.Hair, CircleShape)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (badge > 99) "99" else badge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.sp),
                        color = if (selected) Pdm.OnWhite else Pdm.Muted
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.2.sp),
            color = if (selected) Pdm.Text else Pdm.Faint
        )
    }
}

/* ------------------------------------------------------------------ empty */

@Composable
private fun EmptyState(tab: Int, searching: Boolean, onAdd: () -> Unit, onBrowse: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Space.page),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = when {
                searching -> PdmIcons.Search
                tab == 0 -> PdmIcons.Stack
                else -> PdmIcons.Check
            },
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = Pdm.Faint
        )
        Spacer(Modifier.height(Space.lg))
        Text(
            text = when {
                searching -> "No matches"
                tab == 0 -> "Nothing in the queue"
                else -> "Nothing finished yet"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = Pdm.Text
        )
        Spacer(Modifier.height(Space.sm))
        Text(
            text = when {
                searching -> "Try a different name or URL."
                tab == 0 -> "Paste a link, or browse the web inside PDM and send links to the queue."
                else -> "Finished files are saved to Downloads/PDM."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Pdm.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(280.dp)
        )
        Spacer(Modifier.height(Space.xl))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            if (!searching) {
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .background(Pdm.White, RoundedCornerShape(Radius.sm))
                        .clickable { onAdd() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Add, null, Modifier.size(15.dp), tint = Pdm.OnWhite)
                    Spacer(Modifier.width(Space.sm))
                    Text("Add link", style = MaterialTheme.typography.labelLarge, color = Pdm.OnWhite)
                }
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                        .clickable { onBrowse() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Link, null, Modifier.size(15.dp), tint = Pdm.Text)
                    Spacer(Modifier.width(Space.sm))
                    Text("Open browser", style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
                }
            }
        }
    }
}
