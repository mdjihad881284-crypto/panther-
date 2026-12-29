package com.example.editor

import com.example.data.CodeLanguage
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.data.OutlineSymbol
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object CodeFormatter {
    fun format(code: String, language: CodeLanguage, indentUnit: String): String {
        return when (language) {
            CodeLanguage.JSON -> formatJson(code, indentUnit)
            CodeLanguage.HTML, CodeLanguage.XML -> formatMarkup(code, indentUnit)
            CodeLanguage.KOTLIN,
            CodeLanguage.JAVA,
            CodeLanguage.JAVASCRIPT,
            CodeLanguage.TYPESCRIPT,
            CodeLanguage.CSS,
            CodeLanguage.C,
            CodeLanguage.CPP,
            CodeLanguage.CSHARP,
            CodeLanguage.GO,
            CodeLanguage.RUST,
            CodeLanguage.SWIFT,
            CodeLanguage.DART,
            CodeLanguage.PHP -> formatBraceLanguage(code, indentUnit)
            else -> code.lines().joinToString("\n") { it.trimEnd() }
        }
    }

    private fun formatJson(code: String, indentUnit: String): String {
        val trimmed = code.trim()
        val spaces = if (indentUnit == "\t") 4 else indentUnit.length
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(spaces)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(spaces)
                else -> code
            }
        }.getOrDefault(code)
    }

    private fun formatBraceLanguage(code: String, indentUnit: String): String {
        var depth = 0
        val out = StringBuilder()
        val lines = code.lines()
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (idx < lines.lastIndex) out.append('\n')
                return@forEachIndexed
            }
            val leadingCloses = trimmed.takeWhile { it == '}' || it == ']' || it == ')' }.length
            val lineDepth = (depth - leadingCloses).coerceAtLeast(0)
            out.append(indentUnit.repeat(lineDepth)).append(trimmed)
            if (idx < lines.lastIndex) out.append('\n')

            var inSingle = false
            var inDouble = false
            var inLineComment = false
            var i = 0
            while (i < trimmed.length) {
                val c = trimmed[i]
                val next = trimmed.getOrNull(i + 1)
                if (!inSingle && !inDouble && c == '/' && next == '/') {
                    inLineComment = true
                }
                if (inLineComment) break
                if (c == '\\' && (inSingle || inDouble)) {
                    i += 2
                    continue
                }
                if (c == '"' && !inSingle) inDouble = !inDouble
                else if (c == '\'' && !inDouble) inSingle = !inSingle
                else if (!inSingle && !inDouble) {
                    when (c) {
                        '{', '[' -> depth++
                        '}', ']' -> depth = (depth - 1).coerceAtLeast(0)
                    }
                }
                i++
            }
        }
        return out.toString()
    }

    private fun formatMarkup(code: String, indentUnit: String): String {
        val voidTags = setOf("meta", "link", "img", "br", "hr", "input", "source", "area", "base", "col", "embed", "param", "track", "wbr")
        var depth = 0
        val out = StringBuilder()
        val lines = code.lines()
        lines.forEachIndexed { idx, raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                if (idx < lines.lastIndex) out.append('\n')
                return@forEachIndexed
            }
            if (trimmed.startsWith("</")) {
                depth = (depth - 1).coerceAtLeast(0)
            }
            out.append(indentUnit.repeat(depth)).append(trimmed)
            if (idx < lines.lastIndex) out.append('\n')

            if (trimmed.startsWith("<") &&
                !trimmed.startsWith("</") &&
                !trimmed.startsWith("<!") &&
                !trimmed.startsWith("<?") &&
                !trimmed.endsWith("/>")
            ) {
                val tagName = trimmed.drop(1).takeWhile { it.isLetterOrDigit() || it == '-' }.lowercase()
                val closesSameLine = trimmed.contains("</$tagName>")
                if (tagName.isNotEmpty() && tagName !in voidTags && !closesSameLine) {
                    depth++
                }
            }
        }
        return out.toString()
    }

    fun analyzeDiagnostics(code: String, language: CodeLanguage): List<DiagnosticItem> {
        val items = mutableListOf<DiagnosticItem>()
        if (code.length > 80_000) return items

        // 1. JSON syntax validation with exact line/column parsing from org.json message
        if (language == CodeLanguage.JSON && code.isNotBlank()) {
            val trimmed = code.trim()
            val leadingTrimOffset = code.indexOf(trimmed).coerceAtLeast(0)
            try {
                if (trimmed.startsWith("[")) JSONArray(trimmed)
                else JSONObject(trimmed)
            } catch (e: JSONException) {
                val msg = e.message ?: "Invalid JSON syntax"
                val charMatch = Regex("""at character (\d+)""").find(msg)
                val (errLine, errCol) = if (charMatch != null) {
                    val idx = (leadingTrimOffset + (charMatch.groupValues[1].toIntOrNull() ?: 0))
                        .coerceIn(0, code.length)
                    offsetToLineCol(code, idx)
                } else {
                    1 to 1
                }
                items += DiagnosticItem(
                    line = errLine,
                    column = errCol,
                    message = msg.substringBefore(" of {").substringBefore(" of [").take(110),
                    severity = DiagnosticSeverity.ERROR,
                    hint = "Check for missing commas, trailing commas, unquoted keys, or mismatched braces in JSON."
                )
            }
        }

        // 2. HTML / XML tag balance & unclosed tag checks (skipping comments, void tags, script/style bodies)
        if (language == CodeLanguage.HTML || language == CodeLanguage.XML) {
            analyzeMarkupDiagnostics(code, isHtml = language == CodeLanguage.HTML, items = items)
        }

        // 3. Bracket balance + unclosed string checks for brace/code languages
        if (language in setOf(
                CodeLanguage.KOTLIN, CodeLanguage.JAVA, CodeLanguage.JAVASCRIPT,
                CodeLanguage.TYPESCRIPT, CodeLanguage.CSS, CodeLanguage.C,
                CodeLanguage.CPP, CodeLanguage.CSHARP, CodeLanguage.GO,
                CodeLanguage.RUST, CodeLanguage.SWIFT, CodeLanguage.DART,
                CodeLanguage.PHP, CodeLanguage.JSON
            )
        ) {
            val stack = ArrayDeque<Triple<Char, Int, Int>>()
            var line = 1
            var col = 1
            var inSingle = false
            var inDouble = false
            var inBacktick = false
            var quoteStartLine = 1
            var quoteStartCol = 1
            var inLineComment = false
            var inBlockComment = false
            var i = 0
            while (i < code.length) {
                val c = code[i]
                val next = code.getOrNull(i + 1)
                if (c == '\n') {
                    // Flag unclosed single/double quotes on the same line (skip multiline template literals)
                    if ((inSingle || inDouble) && language != CodeLanguage.PYTHON && language != CodeLanguage.PHP) {
                        val q = if (inDouble) '"' else '\''
                        items += DiagnosticItem(
                            line = quoteStartLine,
                            column = quoteStartCol,
                            message = "Unclosed string literal ($q)",
                            severity = DiagnosticSeverity.ERROR,
                            hint = "Add the matching closing quote $q before the end of the line."
                        )
                        inSingle = false
                        inDouble = false
                    }
                    inLineComment = false
                    line++
                    col = 1
                    i++
                    continue
                }
                if (inLineComment) {
                    i++
                    col++
                    continue
                }
                if (inBlockComment) {
                    if (c == '*' && next == '/') {
                        inBlockComment = false
                        i += 2
                        col += 2
                        continue
                    }
                    i++
                    col++
                    continue
                }
                if (!inSingle && !inDouble && !inBacktick && language != CodeLanguage.JSON) {
                    if (c == '/' && next == '/' && language != CodeLanguage.CSS) {
                        inLineComment = true
                        i += 2
                        col += 2
                        continue
                    }
                    if (c == '/' && next == '*') {
                        inBlockComment = true
                        i += 2
                        col += 2
                        continue
                    }
                }
                if (c == '\\' && (inSingle || inDouble || inBacktick)) {
                    i += 2
                    col += 2
                    continue
                }
                when {
                    c == '"' && !inSingle && !inBacktick -> {
                        if (!inDouble) {
                            quoteStartLine = line
                            quoteStartCol = col
                        }
                        inDouble = !inDouble
                    }
                    c == '\'' && !inDouble && !inBacktick && language != CodeLanguage.JSON -> {
                        if (!inSingle) {
                            quoteStartLine = line
                            quoteStartCol = col
                        }
                        inSingle = !inSingle
                    }
                    c == '`' && !inSingle && !inDouble && (language == CodeLanguage.JAVASCRIPT || language == CodeLanguage.TYPESCRIPT) -> {
                        if (!inBacktick) {
                            quoteStartLine = line
                            quoteStartCol = col
                        }
                        inBacktick = !inBacktick
                    }
                    !inSingle && !inDouble && !inBacktick -> {
                        if (c == '(' || c == '{' || c == '[') {
                            stack.addLast(Triple(c, line, col))
                        } else if (c == ')' || c == '}' || c == ']') {
                            val expected = when (c) {
                                ')' -> '('
                                '}' -> '{'
                                else -> '['
                            }
                            if (stack.isEmpty() || stack.last().first != expected) {
                                items += DiagnosticItem(
                                    line = line,
                                    column = col,
                                    message = "Unmatched closing bracket '$c'",
                                    severity = DiagnosticSeverity.ERROR,
                                    hint = "Remove the extra '$c' or add the matching opening '$expected' earlier."
                                )
                            } else {
                                stack.removeLast()
                            }
                        }
                    }
                }
                i++
                col++
            }
            if (inSingle || inDouble || inBacktick) {
                val q = when {
                    inDouble -> '"'
                    inSingle -> '\''
                    else -> '`'
                }
                items += DiagnosticItem(
                    line = quoteStartLine,
                    column = quoteStartCol,
                    message = "Unclosed string literal ($q)",
                    severity = DiagnosticSeverity.ERROR,
                    hint = "Close the string starting at line $quoteStartLine with $q."
                )
            }
            if (inBlockComment) {
                items += DiagnosticItem(
                    line = line,
                    column = col,
                    message = "Unclosed block comment '/*'",
                    severity = DiagnosticSeverity.ERROR,
                    hint = "Add '*/' to close the block comment."
                )
            }
            while (stack.isNotEmpty()) {
                val (ch, ln, cl) = stack.removeLast()
                val closing = when (ch) {
                    '(' -> ')'
                    '{' -> '}'
                    else -> ']'
                }
                items += DiagnosticItem(
                    line = ln,
                    column = cl,
                    message = "Unclosed bracket '$ch'",
                    severity = DiagnosticSeverity.ERROR,
                    hint = "Add the matching closing '$closing' for the '$ch' opened on line $ln."
                )
            }
        }

        // 4. CSS declaration checks (missing semicolons / missing colons inside rule blocks)
        if (language == CodeLanguage.CSS) {
            analyzeCssDiagnostics(code, items)
        }

        // 5. Flag TODO / FIXME markers as informational notes
        code.lines().forEachIndexed { idx, lineText ->
            if (lineText.contains("TODO:") || lineText.contains("FIXME:")) {
                val isFixme = lineText.contains("FIXME:")
                items += DiagnosticItem(
                    line = idx + 1,
                    column = (lineText.indexOf(if (isFixme) "FIXME:" else "TODO:") + 1).coerceAtLeast(1),
                    message = lineText.trim().take(80),
                    severity = if (isFixme) DiagnosticSeverity.WARNING else DiagnosticSeverity.INFO,
                    hint = if (isFixme) "Review and resolve this FIXME note." else "Pending task marker."
                )
            }
        }
        return items
            .distinctBy { "${it.line}:${it.column}:${it.message}" }
            .sortedWith(compareBy<DiagnosticItem> { it.severity.ordinal }.thenBy { it.line }.thenBy { it.column })
            .take(30)
    }

    private fun offsetToLineCol(code: String, offset: Int): Pair<Int, Int> {
        var line = 1
        var col = 1
        val safe = offset.coerceIn(0, code.length)
        for (i in 0 until safe) {
            if (code[i] == '\n') {
                line++
                col = 1
            } else {
                col++
            }
        }
        return line to col
    }

    private fun analyzeMarkupDiagnostics(code: String, isHtml: Boolean, items: MutableList<DiagnosticItem>) {
        val voidTags = if (isHtml) {
            setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
        } else {
            emptySet()
        }
        val stack = ArrayDeque<Triple<String, Int, Int>>()
        var i = 0
        var line = 1
        var col = 1
        var inRawTag: String? = null // script or style content

        while (i < code.length) {
            val ch = code[i]
            if (ch == '\n') {
                line++
                col = 1
                i++
                continue
            }
            if (ch == '<') {
                // Skip HTML comments
                if (code.startsWith("<!--", i)) {
                    val endIdx = code.indexOf("-->", i + 4)
                    if (endIdx < 0) {
                        items += DiagnosticItem(
                            line = line,
                            column = col,
                            message = "Unclosed HTML comment '<!--'",
                            severity = DiagnosticSeverity.ERROR,
                            hint = "Add '-->' to close the comment."
                        )
                        return
                    }
                    for (k in i until endIdx + 3) {
                        if (code[k] == '\n') { line++; col = 1 } else col++
                    }
                    i = endIdx + 3
                    continue
                }
                if (code.startsWith("<!", i) || code.startsWith("<?", i)) {
                    val endIdx = code.indexOf('>', i + 2)
                    if (endIdx < 0) return
                    for (k in i until endIdx + 1) {
                        if (code[k] == '\n') { line++; col = 1 } else col++
                    }
                    i = endIdx + 1
                    continue
                }
                val isClosing = code.getOrNull(i + 1) == '/'
                if (inRawTag != null) {
                    if (isClosing && code.substring(i).lowercase().startsWith("</$inRawTag")) {
                        inRawTag = null
                    } else {
                        i++
                        col++
                        continue
                    }
                }
                val tagStartLine = line
                val tagStartCol = col
                val endIdx = code.indexOf('>', i + 1)
                if (endIdx < 0) {
                    items += DiagnosticItem(
                        line = tagStartLine,
                        column = tagStartCol,
                        message = "Unclosed tag '<' missing '>'",
                        severity = DiagnosticSeverity.ERROR,
                        hint = "Add '>' to finish this tag."
                    )
                    return
                }
                val inside = code.substring(i + 1, endIdx).trim()
                val selfClosing = inside.endsWith("/")
                val tagName = inside.removePrefix("/").takeWhile { it.isLetterOrDigit() || it == '-' || it == ':' }.lowercase()
                if (tagName.isNotEmpty()) {
                    if (isClosing) {
                        val matchIdx = stack.indexOfLast { it.first == tagName }
                        if (matchIdx < 0) {
                            items += DiagnosticItem(
                                line = tagStartLine,
                                column = tagStartCol,
                                message = "Unexpected closing tag </$tagName>",
                                severity = DiagnosticSeverity.ERROR,
                                hint = "Remove </$tagName> or add its matching opening <$tagName> tag."
                            )
                        } else {
                            while (stack.lastIndex > matchIdx) {
                                val (unclosed, uLine, uCol) = stack.removeLast()
                                items += DiagnosticItem(
                                    line = uLine,
                                    column = uCol,
                                    message = "Unclosed tag <$unclosed> before </$tagName>",
                                    severity = DiagnosticSeverity.ERROR,
                                    hint = "Add </$unclosed> before line $tagStartLine."
                                )
                            }
                            stack.removeLast()
                        }
                    } else if (!selfClosing && tagName !in voidTags) {
                        stack.addLast(Triple(tagName, tagStartLine, tagStartCol))
                        if (isHtml && (tagName == "script" || tagName == "style")) {
                            inRawTag = tagName
                        }
                    }
                }
                for (k in i until endIdx + 1) {
                    if (code[k] == '\n') { line++; col = 1 } else col++
                }
                i = endIdx + 1
                continue
            }
            i++
            col++
        }
        while (stack.isNotEmpty()) {
            val (tagName, ln, cl) = stack.removeLast()
            items += DiagnosticItem(
                line = ln,
                column = cl,
                message = "Unclosed tag <$tagName>",
                severity = DiagnosticSeverity.ERROR,
                hint = "Add the matching closing tag </$tagName>."
            )
        }
    }

    private fun analyzeCssDiagnostics(code: String, items: MutableList<DiagnosticItem>) {
        val lines = code.lines()
        var braceDepth = 0
        var inComment = false
        var prevNonEmptyLineIdx = -1
        var prevNonEmptyTrim = ""

        lines.forEachIndexed { idx, raw ->
            var line = raw
            if (inComment) {
                val endC = line.indexOf("*/")
                if (endC < 0) return@forEachIndexed
                line = line.substring(endC + 2)
                inComment = false
            }
            // Strip single-line /* ... */ comments
            line = line.replace(Regex("""/\*.*?\*/"""), "")
            val openC = line.indexOf("/*")
            if (openC >= 0) {
                line = line.substring(0, openC)
                inComment = true
            }
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            if (braceDepth > 0 && !trimmed.startsWith("}") && !trimmed.startsWith("@") && !trimmed.endsWith("{")) {
                // Check if the previous declaration line forgot its semicolon
                if (prevNonEmptyLineIdx >= 0 &&
                    prevNonEmptyTrim.contains(':') &&
                    !prevNonEmptyTrim.endsWith(';') &&
                    !prevNonEmptyTrim.endsWith('{') &&
                    !prevNonEmptyTrim.endsWith(',') &&
                    trimmed.contains(':')
                ) {
                    items += DiagnosticItem(
                        line = prevNonEmptyLineIdx + 1,
                        column = lines[prevNonEmptyLineIdx].trimEnd().length.coerceAtLeast(1),
                        message = "Missing semicolon ';' at end of CSS declaration",
                        severity = DiagnosticSeverity.ERROR,
                        hint = "End each CSS property line with ';' so the next property is parsed properly."
                    )
                }
                // Check property line inside rule without a colon
                if (!trimmed.contains(':') && !trimmed.contains('{') && !trimmed.contains('}') && !trimmed.endsWith(',')) {
                    items += DiagnosticItem(
                        line = idx + 1,
                        column = raw.indexOf(trimmed).coerceAtLeast(0) + 1,
                        message = "Invalid CSS declaration '$trimmed' (missing ':')",
                        severity = DiagnosticSeverity.WARNING,
                        hint = "CSS declarations use the format 'property: value;'."
                    )
                }
            }

            for (ch in trimmed) {
                if (ch == '{') braceDepth++
                else if (ch == '}') braceDepth = (braceDepth - 1).coerceAtLeast(0)
            }
            prevNonEmptyLineIdx = idx
            prevNonEmptyTrim = trimmed
        }
    }

    fun extractOutline(code: String, language: CodeLanguage): List<OutlineSymbol> {
        val symbols = mutableListOf<OutlineSymbol>()
        val lines = code.lines()
        val ktJavaFn = Regex("""^\s*(?:public|private|protected|internal|override|suspend|static|final|inline|\s)*\bfun\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val ktClass = Regex("""^\s*(?:data|sealed|enum|open|abstract|public|private|internal|\s)*\b(class|interface|object)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val pyDef = Regex("""^\s*(?:async\s+)?(def|class)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val jsFn = Regex("""^\s*(?:export\s+)?(?:async\s+)?function\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val jsClass = Regex("""^\s*(?:export\s+)?class\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val jsArrow = Regex("""^\s*(?:export\s+)?(?:const|let)\s+([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(?:async\s+)?\(""")
        val mdHead = Regex("""^(#{1,4})\s+(.*)""")
        val cssSel = Regex("""^([.#]?[a-zA-Z][a-zA-Z0-9_.,\s#:>-]*)\s*\{""")
        val htmlId = Regex("""id="([^"]+)"""")
        val htmlTagHead = Regex("""<h[1-3][^>]*>(.*?)</h[1-3]>""")
        val jsonKey = Regex("""^\s{0,2}"([^"]+)"\s*:""")
        val cFn = Regex("""^\s*(?:static\s+|inline\s+|const\s+|virtual\s+)*(?:void|int|float|double|char|bool|long|short|auto|std::\w+|string)\s+\*?\s*([A-Za-z_][A-Za-z0-9_]*)\s*\(""")
        val cClass = Regex("""^\s*(?:class|struct|enum)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val phpFn = Regex("""^\s*(?:public|private|protected|static|\s)*function\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val sqlCreate = Regex("""^\s*CREATE\s+(?:OR\s+REPLACE\s+)?(?:TABLE|VIEW|INDEX)\s+(?:IF\s+NOT\s+EXISTS\s+)?([A-Za-z_][A-Za-z0-9_]*)""", RegexOption.IGNORE_CASE)
        val goRustFn = Regex("""^\s*(?:pub\s+)?(?:async\s+)?(?:func|fn)\s+(?:\([^)]*\)\s*)?([A-Za-z_][A-Za-z0-9_]*)""")
        val typeDecl = Regex("""^\s*(?:pub\s+|public\s+|private\s+|abstract\s+)*(?:class|struct|enum|interface|trait|protocol|module|mixin)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val rubyDef = Regex("""^\s*def\s+([A-Za-z_][A-Za-z0-9_?!]*)""")

        lines.forEachIndexed { idx, line ->
            val ln = idx + 1
            when (language) {
                CodeLanguage.KOTLIN, CodeLanguage.JAVA -> {
                    ktClass.find(line)?.let { symbols += OutlineSymbol(it.groupValues[2], it.groupValues[1], ln) }
                    ktJavaFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fun", ln) }
                    if (language == CodeLanguage.JAVA) {
                        cFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "method", ln) }
                    }
                }
                CodeLanguage.PYTHON -> {
                    pyDef.find(line)?.let { symbols += OutlineSymbol(it.groupValues[2], it.groupValues[1], ln) }
                }
                CodeLanguage.RUBY -> {
                    typeDecl.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "type", ln) }
                    rubyDef.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "def", ln) }
                }
                CodeLanguage.GO, CodeLanguage.RUST, CodeLanguage.SWIFT -> {
                    typeDecl.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "type", ln) }
                    goRustFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fn", ln) }
                }
                CodeLanguage.CSHARP, CodeLanguage.DART -> {
                    typeDecl.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "type", ln) }
                    cFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fn", ln) }
                }
                CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT -> {
                    jsClass.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "class", ln) }
                    jsFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fn", ln) }
                    jsArrow.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "arrow", ln) }
                }
                CodeLanguage.C, CodeLanguage.CPP -> {
                    cClass.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "type", ln) }
                    cFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fn", ln) }
                }
                CodeLanguage.PHP -> {
                    cClass.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "class", ln) }
                    phpFn.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "fn", ln) }
                }
                CodeLanguage.SQL -> {
                    sqlCreate.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "tbl", ln) }
                }
                CodeLanguage.MARKDOWN -> {
                    mdHead.find(line)?.let { symbols += OutlineSymbol(it.groupValues[2].trim(), "H${it.groupValues[1].length}", ln) }
                }
                CodeLanguage.CSS -> {
                    cssSel.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1].trim().take(28), "sel", ln) }
                }
                CodeLanguage.HTML -> {
                    htmlTagHead.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1].trim().take(28), "h", ln) }
                    htmlId.find(line)?.let { symbols += OutlineSymbol("#${it.groupValues[1]}", "id", ln) }
                }
                CodeLanguage.JSON -> {
                    jsonKey.find(line)?.let { symbols += OutlineSymbol(it.groupValues[1], "key", ln) }
                }
                else -> Unit
            }
        }
        return symbols.take(60)
    }
}
