package com.example.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.CodeLanguage
import com.example.ui.theme.EditorThemePalette

class ColorSlotOffsetMapping(
    private val originalLength: Int,
    private val insertOffsets: IntArray
) : OffsetMapping {
    companion object {
        const val SLOT_WIDTH = 2
    }

    override fun originalToTransformed(offset: Int): Int {
        val o = offset.coerceIn(0, originalLength)
        var added = 0
        for (pos in insertOffsets) {
            if (pos <= o) added += SLOT_WIDTH else break
        }
        return o + added
    }

    override fun transformedToOriginal(offset: Int): Int {
        val tLen = originalLength + insertOffsets.size * SLOT_WIDTH
        val t = offset.coerceIn(0, tLen)
        var added = 0
        for (pos in insertOffsets) {
            val tStart = pos + added
            if (t < tStart) {
                return t - added
            }
            if (t < tStart + SLOT_WIDTH) {
                return pos
            }
            added += SLOT_WIDTH
        }
        return (t - added).coerceIn(0, originalLength)
    }
}

class SyntaxHighlightTransformation(
    private val language: CodeLanguage,
    private val palette: EditorThemePalette,
    private val searchMatches: List<TextRange> = emptyList(),
    private val activeMatchIndex: Int = -1,
    private val colorMatches: List<ColorMatch> = emptyList()
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = SyntaxHighlighter.highlight(
            code = text.text,
            language = language,
            palette = palette,
            searchMatches = searchMatches,
            activeMatchIndex = activeMatchIndex
        )
        if (colorMatches.isEmpty() || text.text.length > 40_000) {
            return TransformedText(highlighted, OffsetMapping.Identity)
        }
        val validMatches = colorMatches
            .filter { it.start >= 0 && it.end <= text.text.length && it.start < it.end }
            .sortedBy { it.start }
        if (validMatches.isEmpty()) {
            return TransformedText(highlighted, OffsetMapping.Identity)
        }
        val offsets = IntArray(validMatches.size) { validMatches[it].start }
        val mapping = ColorSlotOffsetMapping(text.text.length, offsets)
        val raw = text.text
        val slotText = " ".repeat(ColorSlotOffsetMapping.SLOT_WIDTH)
        val transformed = buildAnnotatedString {
            var cursor = 0
            for (m in validMatches) {
                if (m.start > cursor) append(raw.substring(cursor, m.start))
                append(slotText)
                cursor = m.start
            }
            if (cursor < raw.length) append(raw.substring(cursor))
            highlighted.spanStyles.forEach { range ->
                val ns = mapping.originalToTransformed(range.start)
                val ne = mapping.originalToTransformed(range.end)
                if (ns < ne && ne <= length) {
                    addStyle(range.item, ns, ne)
                }
            }
        }
        return TransformedText(transformed, mapping)
    }
}

