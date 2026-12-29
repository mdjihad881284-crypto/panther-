package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.CodeLanguage
import com.example.data.ConsoleEntry
import com.example.data.ConsoleLevel
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullScreenPreviewScreen(
    sourcePath: String,
    language: CodeLanguage,
    html: String,
    version: Int,
    consoleLogs: List<ConsoleEntry>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onClearConsole: () -> Unit,
    onConsoleMessage: (ConsoleLevel, String, String) -> Unit,
    onShowToast: (String) -> Unit,
    onInterceptRequest: (String) -> WebResourceResponse? = { null }
) {
    val currentIntercept by rememberUpdatedState(onInterceptRequest)
    val baseUrl = remember(sourcePath) {
        val dir = sourcePath.replace('\\', '/').substringBeforeLast('/', "")
        if (dir.isEmpty()) "https://codecraft.local/" else "https://codecraft.local/$dir/"
    }
    val palette = EditorPalette
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Preview, 1 = Console
    val errorCount = remember(consoleLogs) { consoleLogs.count { it.level == ConsoleLevel.ERROR } }
    val bgArgb = remember(palette.editorBg) { palette.editorBg.toArgb() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.editorBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("fullscreen_preview_screen")
    ) {
        // Dedicated Full-Screen Preview Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(palette.chromeBg)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("preview_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to editor",
                    tint = palette.textPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageBadge(language = language)
                    Text(
                        text = sourcePath.substringAfterLast('/').ifBlank { "Preview" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${language.runModeLabel} • ${sourcePath.ifBlank { "workspace" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selectedTab == 1) {
                IconButton(
                    onClick = {
                        val dumped = consoleLogs.joinToString("\n") { "[${it.timestamp}] ${it.level.name}: ${it.message}" }
                        clipboard.setText(AnnotatedString(dumped))
                        onShowToast("Console copied")
                    },
                    enabled = consoleLogs.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_console),
                        tint = palette.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onClearConsole,
                    modifier = Modifier.testTag("preview_clear_console_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_console),
                        tint = palette.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("preview_refresh_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_preview),
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Compact Output Mode Switcher: Preview | Console
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.sidebarBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreviewModeTab(
                label = "Preview",
                icon = Icons.Default.Web,
                selected = selectedTab == 0,
                badgeText = null,
                isErrorBadge = false,
                onClick = { selectedTab = 0 },
                modifier = Modifier.weight(1f).testTag("fullscreen_tab_preview")
            )
            PreviewModeTab(
                label = "Console",
                icon = Icons.Default.Terminal,
                selected = selectedTab == 1,
                badgeText = if (consoleLogs.isNotEmpty()) "${consoleLogs.size}" else null,
                isErrorBadge = errorCount > 0,
                onClick = { selectedTab = 1 },
                modifier = Modifier.weight(1f).testTag("fullscreen_tab_console")
            )
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Keep WebView permanently mounted so switching Console <-> Preview NEVER destroys state or flashes black!
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(palette.editorBg)) {
            AndroidView(
                modifier = Modifier.fillMaxSize().testTag("fullscreen_preview_webview"),
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(bgArgb)
                        isVerticalScrollBarEnabled = true
                        isHorizontalScrollBarEnabled = true
                        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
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
                    webView.setBackgroundColor(if (bgArgb != 0) bgArgb else AndroidColor.DKGRAY)
                    // Toggle visibility instead of removing from view hierarchy
                    webView.visibility = if (selectedTab == 0) View.VISIBLE else View.INVISIBLE
                    val loadedVer = (webView.tag as? Int) ?: -1
                    if (loadedVer != version && html.isNotEmpty()) {
                        webView.tag = version
                        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                    }
                }
            )

            // Console layer sits cleanly on top when selected, keeping WebView alive underneath
            if (selectedTab == 1) {
                val listState = rememberLazyListState()
                LaunchedEffect(consoleLogs.size) {
                    if (consoleLogs.isNotEmpty()) listState.animateScrollToItem(consoleLogs.lastIndex)
                }
                Box(modifier = Modifier.fillMaxSize().background(palette.editorBg)) {
                    if (consoleLogs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No console output yet. Logs and errors from HTML/JS/TS runs appear here.",
                                color = palette.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(consoleLogs, key = { it.id }) { entry ->
                                val color = when (entry.level) {
                                    ConsoleLevel.ERROR -> palette.error
                                    ConsoleLevel.WARN -> palette.warning
                                    ConsoleLevel.INFO -> palette.type
                                    ConsoleLevel.LOG -> palette.textPrimary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (entry.level == ConsoleLevel.ERROR) palette.error.copy(alpha = 0.14f)
                                            else palette.chromeBg
                                        )
                                        .border(
                                            0.6.dp,
                                            if (entry.level == ConsoleLevel.ERROR) palette.error.copy(alpha = 0.35f)
                                            else palette.border,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = entry.timestamp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = palette.textMuted
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry.message,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = color,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badgeText: String?,
    isErrorBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) palette.accentContainer else palette.editorBg)
            .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.accent else palette.textMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.textMuted
        )
        if (badgeText != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isErrorBadge) palette.error.copy(alpha = 0.22f) else palette.chromeBg)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = badgeText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isErrorBadge) palette.error else palette.textMuted
                )
            }
        }
    }
}
