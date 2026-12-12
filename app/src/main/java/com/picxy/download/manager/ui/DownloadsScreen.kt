package com.picxy.download.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picxy.download.manager.BuildConfig
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.browser.BrowserScreen
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.Export
import com.picxy.download.manager.engine.FileSaver
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt
import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.util.Calendar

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
    var drawerOpen by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var tabs by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf<String?>(null) }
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
        .filter { category == null || FileSaver.categoryOf(it.mime, it.name) == category }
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

    BackHandler(enabled = drawerOpen) { drawerOpen = false }
    BackHandler(enabled = !drawerOpen && screen != Screen.HOME) { screen = Screen.HOME }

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
                onEnqueue = { urls, connections, startNow ->
                    urls.forEach { app.engine.enqueue(it, null, connections, startNow) }
                    tabs = 0
                    category = null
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

            Screen.HOME -> Box(Modifier.fillMaxSize().background(Pdm.Ink)) {
                Column(Modifier.fillMaxSize()) {
                    HomeBar(
                        liveCount = active.size,
                        onMenu = { drawerOpen = true },
                        onSearch = {
                            searching = !searching
                            if (!searching) query = ""
                        },
                        onAdd = { showAdd = true },
                        sortOpen = sortOpen,
                        sort = sort,
                        onFilter = { sortOpen = !sortOpen },
                        onPickSort = {
                            sort = it
                            sortOpen = false
                        }
                    )

                    if (searching) {
                        SearchInline(query) { query = it }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = Space.page,
                            end = Space.page,
                            top = Space.md,
                            bottom = Space.xxl
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = greeting(),
                                style = MaterialTheme.typography.displayLarge,
                                color = Pdm.Text
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append(if (active.isEmpty()) "Nothing running" else "${active.size} active")
                                    val speed = items.sumOf { it.speed }
                                    if (speed > 0) append("  ·  ").append(Fmt.speed(speed))
                                    append("  ·  ").append(Fmt.bytes(completed.sumOf { if (it.total > 0) it.total else it.done }))
                                    append(" downloaded")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Pdm.Muted
                            )
                            Spacer(Modifier.height(Space.xl))
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(Space.md)
                            ) {
                                StatCard(
                                    label = "Active",
                                    value = active.count {
                                        it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING
                                    }.toString(),
                                    unit = "files",
                                    note = "${active.count { it.status == DStatus.HELD }} queued",
                                    icon = PdmIcons.Download,
                                    modifier = Modifier.width(150.dp)
                                )
                                StatCard(
                                    label = "Throughput",
                                    value = Fmt.speed(items.sumOf { it.speed }).substringBefore(' '),
                                    unit = Fmt.speed(items.sumOf { it.speed }).substringAfter(' ', ""),
                                    note = "live",
                                    icon = PdmIcons.Bolt,
                                    modifier = Modifier.width(150.dp)
                                )
                                StatCard(
                                    label = "Completed",
                                    value = completed.size.toString(),
                                    unit = "files",
                                    note = "saved to disk",
                                    icon = PdmIcons.CircleCheck,
                                    modifier = Modifier.width(150.dp)
                                )
                            }
                            Spacer(Modifier.height(Space.md))
                        }

                        item {
                            ThroughputChart(
                                samples = history.toList(),
                                label = "Transfer rate",
                                value = Fmt.speed(items.sumOf { it.speed }),
                                delta = if (items.sumOf { it.speed } > 0) "transferring now" else "idle",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(Space.xl))
                        }

                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionLabel(if (tabs == 0) "Queue" else "Finished")
                                Spacer(Modifier.width(Space.sm))
                                Text(
                                    text = visible.size.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Pdm.Faint
                                )
                                Spacer(Modifier.weight(1f))
                                if (category != null) {
                                    Row(
                                        modifier = Modifier
                                            .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.sm))
                                            .clickable { category = null }
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = category!!,
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.3.sp),
                                            color = Pdm.Text
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(PdmIcons.Close, null, Modifier.size(10.dp), tint = Pdm.Faint)
                                    }
                                }
                            }
                            Spacer(Modifier.height(Space.sm))
                        }

                        if (visible.isEmpty()) {
                            item {
                                EmptyCard(
                                    tab = tabs,
                                    searching = query.isNotBlank(),
                                    onAdd = { showAdd = true },
                                    onBrowse = { screen = Screen.BROWSER }
                                )
                            }
                        } else {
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
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
                            }
                        }
                    }
                }

                clipboardLink?.let { link ->
                    if (!showAdd) {
                        Box(Modifier.align(Alignment.BottomCenter)) {
                            ClipboardSnackbar(
                                onAdd = {
                                    draft = link
                                    showAdd = true
                                    clipboardLink = null
                                },
                                onDismiss = { clipboardLink = null }
                            )
                        }
                    }
                }

                SidebarOverlay(
                    visible = drawerOpen,
                    activeCount = active.size,
                    completedCount = completed.size,
                    speed = items.sumOf { it.speed },
                    onDismiss = { drawerOpen = false },
                    onQueue = {
                        tabs = 0
                        category = null
                        drawerOpen = false
                    },
                    onFinished = {
                        tabs = 1
                        category = null
                        drawerOpen = false
                    },
                    onBrowser = {
                        screen = Screen.BROWSER
                        drawerOpen = false
                    },
                    onSettings = {
                        screen = Screen.SETTINGS
                        drawerOpen = false
                    },
                    onHelp = {
                        showHelp = true
                        drawerOpen = false
                    },
                    onSearch = {
                        searching = true
                        drawerOpen = false
                    },
                    onCategory = { name ->
                        tabs = 1
                        category = name
                        drawerOpen = false
                    },
                    onPauseAll = {
                        app.engine.pauseAll()
                        drawerOpen = false
                    }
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
            onStart = { links, connections, startNow ->
                links.forEach { app.engine.enqueue(it, null, connections, startNow) }
                showAdd = false
                draft = ""
                clipboardLink = null
                tabs = 0
                category = null
            }
        )
    }

    if (showHelp) HelpSheet(onDismiss = { showHelp = false })
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning."
        hour < 18 -> "Good afternoon."
        else -> "Good evening."
    }
}

