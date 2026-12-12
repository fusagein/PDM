package com.picxy.download.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.util.Fmt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdmRoot(pendingUrl: MutableStateFlow<String?>) {
    val context = LocalContext.current
    val app = PdmApp.instance

    val items by app.store.items.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf("") }

    val pending by pendingUrl.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        val incoming = pending
        if (incoming != null) {
            draft = incoming
            showAdd = true
            pendingUrl.value = null
        }
    }

    val active = items.filter { it.status != DStatus.COMPLETED }
    val completed = items.filter { it.status == DStatus.COMPLETED }
    val visible = if (tab == 0) active else completed

    val history = remember { mutableStateListOf<Float>() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420)
            history.add(app.store.items.value.sumOf { it.speed }.toFloat())
            while (history.size > 26) history.removeAt(0)
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Box(Modifier.fillMaxSize().background(Pdm.Ink)) {
        AnimatedContent(
            targetState = showSettings,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { -it / 8 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(280)) { -it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { it / 8 } + fadeOut(tween(160)))
                }
            },
            label = "screens"
        ) { settingsOpen ->
            if (settingsOpen) {
                SettingsScreen(
                    settings = settings,
                    onConnections = { app.settings.connections(it) },
                    onSpeedLimit = { app.settings.speedLimit(it) },
                    onWifiOnly = { app.settings.wifiOnly(it) },
                    onNotifications = { app.settings.notifications(it) },
                    onClearCompleted = { app.store.clearFinished() },
                    onBack = { showSettings = false }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "PDM",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                                    color = Pdm.Text
                                )
                                Text(
                                    text = "DOWNLOAD MANAGER",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp),
                                    color = Pdm.Faint
                                )
                            }
                            SpeedMeter(history, items.sumOf { it.speed })
                            Spacer(Modifier.width(8.dp))
                            IconCircle(
                                icon = PdmIcons.Tune,
                                contentDescription = "Settings",
                                onClick = { showSettings = true },
                                size = 40.dp,
                                iconSize = 17.dp
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        SegmentedTabs(
                            labels = listOf("Active", "Completed"),
                            counts = listOf(active.size, completed.size),
                            selected = tab,
                            onSelect = { tab = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                    }

                    Box(Modifier.weight(1f)) {
                        if (visible.isEmpty()) {
                            EmptyState(tab = tab, onAdd = { showAdd = true })
                        } else {
                            LazyColumn(
                                state = rememberLazyListState(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 4.dp,
                                    bottom = 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items = visible, key = { it.id }) { item ->
                                    DownloadCard(
                                        item = item,
                                        onPause = { app.engine.pause(item.id) },
                                        onResume = { app.engine.start(item.id) },
                                        onCancel = { app.engine.remove(item.id) },
                                        onRetry = { app.engine.retry(item.id) },
                                        onDelete = { app.store.delete(item.id) },
                                        onOpen = { FileActions.open(context, item) },
                                        onShare = { FileActions.share(context, item) },
                                        modifier = Modifier.animateItemPlacement(
                                            spring(
                                                dampingRatio = 0.8f,
                                                stiffness = 380f
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating action button
        if (!showSettings) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 22.dp)
                    .size(58.dp)
                    .shadow(18.dp, CircleShape, clip = false)
                    .background(Pdm.White, CircleShape)
                    .clickable { showAdd = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PdmIcons.Add,
                    contentDescription = "New download",
                    modifier = Modifier.size(24.dp),
                    tint = Pdm.OnWhite
                )
            }
        }

        if (showAdd) {
            AddDownloadSheet(
                initialUrl = draft,
                defaultConnections = settings.connections,
                onDismiss = {
                    showAdd = false
                    draft = ""
                },
                onStart = { url, connections ->
                    app.engine.enqueue(url, null, connections)
                    showAdd = false
                    draft = ""
                    tab = 0
                }
            )
        }
    }
}

@Composable
private fun SpeedMeter(history: List<Float>, speed: Long) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .background(Pdm.Surface, RoundedCornerShape(12.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpeedSpark(
            samples = history.toList(),
            modifier = Modifier.size(38.dp, 18.dp),
            color = if (speed > 0L) Pdm.White else Pdm.Faint
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = Fmt.speed(speed),
                style = MaterialTheme.typography.titleSmall,
                color = if (speed > 0L) Pdm.Text else Pdm.Faint
            )
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.sp,
                    letterSpacing = 1.4.sp
                ),
                color = Pdm.Faint
            )
        }
    }
}

@Composable
private fun EmptyState(tab: Int, onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Halo(Modifier.size(230.dp), alpha = 0.05f)
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .background(Pdm.Surface, RoundedCornerShape(26.dp))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (tab == 0) PdmIcons.Download else PdmIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = Pdm.Muted
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = if (tab == 0) "No active downloads" else "Nothing here yet",
            style = MaterialTheme.typography.titleLarge,
            color = Pdm.Text
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (tab == 0) {
                "Paste a link and PDM will pull it down over up to 16 parallel connections."
            } else {
                "Finished files land in Downloads/PDM and stay listed here."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Pdm.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(268.dp)
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .height(46.dp)
                .background(Pdm.White, RoundedCornerShape(14.dp))
                .clickable { onAdd() }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = PdmIcons.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Pdm.OnWhite
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "New download",
                style = MaterialTheme.typography.labelLarge,
                color = Pdm.OnWhite
            )
        }
    }
}
