package com.picxy.download.manager.ui

import androidx.compose.runtime.Composable
import com.picxy.download.manager.browser.BrowserScreen

/**
 * Browser as a bottom-navigation destination: same engine-level AdBlock and the same
 * link-confirmation popup, but exit returns to the Home tab.
 */
@Composable
fun BrowserTab(
    adBlockEnabled: Boolean,
    desktopMode: Boolean,
    onEnqueue: (List<String>, Int, Boolean) -> Unit,
    onHome: () -> Unit = {}
) {
    BrowserScreen(
        adBlockEnabled = adBlockEnabled,
        desktopMode = desktopMode,
        defaultConnections = 8,
        onExit = onHome,
        onEnqueue = onEnqueue,
        onOpenDownloads = onHome
    )
}
