package com.picxy.download.manager.browser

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.ChoiceChip
import com.picxy.download.manager.ui.GhostButton
import com.picxy.download.manager.ui.Hairline
import com.picxy.download.manager.ui.PrimaryButton
import com.picxy.download.manager.ui.SectionLabel
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt
import com.picxy.download.manager.util.Fmt.bytes

/**
 * The "link detected" popup: what the link points at, how big it is, and whether to start.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkSheet(
    url: String,
    linkText: String = "",
    defaultConnections: Int,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onStart: (String, Int) -> Unit,
    onQueue: (String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var info by remember { mutableStateOf<LinkInfo?>(null) }
    var connections by remember { mutableIntStateOf(defaultConnections.coerceIn(1, 16)) }

    LaunchedEffect(url) {
        info = LinkProbe.probe(url, linkText)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Pdm.Surface,
        scrimColor = Pdm.Ink.copy(alpha = 0.78f),
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.page)
                .padding(bottom = Space.lg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .background(Pdm.White, RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.width(Space.sm))
                SectionLabel("Link detected")
            }

            Spacer(Modifier.height(Space.md))

            Text(
                text = info?.fileName ?: "Reading link…",
                style = MaterialTheme.typography.headlineMedium,
                color = Pdm.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(Space.xs))

            Text(
                text = buildString {
                    append(info?.host ?: "")
                    info?.mime?.takeIf { it.isNotBlank() }?.let { append("  ·  ").append(it) }
                    append("  ·  ")
                    append(if ((info?.size ?: -1L) > 0) bytes(info!!.size) else "size unknown")
                },
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Muted
            )

            Spacer(Modifier.height(Space.lg))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Pdm.Ink, RoundedCornerShape(Radius.md))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
                    .padding(Space.md)
            ) {
                Text(
                    text = url,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = Pdm.Muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(Space.lg))

            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Threads", Modifier.weight(1f))
                listOf(4, 8, 16).forEach { option ->
                    ChoiceChip(
                        label = option.toString(),
                        selected = connections == option,
                        onClick = { connections = option }
                    )
                    Spacer(Modifier.width(Space.sm))
                }
            }

            Spacer(Modifier.height(Space.lg))

            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PrimaryButton(
                    label = "Start",
                    icon = com.picxy.download.manager.ui.PdmIcons.Play,
                    modifier = Modifier.weight(1f),
                    onClick = { onStart(url, connections) }
                )
                GhostButton(
                    label = "Queue",
                    icon = com.picxy.download.manager.ui.PdmIcons.Stack,
                    modifier = Modifier.weight(1f),
                    onClick = { onQueue(url, connections) }
                )
            }

            Spacer(Modifier.height(Space.sm))

            Text(
                text = "Start downloads now · Queue only adds it to the list",
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )

            Spacer(Modifier.height(Space.md))

            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                GhostButton(
                    label = "Copy link",
                    icon = com.picxy.download.manager.ui.PdmIcons.Copy,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        clipboard.setText(AnnotatedString(url))
                        onCopy()
                    }
                )
                GhostButton(
                    label = "Ignore",
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
            }
        }
    }
}

/** Multi-select picker used by "links on page". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkPickerSheet(
    links: List<LinkInfo>,
    onDismiss: () -> Unit,
    onAdd: (List<String>, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = remember { mutableStateListOf<String>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Pdm.Surface,
        scrimColor = Pdm.Ink.copy(alpha = 0.78f),
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.page)
                .padding(bottom = Space.lg)
        ) {
            SectionLabel("Links on this page · ${links.size}")
            Spacer(Modifier.height(Space.md))

            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(links, key = { it.url }) { link ->
                    val checked = link.url in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selected.remove(link.url) else selected.add(link.url)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    if (checked) Pdm.White else Pdm.Ink,
                                    RoundedCornerShape(5.dp)
                                )
                                .border(
                                    1.dp,
                                    if (checked) Pdm.White else Pdm.Hair,
                                    RoundedCornerShape(5.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (checked) {
                                Icon(
                                    com.picxy.download.manager.ui.PdmIcons.Check,
                                    null,
                                    Modifier.size(11.dp),
                                    tint = Pdm.OnWhite
                                )
                            }
                        }
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = link.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Pdm.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = link.host,
                                style = MaterialTheme.typography.bodySmall,
                                color = Pdm.Faint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Hairline(color = Pdm.HairSoft)
                }
            }

            Spacer(Modifier.height(Space.md))

            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                GhostButton(
                    label = if (selected.size == links.size) "Clear" else "All",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (selected.size == links.size) selected.clear()
                        else {
                            selected.clear()
                            selected.addAll(links.map { it.url })
                        }
                    }
                )
                PrimaryButton(
                    label = if (selected.isEmpty()) "Select links" else "Start ${selected.size}",
                    modifier = Modifier.weight(1.3f),
                    enabled = selected.isNotEmpty(),
                    onClick = { onAdd(selected.toList(), true) }
                )
                GhostButton(
                    label = "Queue",
                    modifier = Modifier.weight(1f),
                    onClick = { onAdd(selected.toList(), false) }
                )
            }
        }
    }
}

@Composable
private fun SheetHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 8.dp)
            .size(width = 34.dp, height = 3.dp)
            .background(Pdm.Hair, RoundedCornerShape(2.dp))
    )
}
