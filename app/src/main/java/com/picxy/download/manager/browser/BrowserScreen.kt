package com.picxy.download.manager.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.picxy.download.manager.browser.LinkProbe.probe
import com.picxy.download.manager.ui.Hairline
import com.picxy.download.manager.ui.IconCircle
import com.picxy.download.manager.ui.PdmIcons
import com.picxy.download.manager.ui.PdmProgress
import com.picxy.download.manager.ui.theme.Inter
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONTokener
import java.io.ByteArrayInputStream

private class BrowserState {
    var url by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var blocked by mutableIntStateOf(0)
    var title by mutableStateOf("")
}

/**
 * In-app browser. Everything it renders goes through [AdBlock]; every link can be long-pressed
 * for a metadata popup, and the whole page's links can be collected for batch download.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    adBlockEnabled: Boolean,
    desktopMode: Boolean = false,
    onExit: () -> Unit,
    onEnqueue: (List<String>, Int, Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    defaultConnections: Int = 8
) {
    val context = LocalContext.current
    val state = remember { BrowserState() }
    val scope = remember { CoroutineScope(Dispatchers.Main) }

    var address by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var pendingLink by remember { mutableStateOf<LinkInfo?>(null) }
    var pageLinks by remember { mutableStateOf<List<LinkInfo>>(emptyList()) }
    var showLinks by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var webRef by remember { mutableStateOf<WebView?>(null) }

    fun openLink(url: String, text: String = "") {
        pendingLink = LinkInfo(url = url, fileName = "", mime = "", text = text)
        scope.launch {
            pendingLink = probe(url, text)
        }
    }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.userAgentString = if (desktopMode) {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Safari/537.36"
            } else {
                "Mozilla/5.0 (Linux; Android 14; PDM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0 Mobile Safari/537.36"
            }
            settings.useWideViewPort = desktopMode
            settings.loadWithOverviewMode = desktopMode
            setBackgroundColor(android.graphics.Color.parseColor("#080808"))
            addJavascriptInterface(
                object : Any() {
                    @JavascriptInterface
                    fun onLongPress(url: String, text: String) {
                        Handler(Looper.getMainLooper()).post { openLink(url, text) }
                    }
                },
                "PDM"
            )
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val target = request?.url?.toString() ?: return null
                    if (adBlockEnabled && AdBlock.shouldBlock(target)) {
                        Handler(Looper.getMainLooper()).post { state.blocked += 1 }
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    return null
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val target = request.url.toString()
                    if (!target.startsWith("http")) return true
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    state.loading = true
                    state.url = url.orEmpty()
                    state.canGoBack = view?.canGoBack() ?: false
                    state.canGoForward = view?.canGoForward() ?: false
                    if (!editing) address = url.orEmpty()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    state.loading = false
                    state.url = url.orEmpty()
                    state.canGoBack = view?.canGoBack() ?: false
                    state.canGoForward = view?.canGoForward() ?: false
                    state.blocked = AdBlock.blockedCount
                    view?.evaluateJavascript(BIND_LONG_PRESS, null)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    state.progress = newProgress
                    state.loading = newProgress < 100
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    state.title = title.orEmpty()
                }
            }
            setDownloadListener { url, _, _, mime, _ ->
                openLink(url)
            }
        }
    }

    BackHandler {
        if (webView.canGoBack()) webView.goBack() else onExit()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Pdm.Ink)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.md, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(
                icon = PdmIcons.Close,
                contentDescription = "Close browser",
                onClick = { if (webView.canGoBack()) webView.goBack() else onExit() },
                size = 34.dp,
                iconSize = 14.dp
            )
            Spacer(Modifier.width(Space.sm))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                    .padding(horizontal = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Search, null, Modifier.size(13.dp), tint = Pdm.Faint)
                Spacer(Modifier.width(Space.sm))
                Box(Modifier.weight(1f)) {
                    if (address.isEmpty()) {
                        Text(
                            text = "Search or enter address",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pdm.Faint
                        )
                    }
                    BasicTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            editing = true
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = Pdm.Text
                        ),
                        cursorBrush = SolidColor(Pdm.White),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = {
                            val target = normalise(address)
                            if (target != null) {
                                webView.loadUrl(target)
                                editing = false
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.width(Space.sm))
            IconCircle(
                icon = if (state.loading) PdmIcons.Close else PdmIcons.Refresh,
                contentDescription = "Reload",
                onClick = {
                    if (state.loading) webView.stopLoading() else webView.reload()
                },
                size = 34.dp,
                iconSize = 14.dp
            )
            Spacer(Modifier.width(Space.xs))
            IconCircle(
                icon = PdmIcons.Stack,
                contentDescription = "Menu",
                onClick = { showMenu = !showMenu },
                size = 34.dp,
                iconSize = 14.dp
            )
        }

        if (state.loading && state.progress in 1..99) {
            PdmProgress(value = state.progress / 100f, height = 2.dp)
        } else {
            Hairline()
        }

        Box(Modifier.weight(1f)) {
            AndroidView(
                factory = {
                    webRef = webView
                    webView
                },
                modifier = Modifier.fillMaxSize()
            )

            if (state.url.isBlank()) {
                BrowserStart(
                    adBlockEnabled = adBlockEnabled,
                    blockedDomains = if (AdBlock.isLoaded) AdBlock.size else 0,
                    onGo = { query ->
                        normalise(query)?.let { webView.loadUrl(it) }
                    }
                )
            }

            if (showMenu) {
                BrowserMenu(
                    canGoBack = state.canGoBack,
                    canGoForward = state.canGoForward,
                    adBlockEnabled = adBlockEnabled,
                    blocked = state.blocked,
                    onBack = { webView.goBack(); showMenu = false },
                    onForward = { webView.goForward(); showMenu = false },
                    onLinks = {
                        showMenu = false
                        webView.evaluateJavascript(COLLECT_LINKS) { raw ->
                            pageLinks = parseLinks(raw, state.url)
                            showLinks = true
                        }
                    },
                    onDownloads = { showMenu = false; onOpenDownloads() }
                )
            }
        }

        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.md, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconCircle(
                icon = PdmIcons.Back,
                contentDescription = "Back",
                onClick = { if (webView.canGoBack()) webView.goBack() },
                size = 36.dp,
                iconSize = 15.dp,
                tint = if (state.canGoBack) Pdm.Text else Pdm.Faint
            )
            IconCircle(
                icon = PdmIcons.Back,
                contentDescription = "Forward",
                onClick = { if (webView.canGoForward()) webView.goForward() },
                size = 36.dp,
                iconSize = 15.dp,
                tint = if (state.canGoForward) Pdm.Text else Pdm.Faint,
                modifier = Modifier.rotate(180f)
            )
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .background(Pdm.Surface, RoundedCornerShape(Radius.sm))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.sm))
                    .clickable { showMenu = true }
                    .padding(horizontal = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PdmIcons.Shield, null, Modifier.size(13.dp), tint = if (adBlockEnabled) Pdm.Text else Pdm.Faint)
                Spacer(Modifier.width(Space.sm))
                Text(
                    text = if (adBlockEnabled) "${state.blocked} blocked" else "AdBlock off",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.3.sp),
                    color = if (adBlockEnabled) Pdm.Muted else Pdm.Faint
                )
            }
            IconCircle(
                icon = PdmIcons.Link,
                contentDescription = "Links on page",
                onClick = {
                    webView.evaluateJavascript(COLLECT_LINKS) { raw ->
                        pageLinks = parseLinks(raw, state.url)
                        showLinks = true
                    }
                },
                size = 36.dp,
                iconSize = 15.dp
            )
        }
    }

    pendingLink?.let { link ->
        LinkSheet(
            url = link.url,
            linkText = link.text,
            defaultConnections = defaultConnections,
            onDismiss = { pendingLink = null },
            onCopy = { pendingLink = null },
            onStart = { url, connections ->
                pendingLink = null
                onEnqueue(listOf(url), connections, true)
            },
            onQueue = { url, connections ->
                pendingLink = null
                onEnqueue(listOf(url), connections, false)
            }
        )
    }

    if (showLinks) {
        LinkPickerSheet(
            links = pageLinks,
            onDismiss = { showLinks = false },
            onAdd = { urls, startNow ->
                showLinks = false
                onEnqueue(urls, defaultConnections, startNow)
            }
        )
    }
}

@Composable
private fun BrowserStart(adBlockEnabled: Boolean, blockedDomains: Int, onGo: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Pdm.Ink)
            .padding(Space.page),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Browser", style = MaterialTheme.typography.displayMedium, color = Pdm.Text)
        Spacer(Modifier.height(Space.xs))
        Text(
            "Any link you long-press can be sent straight to the download engine.",
            style = MaterialTheme.typography.bodyMedium,
            color = Pdm.Muted
        )
        Spacer(Modifier.height(Space.xl))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Pdm.Surface, RoundedCornerShape(Radius.md))
                .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
                .padding(horizontal = Space.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(PdmIcons.Link, null, Modifier.size(15.dp), tint = Pdm.Faint)
            Spacer(Modifier.width(Space.md))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("example.com", style = MaterialTheme.typography.bodyMedium, color = Pdm.Faint)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = Pdm.Text),
                    cursorBrush = SolidColor(Pdm.White),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { onGo(query) }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        Text(
            text = "AdBlock · ${if (adBlockEnabled) "$blockedDomains domains blocked" else "disabled"}",
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint
        )
    }
}

@Composable
private fun BrowserMenu(
    canGoBack: Boolean,
    canGoForward: Boolean,
    adBlockEnabled: Boolean,
    blocked: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onLinks: () -> Unit,
    onDownloads: () -> Unit
) {
    Column(
        modifier = Modifier
            .padding(Space.md)
            .fillMaxWidth()
            .background(Pdm.Surface, RoundedCornerShape(Radius.md))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
            .padding(vertical = Space.xs)
    ) {
        MenuItem("History back", canGoBack, onBack)
        MenuItem("History forward", canGoForward, onForward)
        Hairline(color = Pdm.HairSoft)
        MenuItem("Links on this page", true, onLinks)
        MenuItem("Downloads", true, onDownloads)
        Hairline(color = Pdm.HairSoft)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.lg, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(PdmIcons.Shield, null, Modifier.size(14.dp), tint = Pdm.Muted)
            Spacer(Modifier.width(Space.md))
            Text(
                text = if (adBlockEnabled) "AdBlock is on" else "AdBlock is off",
                style = MaterialTheme.typography.titleMedium,
                color = Pdm.Text,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$blocked blocked",
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )
        }
    }
}

@Composable
private fun MenuItem(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = if (enabled) Pdm.Text else Pdm.Faint,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Space.lg, vertical = 12.dp)
    )
}

private fun normalise(input: String): String? {
    val value = input.trim()
    if (value.isEmpty()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    return if (value.contains('.') && !value.contains(' ')) "https://$value"
    else "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(value, "UTF-8")
}

private fun parseLinks(raw: String?, currentUrl: String): List<LinkInfo> {
    if (raw.isNullOrBlank() || raw.startsWith("null")) return emptyList()
    return runCatching {
        val inner = JSONTokener(raw).nextValue() as? String ?: return emptyList()
        val array = JSONArray(inner)
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val url = obj.optString("u")
            if (url.isBlank() || url == currentUrl) return@mapNotNull null
            LinkInfo(
                url = url,
                fileName = com.picxy.download.manager.util.UrlKit.guessName(url),
                mime = com.picxy.download.manager.util.UrlKit.guessMime(
                    com.picxy.download.manager.util.UrlKit.guessName(url)
                ),
                text = obj.optString("t")
            )
        }.distinctBy { it.url }.take(200)
    }.getOrDefault(emptyList())
}

private const val BIND_LONG_PRESS = """
(function(){
  if (window.__pdmBound) return;
  window.__pdmBound = true;
  document.addEventListener('contextmenu', function(e){
    var n = e.target;
    while (n && n.tagName !== 'A') n = n.parentElement;
    if (n && n.href) {
      try { PDM.onLongPress(n.href, (n.textContent||'').trim().slice(0,160)); } catch (err) {}
      e.preventDefault();
    }
  }, true);
})();
"""

private const val COLLECT_LINKS = """
(function(){
  try {
    var out = [];
    var nodes = document.querySelectorAll('a[href]');
    for (var i = 0; i < nodes.length && out.length < 300; i++) {
      var u = nodes[i].href;
      if (u && /^https?:/i.test(u)) {
        out.push({u: u, t: (nodes[i].textContent||'').trim().replace(/\s+/g,' ').slice(0,120)});
      }
    }
    return JSON.stringify(out);
  } catch (e) { return '[]'; }
})();
"""
