package com.example.data

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

data class FileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val depth: Int,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val childCount: Int = 0,
    val language: CodeLanguage = if (isDirectory) CodeLanguage.PLAIN else CodeLanguage.fromFileName(name)
)

data class OpenTab(
    val relativePath: String,
    val name: String,
    val value: TextFieldValue,
    val savedContent: String,
    val language: CodeLanguage,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isExternalOverride: Boolean = false
) {
    val isDirty: Boolean get() = value.text != savedContent
    val lineCount: Int get() = value.text.count { it == '\n' } + 1
    val cursorLineCol: Pair<Int, Int>
        get() {
            val pos = value.selection.start.coerceIn(0, value.text.length)
            var line = 1
            var col = 1
            for (i in 0 until pos) {
                if (value.text[i] == '\n') {
                    line++
                    col = 1
                } else {
                    col++
                }
            }
            return line to col
        }
}

enum class ConsoleLevel { INFO, LOG, WARN, ERROR }

data class ConsoleEntry(
    val id: Long,
    val level: ConsoleLevel,
    val message: String,
    val timestamp: String,
    val source: String = ""
)

enum class DiagnosticSeverity { ERROR, WARNING, INFO }

data class DiagnosticItem(
    val line: Int,
    val column: Int,
    val message: String,
    val severity: DiagnosticSeverity,
    val hint: String = ""
)

data class OutlineSymbol(
    val name: String,
    val kind: String,
    val line: Int
)

data class CodeSnippet(
    val id: String,
    val title: String,
    val description: String,
    val language: CodeLanguage,
    val code: String
)

data class SearchMatch(
    val relativePath: String,
    val fileName: String,
    val line: Int,
    val column: Int,
    val linePreview: String,
    val matchStartInLine: Int,
    val matchLength: Int
)

data class LanguageStat(
    val language: CodeLanguage,
    val fileCount: Int,
    val lineCount: Int
)

data class WorkspaceStats(
    val totalFiles: Int = 0,
    val totalFolders: Int = 0,
    val totalLines: Int = 0,
    val totalSizeBytes: Long = 0L,
    val byLanguage: List<LanguageStat> = emptyList()
)

data class EditorSettings(
    val themeId: String = "tokyo_night",
    val fontSizeSp: Float = 13.5f,
    val tabSize: Int = 2,
    val useSpaces: Boolean = true,
    val wordWrap: Boolean = true,
    val showLineNumbers: Boolean = true,
    val autoIndent: Boolean = true,
    val autoSave: Boolean = false,
    val highlightActiveLine: Boolean = true,
    val keepScreenOn: Boolean = false,
    val showSymbolBar: Boolean = true,
    val showMinimap: Boolean = true,
    val showBreadcrumbs: Boolean = true,
    val recentFiles: List<String> = emptyList()
) {
    val indentUnit: String get() = if (useSpaces) " ".repeat(tabSize) else "\t"
}

enum class SidebarTab(val label: String) {
    EXPLORER("Files"),
    SEARCH("Search"),
    WIDGETS("Widgets"),
    STATS("Stats"),
    SETTINGS("Settings")
}

enum class BottomPanelTab(val label: String) {
    PREVIEW("Preview"),
    CONSOLE("Console"),
    PROBLEMS("Problems")
}

data class FindState(
    val isVisible: Boolean = false,
    val query: String = "",
    val replaceText: String = "",
    val showReplace: Boolean = false,
    val caseSensitive: Boolean = false,
    val useRegex: Boolean = false,
    val matches: List<TextRange> = emptyList(),
    val activeIndex: Int = -1
)

sealed interface ActiveDialog {
    data class NewFile(val parentDir: String) : ActiveDialog
    data class NewFolder(val parentDir: String) : ActiveDialog
    data class Rename(val node: FileNode) : ActiveDialog
    data class DeleteConfirm(val node: FileNode) : ActiveDialog
    data object GoToLine : ActiveDialog
    data object LanguagePicker : ActiveDialog
    data object CommandPalette : ActiveDialog
    data class CloseDirtyTab(val relativePath: String, val name: String) : ActiveDialog
    data object ResetWorkspaceConfirm : ActiveDialog
}
