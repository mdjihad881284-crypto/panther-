package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveDialog
import com.example.data.BottomPanelTab
import com.example.data.CodeLanguage
import com.example.data.CodeSnippet
import com.example.data.ConsoleEntry
import com.example.data.ConsoleLevel
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.data.EditorSettings
import com.example.data.FileNode
import com.example.data.FindState
import com.example.data.OpenTab
import com.example.data.OutlineSymbol
import com.example.data.SearchMatch
import com.example.data.SettingsRepository
import com.example.data.SidebarTab
import com.example.data.WorkspaceRepository
import com.example.data.WorkspaceStats
import com.example.editor.AutoCloseEngine
import com.example.editor.AutocompleteEngine
import com.example.editor.CodeFormatter
import com.example.editor.ColorMatch
import com.example.editor.CompletionItem
import com.example.editor.CompletionKind
import com.example.editor.CompletionState
import com.example.editor.EditorTextActions
import com.example.editor.HtmlPreviewBuilder
import com.example.editor.UndoRedoManager
import com.example.ui.theme.editorThemeById
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EditorUiState(
    val isLoading: Boolean = true,
    val fileTree: List<FileNode> = emptyList(),
    val expandedDirs: Set<String> = setOf("styles", "scripts", "queries", "src", "data"),
    val openTabs: List<OpenTab> = emptyList(),
    val activeTabPath: String? = null,
    val settings: EditorSettings = EditorSettings(),
    val sidebarTab: SidebarTab = SidebarTab.EXPLORER,
    val isPanelExpanded: Boolean = false,
    val bottomPanelTab: BottomPanelTab = BottomPanelTab.PREVIEW,
    val previewHtml: String = "",
    val previewVersion: Int = 0,
    val previewSourcePath: String = "",
    val consoleLogs: List<ConsoleEntry> = emptyList(),
    val diagnostics: List<DiagnosticItem> = emptyList(),
    val outlineSymbols: List<OutlineSymbol> = emptyList(),
    val findState: FindState = FindState(),
    val globalSearchQuery: String = "",
    val globalSearchCaseSensitive: Boolean = false,
    val globalSearchResults: List<SearchMatch> = emptyList(),
    val isSearchingWorkspace: Boolean = false,
    val workspaceStats: WorkspaceStats = WorkspaceStats(),
    val explorerFilter: String = "",
    val isZenMode: Boolean = false,
    val isFullScreenPreview: Boolean = false,
    val completionState: CompletionState = CompletionState(),
    val activeDialog: ActiveDialog? = null,
    val statusMessage: String? = null
) {
    val activeTab: OpenTab?
        get() = openTabs.firstOrNull { it.relativePath == activeTabPath }
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val workspaceRepo = WorkspaceRepository(application)
    private val settingsRepo = SettingsRepository(application)
    private val undoRedo = UndoRedoManager()

    private val _uiState = MutableStateFlow(EditorUiState(settings = settingsRepo.load()))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var consoleIdSeq = 1L
    private var analyzeJob: Job? = null
    private var autoSaveJob: Job? = null
    private var searchJob: Job? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        viewModelScope.launch {
            workspaceRepo.ensureSeeded()
            refreshTreeAndStats()
            val (savedPaths, savedActive) = settingsRepo.loadOpenTabs()
            val restoredTabs = mutableListOf<OpenTab>()
            for (path in savedPaths) {
                workspaceRepo.readFile(path).onSuccess { content ->
                    val name = path.substringAfterLast('/')
                    val lang = CodeLanguage.fromFileName(name)
                    restoredTabs += OpenTab(
                        relativePath = path,
                        name = name,
                        value = TextFieldValue(content),
                        savedContent = content,
                        language = lang,
                        canUndo = false,
                        canRedo = false
                    )
                }
            }
            if (restoredTabs.isNotEmpty()) {
                val restoredActive = savedActive
                    ?.takeIf { path -> restoredTabs.any { it.relativePath == path } }
                    ?: restoredTabs.last().relativePath
                _uiState.update {
                    it.copy(
                        openTabs = restoredTabs,
                        activeTabPath = restoredActive
                    )
                }
                val activeTab = restoredTabs.first { it.relativePath == restoredActive }
                recomputeFindMatches()
                scheduleAnalysis(activeTab.value.text, activeTab.language)
                persistTabs()
            } else {
                val firstEntry = when {
                    _uiState.value.fileTree.any { it.relativePath == "index.html" } -> "index.html"
                    else -> _uiState.value.fileTree.firstOrNull { !it.isDirectory }?.relativePath
                }
                if (firstEntry != null) {
                    openFile(firstEntry)
                }
            }
            logConsole(ConsoleLevel.INFO, "CodeCraft workspace ready.", "IDE")
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun persistTabs() {
        val state = _uiState.value
        settingsRepo.saveOpenTabs(
            openTabPaths = state.openTabs.map { it.relativePath },
            activeTabPath = state.activeTabPath
        )
    }

    private suspend fun refreshTreeAndStats() {
        val tree = workspaceRepo.listTree(_uiState.value.expandedDirs)
        val stats = workspaceRepo.computeStats()
        _uiState.update { it.copy(fileTree = tree, workspaceStats = stats) }
    }

    fun toggleDirectory(relativePath: String) {
        viewModelScope.launch {
            val nextExpanded = _uiState.value.expandedDirs.toMutableSet().apply {
                if (!add(relativePath)) remove(relativePath)
            }
            _uiState.update { it.copy(expandedDirs = nextExpanded) }
            val tree = workspaceRepo.listTree(nextExpanded)
            _uiState.update { it.copy(fileTree = tree) }
        }
    }

    fun openFile(relativePath: String, jumpToLine: Int? = null) {
        val existing = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath }
        if (existing != null) {
            _uiState.update { it.copy(activeTabPath = relativePath) }
            persistTabs()
            recordRecent(relativePath)
            recomputeFindMatches()
            scheduleAnalysis(existing.value.text, existing.language)
            if (jumpToLine != null) goToLine(jumpToLine)
            return
        }
        viewModelScope.launch {
            workspaceRepo.readFile(relativePath).onSuccess { content ->
                val name = relativePath.substringAfterLast('/')
                val lang = CodeLanguage.fromFileName(name)
                val tab = OpenTab(
                    relativePath = relativePath,
                    name = name,
                    value = TextFieldValue(content),
                    savedContent = content,
                    language = lang,
                    canUndo = undoRedo.canUndo(relativePath),
                    canRedo = undoRedo.canRedo(relativePath)
                )
                _uiState.update {
                    if (it.openTabs.any { t -> t.relativePath == relativePath }) {
                        it.copy(activeTabPath = relativePath)
                    } else {
                        it.copy(
                            openTabs = it.openTabs + tab,
                            activeTabPath = relativePath
                        )
                    }
                }
                persistTabs()
                recordRecent(relativePath)
                recomputeFindMatches()
                scheduleAnalysis(content, lang)
                if (jumpToLine != null) goToLine(jumpToLine)
            }.onFailure { err ->
                showToast(err.message ?: "Unable to open file")
            }
        }
    }

    private fun recordRecent(relativePath: String) {
        val current = _uiState.value.settings
        val updatedRecent = (listOf(relativePath) + current.recentFiles.filter { it != relativePath }).take(8)
        if (updatedRecent != current.recentFiles) {
            val next = current.copy(recentFiles = updatedRecent)
            settingsRepo.save(next)
            _uiState.update { it.copy(settings = next) }
        }
    }

    fun selectTab(relativePath: String) {
        val tab = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath } ?: return
        _uiState.update { it.copy(activeTabPath = relativePath, completionState = CompletionState()) }
        persistTabs()
        recordRecent(relativePath)
        recomputeFindMatches()
        scheduleAnalysis(tab.value.text, tab.language)
    }

    fun requestCloseTab(relativePath: String) {
        val tab = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath } ?: return
        if (tab.isDirty) {
            _uiState.update { it.copy(activeDialog = ActiveDialog.CloseDirtyTab(relativePath, tab.name)) }
        } else {
            forceCloseTab(relativePath)
        }
    }

    fun forceCloseTab(relativePath: String) {
        _uiState.update { state ->
            val remaining = state.openTabs.filterNot { it.relativePath == relativePath }
            val nextActive = if (state.activeTabPath == relativePath) {
                remaining.lastOrNull()?.relativePath
            } else {
                state.activeTabPath
            }
            undoRedo.removeKey(relativePath)
            state.copy(
                openTabs = remaining,
                activeTabPath = nextActive,
                activeDialog = if (state.activeDialog is ActiveDialog.CloseDirtyTab &&
                    state.activeDialog.relativePath == relativePath
                ) null else state.activeDialog
            )
        }
        persistTabs()
        val active = _uiState.value.activeTab
        if (active != null) {
            recomputeFindMatches()
            scheduleAnalysis(active.value.text, active.language)
        } else {
            _uiState.update { it.copy(diagnostics = emptyList(), outlineSymbols = emptyList()) }
        }
    }

    fun onEditorValueChange(incoming: TextFieldValue) {
        val active = _uiState.value.activeTab ?: return
        val oldVal = active.value
        val processed = if (incoming.text != oldVal.text) {
            val autoClosed = AutoCloseEngine.processChange(oldVal, incoming, active.language)
            when {
                autoClosed != null -> autoClosed
                _uiState.value.settings.autoIndent -> applyAutoIndentIfNewline(oldVal, incoming, _uiState.value.settings.indentUnit)
                else -> incoming
            }
        } else {
            incoming
        }
        val textChanged = processed.text != oldVal.text
        if (textChanged) {
            undoRedo.recordChange(active.relativePath, oldVal)
        }
        updateActiveTab {
            it.copy(
                value = processed,
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        if (textChanged) {
            recomputeFindMatches()
            scheduleAnalysis(processed.text, active.language)
            val nextCompletion = AutocompleteEngine.computeSuggestions(processed, active.language)
            _uiState.update { it.copy(completionState = nextCompletion) }
            if (_uiState.value.settings.autoSave) {
                scheduleAutoSave()
            }
        } else {
            // Re-evaluate instead of blindly wiping: Android IME often fires a composition=null
            // event right after inserting a character, which previously killed the popup instantly.
            val currentComp = _uiState.value.completionState
            if (!processed.selection.collapsed) {
                if (currentComp.isVisible) {
                    _uiState.update { it.copy(completionState = CompletionState()) }
                }
            } else {
                val recomputed = AutocompleteEngine.computeSuggestions(processed, active.language)
                val sameDismissedToken = currentComp.isDismissed &&
                    currentComp.prefix == recomputed.prefix &&
                    currentComp.tokenEnd == recomputed.tokenEnd
                _uiState.update {
                    it.copy(
                        completionState = if (sameDismissedToken) {
                            recomputed.copy(isDismissed = true)
                        } else {
                            recomputed
                        }
                    )
                }
            }
        }
    }

    fun acceptCompletion(item: CompletionItem) {
        val active = _uiState.value.activeTab ?: return
        val comp = _uiState.value.completionState
        if (!comp.isVisible) return
        val updated = AutocompleteEngine.applyCompletion(active.value, comp, item)
        undoRedo.recordChange(active.relativePath, active.value)
        updateActiveTab {
            it.copy(
                value = updated,
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        val nextCompletion = if (item.kind == CompletionKind.PROPERTY && item.insertText.endsWith(": |;")) {
            AutocompleteEngine.computeSuggestions(updated, active.language)
        } else {
            CompletionState()
        }
        _uiState.update { it.copy(completionState = nextCompletion) }
        recomputeFindMatches()
        scheduleAnalysis(updated.text, active.language)
        if (_uiState.value.settings.autoSave) {
            scheduleAutoSave()
        }
    }

    fun dismissCompletion() {
        _uiState.update { it.copy(completionState = it.completionState.copy(isDismissed = true)) }
    }

    private fun applyAutoIndentIfNewline(
        oldVal: TextFieldValue,
        newVal: TextFieldValue,
        indentUnit: String
    ): TextFieldValue {
        // Detect a single inserted newline character
        if (newVal.text.length != oldVal.text.length + 1) return newVal
        val cursor = newVal.selection.start
        if (cursor <= 0 || cursor > newVal.text.length) return newVal
        if (newVal.text[cursor - 1] != '\n') return newVal

        val prevLineStart = newVal.text.lastIndexOf('\n', startIndex = (cursor - 2).coerceAtLeast(0))
            .let { if (it < 0) 0 else it + 1 }
        val prevLine = newVal.text.substring(prevLineStart, cursor - 1)
        val leadingWs = prevLine.takeWhile { it == ' ' || it == '\t' }
        val trimmedPrev = prevLine.trimEnd()

        // Smart Enter between curly braces: h1{|} -> h1 {\n  |\n}
        val afterCursor = newVal.text.substring(cursor)
        val afterSpaces = afterCursor.takeWhile { it == ' ' || it == '\t' }
        val nextNonWs = afterCursor.getOrNull(afterSpaces.length)
        if (trimmedPrev.endsWith("{") && nextNonWs == '}') {
            val beforeBraceIdx = (cursor - 1) - (prevLine.length - trimmedPrev.length) - 1
            val charBeforeBrace = if (beforeBraceIdx > prevLineStart) newVal.text[beforeBraceIdx - 1] else null
            val activeLang = _uiState.value.activeTab?.language
            val addSpaceBeforeBrace = (activeLang == CodeLanguage.CSS || activeLang == CodeLanguage.HTML) &&
                charBeforeBrace != null && !charBeforeBrace.isWhitespace() && charBeforeBrace != '('
            val prefixBeforeCursor = if (addSpaceBeforeBrace) {
                val bracePos = beforeBraceIdx
                newVal.text.substring(0, bracePos) + " " + newVal.text.substring(bracePos, cursor)
            } else {
                newVal.text.substring(0, cursor)
            }
            val middleIndent = leadingWs + indentUnit
            val middleBlock = "$middleIndent\n$leadingWs"
            val updatedText = prefixBeforeCursor + middleBlock + newVal.text.substring(cursor + afterSpaces.length)
            val newCursor = prefixBeforeCursor.length + middleIndent.length
            return newVal.copy(text = updatedText, selection = TextRange(newCursor))
        }

        val extraIndent = if (trimmedPrev.endsWith("{") || trimmedPrev.endsWith(":") || trimmedPrev.endsWith("(")) {
            indentUnit
        } else {
            ""
        }
        val insert = leadingWs + extraIndent
        if (insert.isEmpty()) return newVal
        val updatedText = newVal.text.substring(0, cursor) + insert + newVal.text.substring(cursor)
        val newCursor = cursor + insert.length
        return newVal.copy(text = updatedText, selection = TextRange(newCursor))
    }

    private fun updateActiveTab(transform: (OpenTab) -> OpenTab) {
        val path = _uiState.value.activeTabPath ?: return
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.relativePath == path) transform(tab) else tab
                }
            )
        }
    }

    fun undo() {
        val active = _uiState.value.activeTab ?: return
        val restored = undoRedo.undo(active.relativePath, active.value) ?: return
        updateActiveTab {
            it.copy(
                value = restored,
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        recomputeFindMatches()
        scheduleAnalysis(restored.text, active.language)
    }

    fun redo() {
        val active = _uiState.value.activeTab ?: return
        val restored = undoRedo.redo(active.relativePath, active.value) ?: return
        updateActiveTab {
            it.copy(
                value = restored,
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        recomputeFindMatches()
        scheduleAnalysis(restored.text, active.language)
    }

    fun insertSymbol(symbol: String) {
        val active = _uiState.value.activeTab ?: return
        // If TAB is pressed while autocomplete popup is open, accept the top suggestion!
        if (symbol == "TAB" && _uiState.value.completionState.isVisible) {
            acceptCompletion(_uiState.value.completionState.suggestions.first())
            return
        }
        val value = active.value
        val start = value.selection.min.coerceIn(0, value.text.length)
        val end = value.selection.max.coerceIn(0, value.text.length)
        val actualInsert = if (symbol == "TAB") _uiState.value.settings.indentUnit else symbol
        val updatedText = value.text.replaceRange(start, end, actualInsert)
        val newSelection = TextRange(start + actualInsert.length)
        onEditorValueChange(TextFieldValue(updatedText, newSelection))
    }

    fun moveCursor(delta: Int) {
        val active = _uiState.value.activeTab ?: return
        val pos = (active.value.selection.start + delta).coerceIn(0, active.value.text.length)
        updateActiveTab { it.copy(value = it.value.copy(selection = TextRange(pos))) }
    }

    fun insertSnippet(snippet: CodeSnippet) {
        val active = _uiState.value.activeTab
        if (active == null) {
            showToast("Open a file first to insert a snippet")
            return
        }
        insertSymbol(snippet.code)
        showToast("Inserted ${snippet.title}")
    }

    fun saveActiveFile(silent: Boolean = false) {
        val active = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            workspaceRepo.writeFile(active.relativePath, active.value.text)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            openTabs = state.openTabs.map {
                                if (it.relativePath == active.relativePath) it.copy(savedContent = active.value.text) else it
                            }
                        )
                    }
                    refreshTreeAndStats()
                    if (!silent) showToast("Saved ${active.name}")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Save failed")
                }
        }
    }

    fun saveAllFiles() {
        val dirtyTabs = _uiState.value.openTabs.filter { it.isDirty }
        if (dirtyTabs.isEmpty()) {
            showToast("All files already saved")
            return
        }
        viewModelScope.launch {
            var savedCount = 0
            dirtyTabs.forEach { tab ->
                if (workspaceRepo.writeFile(tab.relativePath, tab.value.text).isSuccess) {
                    savedCount++
                    _uiState.update { state ->
                        state.copy(
                            openTabs = state.openTabs.map {
                                if (it.relativePath == tab.relativePath) it.copy(savedContent = tab.value.text) else it
                            }
                        )
                    }
                }
            }
            refreshTreeAndStats()
            showToast("Saved $savedCount file(s)")
        }
    }

    fun saveAndCloseTab(relativePath: String) {
        val tab = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath } ?: return
        viewModelScope.launch {
            workspaceRepo.writeFile(tab.relativePath, tab.value.text)
                .onSuccess {
                    forceCloseTab(relativePath)
                    refreshTreeAndStats()
                    showToast("Saved ${tab.name}")
                }
                .onFailure { showToast(it.message ?: "Save failed") }
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(1000L)
            saveActiveFile(silent = true)
        }
    }

    fun formatActiveFile() {
        val active = _uiState.value.activeTab ?: return
        val formatted = CodeFormatter.format(
            code = active.value.text,
            language = active.language,
            indentUnit = _uiState.value.settings.indentUnit
        )
        if (formatted != active.value.text) {
            undoRedo.recordChange(active.relativePath, active.value)
            updateActiveTab {
                it.copy(
                    value = TextFieldValue(formatted, TextRange(0)),
                    canUndo = undoRedo.canUndo(it.relativePath),
                    canRedo = undoRedo.canRedo(it.relativePath)
                )
            }
            scheduleAnalysis(formatted, active.language)
            showToast("Formatted ${active.name}")
        } else {
            showToast("Already neatly formatted")
        }
    }

    fun overrideActiveLanguage(language: CodeLanguage) {
        val active = _uiState.value.activeTab ?: return
        updateActiveTab { it.copy(language = language) }
        scheduleAnalysis(active.value.text, language)
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun goToLine(lineNumber: Int, column: Int = 1) {
        val active = _uiState.value.activeTab ?: return
        val targetLine = lineNumber.coerceAtLeast(1)
        val lines = active.value.text.split('\n')
        val safeLineIdx = (targetLine - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        var offset = 0
        for (i in 0 until safeLineIdx) {
            offset += lines[i].length + 1
        }
        val colOffset = (column - 1).coerceIn(0, lines.getOrNull(safeLineIdx)?.length ?: 0)
        val finalOffset = (offset + colOffset).coerceIn(0, active.value.text.length)
        updateActiveTab {
            it.copy(value = it.value.copy(selection = TextRange(finalOffset)))
        }
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun replaceColorMatch(match: ColorMatch, replacement: String) {
        val active = _uiState.value.activeTab ?: return
        val text = active.value.text
        val s = match.start.coerceIn(0, text.length)
        val e = match.end.coerceIn(s, text.length)
        if (text.substring(s, e) != match.rawText) {
            // Text changed since picker opened; fail safely
            return
        }
        undoRedo.recordChange(active.relativePath, active.value)
        val updatedText = text.replaceRange(s, e, replacement)
        val updatedVal = TextFieldValue(updatedText, TextRange((s + replacement.length).coerceIn(0, updatedText.length)))
        updateActiveTab {
            it.copy(
                value = updatedVal,
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        recomputeFindMatches()
        scheduleAnalysis(updatedText, active.language)
        if (_uiState.value.settings.autoSave) {
            scheduleAutoSave()
        }
    }

    fun interceptPreviewRequest(url: String): android.webkit.WebResourceResponse? {
        val uri = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return null
        if (!uri.host.equals("codecraft.local", ignoreCase = true)) return null
        val path = uri.path.orEmpty().trimStart('/')
        if (path.isEmpty()) return null
        val inMemory = _uiState.value.openTabs.associate { it.relativePath to it.value.text }
        val basePath = _uiState.value.previewSourcePath
        val resolved = workspaceRepo.readAssetBytesSync(basePath, "/$path", inMemory) ?: return null
        val encoding = if (resolved.mimeType.startsWith("text/") ||
            resolved.mimeType.contains("javascript") ||
            resolved.mimeType.contains("json") ||
            resolved.mimeType.contains("xml")
        ) "UTF-8" else null
        return android.webkit.WebResourceResponse(
            resolved.mimeType,
            encoding,
            java.io.ByteArrayInputStream(resolved.bytes)
        )
    }

    // ---- Run / Preview / Console ----
    fun runPreview() {
        val active = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            // Save dirty open files so disk stays in sync with preview
            _uiState.value.openTabs.filter { it.isDirty }.forEach { tab ->
                if (workspaceRepo.writeFile(tab.relativePath, tab.value.text).isSuccess) {
                    _uiState.update { state ->
                        state.copy(
                            openTabs = state.openTabs.map {
                                if (it.relativePath == tab.relativePath) it.copy(savedContent = tab.value.text) else it
                            }
                        )
                    }
                }
            }

            // Always include latest open tab buffers so CSS/JS edits apply even before disk flush
            val inMemoryFiles = _uiState.value.openTabs.associate { it.relativePath to it.value.text }

            // If user hits Run while editing CSS, automatically preview the HTML file linking it (or index.html)
            val previewTargetPath: String
            val previewContent: String
            val previewLang: CodeLanguage
            if (active.language == CodeLanguage.CSS) {
                val hostHtml = workspaceRepo.findHtmlHostForCss(active.relativePath, inMemoryFiles)
                if (hostHtml != null) {
                    previewTargetPath = hostHtml.relativePath
                    previewContent = hostHtml.content
                    previewLang = CodeLanguage.HTML
                } else {
                    previewTargetPath = active.relativePath
                    previewContent = active.value.text
                    previewLang = active.language
                }
            } else {
                previewTargetPath = active.relativePath
                previewContent = active.value.text
                previewLang = active.language
            }

            val isDark = editorThemeById(_uiState.value.settings.themeId).isDark
            val result = HtmlPreviewBuilder.buildPreviewResult(
                relativePath = previewTargetPath,
                content = previewContent,
                language = previewLang,
                isDark = isDark,
                repository = workspaceRepo,
                inMemoryFiles = inMemoryFiles
            )
            logConsole(ConsoleLevel.INFO, "Running $previewTargetPath (${previewLang.displayName})", "Runner")
            if (result.inlinedAssets.isNotEmpty()) {
                logConsole(
                    ConsoleLevel.INFO,
                    "Bundled ${result.inlinedAssets.joinToString(", ")}",
                    "Preview"
                )
            }
            if (result.missingAssets.isNotEmpty()) {
                result.missingAssets.forEach { w ->
                    logConsole(ConsoleLevel.WARN, "Ln ${w.line}: ${w.displayMessage}", "Preview")
                }
            }
            val assetDiags = result.missingAssets.map { w ->
                DiagnosticItem(
                    line = w.line,
                    column = 1,
                    message = w.displayMessage,
                    severity = DiagnosticSeverity.WARNING
                )
            }
            _uiState.update {
                val baseDiags = if (previewTargetPath == it.activeTabPath) {
                    CodeFormatter.analyzeDiagnostics(previewContent, previewLang)
                } else {
                    it.diagnostics
                }
                it.copy(
                    isFullScreenPreview = true,
                    isPanelExpanded = false,
                    bottomPanelTab = BottomPanelTab.PREVIEW,
                    previewHtml = result.html,
                    previewSourcePath = previewTargetPath,
                    previewVersion = it.previewVersion + 1,
                    diagnostics = if (previewTargetPath == it.activeTabPath) baseDiags + assetDiags else it.diagnostics
                )
            }
        }
    }

    fun closeFullScreenPreview() {
        _uiState.update { it.copy(isFullScreenPreview = false) }
    }

    fun toggleBottomPanel() {
        _uiState.update { it.copy(isPanelExpanded = !it.isPanelExpanded) }
    }

    fun selectBottomPanelTab(tab: BottomPanelTab) {
        _uiState.update { it.copy(bottomPanelTab = tab, isPanelExpanded = true) }
        if (tab == BottomPanelTab.PREVIEW && _uiState.value.previewHtml.isEmpty()) {
            runPreview()
        }
    }

    fun logConsole(level: ConsoleLevel, message: String, source: String = "Preview") {
        val entry = ConsoleEntry(
            id = consoleIdSeq++,
            level = level,
            message = message,
            timestamp = timeFormat.format(Date()),
            source = source
        )
        _uiState.update { state ->
            val updated = (state.consoleLogs + entry).takeLast(200)
            state.copy(consoleLogs = updated)
        }
    }

    fun clearConsole() {
        _uiState.update { it.copy(consoleLogs = emptyList()) }
    }

    private fun scheduleAnalysis(code: String, language: CodeLanguage) {
        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            delay(280L)
            val baseDiags = CodeFormatter.analyzeDiagnostics(code, language)
            val activePath = _uiState.value.activeTabPath
            val assetDiags = if (language == CodeLanguage.HTML && activePath != null) {
                val inMemory = _uiState.value.openTabs.associate { it.relativePath to it.value.text }
                HtmlPreviewBuilder.inspectMissingWebAssets(activePath, code, workspaceRepo, inMemory)
                    .map { w ->
                        DiagnosticItem(
                            line = w.line,
                            column = 1,
                            message = w.displayMessage,
                            severity = DiagnosticSeverity.WARNING
                        )
                    }
            } else {
                emptyList()
            }
            val outline = CodeFormatter.extractOutline(code, language)
            _uiState.update { it.copy(diagnostics = baseDiags + assetDiags, outlineSymbols = outline) }
        }
    }

    // ---- Find & Replace ----
    fun toggleFindBar(showReplace: Boolean = false) {
        _uiState.update {
            val nextVis = if (showReplace && it.findState.isVisible && !it.findState.showReplace) true else !it.findState.isVisible
            it.copy(findState = it.findState.copy(isVisible = nextVis, showReplace = if (showReplace) true else it.findState.showReplace))
        }
        recomputeFindMatches()
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findState = it.findState.copy(query = query)) }
        recomputeFindMatches()
    }

    fun updateReplaceText(text: String) {
        _uiState.update { it.copy(findState = it.findState.copy(replaceText = text)) }
    }

    fun toggleFindCaseSensitive() {
        _uiState.update { it.copy(findState = it.findState.copy(caseSensitive = !it.findState.caseSensitive)) }
        recomputeFindMatches()
    }

    fun toggleFindRegex() {
        _uiState.update { it.copy(findState = it.findState.copy(useRegex = !it.findState.useRegex)) }
        recomputeFindMatches()
    }

    fun toggleShowReplaceRow() {
        _uiState.update { it.copy(findState = it.findState.copy(showReplace = !it.findState.showReplace)) }
    }

    private fun recomputeFindMatches() {
        val state = _uiState.value
        val active = state.activeTab
        val f = state.findState
        if (active == null || f.query.isEmpty()) {
            _uiState.update { it.copy(findState = it.findState.copy(matches = emptyList(), activeIndex = -1)) }
            return
        }
        val text = active.value.text
        val found = mutableListOf<TextRange>()
        if (f.useRegex) {
            val opts = if (f.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            runCatching { Regex(f.query, opts) }.getOrNull()?.findAll(text)?.forEach { m ->
                if (m.range.first <= m.range.last) {
                    found += TextRange(m.range.first, m.range.last + 1)
                }
            }
        } else {
            var start = 0
            while (start < text.length) {
                val idx = text.indexOf(f.query, startIndex = start, ignoreCase = !f.caseSensitive)
                if (idx < 0) break
                found += TextRange(idx, idx + f.query.length)
                start = idx + f.query.length.coerceAtLeast(1)
            }
        }
        val nextIdx = if (found.isEmpty()) -1 else f.activeIndex.coerceIn(0, found.lastIndex)
        _uiState.update { it.copy(findState = it.findState.copy(matches = found, activeIndex = nextIdx)) }
    }

    fun navigateFindMatch(step: Int) {
        val state = _uiState.value
        val matches = state.findState.matches
        if (matches.isEmpty()) return
        val next = (state.findState.activeIndex + step).let {
            when {
                it < 0 -> matches.lastIndex
                it >= matches.size -> 0
                else -> it
            }
        }
        val range = matches[next]
        _uiState.update { it.copy(findState = it.findState.copy(activeIndex = next)) }
        updateActiveTab { it.copy(value = it.value.copy(selection = range)) }
    }

    fun replaceCurrentMatch() {
        val state = _uiState.value
        val active = state.activeTab ?: return
        val f = state.findState
        val idx = f.activeIndex
        if (idx !in f.matches.indices) return
        val range = f.matches[idx]
        val newText = active.value.text.replaceRange(range.start, range.end, f.replaceText)
        onEditorValueChange(TextFieldValue(newText, TextRange(range.start + f.replaceText.length)))
    }

    fun replaceAllMatches() {
        val state = _uiState.value
        val active = state.activeTab ?: return
        val f = state.findState
        if (f.query.isEmpty() || f.matches.isEmpty()) return
        val count = f.matches.size
        val newText = if (f.useRegex) {
            val opts = if (f.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            runCatching { active.value.text.replace(Regex(f.query, opts), f.replaceText) }.getOrDefault(active.value.text)
        } else {
            active.value.text.replace(f.query, f.replaceText, ignoreCase = !f.caseSensitive)
        }
        onEditorValueChange(TextFieldValue(newText, TextRange(0)))
        showToast("Replaced $count occurrence(s)")
    }

    // ---- Global Workspace Search ----
    fun updateGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(globalSearchResults = emptyList(), isSearchingWorkspace = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(220L)
            _uiState.update { it.copy(isSearchingWorkspace = true) }
            val results = workspaceRepo.searchWorkspace(query, _uiState.value.globalSearchCaseSensitive)
            _uiState.update { it.copy(globalSearchResults = results, isSearchingWorkspace = false) }
        }
    }

    fun toggleGlobalSearchCase() {
        _uiState.update { it.copy(globalSearchCaseSensitive = !it.globalSearchCaseSensitive) }
        updateGlobalSearchQuery(_uiState.value.globalSearchQuery)
    }

    // ---- File CRUD & Dialogs ----
    fun selectSidebarTab(tab: SidebarTab) {
        _uiState.update { it.copy(sidebarTab = tab) }
        if (tab == SidebarTab.STATS) {
            viewModelScope.launch {
                _uiState.update { it.copy(workspaceStats = workspaceRepo.computeStats()) }
            }
        }
    }

    fun openDialog(dialog: ActiveDialog) {
        _uiState.update { it.copy(activeDialog = dialog) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun createFile(parentDir: String, name: String, templateContent: String = "") {
        viewModelScope.launch {
            workspaceRepo.createFile(parentDir, name, templateContent)
                .onSuccess { relPath ->
                    if (parentDir.isNotBlank()) {
                        _uiState.update { it.copy(expandedDirs = it.expandedDirs + parentDir) }
                    }
                    refreshTreeAndStats()
                    openFile(relPath)
                    _uiState.update { it.copy(activeDialog = null) }
                    showToast("Created $name")
                }
                .onFailure { showToast(it.message ?: "Failed to create file") }
        }
    }

    fun createFolder(parentDir: String, name: String) {
        viewModelScope.launch {
            workspaceRepo.createFolder(parentDir, name)
                .onSuccess { relPath ->
                    _uiState.update {
                        it.copy(
                            expandedDirs = it.expandedDirs + setOf(parentDir, relPath).filter { d -> d.isNotBlank() }.toSet(),
                            activeDialog = null
                        )
                    }
                    refreshTreeAndStats()
                    showToast("Created folder $name")
                }
                .onFailure { showToast(it.message ?: "Failed to create folder") }
        }
    }

    fun renameNode(node: FileNode, newName: String) {
        viewModelScope.launch {
            workspaceRepo.renameNode(node.relativePath, newName)
                .onSuccess { newRelPath ->
                    _uiState.update { state ->
                        val updatedTabs = state.openTabs.map { tab ->
                            if (tab.relativePath == node.relativePath) {
                                undoRedo.renameKey(tab.relativePath, newRelPath)
                                tab.copy(
                                    relativePath = newRelPath,
                                    name = newRelPath.substringAfterLast('/'),
                                    language = CodeLanguage.fromFileName(newRelPath)
                                )
                            } else if (node.isDirectory && tab.relativePath.startsWith("${node.relativePath}/")) {
                                val mapped = newRelPath + tab.relativePath.removePrefix(node.relativePath)
                                undoRedo.renameKey(tab.relativePath, mapped)
                                tab.copy(relativePath = mapped)
                            } else {
                                tab
                            }
                        }
                        val nextActive = when {
                            state.activeTabPath == node.relativePath -> newRelPath
                            node.isDirectory && state.activeTabPath?.startsWith("${node.relativePath}/") == true ->
                                newRelPath + state.activeTabPath.removePrefix(node.relativePath)
                            else -> state.activeTabPath
                        }
                        state.copy(openTabs = updatedTabs, activeTabPath = nextActive, activeDialog = null)
                    }
                    persistTabs()
                    refreshTreeAndStats()
                    showToast("Renamed to $newName")
                }
                .onFailure { showToast(it.message ?: "Rename failed") }
        }
    }

    fun duplicateFile(node: FileNode) {
        if (node.isDirectory) return
        viewModelScope.launch {
            workspaceRepo.duplicateFile(node.relativePath)
                .onSuccess { newPath ->
                    refreshTreeAndStats()
                    openFile(newPath)
                    showToast("Duplicated ${node.name}")
                }
                .onFailure { showToast(it.message ?: "Duplicate failed") }
        }
    }

    fun deleteNode(node: FileNode) {
        viewModelScope.launch {
            workspaceRepo.deleteNode(node.relativePath)
                .onSuccess {
                    _uiState.update { state ->
                        val remaining = state.openTabs.filterNot { tab ->
                            tab.relativePath == node.relativePath ||
                                (node.isDirectory && tab.relativePath.startsWith("${node.relativePath}/"))
                        }
                        val nextActive = if (remaining.any { it.relativePath == state.activeTabPath }) {
                            state.activeTabPath
                        } else {
                            remaining.lastOrNull()?.relativePath
                        }
                        state.copy(openTabs = remaining, activeTabPath = nextActive, activeDialog = null)
                    }
                    persistTabs()
                    refreshTreeAndStats()
                    showToast("Deleted ${node.name}")
                }
                .onFailure { showToast(it.message ?: "Delete failed") }
        }
    }

    fun importExternalFile(fileName: String, content: String) {
        viewModelScope.launch {
            var candidate = fileName.replace('/', '_').ifBlank { "imported.txt" }
            val result = workspaceRepo.createFile("", candidate, content)
            val finalPath = if (result.isSuccess) {
                result.getOrThrow()
            } else {
                val base = candidate.substringBeforeLast('.')
                val ext = candidate.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
                candidate = "${base}_${System.currentTimeMillis() % 10000}$ext"
                workspaceRepo.createFile("", candidate, content).getOrElse {
                    showToast(it.message ?: "Import failed")
                    return@launch
                }
            }
            refreshTreeAndStats()
            openFile(finalPath)
            showToast("Imported $candidate")
        }
    }

    fun resetStarterWorkspace() {
        viewModelScope.launch {
            workspaceRepo.resetStarterWorkspace()
            undoRedo.clearAll()
            _uiState.update {
                it.copy(
                    openTabs = emptyList(),
                    activeTabPath = null,
                    expandedDirs = setOf("styles", "scripts", "src", "data"),
                    activeDialog = null
                )
            }
            persistTabs()
            refreshTreeAndStats()
            openFile("index.html")
            showToast("Workspace reset to starter project")
        }
    }

    // ---- Power Editor Actions ----
    fun toggleZenMode() {
        _uiState.update { it.copy(isZenMode = !it.isZenMode) }
    }

    fun updateExplorerFilter(query: String) {
        _uiState.update { it.copy(explorerFilter = query) }
    }

    fun toggleLineComment() {
        val active = _uiState.value.activeTab ?: return
        val updated = EditorTextActions.toggleLineComment(active.value, active.language)
        if (updated.text != active.value.text) {
            onEditorValueChange(updated)
            showToast("Toggled comment")
        }
    }

    fun duplicateLine() {
        val active = _uiState.value.activeTab ?: return
        onEditorValueChange(EditorTextActions.duplicateCurrentLine(active.value))
    }

    fun selectCurrentLine() {
        val active = _uiState.value.activeTab ?: return
        val updated = EditorTextActions.selectCurrentLine(active.value)
        updateActiveTab { it.copy(value = updated) }
        _uiState.update { it.copy(completionState = CompletionState()) }
        if (updated.selection.collapsed) {
            showToast("Current line is empty")
        }
    }

    fun moveLine(direction: Int) {
        val active = _uiState.value.activeTab ?: return
        val updated = EditorTextActions.moveCurrentLine(active.value, direction)
        if (updated.text != active.value.text) {
            onEditorValueChange(updated)
        }
    }

    fun deleteLine() {
        val active = _uiState.value.activeTab ?: return
        onEditorValueChange(EditorTextActions.deleteCurrentLine(active.value))
    }

    fun sortLines() {
        val active = _uiState.value.activeTab ?: return
        val updated = EditorTextActions.sortLines(active.value)
        if (updated.text != active.value.text) {
            onEditorValueChange(updated)
            showToast("Sorted lines")
        }
    }

    fun transformCase(uppercase: Boolean) {
        val active = _uiState.value.activeTab ?: return
        val updated = EditorTextActions.transformSelectionCase(active.value, uppercase)
        if (updated.text != active.value.text) {
            onEditorValueChange(updated)
            showToast(if (uppercase) "Converted to UPPERCASE" else "Converted to lowercase")
        } else {
            showToast("Select text first to convert case")
        }
    }

    fun revertActiveFile() {
        val active = _uiState.value.activeTab ?: return
        if (!active.isDirty) {
            showToast("No unsaved changes to revert")
            return
        }
        undoRedo.recordChange(active.relativePath, active.value)
        updateActiveTab {
            it.copy(
                value = TextFieldValue(it.savedContent, TextRange(0)),
                canUndo = undoRedo.canUndo(it.relativePath),
                canRedo = undoRedo.canRedo(it.relativePath)
            )
        }
        scheduleAnalysis(active.savedContent, active.language)
        showToast("Reverted ${active.name}")
    }

    fun adjustFontSize(delta: Float) {
        updateSettings { it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(10f, 24f)) }
    }

    // ---- Settings ----
    fun updateSettings(transform: (EditorSettings) -> EditorSettings) {
        val next = transform(_uiState.value.settings)
        settingsRepo.save(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
