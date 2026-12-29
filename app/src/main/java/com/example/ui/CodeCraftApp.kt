package com.example.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActiveDialog
import com.example.data.BottomPanelTab
import com.example.data.CodeLanguage
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.data.SidebarTab
import com.example.editor.ColorMatch
import com.example.editor.EditorTextActions
import com.example.ui.components.BottomOutputPanel
import com.example.ui.components.CodeEditorPane
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.EditorBreadcrumbsBar
import com.example.ui.components.EditorDialogHost
import com.example.ui.components.EditorStatusBar
import com.example.ui.components.ErrorInspectorDialog
import com.example.ui.components.FullScreenPreviewScreen
import com.example.ui.components.IdeTopBar
import com.example.ui.components.OpenTabsStrip
import com.example.ui.components.PaletteCommand
import com.example.ui.components.SidebarPanel
import com.example.ui.components.SymbolAccessoryBar
import com.example.ui.theme.AllEditorThemes
import com.example.ui.theme.CodeCraftTheme
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.editorThemeById
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch

@Composable
fun CodeCraftApp(viewModel: EditorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themePalette = remember(state.settings.themeId) { editorThemeById(state.settings.themeId) }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var isPanelMaximized by remember { mutableStateOf(false) }
    var panelHeightDp by remember { mutableFloatStateOf(260f) }
    var activeColorMatch by remember { mutableStateOf<ColorMatch?>(null) }
    var inspectedDiagnostic by remember { mutableStateOf<DiagnosticItem?>(null) }
    var scrollTargetLine by remember { mutableStateOf<Int?>(null) }
    var scrollTargetToken by remember { mutableIntStateOf(0) }

    val jumpToDiagnostic: (DiagnosticItem, Boolean) -> Unit = { diag, openPopup ->
        viewModel.goToLine(diag.line, diag.column)
        scrollTargetLine = diag.line
        scrollTargetToken++
        if (openPopup) {
            inspectedDiagnostic = diag
        }
    }

    val triggerRunPreview: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        viewModel.runPreview()
    }

    val activeTab = state.activeTab
    val diffSummary = remember(activeTab?.savedContent, activeTab?.value?.text) {
        if (activeTab == null || !activeTab.isDirty) null
        else EditorTextActions.computeDiffSummary(activeTab.savedContent, activeTab.value.text)
    }
    val dirtyPaths = remember(state.openTabs) {
        state.openTabs.filter { it.isDirty }.map { it.relativePath }.toSet()
    }

    // Zero-permission SAF Import launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIdx >= 0) cursor.getString(nameIdx) else "imported.txt"
                } ?: "imported.txt"
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                viewModel.importExternalFile(fileName, content)
            }.onFailure {
                viewModel.showToast("Failed to import file")
            }
        }
    }

    // Zero-permission SAF Export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val content = state.activeTab?.value?.text ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                viewModel.showToast("Exported successfully")
            }.onFailure {
                viewModel.showToast("Failed to export file")
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val shareActiveFile: () -> Unit = {
        val active = state.activeTab
        if (active != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, active.name)
                putExtra(Intent.EXTRA_TEXT, active.value.text)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${active.name}"))
        }
    }

    val paletteCommands = remember(
        activeTab != null,
        activeTab?.isDirty,
        activeTab?.canUndo,
        activeTab?.canRedo,
        state.settings,
        state.isZenMode
    ) {
        val hasFile = activeTab != null
        val isDirty = activeTab?.isDirty == true
        buildList {
            add(PaletteCommand("run", "Run / Live Preview (Full Screen)", "Preview", "▶", Icons.Default.PlayArrow, hasFile) { triggerRunPreview() })
            add(PaletteCommand("save", "Save Active File", "File", "Save", Icons.Default.Save, hasFile) { viewModel.saveActiveFile() })
            add(PaletteCommand("save_all", "Save All Open Tabs", "File", "", Icons.Default.Save, dirtyPaths.isNotEmpty()) { viewModel.saveAllFiles() })
            add(PaletteCommand("new_file", "Create New File", "File", "+", Icons.Default.NoteAdd) { viewModel.openDialog(ActiveDialog.NewFile("")) })
            add(PaletteCommand("new_folder", "Create New Folder", "File", "", Icons.Default.CreateNewFolder) { viewModel.openDialog(ActiveDialog.NewFolder("")) })
            add(PaletteCommand("import", "Import File from Device", "File", "SAF", Icons.Default.FileOpen) { importLauncher.launch(arrayOf("*/*")) })
            add(PaletteCommand("export", "Export Active File", "File", "SAF", Icons.Outlined.Download, hasFile) { activeTab?.let { exportLauncher.launch(it.name) } })
            add(PaletteCommand("share", "Share Active File", "File", "", Icons.Default.Share, hasFile) { shareActiveFile() })
            add(PaletteCommand("revert", "Revert Unsaved Changes", "File", "", Icons.Default.Restore, isDirty) { viewModel.revertActiveFile() })
            add(PaletteCommand("format", "Format Code", "Edit", "Fmt", Icons.Default.AutoFixHigh, hasFile) { viewModel.formatActiveFile() })
            add(PaletteCommand("comment", "Toggle Line Comment", "Edit", "//", Icons.Default.Code, hasFile) { viewModel.toggleLineComment() })
            add(PaletteCommand("dup_line", "Duplicate Current Line", "Edit", "DUP", Icons.Default.ContentCopy, hasFile) { viewModel.duplicateLine() })
            add(PaletteCommand("sel_line", "Select Current Line", "Edit", "SEL", Icons.Default.TextFields, hasFile) { viewModel.selectCurrentLine() })
            add(PaletteCommand("move_up", "Move Line Up", "Edit", "↑", Icons.Default.ArrowUpward, hasFile) { viewModel.moveLine(-1) })
            add(PaletteCommand("move_down", "Move Line Down", "Edit", "↓", Icons.Default.ArrowDownward, hasFile) { viewModel.moveLine(1) })
            add(PaletteCommand("del_line", "Delete Current Line", "Edit", "", Icons.Default.DeleteOutline, hasFile) { viewModel.deleteLine() })
            add(PaletteCommand("sort_lines", "Sort Lines A → Z", "Edit", "", Icons.Default.SortByAlpha, hasFile) { viewModel.sortLines() })
            add(PaletteCommand("upper", "Transform Selection to UPPERCASE", "Edit", "", Icons.Default.TextFields, hasFile) { viewModel.transformCase(true) })
            add(PaletteCommand("lower", "Transform Selection to lowercase", "Edit", "", Icons.Default.TextFields, hasFile) { viewModel.transformCase(false) })
            add(PaletteCommand("find", "Find & Replace", "Search", "", Icons.Default.Search, hasFile) { viewModel.toggleFindBar(true) })
            add(PaletteCommand("goto", "Go to Line…", "Navigate", "", Icons.Default.FormatListNumbered, hasFile) { viewModel.openDialog(ActiveDialog.GoToLine) })
            add(PaletteCommand("undo", "Undo", "Edit", "", Icons.AutoMirrored.Filled.Undo, activeTab?.canUndo == true) { viewModel.undo() })
            add(PaletteCommand("redo", "Redo", "Edit", "", Icons.AutoMirrored.Filled.Redo, activeTab?.canRedo == true) { viewModel.redo() })
            add(PaletteCommand("zen", if (state.isZenMode) "Exit Zen Focus Mode" else "Enter Zen Focus Mode", "View", "Zen", Icons.Default.Fullscreen) { viewModel.toggleZenMode() })
            add(PaletteCommand("minimap", if (state.settings.showMinimap) "Hide Code Minimap" else "Show Code Minimap", "View", "", Icons.Outlined.Map) { viewModel.updateSettings { it.copy(showMinimap = !it.showMinimap) } })
            add(PaletteCommand("wrap", if (state.settings.wordWrap) "Disable Word Wrap" else "Enable Word Wrap", "View", "", Icons.Outlined.WrapText) { viewModel.updateSettings { it.copy(wordWrap = !it.wordWrap) } })
            add(PaletteCommand("zoom_in", "Zoom In (Increase Font)", "View", "+", Icons.Default.ZoomIn) { viewModel.adjustFontSize(1f) })
            add(PaletteCommand("zoom_out", "Zoom Out (Decrease Font)", "View", "-", Icons.Default.ZoomOut) { viewModel.adjustFontSize(-1f) })
            add(PaletteCommand("lang", "Change Syntax Language Mode", "View", "", Icons.Default.Code, hasFile) { viewModel.openDialog(ActiveDialog.LanguagePicker) })
            AllEditorThemes.forEach { t ->
                add(PaletteCommand("theme_${t.id}", "Theme: ${t.name}", "Theme", if (t.id == state.settings.themeId) "✓" else "", Icons.Default.Palette) {
                    viewModel.updateSettings { it.copy(themeId = t.id) }
                })
            }
        }
    }

    CodeCraftTheme(palette = themePalette) {
        val palette = EditorPalette
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.editorBg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = palette.accent)
            }
            return@CodeCraftTheme
        }

        BackHandler(
            enabled = state.isFullScreenPreview || state.isZenMode || drawerState.isOpen || state.findState.isVisible || state.isPanelExpanded
        ) {
            when {
                state.isFullScreenPreview -> viewModel.closeFullScreenPreview()
                state.isZenMode -> viewModel.toggleZenMode()
                drawerState.isOpen -> scope.launch { drawerState.close() }
                state.findState.isVisible -> viewModel.toggleFindBar(false)
                isPanelMaximized -> isPanelMaximized = false
                state.isPanelExpanded -> viewModel.toggleBottomPanel()
            }
        }

        if (state.isFullScreenPreview) {
            val previewLang = remember(state.previewSourcePath) {
                CodeLanguage.fromFileName(state.previewSourcePath.substringAfterLast('/'))
            }
            FullScreenPreviewScreen(
                sourcePath = state.previewSourcePath,
                language = previewLang,
                html = state.previewHtml,
                version = state.previewVersion,
                consoleLogs = state.consoleLogs,
                onBack = viewModel::closeFullScreenPreview,
                onRefresh = triggerRunPreview,
                onClearConsole = viewModel::clearConsole,
                onConsoleMessage = viewModel::logConsole,
                onShowToast = viewModel::showToast,
                onInterceptRequest = viewModel::interceptPreviewRequest
            )
            return@CodeCraftTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.chromeBg)) {
            val isExpandedScreen = maxWidth >= 840.dp

            val sidebarContent: @Composable (Boolean) -> Unit = { showClose ->
                SidebarPanel(
                    activeTab = state.sidebarTab,
                    fileTree = state.fileTree,
                    expandedDirs = state.expandedDirs,
                    activeFilePath = state.activeTabPath,
                    dirtyPaths = dirtyPaths,
                    explorerFilter = state.explorerFilter,
                    onExplorerFilterChange = viewModel::updateExplorerFilter,
                    searchQuery = state.globalSearchQuery,
                    searchCaseSensitive = state.globalSearchCaseSensitive,
                    searchResults = state.globalSearchResults,
                    isSearching = state.isSearchingWorkspace,
                    outlineSymbols = state.outlineSymbols,
                    stats = state.workspaceStats,
                    settings = state.settings,
                    showCloseButton = showClose,
                    onSelectSidebarTab = viewModel::selectSidebarTab,
                    onCloseSidebar = { scope.launch { drawerState.close() } },
                    onToggleDir = viewModel::toggleDirectory,
                    onOpenFile = { path, line ->
                        viewModel.openFile(path, line)
                        if (!isExpandedScreen) scope.launch { drawerState.close() }
                    },
                    onNewFile = { parent -> viewModel.openDialog(ActiveDialog.NewFile(parent)) },
                    onNewFolder = { parent -> viewModel.openDialog(ActiveDialog.NewFolder(parent)) },
                    onRenameNode = { node -> viewModel.openDialog(ActiveDialog.Rename(node)) },
                    onDuplicateFile = viewModel::duplicateFile,
                    onDeleteNode = { node -> viewModel.openDialog(ActiveDialog.DeleteConfirm(node)) },
                    onImportFile = { importLauncher.launch(arrayOf("*/*")) },
                    onSearchQueryChange = viewModel::updateGlobalSearchQuery,
                    onToggleSearchCase = viewModel::toggleGlobalSearchCase,
                    onInsertSnippet = { snippet ->
                        viewModel.insertSnippet(snippet)
                        if (!isExpandedScreen) scope.launch { drawerState.close() }
                    },
                    onJumpToLine = { line ->
                        viewModel.goToLine(line)
                        if (!isExpandedScreen) scope.launch { drawerState.close() }
                    },
                    onUpdateSettings = viewModel::updateSettings,
                    onRequestResetWorkspace = { viewModel.openDialog(ActiveDialog.ResetWorkspaceConfirm) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            val workspaceContent: @Composable () -> Unit = {
                Scaffold(
                    containerColor = palette.editorBg,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.chromeBg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            AnimatedVisibility(visible = !state.isZenMode) {
                                Column {
                                    IdeTopBar(
                                        activeTab = state.activeTab,
                                        showMenuButton = !isExpandedScreen,
                                        settings = state.settings,
                                        onOpenSidebar = { scope.launch { drawerState.open() } },
                                        onRunPreview = triggerRunPreview,
                                        onUndo = viewModel::undo,
                                        onRedo = viewModel::redo,
                                        onSave = { viewModel.saveActiveFile() },
                                        onSaveAll = viewModel::saveAllFiles,
                                        onToggleFind = viewModel::toggleFindBar,
                                        onFormatCode = viewModel::formatActiveFile,
                                        onGoToLine = { viewModel.openDialog(ActiveDialog.GoToLine) },
                                        onImportFile = { importLauncher.launch(arrayOf("*/*")) },
                                        onExportFile = {
                                            state.activeTab?.let { exportLauncher.launch(it.name) }
                                        },
                                        onShareFile = shareActiveFile,
                                        onToggleWordWrap = { viewModel.updateSettings { it.copy(wordWrap = !it.wordWrap) } },
                                        onToggleLineNumbers = { viewModel.updateSettings { it.copy(showLineNumbers = !it.showLineNumbers) } },
                                        onToggleSymbolBar = { viewModel.updateSettings { it.copy(showSymbolBar = !it.showSymbolBar) } },
                                        onToggleMinimap = { viewModel.updateSettings { it.copy(showMinimap = !it.showMinimap) } },
                                        onOpenCommandPalette = { viewModel.openDialog(ActiveDialog.CommandPalette) },
                                        onToggleZenMode = viewModel::toggleZenMode,
                                        onRevertFile = viewModel::revertActiveFile,
                                        onToggleComment = viewModel::toggleLineComment,
                                        onDuplicateLine = viewModel::duplicateLine
                                    )

                                    if (state.openTabs.isNotEmpty()) {
                                        OpenTabsStrip(
                                            tabs = state.openTabs,
                                            activeTabPath = state.activeTabPath,
                                            onSelectTab = viewModel::selectTab,
                                            onCloseTab = viewModel::requestCloseTab,
                                            onNewFile = { viewModel.openDialog(ActiveDialog.NewFile("")) }
                                        )
                                    }

                                    if (state.settings.showBreadcrumbs && activeTab != null) {
                                        EditorBreadcrumbsBar(
                                            relativePath = activeTab.relativePath,
                                            diffAdded = diffSummary?.added ?: 0,
                                            diffRemoved = diffSummary?.removed ?: 0,
                                            onOpenPalette = { viewModel.openDialog(ActiveDialog.CommandPalette) },
                                            onToggleZen = viewModel::toggleZenMode
                                        )
                                    }
                                }
                            }

                            // Editor Pane
                            if (!(state.isPanelExpanded && isPanelMaximized)) {
                                CodeEditorPane(
                                    activeTab = state.activeTab,
                                    settings = state.settings,
                                    findState = state.findState,
                                    onValueChange = viewModel::onEditorValueChange,
                                    onNewFile = { viewModel.openDialog(ActiveDialog.NewFile("")) },
                                    onOpenSidebar = {
                                        viewModel.selectSidebarTab(SidebarTab.EXPLORER)
                                        scope.launch { drawerState.open() }
                                    },
                                    onFindQueryChange = viewModel::updateFindQuery,
                                    onReplaceTextChange = viewModel::updateReplaceText,
                                    onToggleFindCase = viewModel::toggleFindCaseSensitive,
                                    onToggleFindRegex = viewModel::toggleFindRegex,
                                    onToggleShowReplace = viewModel::toggleShowReplaceRow,
                                    onFindPrev = { viewModel.navigateFindMatch(-1) },
                                    onFindNext = { viewModel.navigateFindMatch(1) },
                                    onReplaceOne = viewModel::replaceCurrentMatch,
                                    onReplaceAll = viewModel::replaceAllMatches,
                                    onCloseFind = { viewModel.toggleFindBar(false) },
                                    completionState = state.completionState,
                                    onAcceptCompletion = viewModel::acceptCompletion,
                                    diagnostics = state.diagnostics,
                                    onDiagnosticClick = { diag -> jumpToDiagnostic(diag, true) },
                                    onColorSwatchClick = { match -> activeColorMatch = match },
                                    scrollTargetLine = scrollTargetLine,
                                    scrollTargetToken = scrollTargetToken,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Resizable Bottom Output Panel
                            AnimatedVisibility(
                                visible = state.isPanelExpanded && !state.isZenMode,
                                modifier = if (state.isPanelExpanded && isPanelMaximized) Modifier.weight(1f) else Modifier
                            ) {
                                BottomOutputPanel(
                                    activeTab = state.bottomPanelTab,
                                    previewHtml = state.previewHtml,
                                    previewVersion = state.previewVersion,
                                    previewSourcePath = state.previewSourcePath,
                                    consoleLogs = state.consoleLogs,
                                    diagnostics = state.diagnostics,
                                    isMaximized = isPanelMaximized,
                                    onSelectTab = viewModel::selectBottomPanelTab,
                                    onToggleMaximize = { isPanelMaximized = !isPanelMaximized },
                                    onRefreshPreview = triggerRunPreview,
                                    onClearConsole = viewModel::clearConsole,
                                    onJumpToLine = { line ->
                                        isPanelMaximized = false
                                        viewModel.goToLine(line)
                                        scrollTargetLine = line
                                        scrollTargetToken++
                                    },
                                    onDiagnosticClick = { diag ->
                                        jumpToDiagnostic(diag, true)
                                    },
                                    onConsoleMessage = viewModel::logConsole,
                                    onClosePanel = {
                                        isPanelMaximized = false
                                        viewModel.toggleBottomPanel()
                                    },
                                    onShowToast = viewModel::showToast,
                                    onResizeDeltaDp = { delta ->
                                        panelHeightDp = (panelHeightDp + delta).coerceIn(140f, 520f)
                                    },
                                    onInterceptRequest = viewModel::interceptPreviewRequest,
                                    modifier = if (isPanelMaximized) Modifier.fillMaxSize() else Modifier.height(panelHeightDp.dp)
                                )
                            }

                            if (state.settings.showSymbolBar && !(state.isPanelExpanded && isPanelMaximized)) {
                                SymbolAccessoryBar(
                                    enabled = state.activeTab != null,
                                    canUndo = state.activeTab?.canUndo == true,
                                    canRedo = state.activeTab?.canRedo == true,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onInsertSymbol = viewModel::insertSymbol,
                                    onMoveCursor = viewModel::moveCursor,
                                    onOpenFind = { viewModel.toggleFindBar(false) },
                                    onToggleComment = viewModel::toggleLineComment,
                                    onDuplicateLine = viewModel::duplicateLine,
                                    onSelectLine = viewModel::selectCurrentLine
                                )
                            }

                            AnimatedVisibility(visible = !state.isZenMode) {
                                val errCount = state.diagnostics.count { it.severity == DiagnosticSeverity.ERROR }
                                val warnCount = state.diagnostics.count { it.severity == DiagnosticSeverity.WARNING }
                                EditorStatusBar(
                                    activeTab = state.activeTab,
                                    errorCount = errCount,
                                    warningCount = warnCount,
                                    tabSize = state.settings.tabSize,
                                    useSpaces = state.settings.useSpaces,
                                    isPanelExpanded = state.isPanelExpanded,
                                    onTogglePanel = viewModel::toggleBottomPanel,
                                    onOpenProblems = { viewModel.selectBottomPanelTab(BottomPanelTab.PROBLEMS) },
                                    onGoToLine = { viewModel.openDialog(ActiveDialog.GoToLine) },
                                    onPickLanguage = { viewModel.openDialog(ActiveDialog.LanguagePicker) },
                                    diffAdded = diffSummary?.added ?: 0,
                                    diffRemoved = diffSummary?.removed ?: 0
                                )
                            }
                        }

                        // Floating Zen Mode exit pill
                        if (state.isZenMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.chromeBg.copy(alpha = 0.9f))
                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                    .clickable { viewModel.toggleZenMode() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("exit_zen_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FullscreenExit,
                                    contentDescription = "Exit Zen Mode",
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Exit Zen",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (isExpandedScreen && !state.isZenMode) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                    ) {
                        sidebarContent(false)
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.border)
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        workspaceContent()
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = !state.isZenMode,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = palette.sidebarBg,
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            sidebarContent(true)
                        }
                    }
                ) {
                    workspaceContent()
                }
            }

            if (state.activeDialog is ActiveDialog.CommandPalette) {
                CommandPaletteDialog(
                    commands = paletteCommands,
                    files = state.fileTree,
                    onOpenFile = { path -> viewModel.openFile(path) },
                    onDismiss = viewModel::dismissDialog
                )
            } else {
                EditorDialogHost(
                    dialog = state.activeDialog,
                    activeLanguage = state.activeTab?.language,
                    onDismiss = viewModel::dismissDialog,
                    onCreateFile = viewModel::createFile,
                    onCreateFolder = viewModel::createFolder,
                    onRenameNode = viewModel::renameNode,
                    onDeleteNode = viewModel::deleteNode,
                    onGoToLine = viewModel::goToLine,
                    onSelectLanguage = viewModel::overrideActiveLanguage,
                    onSaveAndCloseTab = viewModel::saveAndCloseTab,
                    onDiscardAndCloseTab = viewModel::forceCloseTab,
                    onResetWorkspace = viewModel::resetStarterWorkspace
                )
            }

            activeColorMatch?.let { match ->
                ColorPickerDialog(
                    colorMatch = match,
                    onApply = { replacement ->
                        viewModel.replaceColorMatch(match, replacement)
                        activeColorMatch = null
                    },
                    onDismiss = { activeColorMatch = null }
                )
            }

            inspectedDiagnostic?.let { diag ->
                val linePreview = remember(state.activeTab?.value?.text, diag.line) {
                    state.activeTab?.value?.text
                        ?.split('\n')
                        ?.getOrNull((diag.line - 1).coerceAtLeast(0))
                        .orEmpty()
                }
                ErrorInspectorDialog(
                    diagnostic = diag,
                    codeLinePreview = linePreview,
                    onJumpToEditor = {
                        isPanelMaximized = false
                        viewModel.goToLine(diag.line, diag.column)
                        scrollTargetLine = diag.line
                        scrollTargetToken++
                        inspectedDiagnostic = null
                    },
                    onDismiss = { inspectedDiagnostic = null }
                )
            }
        }
    }
}
