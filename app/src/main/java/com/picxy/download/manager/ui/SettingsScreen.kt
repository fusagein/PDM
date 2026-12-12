package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import com.picxy.download.manager.util.Fmt

data class LibraryStats(
    val totalBytes: Long,
    val completed: Int,
    val active: Int,
    val cacheBytes: Long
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Pdm.Ink)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(PdmIcons.Back, "Back", onBack, size = 40.dp, iconSize = 16.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = Pdm.Text)
                Text(
                    "Downloading · notifications · automation · data",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            // ---------------------------------------------------------------- downloading
            Group("Downloading") {
                NavRow(
                    icon = PdmIcons.Folder,
                    title = "Folder for files",
                    value = folderLabel,
                    onClick = onPickFolder
                )
                Spacer(Modifier.height(16.dp))
                SettingHeader(PdmIcons.Stack, "Simultaneous downloads", "Files transferred at the same time")
                Spacer(Modifier.height(10.dp))
                ChipRow(
                    values = listOf(1, 2, 3, 5),
                    selected = settings.maxConcurrent,
                    labelOf = { it.toString() },
                    onPick = { v -> onEdit { it.copy(maxConcurrent = v) } }
                )

                Spacer(Modifier.height(18.dp))
                SettingHeader(PdmIcons.Bolt, "Threads per download", "Parallel byte ranges inside one file")
                Spacer(Modifier.height(10.dp))
                ChipRow(
                    values = listOf(1, 4, 8, 16),
                    selected = settings.connections,
                    labelOf = { if (it == 1) "Single" else it.toString() },
                    onPick = { v -> onEdit { it.copy(connections = v) } }
                )

                Spacer(Modifier.height(14.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    icon = PdmIcons.Package,
                    title = "Catalogue into folders",
                    subtitle = "Video, Music, Images, Documents, Archives, Programs",
                    checked = settings.categorize,
                    onChange = { v -> onEdit { it.copy(categorize = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- notifications
            Group("Notifications") {
                ToggleRow(
                    icon = PdmIcons.Bell,
                    title = "Progress card",
                    subtitle = "Live speed and controls in the shade",
                    checked = settings.notifyProgress,
                    onChange = { v -> onEdit { it.copy(notifyProgress = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Check,
                    title = "Sound when finished",
                    subtitle = "Play a notification sound",
                    checked = settings.notifySound,
                    onChange = { v -> onEdit { it.copy(notifySound = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Bolt,
                    title = "Vibrate when finished",
                    subtitle = "Short haptic pulse per completed file",
                    checked = settings.vibrate,
                    onChange = { v -> onEdit { it.copy(vibrate = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- automation
            Group("Automation") {
                ToggleRow(
                    icon = PdmIcons.Play,
                    title = "Auto-start downloads",
                    subtitle = "Resume the queue when PDM opens",
                    checked = settings.autoResume,
                    onChange = { v -> onEdit { it.copy(autoResume = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Clock,
                    title = "Auto-stop service",
                    subtitle = "Release the foreground card when the queue is empty",
                    checked = settings.autoStopService,
                    onChange = { v -> onEdit { it.copy(autoStopService = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Refresh,
                    title = "Auto-retry on failure",
                    subtitle = "Reconnect instead of failing straight away",
                    checked = settings.autoRetry,
                    onChange = { v -> onEdit { it.copy(autoRetry = v) } }
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(0, 1, 2, 5),
                    selected = settings.retries,
                    labelOf = { if (it == 0) "No retries" else "$it retries" },
                    onPick = { v -> onEdit { it.copy(retries = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- scheduler
            Group("Scheduler") {
                ToggleRow(
                    icon = PdmIcons.Clock,
                    title = "Run only in a time window",
                    subtitle = "Everything outside it stays queued",
                    checked = settings.scheduleEnabled,
                    onChange = { v -> onEdit { it.copy(scheduleEnabled = v) } }
                )
                if (settings.scheduleEnabled) {
                    Spacer(Modifier.height(14.dp))
                    HourStepper(
                        title = "Start time",
                        value = settings.startHour,
                        range = 0..23,
                        onChange = { v -> onEdit { it.copy(startHour = v) } }
                    )
                    Spacer(Modifier.height(10.dp))
                    HourStepper(
                        title = "Stop time",
                        value = settings.stopHour,
                        range = 1..24,
                        onChange = { v -> onEdit { it.copy(stopHour = v) } }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- network
            Group("Network & bandwidth") {
                ToggleRow(
                    icon = PdmIcons.Wifi,
                    title = "Wi-Fi only",
                    subtitle = "Hold the queue until Wi-Fi is back",
                    checked = settings.wifiOnly,
                    onChange = { v -> onEdit { it.copy(wifiOnly = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                SettingHeader(PdmIcons.Bolt, "Speed cap", "Throttle the whole engine")
                Spacer(Modifier.height(10.dp))
                ChipRow(
                    values = listOf(0, 1024, 3072, 5120, 10240),
                    selected = settings.speedLimitKb,
                    labelOf = { if (it == 0) "Off" else "${it / 1024} MB" },
                    onPick = { v -> onEdit { it.copy(speedLimitKb = v) } }
                )
                Spacer(Modifier.height(16.dp))
                SettingHeader(PdmIcons.Link, "User agent", "Some hosts refuse non-browser clients")
                Spacer(Modifier.height(10.dp))
                ChipRow(
                    values = listOf(0, 1, 2),
                    selected = settings.userAgentMode,
                    labelOf = { when (it) { 0 -> "Browser"; 1 -> "Desktop"; else -> "App" } },
                    onPick = { v -> onEdit { it.copy(userAgentMode = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- interface
            Group("Interface") {
                ToggleRow(
                    icon = PdmIcons.Stack,
                    title = "Compact rows",
                    subtitle = "Tighter download cards",
                    checked = settings.compactRows,
                    onChange = { v -> onEdit { it.copy(compactRows = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Bolt,
                    title = "Show live speed",
                    subtitle = "Speed and ETA on every running download",
                    checked = settings.showSpeed,
                    onChange = { v -> onEdit { it.copy(showSpeed = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Clipboard,
                    title = "Clipboard suggestions",
                    subtitle = "Offer a copied link when PDM opens",
                    checked = settings.clipboardWatch,
                    onChange = { v -> onEdit { it.copy(clipboardWatch = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Shield,
                    title = "SHA-256 checksums",
                    subtitle = "Fingerprint every finished file",
                    checked = settings.checksums,
                    onChange = { v -> onEdit { it.copy(checksums = v) } }
                )
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.Folder,
                    title = "Overwrite existing files",
                    subtitle = "Otherwise a numbered copy is created",
                    checked = settings.overwrite,
                    onChange = { v -> onEdit { it.copy(overwrite = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- storage
            Group("Browser") {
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
                Spacer(Modifier.height(10.dp))
                Hairline()
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    icon = PdmIcons.External,
                    title = "Desktop user agent",
                    subtitle = "Ask sites for the full desktop layout",
                    checked = settings.desktopMode,
                    onChange = { v -> onEdit { it.copy(desktopMode = v) } }
                )
            }

            Spacer(Modifier.height(16.dp))

            Group("Storage") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBlock("Downloaded", Fmt.bytes(stats.totalBytes), Modifier.weight(1f))
                    StatBlock("Finished", stats.completed.toString(), Modifier.weight(1f))
                    StatBlock("Cache", Fmt.bytes(stats.cacheBytes), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                NavRow(PdmIcons.Trash, "Clear completed downloads", "${stats.completed} entries", onClearCompleted)
                Spacer(Modifier.height(8.dp))
                NavRow(PdmIcons.Database, "Clear cache", Fmt.bytes(stats.cacheBytes), onClearCache)
            }

            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- data
            Group("Data") {
                NavRow(PdmIcons.External, "Export download list", "Share as JSON", onExportDownloads)
                Spacer(Modifier.height(8.dp))
                NavRow(PdmIcons.Copy, "Export settings", "Share as JSON", onExportSettings)
                Spacer(Modifier.height(8.dp))
                NavRow(PdmIcons.Refresh, "Reset settings", "Back to defaults", onResetSettings)
            }

            Spacer(Modifier.height(16.dp))

            Group("Diagnostics") {
                NavRow(PdmIcons.Bug, "Last crash log", "Copy or share the stack trace", onShowCrash)
            }

            Spacer(Modifier.height(16.dp))

            Group("About") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(PdmIcons.Info, null, Modifier.size(18.dp), tint = Pdm.Muted)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "PDM ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Pdm.Text
                        )
                        Text(
                            "Kotlin · Jetpack Compose · OkHttp",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Icons by Tabler Icons (MIT). Typeface Inter by Rasmus Andersson (OFL). " +
                        "Multi-threaded, resumable downloads with a monochrome interface. Built by Picxy.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = Pdm.Muted
                )
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.Surface, RoundedCornerShape(20.dp))
            .border(1.dp, Pdm.Hair.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        SectionLabel(title)
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun SettingHeader(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
        }
    }
}

@Composable
private fun <T> ChipRow(values: List<T>, selected: T, labelOf: (T) -> String, onPick: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            ChoiceChip(
                label = labelOf(value),
                selected = value == selected,
                onClick = { onPick(value) }
            )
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Pdm.OnWhite,
                checkedTrackColor = Pdm.White,
                checkedBorderColor = Pdm.White,
                uncheckedThumbColor = Pdm.Faint,
                uncheckedTrackColor = Pdm.Elevated,
                uncheckedBorderColor = Pdm.Hair
            )
        )
    }
}

@Composable
private fun HourStepper(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .width(52.dp)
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

@Composable
private fun StatBlock(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = Pdm.Faint
        )
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
    }
}
