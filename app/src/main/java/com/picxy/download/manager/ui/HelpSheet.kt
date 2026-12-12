package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.theme.Pdm

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Pdm.Surface,
        scrimColor = Pdm.Ink.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .background(Pdm.Hair, RoundedCornerShape(2.dp))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("How PDM works", style = MaterialTheme.typography.headlineSmall, color = Pdm.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                "Short version: paste a link, PDM does the rest.",
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )
            Spacer(Modifier.height(18.dp))

            HelpRow(PdmIcons.Link, "Add a link", "Paste one or many links, or share a URL from any browser straight to PDM.")
            HelpRow(PdmIcons.Bolt, "Byte ranges", "A file is split into up to 16 ranges; each is pulled on its own connection.")
            HelpRow(PdmIcons.Pause, "Pause is free", "Each range keeps its own part file, so resuming continues from the exact byte.")
            HelpRow(PdmIcons.Stack, "Queue", "The queue runs the number of files you choose in settings; the rest wait.")
            HelpRow(PdmIcons.Wifi, "Rules", "Wi-Fi only, a bandwidth cap and a schedule window are enforced by the engine.")
            HelpRow(PdmIcons.Check, "Finish", "Files land in Downloads/PDM (or the folder you pick), with an optional SHA-256.")

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Tap any download to see its source, connections, retries, timings and checksum.",
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Muted
            )
        }
    }
}

@Composable
private fun HelpRow(icon: ImageVector, title: String, body: String) {
    Row(modifier = Modifier.padding(vertical = 8.dp)) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Pdm.SurfaceAlt, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(15.dp), tint = Pdm.Text)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Pdm.Text)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = Pdm.Muted
            )
        }
    }
}
