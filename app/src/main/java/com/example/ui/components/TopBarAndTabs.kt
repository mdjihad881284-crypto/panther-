package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Terminal as CmdIcon
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CodeLanguage
import com.example.data.EditorSettings
import com.example.data.OpenTab
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun IdeTopBar(
    activeTab: OpenTab?,
    showMenuButton: Boolean,
    settings: EditorSettings,
    onOpenSidebar: () -> Unit,
    onRunPreview: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onSaveAll: () -> Unit,
    onToggleFind: (Boolean) -> Unit,
    onFormatCode: () -> Unit,
    onGoToLine: () -> Unit,
    onImportFile: () -> Unit,
    onExportFile: () -> Unit,
    onShareFile: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onToggleLineNumbers: () -> Unit,
    onToggleSymbolBar: () -> Unit,
    onToggleMinimap: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onToggleZenMode: () -> Unit,
    onRevertFile: () -> Unit,
    onToggleComment: () -> Unit,
    onDuplicateLine: () -> Unit
) {
    val palette = EditorPalette
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.chromeBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onOpenSidebar,
                    modifier = Modifier.testTag("sidebar_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = stringResource(R.string.cd_open_sidebar),
                        tint = palette.textPrimary
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }

            // Brand / active file info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = activeTab?.name ?: "CodeCraft",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeTab?.isDirty == true) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.dirtyDot)
                        )
                    }
                }
                Text(
                    text = activeTab?.relativePath ?: "Mobile IDE Workspace",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onUndo,
                enabled = activeTab?.canUndo == true,
                modifier = Modifier.testTag("undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = stringResource(R.string.cd_undo),
                    tint = if (activeTab?.canUndo == true) palette.textPrimary else palette.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onRedo,
                enabled = activeTab?.canRedo == true,
                modifier = Modifier.testTag("redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = stringResource(R.string.cd_redo),
                    tint = if (activeTab?.canRedo == true) palette.textPrimary else palette.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenCommandPalette,
                modifier = Modifier.testTag("command_palette_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Open command palette",
                        tint = palette.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            IconButton(
                onClick = onRunPreview,
                enabled = activeTab != null,
                modifier = Modifier.testTag("run_preview_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (activeTab != null) palette.success.copy(alpha = 0.16f)
                            else palette.border.copy(alpha = 0.3f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_run_preview),
                        tint = if (activeTab != null) palette.success else palette.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = palette.textPrimary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.panelBg
                ) {
                    DropdownMenuItem(
                        text = { Text("Save file", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Save, null, tint = palette.accent) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onSave() }
                    )
                    DropdownMenuItem(
                        text = { Text("Save all open tabs", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Save, null, tint = palette.textMuted) },
                        onClick = { menuExpanded = false; onSaveAll() }
                    )
                    HorizontalDivider(color = palette.border)
                    DropdownMenuItem(
                        text = { Text("Find & replace", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onToggleFind(true) }
                    )
                    DropdownMenuItem(
                        text = { Text("Format code", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.AutoFixHigh, null, tint = palette.type) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onFormatCode() }
                    )
                    DropdownMenuItem(
                        text = { Text("Go to line…", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.FormatListNumbered, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onGoToLine() }
                    )
                    HorizontalDivider(color = palette.border)
                    DropdownMenuItem(
                        text = { Text("Toggle comment", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Terminal, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onToggleComment() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate line", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onDuplicateLine() }
                    )
                    DropdownMenuItem(
                        text = { Text("Revert unsaved changes", color = palette.error) },
                        leadingIcon = { Icon(Icons.Default.Restore, null, tint = palette.error) },
                        enabled = activeTab?.isDirty == true,
                        onClick = { menuExpanded = false; onRevertFile() }
                    )
                    HorizontalDivider(color = palette.border)
                    DropdownMenuItem(
                        text = { Text(if (settings.wordWrap) "Disable word wrap" else "Enable word wrap", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.WrapText, null, tint = if (settings.wordWrap) palette.accent else palette.textMuted) },
                        onClick = { menuExpanded = false; onToggleWordWrap() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.showMinimap) "Hide minimap" else "Show minimap", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Map, null, tint = if (settings.showMinimap) palette.accent else palette.textMuted) },
                        onClick = { menuExpanded = false; onToggleMinimap() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.showLineNumbers) "Hide line numbers" else "Show line numbers", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.FormatListNumbered, null, tint = if (settings.showLineNumbers) palette.accent else palette.textMuted) },
                        onClick = { menuExpanded = false; onToggleLineNumbers() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.showSymbolBar) "Hide symbol bar" else "Show symbol bar", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Keyboard, null, tint = if (settings.showSymbolBar) palette.accent else palette.textMuted) },
                        onClick = { menuExpanded = false; onToggleSymbolBar() }
                    )
                    DropdownMenuItem(
                        text = { Text("Zen Focus Mode", color = palette.accent) },
                        leadingIcon = { Icon(Icons.Default.Fullscreen, null, tint = palette.accent) },
                        onClick = { menuExpanded = false; onToggleZenMode() }
                    )
                    HorizontalDivider(color = palette.border)
                    DropdownMenuItem(
                        text = { Text("Import from device…", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.FileOpen, null, tint = palette.textMuted) },
                        onClick = { menuExpanded = false; onImportFile() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export file…", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Download, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onExportFile() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share file", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Share, null, tint = palette.textMuted) },
                        enabled = activeTab != null,
                        onClick = { menuExpanded = false; onShareFile() }
                    )
                }
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)
    }
}

