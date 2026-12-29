package com.example.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.CodeLanguage
import java.util.Locale

data class LineDiffSummary(
    val added: Int,
    val removed: Int
) {
    val hasChanges: Boolean get() = added > 0 || removed > 0
}

object EditorTextActions {
    fun toggleLineComment(value: TextFieldValue, language: CodeLanguage): TextFieldValue {
        val text = value.text
        val prefix = language.lineComment
        if (prefix.isEmpty()) return value

        val selStart = value.selection.min.coerceIn(0, text.length)
        val selEnd = value.selection.max.coerceIn(0, text.length)
        val lines = text.split('\n').toMutableList()

        val startLine = text.substring(0, selStart).count { it == '\n' }
        val endLine = text.substring(0, selEnd).count { it == '\n' }.coerceIn(startLine, lines.lastIndex)

        val isHtmlComment = prefix == "<!--"
        val isBlockCss = prefix == "/*"

        val allCommented = (startLine..endLine).all { idx ->
            val trimmed = lines[idx].trim()
            trimmed.isEmpty() || when {
                isHtmlComment -> trimmed.startsWith("<!--") && trimmed.endsWith("-->")
                isBlockCss -> trimmed.startsWith("/*") && trimmed.endsWith("*/")
                else -> trimmed.startsWith(prefix)
            }
        }

        for (idx in startLine..endLine) {
            val line = lines[idx]
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            val body = line.substring(indent.length)
            if (body.isEmpty()) continue
            lines[idx] = if (allCommented) {
                when {
                    isHtmlComment -> indent + body.removePrefix("<!--").removeSuffix("-->").trim()
                    isBlockCss -> indent + body.removePrefix("/*").removeSuffix("*/").trim()
                    else -> indent + body.removePrefix("$prefix ").removePrefix(prefix)
                }
            } else {
                when {
                    isHtmlComment -> "$indent<!-- $body -->"
                    isBlockCss -> "$indent/* $body */"
                    else -> "$indent$prefix $body"
                }
            }
        }

        val updated = lines.joinToString("\n")
        val newCursor = updated.length.coerceAtMost(selEnd + (updated.length - text.length)).coerceAtLeast(0)
        return TextFieldValue(updated, TextRange(newCursor))
    }

    fun duplicateCurrentLine(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val pos = value.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0 || it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', pos).let { if (it < 0) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val updated = text.substring(0, lineEnd) + "\n" + line + text.substring(lineEnd)
        return TextFieldValue(updated, TextRange((pos + line.length + 1).coerceIn(0, updated.length)))
    }

    fun selectCurrentLine(value: TextFieldValue): TextFieldValue {
        val text = value.text
        if (text.isEmpty()) return value
        val pos = value.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0 || it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', pos).let { if (it < 0) text.length else it }
        return value.copy(selection = TextRange(lineStart, lineEnd))
    }

    fun moveCurrentLine(value: TextFieldValue, direction: Int): TextFieldValue {
        val text = value.text
        val lines = text.split('\n').toMutableList()
        if (lines.size < 2) return value
        val pos = value.selection.start.coerceIn(0, text.length)
        val curLineIdx = text.substring(0, pos).count { it == '\n' }.coerceIn(0, lines.lastIndex)
        val targetIdx = curLineIdx + direction
        if (targetIdx !in lines.indices) return value

        val colOffset = pos - (text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0 || it < 0) 0 else it + 1 })
        val tmp = lines[targetIdx]
        lines[targetIdx] = lines[curLineIdx]
        lines[curLineIdx] = tmp

        val updated = lines.joinToString("\n")
        var newStart = 0
        for (i in 0 until targetIdx) newStart += lines[i].length + 1
        val newCursor = (newStart + colOffset.coerceAtMost(lines[targetIdx].length)).coerceIn(0, updated.length)
        return TextFieldValue(updated, TextRange(newCursor))
    }

    fun deleteCurrentLine(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val lines = text.split('\n').toMutableList()
        if (lines.isEmpty()) return value
        val pos = value.selection.start.coerceIn(0, text.length)
        val curLineIdx = text.substring(0, pos).count { it == '\n' }.coerceIn(0, lines.lastIndex)
        lines.removeAt(curLineIdx)
        val updated = lines.joinToString("\n")
        val targetIdx = curLineIdx.coerceAtMost((lines.size - 1).coerceAtLeast(0))
        var newPos = 0
        for (i in 0 until targetIdx) newPos += lines[i].length + 1
        return TextFieldValue(updated, TextRange(newPos.coerceIn(0, updated.length)))
    }

    fun sortLines(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val selStart = value.selection.min.coerceIn(0, text.length)
        val selEnd = value.selection.max.coerceIn(0, text.length)
        return if (selEnd > selStart) {
            val sub = text.substring(selStart, selEnd)
            val sorted = sub.lines().sortedBy { it.lowercase(Locale.ROOT) }.joinToString("\n")
            val updated = text.replaceRange(selStart, selEnd, sorted)
            TextFieldValue(updated, TextRange(selStart, selStart + sorted.length))
        } else {
            val sorted = text.lines().sortedBy { it.lowercase(Locale.ROOT) }.joinToString("\n")
            TextFieldValue(sorted, TextRange(0))
        }
    }

    fun transformSelectionCase(value: TextFieldValue, uppercase: Boolean): TextFieldValue {
        val text = value.text
        val selStart = value.selection.min.coerceIn(0, text.length)
        val selEnd = value.selection.max.coerceIn(selStart, text.length)
        if (selEnd <= selStart) return value
        val sub = text.substring(selStart, selEnd)
        val converted = if (uppercase) sub.uppercase(Locale.ROOT) else sub.lowercase(Locale.ROOT)
        val updated = text.replaceRange(selStart, selEnd, converted)
        return TextFieldValue(updated, TextRange(selStart, selStart + converted.length))
    }

    fun computeDiffSummary(saved: String, current: String): LineDiffSummary {
        if (saved == current) return LineDiffSummary(0, 0)
        val oldLines = saved.lines()
        val newLines = current.lines()
        val oldCounts = oldLines.groupingBy { it }.eachCount().toMutableMap()
        var added = 0
        for (line in newLines) {
            val avail = oldCounts[line] ?: 0
            if (avail > 0) {
                oldCounts[line] = avail - 1
            } else {
                added++
            }
        }
        val removed = oldCounts.values.sum()
        return LineDiffSummary(added = added, removed = removed)
    }
}
