package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CodeSnippet
import com.example.data.EditorSettings
import com.example.data.FileNode
import com.example.data.OutlineSymbol
import com.example.data.SearchMatch
import com.example.data.SidebarTab
import com.example.data.WorkspaceStats
import com.example.editor.SnippetLibrary
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SidebarPanel(
    activeTab: SidebarTab,
    fileTree: List<FileNode>,
    expandedDirs: Set<String>,
    activeFilePath: String?,
    dirtyPaths: Set<String> = emptySet(),
    explorerFilter: String = "",
    onExplorerFilterChange: (String) -> Unit = {},
    searchQuery: String,
    searchCaseSensitive: Boolean,
    searchResults: List<SearchMatch>,
    isSearching: Boolean,
    outlineSymbols: List<OutlineSymbol>,
    stats: WorkspaceStats,
    settings: EditorSettings,
    showCloseButton: Boolean,
    onSelectSidebarTab: (SidebarTab) -> Unit,
    onCloseSidebar: () -> Unit,
    onToggleDir: (String) -> Unit,
    onOpenFile: (String, Int?) -> Unit,
    onNewFile: (String) -> Unit,
    onNewFolder: (String) -> Unit,
    onRenameNode: (FileNode) -> Unit,
    onDuplicateFile: (FileNode) -> Unit,
    onDeleteNode: (FileNode) -> Unit,
    onImportFile: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearchCase: () -> Unit,
    onInsertSnippet: (CodeSnippet) -> Unit,
    onJumpToLine: (Int) -> Unit,
    onUpdateSettings: ((EditorSettings) -> EditorSettings) -> Unit,
    onRequestResetWorkspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.sidebarBg)
    ) {
        // Activity Rail
        Column(
            modifier = Modifier
                .width(52.dp)
                .fillMaxHeight()
                .background(palette.chromeBg)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SidebarTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    SidebarTab.EXPLORER -> if (selected) Icons.Default.Folder else Icons.Outlined.Folder
                    SidebarTab.SEARCH -> if (selected) Icons.Default.Search else Icons.Outlined.Search
                    SidebarTab.WIDGETS -> if (selected) Icons.Default.Widgets else Icons.Outlined.Widgets
                    SidebarTab.STATS -> if (selected) Icons.Default.Analytics else Icons.Outlined.Analytics
                    SidebarTab.SETTINGS -> if (selected) Icons.Default.Settings else Icons.Outlined.Settings
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onSelectSidebarTab(tab) }
                        .testTag("sidebar_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(3.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                                .background(palette.accent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accentContainer else palette.chromeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (selected) palette.accent else palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.border)
        )

        // Active Sidebar Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeTab.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    ),
                    color = palette.textMuted,
                    modifier = Modifier.weight(1f)
                )
                if (activeTab == SidebarTab.EXPLORER) {
                    IconButton(onClick = { onNewFile("") }, modifier = Modifier.testTag("explorer_new_file")) {
                        Icon(Icons.Default.NoteAdd, stringResource(R.string.cd_new_file), tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onNewFolder("") }, modifier = Modifier.testTag("explorer_new_folder")) {
                        Icon(Icons.Default.CreateNewFolder, stringResource(R.string.cd_new_folder), tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onImportFile, modifier = Modifier.testTag("explorer_import")) {
                        Icon(Icons.Default.FileOpen, "Import file", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                }
                if (showCloseButton) {
                    IconButton(onClick = onCloseSidebar) {
                        Icon(Icons.Default.Close, stringResource(R.string.cd_close_sidebar), tint = palette.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)

            when (activeTab) {
                SidebarTab.EXPLORER -> ExplorerTabContent(
                    fileTree = fileTree,
                    expandedDirs = expandedDirs,
                    activeFilePath = activeFilePath,
                    dirtyPaths = dirtyPaths,
                    filterQuery = explorerFilter,
                    onFilterChange = onExplorerFilterChange,
                    onToggleDir = onToggleDir,
                    onOpenFile = { onOpenFile(it, null) },
                    onNewFileIn = onNewFile,
                    onNewFolderIn = onNewFolder,
                    onRename = onRenameNode,
                    onDuplicate = onDuplicateFile,
                    onDelete = onDeleteNode
                )
                SidebarTab.SEARCH -> SearchTabContent(
                    query = searchQuery,
                    caseSensitive = searchCaseSensitive,
                    results = searchResults,
                    isSearching = isSearching,
                    onQueryChange = onSearchQueryChange,
                    onToggleCase = onToggleSearchCase,
                    onOpenMatch = { match -> onOpenFile(match.relativePath, match.line) }
                )
                SidebarTab.WIDGETS -> WidgetsTabContent(
                    outlineSymbols = outlineSymbols,
                    onJumpToLine = onJumpToLine,
                    onInsertSnippet = onInsertSnippet
                )
                SidebarTab.STATS -> StatsTabContent(
                    stats = stats,
                    recentFiles = settings.recentFiles,
                    onOpenFile = { onOpenFile(it, null) }
                )
                SidebarTab.SETTINGS -> SettingsTabContent(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onRequestResetWorkspace = onRequestResetWorkspace
                )
            }
        }
    }
}

@Composable
private fun ExplorerTabContent(
    fileTree: List<FileNode>,
    expandedDirs: Set<String>,
    activeFilePath: String?,
    dirtyPaths: Set<String>,
    filterQuery: String,
    onFilterChange: (String) -> Unit,
    onToggleDir: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onNewFileIn: (String) -> Unit,
    onNewFolderIn: (String) -> Unit,
    onRename: (FileNode) -> Unit,
    onDuplicate: (FileNode) -> Unit,
    onDelete: (FileNode) -> Unit
) {
    val palette = EditorPalette
    val displayedTree = remember(fileTree, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) fileTree
        else fileTree.filter { it.name.lowercase().contains(q) || it.relativePath.lowercase().contains(q) }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Filter Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.editorBg)
                .border(0.8.dp, palette.border, RoundedCornerShape(7.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (filterQuery.isEmpty()) {
                    Text("Filter files…", color = palette.textMuted, fontSize = 11.5.sp)
                }
                BasicTextField(
                    value = filterQuery,
                    onValueChange = onFilterChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth().testTag("explorer_filter_input")
                )
            }
            if (filterQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear filter",
                    tint = palette.textMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { onFilterChange("") }
                )
            }
        }

        if (displayedTree.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (filterQuery.isNotEmpty()) "No matching files." else "No files yet. Tap + to create one.",
                    color = palette.textMuted,
                    fontSize = 13.sp
                )
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(displayedTree, key = { it.relativePath }) { node ->
                var menuOpen by remember { mutableStateOf(false) }
                val isActive = !node.isDirectory && node.relativePath == activeFilePath
                val isDirty = !node.isDirectory && node.relativePath in dirtyPaths
                val isExpanded = node.isDirectory && node.relativePath in expandedDirs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(if (isActive) palette.accentContainer.copy(alpha = 0.7f) else palette.sidebarBg)
                        .clickable {
                            if (node.isDirectory) onToggleDir(node.relativePath) else onOpenFile(node.relativePath)
                        }
                        .padding(start = (10 + node.depth * 14).dp, end = 2.dp)
                        .testTag("file_item_${node.name}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (node.isDirectory) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                        LanguageBadge(language = node.language)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = node.name,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (isActive || node.isDirectory) FontWeight.Medium else FontWeight.Normal,
                            color = if (isDirty) palette.dirtyDot else if (isActive) palette.accent else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!node.isDirectory) {
                            Text(
                                text = formatFileSize(node.sizeBytes),
                                fontSize = 10.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                    if (isDirty) {
                        Text(
                            text = "M",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.dirtyDot,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "File options for ${node.name}",
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = palette.panelBg
                    ) {
                        if (node.isDirectory) {
                            DropdownMenuItem(
                                text = { Text("New file here", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.NoteAdd, null, tint = palette.accent) },
                                onClick = { menuOpen = false; onNewFileIn(node.relativePath) }
                            )
                            DropdownMenuItem(
                                text = { Text("New folder here", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, tint = palette.textMuted) },
                                onClick = { menuOpen = false; onNewFolderIn(node.relativePath) }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Duplicate", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.FileCopy, null, tint = palette.textMuted) },
                                onClick = { menuOpen = false; onDuplicate(node) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Rename", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null, tint = palette.textMuted) },
                            onClick = { menuOpen = false; onRename(node) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = palette.error) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = palette.error) },
                            onClick = { menuOpen = false; onDelete(node) }
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun SearchTabContent(
    query: String,
    caseSensitive: Boolean,
    results: List<SearchMatch>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleCase: () -> Unit,
    onOpenMatch: (SearchMatch) -> Unit
) {
    val palette = EditorPalette
    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text("Search all files…", color = palette.textMuted, fontSize = 12.5.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (caseSensitive) palette.accentContainer else palette.editorBg)
                    .border(1.dp, if (caseSensitive) palette.accent else palette.border, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleCase)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Aa",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (caseSensitive) palette.accent else palette.textMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (isSearching) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = palette.accent,
                trackColor = palette.border
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        Text(
            text = if (query.isBlank()) "Type a keyword to search across workspace" else "${results.size} match(es)",
            fontSize = 11.sp,
            color = palette.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(results, key = { "${it.relativePath}:${it.line}:${it.column}" }) { match ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.editorBg)
                        .border(0.5.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onOpenMatch(match) }
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = match.fileName,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ":${match.line}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = palette.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = match.linePreview,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetsTabContent(
    outlineSymbols: List<OutlineSymbol>,
    onJumpToLine: (Int) -> Unit,
    onInsertSnippet: (CodeSnippet) -> Unit
) {
    val palette = EditorPalette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountTree, null, tint = palette.type, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "FILE OUTLINE (${outlineSymbols.size})",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted,
                    letterSpacing = 0.8.sp
                )
            }
        }
        if (outlineSymbols.isEmpty()) {
            item {
                Text(
                    text = "No classes, functions, or headings detected in the active file.",
                    fontSize = 12.sp,
                    color = palette.textMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        } else {
            items(outlineSymbols.take(16)) { sym ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.editorBg)
                        .clickable { onJumpToLine(sym.line) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.type.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = sym.kind,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.type
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sym.name,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "L${sym.line}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = palette.textMuted
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Code, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SNIPPET WIDGETS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted,
                    letterSpacing = 0.8.sp
                )
            }
        }

        items(SnippetLibrary.allSnippets, key = { it.id }) { snippet ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .clickable { onInsertSnippet(snippet) }
                    .padding(10.dp)
                    .testTag("snippet_${snippet.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    LanguageBadge(language = snippet.language)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = snippet.description,
                    fontSize = 11.5.sp,
                    color = palette.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap to insert at cursor",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
