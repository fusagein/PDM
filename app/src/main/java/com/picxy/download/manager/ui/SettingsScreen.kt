package com.picxy.download.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.BuildConfig
import com.picxy.download.manager.browser.AdBlock
import com.picxy.download.manager.data.AppSettings
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt

data class LibraryStats(
    val totalBytes: Long,
    val completed: Int,
    val active: Int,
    val cacheBytes: Long
)

private data class Category(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector
)

private val CATEGORIES = listOf(
    Category(
        "downloading", "Downloading",
        "Folder for files • Simultaneous downloads • Threads per download",
        PdmIcons.Download
    ),
    Category(
        "notifications", "Notifications",
        "Progress card • Sound • Vibration",
        PdmIcons.Bell
    ),
    Category(
        "automation", "Automation",
        "Auto-start downloads • Auto-stop service • Retries",
        PdmIcons.Play
    ),
    Category(
        "cataloging", "Cataloging",
        "Video • Music • Images • Documents • Archives • Programs",
        PdmIcons.Package
    ),
    Category(
        "scheduler", "Scheduler",
        "Start time • Stop time • Time window",
        PdmIcons.Clock
    ),
    Category(
        "interface", "Interface",
        "Compact rows • Show speed • Clipboard • Checksums",
        PdmIcons.Tune
    ),
    Category(
        "browser", "Browser",
        "AdBlock • Desktop mode • Blocked domains",
        PdmIcons.World
    ),
    Category(
        "data", "Data",
        "Export downloads • Export settings • Reset",
        PdmIcons.Database
    ),
    Category(
        "about", "About",
        "Version • Diagnostics • Credits",
        PdmIcons.Info
    )
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    stats: LibraryStats,
    folderLabel: String,
    onEdit: ((AppSettings) -> AppSettings) -> Unit,
    onPickFolder: () -> Unit,
    onExportDownloads: () -> Unit,
    onExportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onClearCache: () -> Unit,
    onClearCompleted: () -> Unit,
    onShowCrash: () -> Unit,
    onBack: () -> Unit
) {
    var openId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = openId != null) { openId = null }

    AnimatedContent(
        targetState = openId,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180)) { -it / 8 } + fadeOut(tween(120)))
            } else {
                (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180)) { it / 8 } + fadeOut(tween(120)))
            }
        },
        label = "settings"
    ) { id ->
        if (id == null) {
            CategoryList(onBack = onBack, onOpen = { openId = it }, stats = stats)
        } else {
            CategoryDetail(
                id = id,
                settings = settings,
                stats = stats,
                folderLabel = folderLabel,
                onEdit = onEdit,
                onPickFolder = onPickFolder,
                onExportDownloads = onExportDownloads,
                onExportSettings = onExportSettings,
                onResetSettings = onResetSettings,
                onClearCache = onClearCache,
                onClearCompleted = onClearCompleted,
                onShowCrash = onShowCrash,
                onBack = { openId = null }
            )
        }
    }
}