@Composable
fun OpenTabsStrip(
    tabs: List<OpenTab>,
    activeTabPath: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewFile: () -> Unit
) {
    val palette = EditorPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.sidebarBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isActive = tab.relativePath == activeTabPath
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(if (isActive) palette.editorBg else palette.sidebarBg)
                        .clickable { onSelectTab(tab.relativePath) }
                        .testTag("tab_${tab.name}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.fillMaxHeight()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (isActive) palette.accent else palette.sidebarBg)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LanguageBadge(language = tab.language)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.name,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) palette.textPrimary else palette.textMuted,
                                maxLines = 1
                            )
                            if (tab.isDirty) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.dirtyDot)
                                )
                            }
                            IconButton(
                                onClick = { onCloseTab(tab.relativePath) },
                                modifier = Modifier.testTag("close_tab_${tab.name}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cd_close_tab),
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.border.copy(alpha = 0.7f))
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.border)
        )
        IconButton(
            onClick = onNewFile,
            modifier = Modifier.testTag("new_file_tab_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_new_file),
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    HorizontalDivider(color = palette.border, thickness = 1.dp)
}

@Composable
fun LanguageBadge(language: CodeLanguage, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(language.badgeColor.copy(alpha = 0.18f))
            .border(0.5.dp, language.badgeColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = language.shortBadge,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = language.badgeColor
        )
    }
}

@Composable
fun EditorStatusBar(
    activeTab: OpenTab?,
    errorCount: Int,
    warningCount: Int,
    tabSize: Int,
    useSpaces: Boolean,
    isPanelExpanded: Boolean,
    onTogglePanel: () -> Unit,
    onOpenProblems: () -> Unit = onTogglePanel,
    onGoToLine: () -> Unit,
    onPickLanguage: () -> Unit,
    diffAdded: Int = 0,
    diffRemoved: Int = 0
) {
    val palette = EditorPalette
    val cursor = activeTab?.cursorLineCol ?: (1 to 1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(palette.chromeBg)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        when {
                            errorCount > 0 -> palette.error.copy(alpha = 0.16f)
                            warningCount > 0 -> palette.warning.copy(alpha = 0.14f)
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        }
                    )
                    .clickable(onClick = if (errorCount > 0 || warningCount > 0) onOpenProblems else onTogglePanel)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("status_panel_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = stringResource(R.string.cd_toggle_panel),
                    tint = when {
                        errorCount > 0 -> palette.error
                        warningCount > 0 -> palette.warning
                        isPanelExpanded -> palette.accent
                        else -> palette.textMuted
                    },
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${errorCount}E",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = if (errorCount > 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (errorCount > 0) palette.error else palette.textMuted
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${warningCount}W",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = if (warningCount > 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (warningCount > 0) palette.warning else palette.textMuted
                )
            }

            if (activeTab != null) {
                Text(
                    text = "Ln ${cursor.first}, Col ${cursor.second}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = palette.textMuted,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onGoToLine)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (diffAdded > 0 || diffRemoved > 0) {
                Text(
                    text = "+$diffAdded -$diffRemoved",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.dirtyDot,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (useSpaces) "SPC:$tabSize" else "TAB",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            if (activeTab != null) {
                Text(
                    text = activeTab.language.displayName,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onPickLanguage)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("language_picker_chip")
                )
            }
        }
    }
}

@Composable
fun EditorBreadcrumbsBar(
    relativePath: String,
    diffAdded: Int,
    diffRemoved: Int,
    onOpenPalette: () -> Unit,
    onToggleZen: () -> Unit
) {
    val palette = EditorPalette
    val segments = relativePath.split('/').filter { it.isNotBlank() }
    Column(modifier = Modifier.fillMaxWidth().background(palette.editorBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "workspace",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    color = palette.textMuted
                )
                segments.forEachIndexed { idx, seg ->
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textMuted.copy(alpha = 0.6f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = seg,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = if (idx == segments.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (idx == segments.lastIndex) palette.textPrimary else palette.textMuted
                    )
                }
                if (diffAdded > 0 || diffRemoved > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.dirtyDot.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "Modified +$diffAdded/-$diffRemoved",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = palette.dirtyDot
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(5.dp))
                    .clickable(onClick = onOpenPalette)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⌘ Cmd",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = palette.accent
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleZen)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("zen_mode_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Enter Zen Focus Mode",
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        HorizontalDivider(color = palette.border.copy(alpha = 0.45f), thickness = 1.dp)
    }
}