/* ------------------------------------------------------------------ header */

@Composable
private fun HomeBar(
    liveCount: Int,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    sortOpen: Boolean,
    sort: SortMode,
    onFilter: () -> Unit,
    onPickSort: (SortMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
            .padding(horizontal = Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(
            icon = PdmIcons.Menu,
            contentDescription = "Menu",
            onClick = onMenu,
            size = 38.dp,
            iconSize = 19.dp,
            bordered = false
        )
        Spacer(Modifier.width(Space.sm))
        Icon(PdmIcons.Grid, null, Modifier.size(14.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.sm))
        Text(
            text = "Downloads",
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text
        )
        Spacer(Modifier.width(Space.md))
        Text(
            text = if (liveCount == 0) "idle" else "$liveCount live",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint
        )

        Spacer(Modifier.weight(1f))

        Box {
            IconCircle(
                icon = PdmIcons.Filter,
                contentDescription = "Filter",
                onClick = onFilter,
                size = 34.dp,
                iconSize = 16.dp,
                bordered = false
            )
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
        IconCircle(
            icon = PdmIcons.Search,
            contentDescription = "Search",
            onClick = onSearch,
            size = 34.dp,
            iconSize = 16.dp,
            bordered = false
        )
        IconCircle(
            icon = PdmIcons.Add,
            contentDescription = "New download",
            onClick = onAdd,
            size = 34.dp,
            iconSize = 16.dp,
            bordered = false
        )
    }
}

@Composable
private fun SearchInline(query: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.page)
            .padding(bottom = Space.md)
            .height(40.dp)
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
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = Pdm.Text),
                cursorBrush = SolidColor(Pdm.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/* ------------------------------------------------------------------ sidebar */

@Composable
private fun SidebarOverlay(
    visible: Boolean,
    activeCount: Int,
    completedCount: Int,
    speed: Long,
    onDismiss: () -> Unit,
    onQueue: () -> Unit,
    onFinished: () -> Unit,
    onBrowser: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit,
    onSearch: () -> Unit,
    onCategory: (String) -> Unit,
    onPauseAll: () -> Unit
) {
    if (!visible) return
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
        )
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(240)) { -it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(200)) { -it } + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .width(292.dp)
                    .fillMaxHeight()
                    .background(Pdm.Surface)
                    .border(1.dp, Pdm.Hair)
                    .padding(horizontal = Space.md)
            ) {
                Spacer(Modifier.statusBarsPadding())
                Spacer(Modifier.height(Space.md))

                // brand
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Pdm.White, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(PdmIcons.Download, null, Modifier.size(18.dp), tint = Pdm.OnWhite)
                    }
                    Spacer(Modifier.width(Space.md))
                    Text(
                        text = "PDM",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                        color = Pdm.Text,
                        modifier = Modifier.weight(1f)
                    )
                    IconCircle(
                        icon = PdmIcons.Sidebar,
                        contentDescription = "Close menu",
                        onClick = onDismiss,
                        size = 32.dp,
                        iconSize = 15.dp,
                        bordered = false
                    )
                }

                Spacer(Modifier.height(Space.lg))

                // search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(10.dp))
                        .clickable(onClick = onSearch)
                        .padding(horizontal = Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Search, null, Modifier.size(15.dp), tint = Pdm.Muted)
                    Spacer(Modifier.width(Space.md))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Pdm.Muted,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(PdmIcons.Command, null, Modifier.size(12.dp), tint = Pdm.Faint)
                    Spacer(Modifier.width(4.dp))
                    Text("K", style = MaterialTheme.typography.labelMedium, color = Pdm.Faint)
                }

                Spacer(Modifier.height(Space.lg))
                Hairline()
                Spacer(Modifier.height(Space.md))

                Text(
                    text = "Navigation",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Pdm.Faint,
                    modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.sm)
                )

                SidebarItem(PdmIcons.Grid, "Dashboard", selected = true, onClick = onDismiss)
                SidebarItem(PdmIcons.Stack, "Queue", trailing = activeCount.toString(), onClick = onQueue)
                SidebarItem(
                    PdmIcons.CircleCheck, "Finished", trailing = completedCount.toString(), onClick = onFinished
                )
                SidebarItem(PdmIcons.World, "Browser", chevron = true, onClick = onBrowser)
                SidebarItem(PdmIcons.Gear, "Settings", chevron = true, onClick = onSettings)
                SidebarItem(PdmIcons.Help, "Help", chevron = true, onClick = onHelp)

                Spacer(Modifier.height(Space.md))
                Hairline()
                Spacer(Modifier.height(Space.md))

                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Pdm.Faint,
                    modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.sm)
                )
                listOf("Video", "Music", "Images", "Documents").forEach { name ->
                    SidebarItem(
                        icon = PdmIcons.Folder,
                        label = name,
                        meta = "FOLDER",
                        onClick = { onCategory(name) }
                    )
                }

                Spacer(Modifier.height(Space.md))
                Hairline()
                Spacer(Modifier.height(Space.sm))
                SidebarItem(PdmIcons.Pause, "Pause everything", onClick = onPauseAll)

                Spacer(Modifier.weight(1f))
                Text(
                    text = if (speed > 0) Fmt.speed(speed) else "Idle",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint,
                    modifier = Modifier.padding(horizontal = Space.sm)
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint,
                    modifier = Modifier.padding(horizontal = Space.sm).padding(bottom = Space.xl)
                )
            }
        }
    }
}

