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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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
import kotlinx.coroutines.launch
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
    var clipboardDismissed by remember { mutableStateOf(false) }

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

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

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

            Screen.HOME -> {
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = Pdm.Surface,
                            drawerShape = RoundedCornerShape(topEnd = Radius.lg, bottomEnd = Radius.lg),
                            modifier = Modifier.fillMaxHeight().width(280.dp)
                        ) {
                            DrawerContent(
                                activeCount = active.size,
                                completedCount = completed.size,
                                speed = items.sumOf { it.speed },
                                onQueue = { tabs = 0; scope.launch { drawerState.close() } },
                                onFinished = { tabs = 1; scope.launch { drawerState.close() } },
                                onBrowser = { screen = Screen.BROWSER; scope.launch { drawerState.close() } },
                                onSettings = { screen = Screen.SETTINGS; scope.launch { drawerState.close() } },
                                onHelp = { showHelp = true; scope.launch { drawerState.close() } },
                                onPauseAll = {
                                    app.engine.pauseAll()
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }
                ) {
                    Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
                        TopBar(
                            title = if (tabs == 0) "Queue" else "Finished",
                            speed = items.sumOf { it.speed },
                            onMenu = { scope.launch { drawerState.open() } },
                            onSearch = {
                                searching = !searching
                                if (!searching) query = ""
                            },
                            onHelp = { showHelp = true },
                            onFilter = { sortOpen = true },
                            sortOpen = sortOpen,
                            sort = sort,
                            onPickSort = {
                                sort = it
                                sortOpen = false
                            }
                        )

                        AnimatedVisibility(
                            visible = searching,
                            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.lg)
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
                                        Text(
                                            "Search name or URL",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Pdm.Faint
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = Inter,
                                            fontSize = 12.5.sp,
                                            color = Pdm.Text
                                        ),
                                        cursorBrush = SolidColor(Pdm.White),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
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
                                    contentPadding = PaddingValues(bottom = Space.md),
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
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(Pdm.HairSoft)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        clipboardLink?.let { link ->
                            if (!clipboardDismissed && !showAdd) {
                                ClipboardSnackbar(
                                    onAdd = {
                                        draft = link
                                        showAdd = true
                                        clipboardLink = null
                                    },
                                    onDismiss = {
                                        clipboardDismissed = true
                                        clipboardLink = null
                                    }
                                )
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
                            onBrowser = { screen = Screen.BROWSER },
                            onSettings = { screen = Screen.SETTINGS },
                            onList = { sortOpen = true }
                        )
                    }
                }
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
            }
        )
    }

    if (showHelp) HelpSheet(onDismiss = { showHelp = false })
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

/* ------------------------------------------------------------------ chrome */

@Composable
private fun TopBar(
    title: String,
    speed: Long,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onHelp: () -> Unit,
    onFilter: () -> Unit,
    sortOpen: Boolean,
    sort: SortMode,
    onPickSort: (SortMode) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(
                icon = PdmIcons.Menu,
                contentDescription = "Menu",
                onClick = onMenu,
                size = 40.dp,
                iconSize = 20.dp,
                bordered = false
            )
            Spacer(Modifier.width(Space.sm))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 21.sp),
                    color = Pdm.Text
                )
                if (speed > 0L) {
                    Text(
                        text = Fmt.speed(speed),
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Faint
                    )
                }
            }
            Spacer(Modifier.weight(1f))

            IconCircle(PdmIcons.Search, "Search", onSearch, size = 40.dp, iconSize = 19.dp, bordered = false)
            IconCircle(PdmIcons.Help, "Help", onHelp, size = 40.dp, iconSize = 19.dp, bordered = false)

            Box {
                IconCircle(
                    icon = PdmIcons.Filter,
                    contentDescription = "Filter",
                    onClick = onFilter,
                    size = 40.dp,
                    iconSize = 19.dp,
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
        }
    }
}

@Composable
private fun BottomBar(
    tabs: Int,
    activeCount: Int,
    completedCount: Int,
    anyRunning: Boolean,
    onTabs: (Int) -> Unit,
    onPauseAll: () -> Unit,
    onAdd: () -> Unit,
    onBrowser: () -> Unit,
    onSettings: () -> Unit,
    onList: () -> Unit
) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.Hair))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Pdm.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BarIcon(
                icon = if (anyRunning) PdmIcons.Pause else PdmIcons.Power,
                label = null,
                desc = if (anyRunning) "Pause all" else "Resume all",
                onClick = onPauseAll
            )
            BarIcon(PdmIcons.Gear, null, desc = "Settings", onClick = onSettings)
            BarIcon(PdmIcons.World, null, desc = "Browser", onClick = onBrowser)

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .border(1.6.dp, Pdm.Text, CircleShape)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(PdmIcons.Add, "New download", Modifier.size(20.dp), tint = Pdm.Text)
            }

            BarIcon(
                icon = PdmIcons.Play,
                label = "Queue",
                desc = "Queue",
                badge = activeCount,
                selected = tabs == 0,
                onClick = { onTabs(0) },
                circled = true
            )
            BarIcon(
                icon = PdmIcons.Check,
                label = "Finished",
                desc = "Finished",
                badge = completedCount,
                selected = tabs == 1,
                onClick = { onTabs(1) },
                circled = true
            )
            BarIcon(PdmIcons.List, null, desc = "Sort", onClick = onList)
        }
    }
}

