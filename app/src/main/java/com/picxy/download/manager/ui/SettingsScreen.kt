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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.BuildConfig
import com.picxy.download.manager.data.AppSettings
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.Fmt

data class LibraryStats(
    val totalBytes: Long,
    val completed: Int,
    val active: Int
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    stats: LibraryStats,
    onEdit: ((AppSettings) -> AppSettings) -> Unit,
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
                    "Engine, network and storage",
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
                .padding(bottom = 36.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            Group("Downloads") {
                SettingHeader(
                    PdmIcons.Download,
                    "Simultaneous downloads",
                    "How many files may run at the same time"
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(1, 2, 3, 5),
                    selected = settings.maxConcurrent,
                    labelOf = { it.toString() },
                    onPick = { v -> onEdit { it.copy(maxConcurrent = v) } }
                )

                Spacer(Modifier.height(20.dp))
                SettingHeader(
                    PdmIcons.Bolt,
                    "Connections per file",
                    "Byte ranges pulled in parallel"
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(1, 4, 8, 16),
                    selected = settings.connections,
                    labelOf = { if (it == 1) "Single" else it.toString() },
                    onPick = { v -> onEdit { it.copy(connections = v) } }
                )

                Spacer(Modifier.height(20.dp))
                SettingHeader(
                    PdmIcons.Refresh,
                    "Automatic retries",
                    "Reconnect attempts before a download fails"
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(0, 1, 2, 5),
                    selected = settings.retries,
                    labelOf = { if (it == 0) "Off" else it.toString() },
                    onPick = { v -> onEdit { it.copy(retries = v) } }
                )

                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    icon = PdmIcons.Refresh,
                    title = "Resume when network returns",
                    subtitle = "Continue failed transfers automatically",
                    checked = settings.autoRetry,
                    onChange = { v -> onEdit { it.copy(autoRetry = v) } }
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Bandwidth") {
                SettingHeader(
                    PdmIcons.Bolt,
                    "Speed cap",
                    "Throttle the whole engine"
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(0, 1024, 3072, 5120, 10240),
                    selected = settings.speedLimitKb,
                    labelOf = { if (it == 0) "Off" else "${it / 1024} MB" },
                    onPick = { v -> onEdit { it.copy(speedLimitKb = v) } }
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Network") {
                ToggleRow(
                    icon = PdmIcons.Wifi,
                    title = "Wi-Fi only",
                    subtitle = "Queue everything else until Wi-Fi is back",
                    checked = settings.wifiOnly,
                    onChange = { v -> onEdit { it.copy(wifiOnly = v) } }
                )
                Spacer(Modifier.height(12.dp))
                Hairline()
                Spacer(Modifier.height(14.dp))
                SettingHeader(
                    PdmIcons.Link,
                    "User agent",
                    "Some hosts block non-browser requests"
                )
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    values = listOf(0, 1, 2),
                    selected = settings.userAgentMode,
                    labelOf = { when (it) { 0 -> "Browser"; 1 -> "Desktop"; else -> "App" } },
                    onPick = { v -> onEdit { it.copy(userAgentMode = v) } }
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Notifications") {
                ToggleRow(
                    icon = PdmIcons.Bell,
                    title = "Progress card",
                    subtitle = "Live progress, speed and controls",
                    checked = settings.notifyProgress,
                    onChange = { v -> onEdit { it.copy(notifyProgress = v) } }
                )
                Spacer(Modifier.height(12.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    icon = PdmIcons.Check,
                    title = "Sound when finished",
                    subtitle = "Play a sound for completed downloads",
                    checked = settings.notifySound,
                    onChange = { v -> onEdit { it.copy(notifySound = v) } }
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Behaviour") {
                ToggleRow(
                    icon = PdmIcons.Clipboard,
                    title = "Clipboard suggestions",
                    subtitle = "Offer a copied link when PDM opens",
                    checked = settings.clipboardWatch,
                    onChange = { v -> onEdit { it.copy(clipboardWatch = v) } }
                )
                Spacer(Modifier.height(12.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    icon = PdmIcons.Folder,
                    title = "Overwrite existing files",
                    subtitle = "Otherwise a numbered copy is created",
                    checked = settings.overwrite,
                    onChange = { v -> onEdit { it.copy(overwrite = v) } }
                )
                Spacer(Modifier.height(12.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    icon = PdmIcons.Shield,
                    title = "SHA-256 checksums",
                    subtitle = "Fingerprint every finished file",
                    checked = settings.checksums,
                    onChange = { v -> onEdit { it.copy(checksums = v) } }
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Storage") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(PdmIcons.Folder, null, Modifier.size(18.dp), tint = Pdm.Muted)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Save location", style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
                        Text(
                            "Internal storage/Download/PDM",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBlock("Downloaded", Fmt.bytes(stats.totalBytes), Modifier.weight(1f))
                    StatBlock("Finished", stats.completed.toString(), Modifier.weight(1f))
                    StatBlock("Active", stats.active.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                WideAction(
                    icon = PdmIcons.Trash,
                    label = "Clear completed downloads",
                    onClick = onClearCompleted
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Diagnostics") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(PdmIcons.Bug, null, Modifier.size(18.dp), tint = Pdm.Muted)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Crash reports", style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
                        Text(
                            "Stack traces are stored locally, never uploaded",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                WideAction(
                    icon = PdmIcons.External,
                    label = "Show last crash log",
                    onClick = onShowCrash
                )
            }

            Spacer(Modifier.height(18.dp))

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

@Composable
private fun WideAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = Pdm.Text)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
    }
}
