package com.example.ui.components

import android.annotation.SuppressLint
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.BottomPanelTab
import com.example.data.ConsoleEntry
import com.example.data.ConsoleLevel
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun BottomOutputPanel(
    activeTab: BottomPanelTab,
    previewHtml: String,
    previewVersion: Int,
    previewSourcePath: String,
    consoleLogs: List<ConsoleEntry>,
    diagnostics: List<DiagnosticItem>,
    isMaximized: Boolean,
    onSelectTab: (BottomPanelTab) -> Unit,
    onToggleMaximize: () -> Unit,
    onRefreshPreview: () -> Unit,
    onClearConsole: () -> Unit,
    onJumpToLine: (Int) -> Unit,
    onDiagnosticClick: (DiagnosticItem) -> Unit = { onJumpToLine(it.line) },
    onConsoleMessage: (ConsoleLevel, String, String) -> Unit,
    onClosePanel: () -> Unit,
    onShowToast: (String) -> Unit,
    onResizeDeltaDp: (Float) -> Unit = {},
    onInterceptRequest: (String) -> WebResourceResponse? = { null },
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.panelBg)
    ) {
        // Draggable Resize Handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(palette.chromeBg)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val deltaDp = -dragAmount / density.density
                        onResizeDeltaDp(deltaDp)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent.copy(alpha = 0.55f))
            )
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Panel Tab Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(palette.chromeBg)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomPanelTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val badgeCount = when (tab) {
                        BottomPanelTab.CONSOLE -> consoleLogs.size
                        BottomPanelTab.PROBLEMS -> diagnostics.size
                        BottomPanelTab.PREVIEW -> 0
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("panel_tab_${tab.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.accent else palette.textMuted
                        )
                        if (badgeCount > 0) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (tab == BottomPanelTab.PROBLEMS && diagnostics.any { it.severity == DiagnosticSeverity.ERROR }) {
                                            palette.error.copy(alpha = 0.22f)
                                        } else {
                                            palette.activeLineBg
                                        }
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "$badgeCount",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    color = if (tab == BottomPanelTab.PROBLEMS && diagnostics.any { it.severity == DiagnosticSeverity.ERROR }) {
                                        palette.error
                                    } else {
                                        palette.textMuted
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (activeTab == BottomPanelTab.PREVIEW) {
                IconButton(onClick = onRefreshPreview, modifier = Modifier.testTag("refresh_preview_button")) {
                    Icon(Icons.Default.Refresh, stringResource(R.string.cd_refresh_preview), tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
            } else if (activeTab == BottomPanelTab.CONSOLE) {
                IconButton(
                    onClick = {
                        val dumped = consoleLogs.joinToString("\n") { "[${it.timestamp}] ${it.level.name}: ${it.message}" }
                        clipboard.setText(AnnotatedString(dumped))
                        onShowToast("Console copied")
                    },
                    enabled = consoleLogs.isNotEmpty()
                ) {
                    Icon(Icons.Default.ContentCopy, stringResource(R.string.cd_copy_console), tint = palette.textMuted, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onClearConsole, modifier = Modifier.testTag("clear_console_button")) {
                    Icon(Icons.Default.DeleteSweep, stringResource(R.string.cd_clear_console), tint = palette.textMuted, modifier = Modifier.size(18.dp))
                }
            }

            IconButton(onClick = onToggleMaximize) {
                Icon(
                    imageVector = if (isMaximized) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                    contentDescription = if (isMaximized) "Restore panel size" else "Maximize panel",
                    tint = palette.textMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(onClick = onClosePanel) {
                Icon(Icons.Default.Close, "Close panel", tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(palette.panelBg)) {
            LivePreviewWebView(
                html = previewHtml,
                version = previewVersion,
                sourcePath = previewSourcePath,
                isVisible = activeTab == BottomPanelTab.PREVIEW,
                onConsoleMessage = onConsoleMessage,
                onInterceptRequest = onInterceptRequest,
                modifier = Modifier.fillMaxSize()
            )
            if (activeTab == BottomPanelTab.CONSOLE) {
                Box(modifier = Modifier.fillMaxSize().background(palette.panelBg)) {
                    ConsoleOutputList(
                        logs = consoleLogs,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (activeTab == BottomPanelTab.PROBLEMS) {
                Box(modifier = Modifier.fillMaxSize().background(palette.panelBg)) {
                    DiagnosticsList(
                        items = diagnostics,
                        onDiagnosticClick = onDiagnosticClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LivePreviewWebView(
    html: String,
    version: Int,
    sourcePath: String,
    isVisible: Boolean,
    onConsoleMessage: (ConsoleLevel, String, String) -> Unit,
    onInterceptRequest: (String) -> WebResourceResponse? = { null },
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    val currentIntercept by rememberUpdatedState(onInterceptRequest)
    val baseUrl = remember(sourcePath) {
        val dir = sourcePath.replace('\\', '/').substringBeforeLast('/', "")
        if (dir.isEmpty()) "https://codecraft.local/" else "https://codecraft.local/$dir/"
    }
    if (html.isBlank()) {
        if (isVisible) {
            Box(
                modifier = modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tap the Play button to preview HTML, CSS, JS, TS, SQL, Markdown, or JSON.",
                    color = palette.textMuted,
                    fontSize = 12.5.sp
                )
            }
        }
        return
    }
    val bgArgb = remember(palette.editorBg) { palette.editorBg.toArgb() }
    AndroidView(
        modifier = modifier.fillMaxSize().testTag("live_preview_webview"),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(bgArgb)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString() ?: return null
                        return currentIntercept(url) ?: super.shouldInterceptRequest(view, request)
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage?): Boolean {
                        if (msg != null) {
                            val lvl = when (msg.messageLevel()) {
                                ConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                                ConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                                ConsoleMessage.MessageLevel.DEBUG, ConsoleMessage.MessageLevel.TIP -> ConsoleLevel.INFO
                                else -> ConsoleLevel.LOG
                            }
                            onConsoleMessage(lvl, msg.message(), sourcePath.ifBlank { "Preview" })
                        }
                        return true
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun log(level: String, message: String) {
                            val lvl = when (level.lowercase()) {
                                "error" -> ConsoleLevel.ERROR
                                "warn" -> ConsoleLevel.WARN
                                "info" -> ConsoleLevel.INFO
                                else -> ConsoleLevel.LOG
                            }
                            post { onConsoleMessage(lvl, message, sourcePath.ifBlank { "Preview" }) }
                        }
                    },
                    "CodeCraftBridge"
                )
                tag = -1
            }
        },
        update = { webView ->
            webView.setBackgroundColor(bgArgb)
            webView.visibility = if (isVisible) View.VISIBLE else View.INVISIBLE
            val loadedVer = (webView.tag as? Int) ?: -1
            if (loadedVer != version) {
                webView.tag = version
                webView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
            }
        }
    )
}

@Composable
private fun ConsoleOutputList(
    logs: List<ConsoleEntry>,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    val listState = rememberLazyListState()
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) listState.animateScrollToItem(logs.lastIndex)
    }
    if (logs.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("Console is clear. Logs from JS & Live Preview appear here.", color = palette.textMuted, fontSize = 12.sp)
        }
        return
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(logs, key = { it.id }) { entry ->
            val color = when (entry.level) {
                ConsoleLevel.ERROR -> palette.error
                ConsoleLevel.WARN -> palette.warning
                ConsoleLevel.INFO -> palette.type
                ConsoleLevel.LOG -> palette.textPrimary
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (entry.level == ConsoleLevel.ERROR) palette.error.copy(alpha = 0.12f)
                        else palette.editorBg
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = entry.timestamp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = palette.textMuted
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entry.message,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    color = color,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsList(
    items: List<DiagnosticItem>,
    onDiagnosticClick: (DiagnosticItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    if (items.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("No problems detected in active file.", color = palette.success, fontSize = 12.5.sp)
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(items) { item ->
            val color = when (item.severity) {
                DiagnosticSeverity.ERROR -> palette.error
                DiagnosticSeverity.WARNING -> palette.warning
                DiagnosticSeverity.INFO -> palette.type
            }
            val icon = when (item.severity) {
                DiagnosticSeverity.ERROR -> Icons.Default.ErrorOutline
                DiagnosticSeverity.WARNING -> Icons.Default.WarningAmber
                DiagnosticSeverity.INFO -> Icons.Default.Info
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (item.severity == DiagnosticSeverity.ERROR) palette.error.copy(alpha = 0.08f)
                        else palette.editorBg
                    )
                    .clickable { onDiagnosticClick(item) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("problem_item_ln_${item.line}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.message,
                    fontSize = 12.sp,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ln ${item.line}:${item.column}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = if (item.severity == DiagnosticSeverity.ERROR) FontWeight.Bold else FontWeight.Normal,
                    color = if (item.severity == DiagnosticSeverity.ERROR) palette.error else palette.textMuted
                )
            }
        }
    }
}