@Composable
private fun SidebarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    trailing: String = "",
    meta: String = "",
    chevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) Pdm.SurfaceAlt else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Space.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = if (selected) Pdm.Text else Pdm.Muted
        )
        Spacer(Modifier.width(Space.md))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) Pdm.Text else Pdm.Muted,
            modifier = Modifier.weight(1f)
        )
        when {
            trailing.isNotBlank() -> Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )
            meta.isNotBlank() -> Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontSize = 8.5.sp),
                color = Pdm.Faint
            )
            chevron -> Icon(
                imageVector = PdmIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = Pdm.Faint
            )
        }
    }
}

/* ------------------------------------------------------------------ misc */

@Composable
private fun ClipboardSnackbar(onAdd: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(Space.md)
            .fillMaxWidth()
            .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
            .padding(start = Space.lg, end = Space.sm, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(PdmIcons.Clipboard, null, Modifier.size(14.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.md))
        Text(
            text = "PDM pasted from your clipboard",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelLarge,
            color = Pdm.White,
            modifier = Modifier.clickable(onClick = onAdd).padding(horizontal = Space.sm, vertical = Space.xs)
        )
        IconCircle(PdmIcons.Close, "Dismiss", onDismiss, size = 28.dp, iconSize = 12.dp, bordered = false)
    }
}

@Composable
private fun EmptyCard(tab: Int, searching: Boolean, onAdd: () -> Unit, onBrowse: () -> Unit) {
    Panel(Modifier.fillMaxWidth(), padding = 20) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when {
                    searching -> PdmIcons.Search
                    tab == 0 -> PdmIcons.Stack
                    else -> PdmIcons.CircleCheck
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Pdm.Faint
            )
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = when {
                        searching -> "No matches"
                        tab == 0 -> "Nothing in the queue"
                        else -> "Nothing finished yet"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Pdm.Text
                )
                Text(
                    text = when {
                        searching -> "Try a different name or URL."
                        tab == 0 -> "Paste a link, or browse inside PDM."
                        else -> "Finished files are saved to Downloads/PDM."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint
                )
            }
        }
        if (!searching) {
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(Pdm.White, RoundedCornerShape(Radius.sm))
                        .clickable { onAdd() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Add, null, Modifier.size(14.dp), tint = Pdm.OnWhite)
                    Spacer(Modifier.width(Space.sm))
                    Text("Add a link", style = MaterialTheme.typography.labelLarge, color = Pdm.OnWhite)
                }
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.sm))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                        .clickable { onBrowse() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.World, null, Modifier.size(14.dp), tint = Pdm.Text)
                    Spacer(Modifier.width(Space.sm))
                    Text("Browse", style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
                }
            }
        }
    }
}
