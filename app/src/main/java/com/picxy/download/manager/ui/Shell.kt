package com.picxy.download.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.Export
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.UrlKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", PdmIcons.Grid),
    DOWNLOADS("Downloads", PdmIcons.Download),
    BROWSER("Browser", PdmIcons.World),
    FILES("Files", PdmIcons.Folder),
    SETTINGS("Settings", PdmIcons.Gear)
}

/**
 * Application shell: five destinations, one bottom bar, modal surfaces on top.
 */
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

    var tab by remember { mutableStateOf(Tab.HOME) }
    var showAdd by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var clipboardLink by remember { mutableStateOf<String?>(null) }
    var clipboardDismissed by remember { mutableStateOf(false) }

    val pending by pendingUrl.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        val incoming = pending
        if (incoming != null) {
            draft = incoming
            showAdd = true
            tab = Tab.HOME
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

    val history = remember { mutableStateListOf<Float>() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420)
            history.add(app.store.items.value.sumOf { it.speed }.toFloat())
            while (history.size > 26) history.removeAt(0)
        }
    }

    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }

    Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                    } else {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                    }
                },
                label = "tabs"
            ) { current ->
                when (current) {
                    Tab.HOME -> HomeTab(
                        items = items,
                        completed = completed,
                        history = history,
                        clipboardName = clipboardLink?.let { UrlKit.guessName(it) },
                        onAddClipboard = {
                            draft = clipboardLink.orEmpty()
                            showAdd = true
                            clipboardLink = null
                        },
                        onDismissClipboard = {
                            clipboardDismissed = true
                            clipboardLink = null
                        },
                        showClipboard = clipboardLink != null && !clipboardDismissed,
                        onAdd = { showAdd = true },
                        onBrowse = { tab = Tab.BROWSER },
                        onOpenDownloads = { tab = Tab.DOWNLOADS },
                        onSettings = { tab = Tab.SETTINGS },
                        onHelp = { showHelp = true }
                    )

                    Tab.DOWNLOADS -> DownloadsTab(
                        items = items,
                        onAdd = { showAdd = true },
                        onDetails = { detailId = it },
                        onPause = { id -> app.engine.pause(id) },
                        onResume = { id ->
                            val item = items.firstOrNull { it.id == id }
                            if (item?.status == DStatus.FAILED) app.engine.retry(id) else app.engine.start(id)
                        },
                        onRetry = { id -> app.engine.retry(id) },
                        onRemove = { id -> app.engine.remove(id) },
                        onOpen = { id -> items.firstOrNull { it.id == id }?.let { FileActions.open(context, it) } },
                        onShare = { id -> items.firstOrNull { it.id == id }?.let { FileActions.share(context, it) } },
                        onBulkResume = { ids -> ids.forEach { app.engine.start(it) } },
                        onBulkPause = { ids -> ids.forEach { app.engine.pause(it) } },
                        onBulkRemove = { ids -> ids.forEach { app.engine.remove(it) } }
                    )

                    Tab.BROWSER -> BrowserTab(
                        adBlockEnabled = settings.adBlock,
                        desktopMode = settings.desktopMode,
                        onEnqueue = { urls, connections, startNow ->
                            urls.forEach { app.engine.enqueue(it, null, connections, startNow) }
                            tab = Tab.DOWNLOADS
                        },
                        onHome = { tab = Tab.HOME }
                    )

                    Tab.FILES -> FilesTab(
                        completed = completed,
                        onOpen = { item -> FileActions.open(context, item) },
                        onShare = { item -> FileActions.share(context, item) },
                        onRemove = { item -> app.store.delete(item.id) },
                        onEmpty = { tab = Tab.DOWNLOADS }
                    )

                    Tab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        stats = LibraryStats(
                            totalBytes = completed.sumOf { if (it.total > 0) it.total else it.done },
                            completed = completed.size,
                            active = active.count {
                                it.status == DStatus.DOWNLOADING || it.status == DStatus.CONNECTING
                            },
                            cacheBytes = dirSize(File(context.cacheDir, "pdm"))
                        ),
                        folderLabel = if (settings.saveTree == null) {
                            if (settings.categorize) "Downloads/PDM/*" else "Downloads/PDM"
                        } else "Selected folder",
                        onEdit = { block -> app.settings.edit(block) },
                        onPickFolder = onPickFolder,
                        onExportDownloads = {
                            Export.writeAndShare(
                                context,
                                "pdm-downloads.json",
                                Export.downloadsJson(context, items)
                            )
                        },
                        onExportSettings = {
                            Export.writeAndShare(context, "pdm-settings.json", app.settings.exportJson())
                        },
                        onResetSettings = { app.settings.reset() },
                        onClearCache = { runCatching { File(context.cacheDir, "pdm").deleteRecursively() } },
                        onClearCompleted = { app.store.clearFinished() },
                        onShowCrash = onShowCrash,
                        onBack = { tab = Tab.HOME }
                    )
                }
            }
        }

        BottomNav(
            tab = tab,
            activeCount = active.size,
            completedCount = completed.size,
            onTab = { tab = it }
        )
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
                tab = Tab.DOWNLOADS
            }
        )
    }

    if (showHelp) HelpSheet(onDismiss = { showHelp = false })
}

private fun dirSize(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

@Composable
private fun BottomNav(
    tab: Tab,
    activeCount: Int,
    completedCount: Int,
    onTab: (Tab) -> Unit
) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.Hair))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Pdm.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.values().forEach { entry ->
                val selected = entry == tab
                val badge = when (entry) {
                    Tab.DOWNLOADS -> activeCount
                    Tab.FILES -> completedCount
                    else -> 0
                }
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .clickable { onTab(entry) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 26.dp)
                                .background(
                                    if (selected) Pdm.SurfaceAlt else androidx.compose.ui.graphics.Color.Transparent,
                                    RoundedCornerShape(13.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = entry.label,
                                modifier = Modifier.size(18.dp),
                                tint = if (selected) Pdm.Text else Pdm.Faint
                            )
                        }
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .background(Pdm.Text, RoundedCornerShape(7.dp))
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
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            letterSpacing = 0.1.sp
                        ),
                        color = if (selected) Pdm.Text else Pdm.Faint
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Panel(Modifier.fillMaxWidth().padding(horizontal = Space.page), padding = 20) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = Pdm.Faint)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
                Text(body, style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
            }
        }
        if (primaryLabel != null && onPrimary != null) {
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(Pdm.White, RoundedCornerShape(Radius.sm))
                        .clickable(onClick = onPrimary)
                        .padding(horizontal = Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge, color = Pdm.OnWhite)
                }
                if (secondaryLabel != null && onSecondary != null) {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.sm))
                            .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                            .clickable(onClick = onSecondary)
                            .padding(horizontal = Space.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(secondaryLabel, style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
                    }
                }
            }
        }
    }
}
