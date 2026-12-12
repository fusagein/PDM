package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.UrlKit

private val LINK_REGEX = Regex("https?://[^\\s\"'<>]+")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDownloadSheet(
    initialUrl: String,
    defaultConnections: Int,
    onDismiss: () -> Unit,
    onStart: (List<String>, Int, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf(initialUrl) }
    var connections by remember { mutableIntStateOf(defaultConnections.coerceIn(1, 16)) }

    val links = remember(text) {
        LINK_REGEX.findAll(text).map { it.value }.distinct().toList()
    }
    val valid = links.isNotEmpty()
    val detected = links.firstOrNull()?.let { UrlKit.guessName(it) }.orEmpty()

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
                .padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("New download", style = MaterialTheme.typography.headlineSmall, color = Pdm.Text)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "One link per line — paste as many as you want",
                        style = MaterialTheme.typography.bodySmall,
                        color = Pdm.Faint
                    )
                }
                IconCircle(PdmIcons.Close, "Close", onDismiss, size = 34.dp, iconSize = 14.dp)
            }

            Spacer(Modifier.height(20.dp))

            SectionLabel("Link")
            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Pdm.Ink, RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        color = if (valid) Pdm.White.copy(alpha = 0.35f) else Pdm.Hair,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Row {
                    Icon(
                        imageVector = PdmIcons.Link,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                        tint = if (valid) Pdm.Text else Pdm.Faint
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (text.isEmpty()) {
                            Text(
                                text = "https://example.com/file.zip",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp
                                ),
                                color = Pdm.Faint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            textStyle = TextStyle(
                                fontFamily = Inter,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.sp,
                                color = Pdm.Text
                            ),
                            cursorBrush = SolidColor(Pdm.White),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp, max = 132.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        links.isEmpty() -> "Paste a link to continue"
                        links.size == 1 -> detected
                        else -> "${links.size} links detected"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (valid) Pdm.Muted else Pdm.Faint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                ChoiceChip(label = "Paste", selected = false, onClick = {
                    clipboard.getText()?.text?.let { text = it }
                })
            }

            Spacer(Modifier.height(22.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Connections", Modifier.weight(1f))
                Text(
                    text = "$connections threads",
                    style = MaterialTheme.typography.labelSmall,
                    color = Pdm.Faint
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 4, 8, 16).forEach { option ->
                    ChoiceChip(
                        label = if (option == 1) "Single" else "$option",
                        selected = connections == option,
                        onClick = { connections = option }
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(52.dp)
                        .background(
                            color = if (valid) Pdm.White else Pdm.SurfaceAlt,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = valid) { onStart(links, connections, true) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = PdmIcons.Play,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (valid) Pdm.OnWhite else Pdm.Faint
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (links.size > 1) "Start ${links.size}" else "Start",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (valid) Pdm.OnWhite else Pdm.Faint
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .background(Pdm.SurfaceAlt, RoundedCornerShape(12.dp))
                        .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
                        .clickable(enabled = valid) { onStart(links, connections, false) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = PdmIcons.Stack,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (valid) Pdm.Text else Pdm.Faint
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (valid) Pdm.Text else Pdm.Faint
                    )
                }
            }
        }
    }
}