@Composable
private fun CategoryList(onBack: () -> Unit, onOpen: (String) -> Unit, stats: LibraryStats) {
    Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
        PageHead(
            crumb = "PDM",
            title = "Settings",
            meta = "${stats.active} active · ${stats.completed} finished",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.md)
                .padding(bottom = Space.xl)
        ) {
            Text(
                text = "Categories",
                style = MaterialTheme.typography.bodyMedium,
                color = Pdm.Faint,
                modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.sm)
            )
            Panel(padding = 6) {
                CATEGORIES.forEach { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(category.id) }
                            .padding(horizontal = Space.md, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(category.icon, null, Modifier.size(17.dp), tint = Pdm.Muted)
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Pdm.Text
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = category.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Pdm.Faint,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(Space.sm))
                        Icon(
                            imageVector = PdmIcons.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = Pdm.Faint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDetail(
    id: String,
    settings: AppSettings,
    stats: LibraryStats,
    folderLabel: String,
    onEdit: ((AppSettings) -> AppSettings) -> Unit,
    onPickFolder: () -> Unit,
    onExportDownloads: () -> Unit,
    onExportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onClearCache: () -> Unit,
    onClearCompleted: () -> Unit,
    onShowCrash: () -> Unit,
    onBack: () -> Unit
) {
    val category = CATEGORIES.first { it.id == id }
    Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
        PageHead(
            crumb = "Settings",
            title = category.title,
            meta = category.summary,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.md)
                .padding(bottom = Space.xxl)
        ) {
            Panel(padding = 4) {
            Column(Modifier.padding(horizontal = Space.md)) {
            when (id) {
                "downloading" -> {
                    NavRow(PdmIcons.Folder, "Folder for files", folderLabel, onPickFolder)
                    Hairline()
                    OptionRow(
                        title = "Simultaneous downloads",
                        subtitle = "Files transferred at the same time",
                        values = listOf(1, 2, 3, 5),
                        selected = settings.maxConcurrent,
                        labelOf = { it.toString() },
                        onPick = { v -> onEdit { it.copy(maxConcurrent = v) } }
                    )
                    Hairline()
                    OptionRow(
                        title = "Threads per download",
                        subtitle = "Parallel byte ranges inside one file",
                        values = listOf(1, 4, 8, 16),
                        selected = settings.connections,
                        labelOf = { if (it == 1) "Single" else it.toString() },
                        onPick = { v -> onEdit { it.copy(connections = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Package,
                        title = "Catalogue into folders",
                        subtitle = "Sort output by file type",
                        checked = settings.categorize,
                        onChange = { v -> onEdit { it.copy(categorize = v) } }
                    )
                }

                "notifications" -> {
                    ToggleRow(
                        icon = PdmIcons.Bell,
                        title = "Progress card",
                        subtitle = "Live speed and controls in the shade",
                        checked = settings.notifyProgress,
                        onChange = { v -> onEdit { it.copy(notifyProgress = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Check,
                        title = "Sound when finished",
                        subtitle = "Play a notification sound",
                        checked = settings.notifySound,
                        onChange = { v -> onEdit { it.copy(notifySound = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Bolt,
                        title = "Vibrate when finished",
                        subtitle = "Short haptic pulse per completed file",
                        checked = settings.vibrate,
                        onChange = { v -> onEdit { it.copy(vibrate = v) } }
                    )
                }

                "automation" -> {
                    ToggleRow(
                        icon = PdmIcons.Play,
                        title = "Auto-start downloads",
                        subtitle = "Resume the queue when PDM opens",
                        checked = settings.autoResume,
                        onChange = { v -> onEdit { it.copy(autoResume = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Power,
                        title = "Auto-stop service",
                        subtitle = "Release the foreground card when idle",
                        checked = settings.autoStopService,
                        onChange = { v -> onEdit { it.copy(autoStopService = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Refresh,
                        title = "Auto-retry on failure",
                        subtitle = "Reconnect instead of failing",
                        checked = settings.autoRetry,
                        onChange = { v -> onEdit { it.copy(autoRetry = v) } }
                    )
                    Hairline()
                    OptionRow(
                        title = "Retry attempts",
                        subtitle = "Before a download is marked failed",
                        values = listOf(0, 1, 2, 5),
                        selected = settings.retries,
                        labelOf = { if (it == 0) "Off" else it.toString() },
                        onPick = { v -> onEdit { it.copy(retries = v) } }
                    )
                }

                "cataloging" -> {
                    ToggleRow(
                        icon = PdmIcons.Package,
                        title = "Catalogue into folders",
                        subtitle = "Downloads/PDM/<category>",
                        checked = settings.categorize,
                        onChange = { v -> onEdit { it.copy(categorize = v) } }
                    )
                    Hairline()
                    InfoRow("Video", "video/* · mp4, mkv, webm, avi")
                    InfoRow("Music", "audio/* · mp3, m4a, flac, opus")
                    InfoRow("Images", "image/* · jpg, png, webp, gif")
                    InfoRow("Documents", "pdf, docx, xlsx, epub, srt")
                    InfoRow("Archives", "zip, rar, 7z, tar, iso")
                    InfoRow("Programs", "apk, xapk, exe, dmg")
                }

                "scheduler" -> {
                    ToggleRow(
                        icon = PdmIcons.Clock,
                        title = "Run only in a time window",
                        subtitle = "Everything outside it stays queued",
                        checked = settings.scheduleEnabled,
                        onChange = { v -> onEdit { it.copy(scheduleEnabled = v) } }
                    )
                    if (settings.scheduleEnabled) {
                        Hairline()
                        HourStepper("Start time", settings.startHour, 0..23) { v ->
                            onEdit { it.copy(startHour = v) }
                        }
                        Hairline()
                        HourStepper("Stop time", settings.stopHour, 1..24) { v ->
                            onEdit { it.copy(stopHour = v) }
                        }
                    }
                }

                "interface" -> {
                    ToggleRow(
                        icon = PdmIcons.List,
                        title = "Compact rows",
                        subtitle = "Tighter download rows",
                        checked = settings.compactRows,
                        onChange = { v -> onEdit { it.copy(compactRows = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Bolt,
                        title = "Show live speed",
                        subtitle = "Speed and ETA on running downloads",
                        checked = settings.showSpeed,
                        onChange = { v -> onEdit { it.copy(showSpeed = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Clipboard,
                        title = "Clipboard suggestions",
                        subtitle = "Offer a copied link when PDM opens",
                        checked = settings.clipboardWatch,
                        onChange = { v -> onEdit { it.copy(clipboardWatch = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Shield,
                        title = "SHA-256 checksums",
                        subtitle = "Fingerprint every finished file",
                        checked = settings.checksums,
                        onChange = { v -> onEdit { it.copy(checksums = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.Folder,
                        title = "Overwrite existing files",
                        subtitle = "Otherwise a numbered copy is created",
                        checked = settings.overwrite,
                        onChange = { v -> onEdit { it.copy(overwrite = v) } }
                    )
                }

                "browser" -> {
                    ToggleRow(
                        icon = PdmIcons.Shield,
                        title = "AdBlock",
                        subtitle = if (AdBlock.isLoaded) {
                            "${AdBlock.size} domains blocked at the network level"
                        } else {
                            "Loading the bundled blocklist…"
                        },
                        checked = settings.adBlock,
                        onChange = { v -> onEdit { it.copy(adBlock = v) } }
                    )
                    Hairline()
                    ToggleRow(
                        icon = PdmIcons.World,
                        title = "Desktop user agent",
                        subtitle = "Ask sites for the full desktop layout",
                        checked = settings.desktopMode,
                        onChange = { v -> onEdit { it.copy(desktopMode = v) } }
                    )
                    Hairline()
                    InfoRow("Blocklist", "StevenBlack hosts · MIT")
                    InfoRow("Blocked so far", "${AdBlock.blockedCount}")
                }

                "data" -> {
                    NavRow(PdmIcons.External, "Export download list", "JSON", onExportDownloads)
                    Hairline()
                    NavRow(PdmIcons.Copy, "Export settings", "JSON", onExportSettings)
                    Hairline()
                    NavRow(PdmIcons.Refresh, "Reset settings", "Defaults", onResetSettings)
                    Hairline()
                    NavRow(PdmIcons.Trash, "Clear completed", "${stats.completed}", onClearCompleted)
                    Hairline()
                    NavRow(PdmIcons.Database, "Clear cache", Fmt.bytes(stats.cacheBytes), onClearCache)
                }

                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(PdmIcons.Info, null, Modifier.size(16.dp), tint = Pdm.Muted)
                        Spacer(Modifier.width(Space.md))
                        Column {
                            Text(
                                text = "PDM ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Pdm.Text
                            )
                            Text(
                                text = "Kotlin · Jetpack Compose · OkHttp",
                                style = MaterialTheme.typography.bodySmall,
                                color = Pdm.Faint
                            )
                        }
                    }
                    Hairline()
                    NavRow(PdmIcons.Bug, "Last crash log", "", onShowCrash)
                    Hairline()
                    Text(
                        text = "Icons by Tabler Icons (MIT). Typeface Inter by Rasmus Andersson (OFL). " +
                            "Ad rules from the StevenBlack merged hosts list (MIT). " +
                            "Multi-threaded, resumable downloads with a monochrome interface.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Muted,
                        modifier = Modifier.padding(top = Space.lg)
                    )
                }
            }
            }
            }
        }
    }
}

/* ------------------------------------------------------------------ pieces */

@Composable
private fun PageHead(crumb: String, title: String, meta: String, onBack: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(52.dp)
                .padding(horizontal = Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(
                icon = PdmIcons.Back,
                contentDescription = "Back",
                onClick = onBack,
                size = 36.dp,
                iconSize = 16.dp,
                bordered = false
            )
            Spacer(Modifier.width(Space.sm))
            Icon(PdmIcons.Grid, null, Modifier.size(13.dp), tint = Pdm.Muted)
            Spacer(Modifier.width(Space.sm))
            Text(crumb, style = MaterialTheme.typography.titleMedium, color = Pdm.Muted)
        }
        Column(Modifier.padding(horizontal = Space.page)) {
            Spacer(Modifier.height(Space.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = Pdm.Text
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Space.lg))
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
        }
        Spacer(Modifier.width(Space.md))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Pdm.OnWhite,
                checkedTrackColor = Pdm.White,
                checkedBorderColor = Pdm.White,
                uncheckedThumbColor = Pdm.Faint,
                uncheckedTrackColor = Pdm.SurfaceAlt,
                uncheckedBorderColor = Pdm.Hair
            )
        )
    }
}

@Composable
private fun <T> OptionRow(
    title: String,
    subtitle: String,
    values: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onPick: (T) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            values.forEach { value ->
                ChoiceChip(
                    label = labelOf(value),
                    selected = value == selected,
                    onClick = { onPick(value) }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HourStepper(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            modifier = Modifier.weight(1f)
        )
        IconCircle(
            icon = PdmIcons.Back,
            contentDescription = "Earlier",
            onClick = { onChange(if (value <= range.first) range.first else value - 1) },
            size = 32.dp,
            iconSize = 13.dp
        )
        Text(
            text = "%02d:00".format(value % 24),
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            modifier = Modifier.padding(horizontal = Space.md).width(50.dp)
        )
        IconCircle(
            icon = PdmIcons.Back,
            contentDescription = "Later",
            onClick = { onChange(if (value >= range.last) range.last else value + 1) },
            size = 32.dp,
            iconSize = 13.dp,
            modifier = Modifier.rotate(180f)
        )
    }
}
