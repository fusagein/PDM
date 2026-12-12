package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.picxy.download.manager.data.AppSettings
import com.picxy.download.manager.ui.theme.Pdm

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onConnections: (Int) -> Unit,
    onSpeedLimit: (Int) -> Unit,
    onWifiOnly: (Boolean) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onClearCompleted: () -> Unit,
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
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Pdm.Text
                )
                Text(
                    text = "Performance and behaviour",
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
                .padding(bottom = 32.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            Group("Speed") {
                SettingHeader(
                    icon = PdmIcons.Bolt,
                    title = "Connections per download",
                    subtitle = "Split a file into parallel byte ranges"
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 4, 8, 16).forEach { value ->
                        ChoiceChip(
                            label = if (value == 1) "Single" else "$value",
                            selected = settings.connections == value,
                            onClick = { onConnections(value) }
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                SettingHeader(
                    icon = PdmIcons.Wifi,
                    title = "Bandwidth cap",
                    subtitle = "Throttle the whole engine"
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 1024 to "1 MB", 3072 to "3 MB", 5120 to "5 MB", 10240 to "10 MB")
                        .forEach { (kb, label) ->
                            ChoiceChip(
                                label = label,
                                selected = settings.speedLimitKb == kb,
                                onClick = { onSpeedLimit(kb) }
                            )
                        }
                }
            }

            Spacer(Modifier.height(18.dp))

            Group("Network & alerts") {
                ToggleRow(
                    icon = PdmIcons.Wifi,
                    title = "Wi-Fi only",
                    subtitle = "Pause mobile data downloads",
                    checked = settings.wifiOnly,
                    onChange = onWifiOnly
                )
                Hairline(Modifier.padding(vertical = 4.dp))
                ToggleRow(
                    icon = PdmIcons.Bell,
                    title = "Progress notifications",
                    subtitle = "Live card in the notification shade",
                    checked = settings.notifications,
                    onChange = onNotifications
                )
            }

            Spacer(Modifier.height(18.dp))

            Group("Storage") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PdmIcons.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Pdm.Muted
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Save location",
                            style = MaterialTheme.typography.titleMedium,
                            color = Pdm.Text
                        )
                        Text(
                            text = "Internal storage/Download/PDM",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
                        .clickable { onClearCompleted() }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = PdmIcons.Trash,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Pdm.Text
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Clear completed downloads",
                        style = MaterialTheme.typography.labelLarge,
                        color = Pdm.Text
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Group("About") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PdmIcons.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Pdm.Muted
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "PDM · 1.0.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = Pdm.Text
                        )
                        Text(
                            text = "Native Kotlin · Jetpack Compose · OkHttp",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Multi-threaded, resumable downloads with a monochrome interface. " +
                        "Built by Picxy. Source available on GitHub.",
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