object SyntaxHighlighter {
    private val kotlinKeywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "data",
        "sealed", "enum", "open", "abstract", "override", "private", "protected", "public",
        "internal", "const", "suspend", "inline", "reified", "companion", "lateinit",
        "if", "else", "when", "for", "while", "do", "return", "break", "continue", "in",
        "is", "as", "try", "catch", "finally", "throw", "null", "true", "false", "this", "super", "by"
    )
    private val javaKeywords = setOf(
        "package", "import", "class", "interface", "enum", "extends", "implements", "public",
        "private", "protected", "static", "final", "abstract", "void", "int", "long", "double",
        "float", "boolean", "char", "byte", "short", "if", "else", "switch", "case", "default",
        "for", "while", "do", "return", "break", "continue", "new", "try", "catch", "finally",
        "throw", "throws", "null", "true", "false", "this", "super", "instanceof", "synchronized"
    )
    private val pythonKeywords = setOf(
        "def", "class", "import", "from", "as", "return", "if", "elif", "else", "for", "while",
        "break", "continue", "pass", "try", "except", "finally", "raise", "with", "lambda",
        "yield", "and", "or", "not", "in", "is", "None", "True", "False", "global", "nonlocal", "async", "await"
    )
    private val jsKeywords = setOf(
        "const", "let", "var", "function", "return", "if", "else", "switch", "case", "default",
        "for", "while", "do", "break", "continue", "class", "extends", "constructor", "new",
        "this", "super", "import", "export", "from", "try", "catch", "finally", "throw",
        "async", "await", "null", "undefined", "true", "false", "typeof", "instanceof", "of", "in",
        "interface", "type", "enum", "implements", "readonly", "private", "public", "protected"
    )
    private val sqlKeywords = setOf(
        "select", "from", "where", "insert", "into", "values", "update", "set", "delete",
        "create", "table", "drop", "alter", "join", "inner", "left", "right", "on", "as",
        "group", "by", "order", "asc", "desc", "limit", "offset", "having", "distinct",
        "and", "or", "not", "null", "is", "in", "like", "primary", "key", "foreign", "count", "sum", "avg"
    )
    private val cKeywords = setOf(
        "include", "define", "ifdef", "ifndef", "endif", "int", "float", "double", "char",
        "void", "long", "short", "unsigned", "signed", "const", "static", "extern", "volatile",
        "struct", "union", "enum", "typedef", "sizeof", "if", "else", "switch", "case",
        "default", "for", "while", "do", "return", "break", "continue", "goto", "NULL", "true", "false", "bool"
    )
    private val cppKeywords = cKeywords + setOf(
        "class", "public", "private", "protected", "namespace", "using", "template", "typename",
        "new", "delete", "nullptr", "auto", "virtual", "override", "final", "constexpr",
        "try", "catch", "throw", "noexcept", "explicit", "operator", "this", "friend", "std", "cout", "cin", "endl"
    )
    private val phpKeywords = setOf(
        "echo", "print", "function", "return", "if", "elseif", "else", "endif", "switch",
        "case", "default", "for", "foreach", "as", "while", "do", "break", "continue",
        "class", "interface", "trait", "extends", "implements", "public", "private", "protected",
        "static", "final", "abstract", "new", "try", "catch", "finally", "throw", "namespace",
        "use", "require", "require_once", "include", "include_once", "array", "true", "false", "null", "match", "fn", "const"
    )
    private val csharpKeywords = setOf(
        "using", "namespace", "class", "struct", "interface", "enum", "record", "public", "private",
        "protected", "internal", "static", "readonly", "const", "void", "int", "long", "float",
        "double", "bool", "string", "var", "async", "await", "if", "else", "switch", "case",
        "default", "for", "foreach", "in", "while", "do", "return", "break", "continue", "new",
        "try", "catch", "finally", "throw", "null", "true", "false", "this", "override", "virtual", "get", "set"
    )
    private val goKeywords = setOf(
        "package", "import", "func", "var", "const", "type", "struct", "interface", "map", "chan",
        "go", "defer", "select", "if", "else", "switch", "case", "default", "for", "range",
        "return", "break", "continue", "fallthrough", "nil", "true", "false", "string", "int",
        "int64", "float64", "bool", "byte", "rune", "error", "make", "len", "append"
    )
    private val rustKeywords = setOf(
        "fn", "let", "mut", "const", "struct", "enum", "impl", "trait", "pub", "use", "mod",
        "crate", "super", "self", "Self", "match", "if", "else", "loop", "while", "for", "in",
        "return", "break", "continue", "where", "async", "await", "move", "ref", "unsafe",
        "true", "false", "Some", "None", "Ok", "Err", "Option", "Result", "Vec", "String", "str"
    )
    private val rubyKeywords = setOf(
        "def", "end", "class", "module", "include", "require", "if", "elsif", "else", "unless",
        "case", "when", "while", "until", "for", "in", "do", "return", "break", "next", "yield",
        "begin", "rescue", "ensure", "raise", "true", "false", "nil", "self", "puts", "print", "attr_accessor"
    )
    private val swiftKeywords = setOf(
        "import", "func", "var", "let", "class", "struct", "enum", "protocol", "extension",
        "public", "private", "internal", "fileprivate", "open", "static", "override", "init",
        "if", "else", "guard", "switch", "case", "default", "for", "in", "while", "repeat",
        "return", "break", "continue", "try", "catch", "throw", "throws", "async", "await",
        "nil", "true", "false", "self", "Self", "some", "any"
    )
    private val dartKeywords = setOf(
        "import", "export", "library", "part", "class", "abstract", "extends", "implements",
        "with", "mixin", "enum", "typedef", "void", "var", "final", "const", "late", "dynamic",
        "int", "double", "num", "bool", "String", "List", "Map", "Set", "Future", "Stream",
        "if", "else", "switch", "case", "default", "for", "in", "while", "do", "return", "break",
        "continue", "try", "catch", "finally", "throw", "async", "await", "yield", "null", "true", "false", "this", "super", "required", "override"
    )
    private val bashKeywords = setOf(
        "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case", "esac",
        "function", "return", "export", "local", "echo", "exit", "cd", "ls", "grep", "cat", "rm", "mkdir", "cp", "mv"
    )

    private val numberRegex = Regex("""\b\d+(\.\d+)?[fFdDlL]?\b|0x[0-9a-fA-F]+""")
    private val typeRegex = Regex("""\b[A-Z][A-Za-z0-9_]*\b""")
    private val fnCallRegex = Regex("""\b([a-zA-Z_][A-Za-z0-9_]*)\s*(?=\()""")
    private val annotationRegex = Regex("""@[A-Za-z_][A-Za-z0-9_]*""")
    private val doubleStringRegex = Regex(""""(?:\\.|[^"\\])*"""")
    private val singleStringRegex = Regex("""'(?:\\.|[^'\\])*'""")
    private val backtickStringRegex = Regex("""`(?:\\.|[^`\\])*`""")
    private val slashLineComment = Regex("""//.*""")
    private val blockComment = Regex("""/\*[\s\S]*?\*/""")
    private val hashComment = Regex("""#.*""")
    private val sqlLineComment = Regex("""--.*""")
    private val htmlComment = Regex("""<!--[\s\S]*?-->""")
    private val htmlTagRegex = Regex("""</?[A-Za-z][A-Za-z0-9:-]*|/?>""")
    private val htmlAttrRegex = Regex("""\b([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*=""")
    private val cssPropRegex = Regex("""([a-zA-Z-]+)\s*:""")
    private val cssColorRegex = Regex("""#[0-9a-fA-F]{3,8}\b""")
    private val jsonKeyRegex = Regex(""""(?:\\.|[^"\\])*"\s*:""")
    private val mdHeadingRegex = Regex("""^#{1,6}\s+.*""", RegexOption.MULTILINE)
    private val mdBoldRegex = Regex("""\*\*[^*\n]+\*\*""")
    private val mdCodeRegex = Regex("""`[^`\n]+`""")
    private val mdBulletRegex = Regex("""^\s*[-*]\s+""", RegexOption.MULTILINE)
    private val yamlKeyRegex = Regex("""^\s*[A-Za-z0-9_.-]+\s*:""", RegexOption.MULTILINE)

    fun highlight(
        code: String,
        language: CodeLanguage,
        palette: EditorThemePalette,
        searchMatches: List<TextRange> = emptyList(),
        activeMatchIndex: Int = -1
    ): AnnotatedString {
        if (code.length > 60_000) {
            return AnnotatedString(code)
        }
        return buildAnnotatedString {
            append(code)
            val kwStyle = SpanStyle(color = palette.keyword, fontWeight = FontWeight.Medium)
            val strStyle = SpanStyle(color = palette.string)
            val numStyle = SpanStyle(color = palette.number)
            val cmtStyle = SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
            val typeStyle = SpanStyle(color = palette.type)
            val fnStyle = SpanStyle(color = palette.function)
            val annStyle = SpanStyle(color = palette.annotation)
            val tagStyle = SpanStyle(color = palette.tag)
            val attrStyle = SpanStyle(color = palette.attribute)

            fun apply(regex: Regex, style: SpanStyle, group: Int = 0) {
                regex.findAll(code).forEach { m ->
                    val range = m.groups[group]?.range ?: return@forEach
                    if (range.first <= range.last && range.last < code.length) {
                        addStyle(style, range.first, range.last + 1)
                    }
                }
            }

            fun applyKeywords(keywords: Set<String>, ignoreCase: Boolean = false) {
                val pattern = if (ignoreCase) Regex("""\b[A-Za-z_][A-Za-z0-9_]*\b""") else Regex("""\b[a-zA-Z_][a-zA-Z0-9_]*\b""")
                pattern.findAll(code).forEach { m ->
                    val word = if (ignoreCase) m.value.lowercase() else m.value
                    if (word in keywords) {
                        addStyle(kwStyle, m.range.first, m.range.last + 1)
                    }
                }
            }

            when (language) {
                CodeLanguage.KOTLIN -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(kotlinKeywords)
                    apply(numberRegex, numStyle)
                    apply(annotationRegex, annStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.JAVA -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(javaKeywords)
                    apply(numberRegex, numStyle)
                    apply(annotationRegex, annStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.PYTHON -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(pythonKeywords)
                    apply(numberRegex, numStyle)
                    apply(annotationRegex, annStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(hashComment, cmtStyle)
                }
                CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(jsKeywords)
                    apply(numberRegex, numStyle)
                    apply(annotationRegex, annStyle)
                    apply(backtickStringRegex, strStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.HTML, CodeLanguage.XML -> {
                    apply(htmlAttrRegex, attrStyle, group = 1)
                    apply(htmlTagRegex, tagStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(htmlComment, cmtStyle)
                }
                CodeLanguage.CSS -> {
                    apply(cssPropRegex, attrStyle, group = 1)
                    apply(cssColorRegex, numStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                }
                CodeLanguage.JSON -> {
                    apply(Regex("""\b(true|false|null)\b"""), kwStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(jsonKeyRegex, attrStyle)
                }
                CodeLanguage.MARKDOWN -> {
                    apply(mdBulletRegex, tagStyle)
                    apply(mdBoldRegex, SpanStyle(color = palette.annotation, fontWeight = FontWeight.Bold))
                    apply(mdCodeRegex, SpanStyle(color = palette.string, background = palette.activeLineBg))
                    apply(mdHeadingRegex, SpanStyle(color = palette.function, fontWeight = FontWeight.Bold))
                }
                CodeLanguage.SQL -> {
                    applyKeywords(sqlKeywords, ignoreCase = true)
                    apply(numberRegex, numStyle)
                    apply(singleStringRegex, strStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(sqlLineComment, cmtStyle)
                    apply(blockComment, cmtStyle)
                }
                CodeLanguage.C -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(cKeywords)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(Regex("""^\s*#.*""", RegexOption.MULTILINE), annStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.CPP -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(cppKeywords)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(Regex("""^\s*#.*""", RegexOption.MULTILINE), annStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.PHP -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(phpKeywords)
                    apply(Regex("""\$[A-Za-z_][A-Za-z0-9_]*"""), attrStyle)
                    apply(Regex("""<\?php|<\?=|\?>"""), tagStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                    apply(hashComment, cmtStyle)
                }
                CodeLanguage.CSHARP,
                CodeLanguage.GO,
                CodeLanguage.RUST,
                CodeLanguage.SWIFT,
                CodeLanguage.DART -> {
                    val kw = when (language) {
                        CodeLanguage.CSHARP -> csharpKeywords
                        CodeLanguage.GO -> goKeywords
                        CodeLanguage.RUST -> rustKeywords
                        CodeLanguage.SWIFT -> swiftKeywords
                        else -> dartKeywords
                    }
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(kw)
                    apply(annotationRegex, annStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(blockComment, cmtStyle)
                    apply(slashLineComment, cmtStyle)
                }
                CodeLanguage.RUBY -> {
                    apply(typeRegex, typeStyle)
                    apply(fnCallRegex, fnStyle, group = 1)
                    applyKeywords(rubyKeywords)
                    apply(Regex("""@[A-Za-z_][A-Za-z0-9_]*"""), attrStyle)
                    apply(Regex(""":\w+"""), annStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(hashComment, cmtStyle)
                }
                CodeLanguage.BASH -> {
                    applyKeywords(bashKeywords)
                    apply(Regex("""\$[A-Za-z_][A-Za-z0-9_]*"""), typeStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(hashComment, cmtStyle)
                }
                CodeLanguage.YAML -> {
                    apply(Regex("""\b(true|false|null)\b"""), kwStyle)
                    apply(numberRegex, numStyle)
                    apply(doubleStringRegex, strStyle)
                    apply(singleStringRegex, strStyle)
                    apply(yamlKeyRegex, attrStyle)
                    apply(hashComment, cmtStyle)
                }
                CodeLanguage.PLAIN -> Unit
            }

            // Apply Find & Replace match highlights on top
            if (searchMatches.isNotEmpty()) {
                val matchBg = palette.warning.copy(alpha = 0.30f)
                val activeBg = palette.warning.copy(alpha = 0.72f)
                searchMatches.forEachIndexed { idx, range ->
                    val s = range.start.coerceIn(0, code.length)
                    val e = range.end.coerceIn(s, code.length)
                    if (s < e) {
                        addStyle(
                            SpanStyle(
                                background = if (idx == activeMatchIndex) activeBg else matchBg,
                                color = if (idx == activeMatchIndex) palette.editorBg else palette.textPrimary
                            ),
                            s,
                            e
                        )
                    }
                }
            }
        }
    }
}