@Composable
private fun BarIcon(
    icon: ImageVector,
    label: String?,
    desc: String,
    onClick: () -> Unit,
    badge: Int = 0,
    selected: Boolean = false,
    circled: Boolean = false
) {
    Column(
        modifier = Modifier
            .width(if (label == null) 40.dp else 58.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(if (label == null) 24.dp else 26.dp)
                    .then(if (circled) Modifier.border(1.4.dp, if (selected) Pdm.Text else Pdm.Faint, CircleShape) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = desc,
                    modifier = Modifier.size(if (circled) 12.dp else 21.dp),
                    tint = if (selected) Pdm.Text else Pdm.Faint
                )
            }
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .background(Pdm.Text, CircleShape)
                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = if (badge > 99) "99" else badge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 0.sp
                        ),
                        color = Pdm.OnWhite
                    )
                }
            }
        }
        if (label != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.sp),
                color = if (selected) Pdm.Text else Pdm.Faint
            )
        }
    }
}

@Composable
private fun ClipboardSnackbar(onAdd: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.Elevated)
            .padding(start = Space.lg, end = Space.sm, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "PDM pasted from your clipboard",
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelLarge,
            color = Pdm.White,
            modifier = Modifier.clickable(onClick = onAdd).padding(Space.sm)
        )
        IconCircle(PdmIcons.Close, "Dismiss", onDismiss, size = 30.dp, iconSize = 12.dp, bordered = false)
    }
}

@Composable
private fun DrawerContent(
    activeCount: Int,
    completedCount: Int,
    speed: Long,
    onQueue: () -> Unit,
    onFinished: () -> Unit,
    onBrowser: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit,
    onPauseAll: () -> Unit
) {
    Column(Modifier.fillMaxHeight().padding(horizontal = Space.md)) {
        Spacer(Modifier.statusBarsPadding())
        Spacer(Modifier.height(Space.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(Pdm.White, RoundedCornerShape(Radius.sm)),
                contentAlignment = Alignment.Center
            ) {
                Icon(PdmIcons.Download, null, Modifier.size(18.dp), tint = Pdm.OnWhite)
            }
            Spacer(Modifier.width(Space.md))
            Column {
                Text("PDM", style = MaterialTheme.typography.headlineSmall, color = Pdm.Text)
                Text(
                    text = if (speed > 0) Fmt.speed(speed) else "Idle",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint
                )
            }
        }

        Spacer(Modifier.height(Space.xl))
        Hairline()
        Spacer(Modifier.height(Space.sm))

        DrawerItem(PdmIcons.Stack, "Queue", activeCount.toString(), onQueue)
        DrawerItem(PdmIcons.Check, "Finished", completedCount.toString(), onFinished)
        DrawerItem(PdmIcons.World, "Browser", "", onBrowser)
        DrawerItem(PdmIcons.Gear, "Settings", "", onSettings)
        DrawerItem(PdmIcons.Help, "Help", "", onHelp)

        Spacer(Modifier.height(Space.sm))
        Hairline()
        Spacer(Modifier.height(Space.sm))
        DrawerItem(PdmIcons.Pause, "Pause everything", "", onPauseAll)

        Spacer(Modifier.weight(1f))
        Text(
            text = "Version ${com.picxy.download.manager.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint,
            modifier = Modifier.padding(bottom = Space.xl)
        )
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    trailing: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Space.sm, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.md))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            modifier = Modifier.weight(1f)
        )
        if (trailing.isNotBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )
        }
    }
}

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
            modifier = Modifier.size(24.dp),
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
            color = Pdm.Muted
        )
        Spacer(Modifier.height(Space.sm))
        Text(
            text = when {
                searching -> "Try a different name or URL."
                tab == 0 -> "Paste a link, or browse inside PDM and send links to the queue."
                else -> "Finished files are saved to Downloads/PDM."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Pdm.Faint,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(280.dp)
        )
        if (!searching) {
            Spacer(Modifier.height(Space.xl))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .background(Pdm.White, RoundedCornerShape(Radius.sm))
                        .clickable { onAdd() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.Add, null, Modifier.size(14.dp), tint = Pdm.OnWhite)
                    Spacer(Modifier.width(Space.sm))
                    Text("Add link", style = MaterialTheme.typography.labelLarge, color = Pdm.OnWhite)
                }
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                        .clickable { onBrowse() }
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(PdmIcons.World, null, Modifier.size(14.dp), tint = Pdm.Text)
                    Spacer(Modifier.width(Space.sm))
                    Text("Browser", style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
                }
            }
        }
    }
}
