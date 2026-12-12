package com.picxy.download.manager.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.engine.FileSaver
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import com.picxy.download.manager.util.Fmt

private val CATEGORIES = listOf(
    "Video", "Music", "Images", "Documents", "Archives", "Programs", "Other"
)

@Composable
fun FilesTab(
    completed: List<DownloadItem>,
    onOpen: (DownloadItem) -> Unit,
    onShare: (DownloadItem) -> Unit,
    onRemove: (DownloadItem) -> Unit,
    onEmpty: () -> Unit
) {
    var category by remember { mutableStateOf<String?>(null) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val grouped = remember(completed) {
        completed.groupBy { FileSaver.categoryOf(it.mime, it.name) }
    }
    val visible = completed
        .filter { category == null || FileSaver.categoryOf(it.mime, it.name) == category }
        .filter { query.isBlank() || it.name.contains(query, true) }
        .sortedByDescending { it.finishedAt }

    val totalBytes = completed.sumOf { if (it.total > 0) it.total else it.done }

    Column(Modifier.fillMaxSize().background(Pdm.Ink)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Files",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 21.sp),
                    color = Pdm.Text
                )
                Text(
                    text = "${completed.size} files · ${Fmt.bytes(totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Faint
                )
            }
            IconCircle(
                PdmIcons.Search, "Search",
                { searching = !searching; if (!searching) query = "" },
                size = 34.dp, iconSize = 16.dp, bordered = false
            )
        }

        AnimatedVisibility(
            visible = searching,
            enter = expandVertically(tween(160)) + fadeIn(tween(140)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(110))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page)
                    .padding(bottom = Space.md)
                    .height(38.dp)
                    .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.sm))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                    .padding(horizontal = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Search, null, Modifier.size(13.dp), tint = Pdm.Faint)
                Spacer(Modifier.width(Space.sm))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search files", style = MaterialTheme.typography.bodySmall, color = Pdm.Faint)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = Pdm.Text),
                        cursorBrush = SolidColor(Pdm.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Space.page),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            ChoiceChip(
                label = "All",
                selected = category == null,
                onClick = { category = null }
            )
            CATEGORIES.filter { (grouped[it]?.size ?: 0) > 0 }.forEach { name ->
                ChoiceChip(
                    label = "$name ${grouped[name]?.size ?: 0}",
                    selected = category == name,
                    onClick = { category = name }
                )
            }
        }

        Spacer(Modifier.height(Space.md))

        if (completed.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(top = Space.lg)) {
                EmptyStateCard(
                    icon = PdmIcons.Folder,
                    title = "No files yet",
                    body = "Finished downloads are saved to Downloads/PDM.",
                    primaryLabel = "Open downloads",
                    onPrimary = onEmpty
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = Space.xxl),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = Space.page, vertical = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        CATEGORIES.filter { (grouped[it]?.size ?: 0) > 0 }.forEach { name ->
                            val count = grouped[name]?.size ?: 0
                            val bytes = grouped[name]?.sumOf { if (it.total > 0) it.total else it.done } ?: 0
                            Column(
                                modifier = Modifier
                                    .width(112.dp)
                                    .background(Pdm.Surface, RoundedCornerShape(Radius.md))
                                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
                                    .clickable { category = name }
                                    .padding(11.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(PdmIcons.Folder, null, Modifier.size(15.dp), tint = Pdm.Muted)
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                                        color = Pdm.Faint
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Pdm.Text,
                                    maxLines = 1
                                )
                                Text(
                                    text = Fmt.bytes(bytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Pdm.Faint
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(Space.sm))
                    Row(
                        modifier = Modifier.padding(horizontal = Space.page),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(if (category == null) "All files" else category!!)
                        Spacer(Modifier.width(Space.sm))
                        Text(
                            text = visible.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                    Spacer(Modifier.height(Space.xs))
                }

                items(items = visible, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(item) }
                            .padding(horizontal = Space.page, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
                                .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.ext.ifBlank { "FILE" }.take(4),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    letterSpacing = 0.2.sp
                                ),
                                color = Pdm.Muted
                            )
                        }
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Pdm.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Fmt.bytes(item.total)}  ·  ${FileSaver.categoryOf(item.mime, item.name)}  ·  ${Fmt.timeAgo(item.finishedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Pdm.Faint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconCircle(PdmIcons.Share, "Share", { onShare(item) }, size = 30.dp, iconSize = 13.dp, bordered = false)
                        IconCircle(PdmIcons.Trash, "Delete", { onRemove(item) }, size = 30.dp, iconSize = 13.dp, bordered = false)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Pdm.HairSoft))
                }
            }
        }
    }
}
