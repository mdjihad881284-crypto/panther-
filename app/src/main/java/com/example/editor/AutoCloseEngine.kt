package com.example.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.CodeLanguage

/**
 * Handles IDE-style auto-closing brackets, quotes, HTML/XML tags,
 * closing-character overtyping, smart backspace for empty pairs,
 * and selection wrapping.
 */
object AutoCloseEngine {
    private val bracketPairs = mapOf(
        '(' to ')',
        '{' to '}',
        '[' to ']'
    )
    private val quotePairs = mapOf(
        '"' to '"',
        '\'' to '\'',
        '`' to '`'
    )
    private val htmlVoidTags = setOf(
        "area", "base", "br", "col", "embed", "hr", "img",
        "input", "link", "meta", "param", "source", "track", "wbr"
    )
    private val openingTagNameRegex = Regex("""^<([A-Za-z][A-Za-z0-9:_-]*)(?:\s[\s\S]*)?$""")

    /**
     * Inspects a single TextFieldValue transition and returns an adjusted value
     * when an auto-close, overtype, smart backspace, wrap, or tag-close rule applies,
     * or null to let normal editing / auto-indent proceed.
     */
    fun processChange(
        oldVal: TextFieldValue,
        newVal: TextFieldValue,
        language: CodeLanguage
    ): TextFieldValue? {
        if (oldVal.text == newVal.text) return null
        val isMarkup = language == CodeLanguage.HTML || language == CodeLanguage.XML

        // 1. Smart Backspace: delete empty pair together (e.g. (|) -> |, "|" -> |)
        if (oldVal.selection.collapsed &&
            newVal.selection.collapsed &&
            newVal.text.length == oldVal.text.length - 1
        ) {
            val cursor = oldVal.selection.start
            if (cursor in 1 until oldVal.text.length && newVal.selection.start == cursor - 1) {
                val removeIdx = cursor - 1
                val openCh = oldVal.text[removeIdx]
                val nextCh = oldVal.text[cursor]
                if (closingPairFor(openCh, isMarkup) == nextCh &&
                    newVal.text == oldVal.text.removeRange(removeIdx, removeIdx + 1)
                ) {
                    return TextFieldValue(
                        text = oldVal.text.removeRange(removeIdx, removeIdx + 2),
                        selection = TextRange(removeIdx)
                    )
                }
            }
            return null
        }

        // 2. Wrap Selection: highlight text + type (, {, [, ", ', `, or < (in HTML/XML)
        if (!oldVal.selection.collapsed && newVal.selection.collapsed) {
            val selMin = oldVal.selection.min.coerceIn(0, oldVal.text.length)
            val selMax = oldVal.selection.max.coerceIn(selMin, oldVal.text.length)
            val expectedLen = oldVal.text.length - (selMax - selMin) + 1
            if (newVal.text.length == expectedLen && newVal.selection.start == selMin + 1) {
                val typed = newVal.text[selMin]
                val close = closingPairFor(typed, isMarkup)
                val prefixOk = newVal.text.substring(0, selMin) == oldVal.text.substring(0, selMin)
                val suffixOk = newVal.text.substring(selMin + 1) == oldVal.text.substring(selMax)
                if (close != null && prefixOk && suffixOk) {
                    val selected = oldVal.text.substring(selMin, selMax)
                    val updated = oldVal.text.substring(0, selMin) +
                        typed + selected + close +
                        oldVal.text.substring(selMax)
                    return TextFieldValue(
                        text = updated,
                        selection = TextRange(selMin + 1, selMax + 1)
                    )
                }
            }
            return null
        }

        // 3. Single-character typing at collapsed cursor
        if (!oldVal.selection.collapsed || !newVal.selection.collapsed) return null
        if (newVal.text.length != oldVal.text.length + 1) return null

        val pos = oldVal.selection.start.coerceIn(0, oldVal.text.length)
        if (newVal.selection.start != pos + 1) return null
        if (newVal.text.substring(0, pos) != oldVal.text.substring(0, pos)) return null
        if (newVal.text.substring(pos + 1) != oldVal.text.substring(pos)) return null

        val typed = newVal.text[pos]
        val prevChar = oldVal.text.getOrNull(pos - 1)
        val nextChar = oldVal.text.getOrNull(pos)

        // 3A. Auto-Close HTML/XML tag on '>' (handles both fresh '>' and overtyped '>')
        if (isMarkup && typed == '>' && !isInsideScriptOrStyle(oldVal.text, pos)) {
            val isOvertype = nextChar == '>'
            val tagName = findUnclosedOpeningTag(oldVal.text.substring(0, pos), language)
            if (tagName != null) {
                val afterGtIdx = if (isOvertype) pos + 1 else pos
                val afterGt = oldVal.text.substring(afterGtIdx)
                val alreadyClosed = afterGt.trimStart().startsWith("</$tagName", ignoreCase = true)
                if (!alreadyClosed) {
                    val baseText = if (isOvertype) oldVal.text else newVal.text
                    val insertCloseAt = pos + 1
                    val updated = baseText.substring(0, insertCloseAt) +
                        "</$tagName>" +
                        baseText.substring(insertCloseAt)
                    return TextFieldValue(text = updated, selection = TextRange(insertCloseAt))
                } else if (isOvertype) {
                    return TextFieldValue(text = oldVal.text, selection = TextRange(pos + 1))
                }
            }
        }

        // 3B. Overtyping closing brackets, quotes, '>' (in HTML/XML), or ';' (in CSS / HTML <style>)
        val isCssContext = language == CodeLanguage.CSS ||
            (language == CodeLanguage.HTML && isInsideStyleBlock(oldVal.text, pos))
        if (nextChar == typed && (isOvertypeChar(typed, isMarkup) || (isCssContext && typed == ';'))) {
            return TextFieldValue(
                text = oldVal.text,
                selection = TextRange(pos + 1)
            )
        }

        // 3C. Auto-insert '; ' -> ': |;' after ':' inside a CSS declaration block ({ ... })
        if (isCssContext && typed == ':' && prevChar != '\\' && prevChar != ':') {
            if (shouldAutoInsertCssSemicolon(oldVal.text, pos, nextChar)) {
                val updated = oldVal.text.substring(0, pos) + ": ;" + oldVal.text.substring(pos)
                return TextFieldValue(
                    text = updated,
                    selection = TextRange(pos + 2)
                )
            }
        }

        // 3D. Auto-closing opening brackets, quotes, and '<' (in HTML/XML when appropriate)
        val close = closingPairFor(typed, isMarkup) ?: return null
        if (prevChar == '\\') return null

        // Skip single-quote auto-close for prose apostrophes in Markdown/Plain/HTML markup
        if (typed == '\'' &&
            (language == CodeLanguage.MARKDOWN || language == CodeLanguage.PLAIN ||
                (language == CodeLanguage.HTML && !isInsideScriptOrStyle(oldVal.text, pos))) &&
            prevChar != null && prevChar.isLetter()
        ) {
            return null
        }

        // For '<' in HTML/XML, only auto-close in markup context and not inside an existing tag
        if (typed == '<') {
            if (!shouldAutoCloseAngleBracket(oldVal.text, pos, nextChar, language)) {
                return null
            }
        }

        val updated = oldVal.text.substring(0, pos) + typed + close + oldVal.text.substring(pos)
        return TextFieldValue(
            text = updated,
            selection = TextRange(pos + 1)
        )
    }

