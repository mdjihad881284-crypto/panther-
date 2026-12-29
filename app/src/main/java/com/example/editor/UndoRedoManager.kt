package com.example.editor

import androidx.compose.ui.text.input.TextFieldValue

data class TabHistory(
    val undoStack: ArrayDeque<TextFieldValue> = ArrayDeque(),
    val redoStack: ArrayDeque<TextFieldValue> = ArrayDeque(),
    var lastCommitMs: Long = 0L
)

class UndoRedoManager(private val maxHistory: Int = 80) {
    private val histories = mutableMapOf<String, TabHistory>()

    fun recordChange(tabKey: String, previous: TextFieldValue, nowMs: Long = System.currentTimeMillis()) {
        val h = histories.getOrPut(tabKey) { TabHistory() }
        val shouldCoalesce = h.undoStack.isNotEmpty() &&
            (nowMs - h.lastCommitMs) < 450L &&
            h.undoStack.last().text.length - previous.text.length in -1..1
        if (!shouldCoalesce) {
            if (h.undoStack.isEmpty() || h.undoStack.last().text != previous.text) {
                h.undoStack.addLast(previous)
                while (h.undoStack.size > maxHistory) h.undoStack.removeFirst()
            }
            h.lastCommitMs = nowMs
        }
        h.redoStack.clear()
    }

    fun undo(tabKey: String, current: TextFieldValue): TextFieldValue? {
        val h = histories[tabKey] ?: return null
        if (h.undoStack.isEmpty()) return null
        val prev = h.undoStack.removeLast()
        h.redoStack.addLast(current)
        while (h.redoStack.size > maxHistory) h.redoStack.removeFirst()
        return prev
    }

    fun redo(tabKey: String, current: TextFieldValue): TextFieldValue? {
        val h = histories[tabKey] ?: return null
        if (h.redoStack.isEmpty()) return null
        val next = h.redoStack.removeLast()
        h.undoStack.addLast(current)
        return next
    }

    fun canUndo(tabKey: String): Boolean = histories[tabKey]?.undoStack?.isNotEmpty() == true
    fun canRedo(tabKey: String): Boolean = histories[tabKey]?.redoStack?.isNotEmpty() == true

    fun renameKey(oldKey: String, newKey: String) {
        histories.remove(oldKey)?.let { histories[newKey] = it }
    }

    fun removeKey(tabKey: String) {
        histories.remove(tabKey)
    }

    fun clearAll() {
        histories.clear()
    }
}