    private fun closingPairFor(ch: Char, isMarkup: Boolean): Char? {
        bracketPairs[ch]?.let { return it }
        quotePairs[ch]?.let { return it }
        if (isMarkup && ch == '<') return '>'
        return null
    }

    private fun isOvertypeChar(ch: Char, isMarkup: Boolean): Boolean {
        return ch == ')' || ch == '}' || ch == ']' ||
            ch == '"' || ch == '\'' || ch == '`' ||
            (isMarkup && ch == '>')
    }

    private fun shouldAutoCloseAngleBracket(
        text: String,
        pos: Int,
        nextChar: Char?,
        language: CodeLanguage
    ): Boolean {
        if (language == CodeLanguage.HTML && isInsideScriptOrStyle(text, pos)) return false
        if (nextChar != null && nextChar.isLetterOrDigit()) return false
        // Don't double-close if already inside an unclosed '<...' tag on the current line
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0 || it < 0) 0 else it + 1 }
        val beforeOnLine = text.substring(lineStart, pos)
        val lastOpen = beforeOnLine.lastIndexOf('<')
        val lastClose = beforeOnLine.lastIndexOf('>')
        if (lastOpen > lastClose) return false
        return true
    }

    private fun findUnclosedOpeningTag(textBeforeGt: String, language: CodeLanguage): String? {
        val lastLt = textBeforeGt.lastIndexOf('<')
        if (lastLt < 0) return null
        val lastGt = textBeforeGt.lastIndexOf('>')
        if (lastGt > lastLt) return null

        val candidate = textBeforeGt.substring(lastLt)
        if (candidate.startsWith("</") || candidate.startsWith("<!") || candidate.startsWith("<?")) {
            return null
        }
        // Self-closing tag like <img ... />
        if (candidate.trimEnd().endsWith("/")) return null
        // Ensure quotes inside attribute values are balanced so '>' inside a quoted attr doesn't misfire
        if (!hasBalancedQuotes(candidate)) return null

        val match = openingTagNameRegex.matchEntire(candidate) ?: return null
        val tagName = match.groupValues[1]
        if (language == CodeLanguage.HTML && tagName.lowercase() in htmlVoidTags) return null
        return tagName
    }

    private fun hasBalancedQuotes(text: String): Boolean {
        var inDouble = false
        var inSingle = false
        var escaped = false
        for (c in text) {
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\') {
                escaped = true
                continue
            }
            if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '\'' && !inDouble) inSingle = !inSingle
        }
        return !inDouble && !inSingle
    }

    private fun isInsideStyleBlock(text: String, pos: Int): Boolean {
        val prefix = text.substring(0, pos.coerceIn(0, text.length))
        val lastStyleOpen = prefix.lastIndexOf("<style", ignoreCase = true)
        val lastStyleClose = prefix.lastIndexOf("</style", ignoreCase = true)
        if (lastStyleOpen > lastStyleClose) {
            val openTagEnd = prefix.indexOf('>', startIndex = lastStyleOpen)
            if (openTagEnd in 0 until pos) return true
        }
        return false
    }

    private fun shouldAutoInsertCssSemicolon(text: String, pos: Int, nextChar: Char?): Boolean {
        // Don't double-insert if next character is already ':' or ';'
        if (nextChar == ':' || nextChar == ';') return false

        // Must be immediately after a CSS property name (e.g. color, font-size, --bg), including after '{' or ';'
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0 || it < 0) 0 else it + 1 }
        val beforeOnLine = text.substring(lineStart, pos)
        val afterDelimiter = beforeOnLine.substringAfterLast('{').substringAfterLast(';').trimStart()
        if (!Regex("""^(?:--)?[a-zA-Z][a-zA-Z0-9-]*$""").matches(afterDelimiter)) return false

        // Skip if this declaration (before newline or '}') already has a semicolon
        val lineEnd = text.indexOf('\n', pos).let { if (it < 0) text.length else it }
        if (text.substring(pos, lineEnd).substringBefore('}').contains(';')) return false

        // Must be inside a CSS rule block ({ ... }) so selectors like a:hover stay untouched
        var braceDepth = 0
        var inSingle = false
        var inDouble = false
        var inBlockComment = false
        var i = 0
        val scanLimit = pos.coerceIn(0, text.length)
        while (i < scanLimit) {
            val c = text[i]
            val n = text.getOrNull(i + 1)
            if (inBlockComment) {
                if (c == '*' && n == '/') {
                    inBlockComment = false
                    i += 2
                    continue
                }
                i++
                continue
            }
            if (c == '\\' && (inSingle || inDouble)) {
                i += 2
                continue
            }
            if (!inSingle && !inDouble && c == '/' && n == '*') {
                inBlockComment = true
                i += 2
                continue
            }
            when {
                c == '"' && !inSingle -> inDouble = !inDouble
                c == '\'' && !inDouble -> inSingle = !inSingle
                !inSingle && !inDouble && c == '{' -> braceDepth++
                !inSingle && !inDouble && c == '}' -> braceDepth = (braceDepth - 1).coerceAtLeast(0)
            }
            i++
        }
        return braceDepth > 0 && !inSingle && !inDouble && !inBlockComment
    }

    private fun isInsideScriptOrStyle(text: String, pos: Int): Boolean {
        val prefix = text.substring(0, pos.coerceIn(0, text.length))
        val lastScriptOpen = prefix.lastIndexOf("<script", ignoreCase = true)
        val lastScriptClose = prefix.lastIndexOf("</script", ignoreCase = true)
        if (lastScriptOpen > lastScriptClose) {
            // Confirm we're past the closing '>' of the opening <script ...> tag
            val openTagEnd = prefix.indexOf('>', startIndex = lastScriptOpen)
            if (openTagEnd in 0 until pos) return true
        }
        return isInsideStyleBlock(text, pos)
    }
}
