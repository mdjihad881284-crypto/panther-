package com.example.editor

import androidx.compose.ui.graphics.Color
import com.example.data.CodeLanguage
import kotlin.math.abs
import kotlin.math.roundToInt

data class ColorMatch(
    val start: Int,
    val end: Int,
    val rawText: String,
    val color: Color
)

object ColorParser {
    private const val MAX_MATCHES = 120

    private val hexRegex = Regex("""#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{4}|[0-9a-fA-F]{3})(?![0-9a-fA-F])""")
    private val rgbRegex = Regex("""rgba?\(\s*([\d.]+%?)\s*[,\s]\s*([\d.]+%?)\s*[,\s]\s*([\d.]+%?)(?:\s*[,/]\s*([\d.]+%?))?\s*\)""", RegexOption.IGNORE_CASE)
    private val hslRegex = Regex("""hsla?\(\s*(-?[\d.]+)(?:deg)?\s*[,\s]\s*([\d.]+)%\s*[,\s]\s*([\d.]+)%(?:\s*[,/]\s*([\d.]+%?))?\s*\)""", RegexOption.IGNORE_CASE)
    private val wordRegex = Regex("""\b([a-zA-Z]{3,20})\b""")

    private val jsColorContextRegex = Regex("""(?:color|background|backgroundColor|borderColor|fill|stroke|shadow|outlineColor|tint|accentColor)\s*[:=]\s*['"`]?$""", RegexOption.IGNORE_CASE)
    private val htmlStyleAttrRegex = Regex("""style\s*=\s*(["'])([\s\S]*?)\1""", RegexOption.IGNORE_CASE)
    private val htmlColorAttrRegex = Regex("""\b(?:color|bgcolor|fill|stroke)\s*=\s*(["'])([a-zA-Z]+)\1""", RegexOption.IGNORE_CASE)
    private val styleBlockRegex = Regex("""<style\b[^>]*>([\s\S]*?)</style>""", RegexOption.IGNORE_CASE)

    val namedColors: Map<String, Long> = mapOf(
        "aliceblue" to 0xFFF0F8FF, "antiquewhite" to 0xFFFAEBD7, "aqua" to 0xFF00FFFF,
        "aquamarine" to 0xFF7FFFD4, "azure" to 0xFFF0FFFF, "beige" to 0xFFF5F5DC,
        "bisque" to 0xFFFFE4C4, "black" to 0xFF000000, "blanchedalmond" to 0xFFFFEBCD,
        "blue" to 0xFF0000FF, "blueviolet" to 0xFF8A2BE2, "brown" to 0xFFA52A2A,
        "burlywood" to 0xFFDEB887, "cadetblue" to 0xFF5F9EA0, "chartreuse" to 0xFF7FFF00,
        "chocolate" to 0xFFD2691E, "coral" to 0xFFFF7F50, "cornflowerblue" to 0xFF6495ED,
        "cornsilk" to 0xFFFFF8DC, "crimson" to 0xFFDC143C, "cyan" to 0xFF00FFFF,
        "darkblue" to 0xFF00008B, "darkcyan" to 0xFF008B8B, "darkgoldenrod" to 0xFFB8860B,
        "darkgray" to 0xFFA9A9A9, "darkgreen" to 0xFF006400, "darkgrey" to 0xFFA9A9A9,
        "darkkhaki" to 0xFFBDB76B, "darkmagenta" to 0xFF8B008B, "darkolivegreen" to 0xFF556B2F,
        "darkorange" to 0xFFFF8C00, "darkorchid" to 0xFF9932CC, "darkred" to 0xFF8B0000,
        "darksalmon" to 0xFFE9967A, "darkseagreen" to 0xFF8FBC8F, "darkslateblue" to 0xFF483D8B,
        "darkslategray" to 0xFF2F4F4F, "darkslategrey" to 0xFF2F4F4F, "darkturquoise" to 0xFF00CED1,
        "darkviolet" to 0xFF9400D3, "deeppink" to 0xFFFF1493, "deepskyblue" to 0xFF00BFFF,
        "dimgray" to 0xFF696969, "dimgrey" to 0xFF696969, "dodgerblue" to 0xFF1E90FF,
        "firebrick" to 0xFFB22222, "floralwhite" to 0xFFFFFAF0, "forestgreen" to 0xFF228B22,
        "fuchsia" to 0xFFFF00FF, "gainsboro" to 0xFFDCDCDC, "ghostwhite" to 0xFFF8F8FF,
        "gold" to 0xFFFFD700, "goldenrod" to 0xFFDAA520, "gray" to 0xFF808080,
        "green" to 0xFF008000, "greenyellow" to 0xFFADFF2F, "grey" to 0xFF808080,
        "honeydew" to 0xFFF0FFF0, "hotpink" to 0xFFFF69B4, "indianred" to 0xFFCD5C5C,
        "indigo" to 0xFF4B0082, "ivory" to 0xFFFFFFF0, "khaki" to 0xFFF0E68C,
        "lavender" to 0xFFE6E6FA, "lavenderblush" to 0xFFFFF0F5, "lawngreen" to 0xFF7CFC00,
        "lemonchiffon" to 0xFFFFFACD, "lightblue" to 0xFFADD8E6, "lightcoral" to 0xFFF08080,
        "lightcyan" to 0xFFE0FFFF, "lightgoldenrodyellow" to 0xFFFAFAD2, "lightgray" to 0xFFD3D3D3,
        "lightgreen" to 0xFF90EE90, "lightgrey" to 0xFFD3D3D3, "lightpink" to 0xFFFFB6C1,
        "lightsalmon" to 0xFFFFA07A, "lightseagreen" to 0xFF20B2AA, "lightskyblue" to 0xFF87CEFA,
        "lightslategray" to 0xFF778899, "lightslategrey" to 0xFF778899, "lightsteelblue" to 0xFFB0C4DE,
        "lightyellow" to 0xFFFFFFE0, "lime" to 0xFF00FF00, "limegreen" to 0xFF32CD32,
        "linen" to 0xFFFAF0E6, "magenta" to 0xFFFF00FF, "maroon" to 0xFF800000,
        "mediumaquamarine" to 0xFF66CDAA, "mediumblue" to 0xFF0000CD, "mediumorchid" to 0xFFBA55D3,
        "mediumpurple" to 0xFF9370DB, "mediumseagreen" to 0xFF3CB371, "mediumslateblue" to 0xFF7B68EE,
        "mediumspringgreen" to 0xFF00FA9A, "mediumturquoise" to 0xFF48D1CC, "mediumvioletred" to 0xFFC71585,
        "midnightblue" to 0xFF191970, "mintcream" to 0xFFF5FFFA, "mistyrose" to 0xFFFFE4E1,
        "moccasin" to 0xFFFFE4B5, "navajowhite" to 0xFFFFDEAD, "navy" to 0xFF000080,
        "oldlace" to 0xFFFDF5E6, "olive" to 0xFF808000, "olivedrab" to 0xFF6B8E23,
        "orange" to 0xFFFFA500, "orangered" to 0xFFFF4500, "orchid" to 0xFFDA70D6,
        "palegoldenrod" to 0xFFEEE8AA, "palegreen" to 0xFF98FB98, "paleturquoise" to 0xFFAFEEEE,
        "palevioletred" to 0xFFDB7093, "papayawhip" to 0xFFFFEFD5, "peachpuff" to 0xFFFFDAB9,
        "peru" to 0xFFCD853F, "pink" to 0xFFFFC0CB, "plum" to 0xFFDDA0DD,
        "powderblue" to 0xFFB0E0E6, "purple" to 0xFF800080, "rebeccapurple" to 0xFF663399,
        "red" to 0xFFFF0000, "rosybrown" to 0xFFBC8F8F, "royalblue" to 0xFF4169E1,
        "saddlebrown" to 0xFF8B4513, "salmon" to 0xFFFA807A, "sandybrown" to 0xFFF4A460,
        "seagreen" to 0xFF2E8B57, "seashell" to 0xFFFFF5EE, "sienna" to 0xFFA0522D,
        "silver" to 0xFFC0C0C0, "skyblue" to 0xFF87CEEB, "slateblue" to 0xFF6A5ACD,
        "slategray" to 0xFF708090, "slategrey" to 0xFF708090, "snow" to 0xFFFFFAFA,
        "springgreen" to 0xFF00FF7F, "steelblue" to 0xFF4682B4, "tan" to 0xFFD2B48C,
        "teal" to 0xFF008080, "thistle" to 0xFFD8BFD8, "tomato" to 0xFFFF6347,
        "turquoise" to 0xFF40E0D0, "violet" to 0xFFEE82EE, "wheat" to 0xFFF5DEB3,
        "white" to 0xFFFFFFFF, "whitesmoke" to 0xFFF5F5F5, "yellow" to 0xFFFFFF00,
        "yellowgreen" to 0xFF9ACD32, "transparent" to 0x00000000
    )

    fun findColors(code: String, language: CodeLanguage): List<ColorMatch> {
        if (code.length > 40_000) return emptyList()
        val supportsColors = language in setOf(
            CodeLanguage.CSS, CodeLanguage.HTML, CodeLanguage.XML,
            CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT, CodeLanguage.JSON,
            CodeLanguage.KOTLIN, CodeLanguage.DART
        )
        if (!supportsColors) return emptyList()

        val found = mutableListOf<ColorMatch>()
        val occupied = ArrayList<IntRange>()

        fun overlaps(start: Int, end: Int): Boolean =
            occupied.any { start < it.last && end > it.first }

        fun addMatch(start: Int, end: Int, raw: String, color: Color) {
            if (found.size >= MAX_MATCHES) return
            if (start < 0 || end > code.length || start >= end) return
            if (overlaps(start, end)) return
            occupied.add(start..end)
            found.add(ColorMatch(start, end, raw, color))
        }

        // 1. Hex colors (#rgb, #rgba, #rrggbb, #rrggbbaa)
        hexRegex.findAll(code).forEach { m ->
            // Skip HTML/URL anchors like href="#section" or id selectors like #header
            if (language == CodeLanguage.CSS) {
                // In CSS, only treat hex as a color after ':' or inside a value (not as a selector like #abc {)
                val lineStart = code.lastIndexOf('\n', (m.range.first - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                val beforeOnLine = code.substring(lineStart, m.range.first)
                if (!beforeOnLine.contains(':') && !beforeOnLine.contains('(')) return@forEach
            } else if (language == CodeLanguage.HTML || language == CodeLanguage.XML) {
                val before = code.substring((m.range.first - 8).coerceAtLeast(0), m.range.first).lowercase()
                if (before.endsWith("href=\"") || before.endsWith("href='") || before.endsWith("src=\"")) return@forEach
            }
            parseHex(m.value)?.let { color ->
                addMatch(m.range.first, m.range.last + 1, m.value, color)
            }
        }

        // 2. rgb() / rgba()
        rgbRegex.findAll(code).forEach { m ->
            parseRgb(m)?.let { color ->
                addMatch(m.range.first, m.range.last + 1, m.value, color)
            }
        }

        // 3. hsl() / hsla()
        hslRegex.findAll(code).forEach { m ->
            parseHsl(m)?.let { color ->
                addMatch(m.range.first, m.range.last + 1, m.value, color)
            }
        }

        // 4. Named CSS colors (context-aware to avoid false positives on regular code words)
        when (language) {
            CodeLanguage.CSS -> scanNamedColorsInCssSlice(code, 0, code.length, ::addMatch)
            CodeLanguage.HTML -> {
                styleBlockRegex.findAll(code).forEach { m ->
                    val g = m.groups[1] ?: return@forEach
                    scanNamedColorsInCssSlice(code, g.range.first, g.range.last + 1, ::addMatch)
                }
                htmlStyleAttrRegex.findAll(code).forEach { m ->
                    val g = m.groups[2] ?: return@forEach
                    scanNamedColorsInCssSlice(code, g.range.first, g.range.last + 1, ::addMatch)
                }
                htmlColorAttrRegex.findAll(code).forEach { m ->
                    val g = m.groups[2] ?: return@forEach
                    val lower = g.value.lowercase()
                    namedColors[lower]?.let { argb ->
                        addMatch(g.range.first, g.range.last + 1, g.value, Color(argb))
                    }
                }
            }
            CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT -> {
                wordRegex.findAll(code).forEach { m ->
                    val argb = namedColors[m.value.lowercase()] ?: return@forEach
                    val start = m.range.first
                    val end = m.range.last + 1
                    val before = code.substring((start - 40).coerceAtLeast(0), start)
                    val afterChar = code.getOrNull(end)
                    val isQuoted = start > 0 && (code[start - 1] == '\'' || code[start - 1] == '"' || code[start - 1] == '`') &&
                        (afterChar == '\'' || afterChar == '"' || afterChar == '`')
                    if (isQuoted && jsColorContextRegex.containsMatchIn(before)) {
                        addMatch(start, end, m.value, Color(argb))
                    }
                }
            }
            else -> Unit
        }

        return found.sortedBy { it.start }
    }

    private fun scanNamedColorsInCssSlice(
        fullCode: String,
        sliceStart: Int,
        sliceEnd: Int,
        onMatch: (Int, Int, String, Color) -> Unit
    ) {
        if (sliceStart >= sliceEnd) return
        val slice = fullCode.substring(sliceStart, sliceEnd)
        var braceDepth = 0
        var declStart = 0
        var inComment = false
        var inQuote: Char? = null
        val isStandaloneStyleAttr = !slice.contains('{')

        fun scanValueRange(valStart: Int, valEnd: Int) {
            if (valStart >= valEnd) return
            val valueText = slice.substring(valStart, valEnd)
            wordRegex.findAll(valueText).forEach { wm ->
                val absStart = sliceStart + valStart + wm.range.first
                val absEnd = sliceStart + valStart + wm.range.last + 1
                // Skip hyphenated tokens like "blue-500" or "red-bg" or CSS vars
                val prevCh = fullCode.getOrNull(absStart - 1)
                val nextCh = fullCode.getOrNull(absEnd)
                if (prevCh == '-' || prevCh == '_' || nextCh == '-' || nextCh == '_' || prevCh == '#' || prevCh == '.') {
                    return@forEach
                }
                val argb = namedColors[wm.value.lowercase()] ?: return@forEach
                onMatch(absStart, absEnd, wm.value, Color(argb))
            }
        }

        var i = 0
        while (i < slice.length) {
            val ch = slice[i]
            val next = slice.getOrNull(i + 1)
            when {
                inComment -> {
                    if (ch == '*' && next == '/') {
                        inComment = false
                        i++
                    }
                }
                inQuote != null -> {
                    if (ch == '\\') i++ else if (ch == inQuote) inQuote = null
                }
                else -> {
                    when {
                        ch == '/' && next == '*' -> {
                            inComment = true
                            i++
                        }
                        ch == '"' || ch == '\'' -> inQuote = ch
                        ch == '{' -> {
                            braceDepth++
                            declStart = i + 1
                        }
                        ch == '}' -> {
                            if (braceDepth > 0 || isStandaloneStyleAttr) {
                                val decl = slice.substring(declStart, i)
                                val colon = decl.indexOf(':')
                                if (colon >= 0) scanValueRange(declStart + colon + 1, i)
                            }
                            if (braceDepth > 0) braceDepth--
                            declStart = i + 1
                        }
                        ch == ';' -> {
                            if (braceDepth > 0 || isStandaloneStyleAttr) {
                                val decl = slice.substring(declStart, i)
                                val colon = decl.indexOf(':')
                                if (colon >= 0) scanValueRange(declStart + colon + 1, i)
                            }
                            declStart = i + 1
                        }
                    }
                }
            }
            i++
        }
        // Handle trailing declaration without semicolon (common inside style="color: red" or while typing)
        if ((braceDepth > 0 || isStandaloneStyleAttr) && declStart < slice.length) {
            val decl = slice.substring(declStart)
            val colon = decl.indexOf(':')
            if (colon >= 0) scanValueRange(declStart + colon + 1, slice.length)
        }
    }

    fun parseHex(raw: String): Color? {
        val hex = raw.removePrefix("#").trim()
        return runCatching {
            when (hex.length) {
                3 -> {
                    val r = "${hex[0]}${hex[0]}".toInt(16)
                    val g = "${hex[1]}${hex[1]}".toInt(16)
                    val b = "${hex[2]}${hex[2]}".toInt(16)
                    Color(r, g, b, 255)
                }
                4 -> {
                    val r = "${hex[0]}${hex[0]}".toInt(16)
                    val g = "${hex[1]}${hex[1]}".toInt(16)
                    val b = "${hex[2]}${hex[2]}".toInt(16)
                    val a = "${hex[3]}${hex[3]}".toInt(16)
                    Color(r, g, b, a)
                }
                6 -> {
                    val rgb = hex.toLong(16)
                    Color(0xFF000000L or rgb)
                }
                8 -> {
                    val r = hex.substring(0, 2).toInt(16)
                    val g = hex.substring(2, 4).toInt(16)
                    val b = hex.substring(4, 6).toInt(16)
                    val a = hex.substring(6, 8).toInt(16)
                    Color(r, g, b, a)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun parseChannel(token: String): Int? {
        return if (token.endsWith("%")) {
            token.dropLast(1).toFloatOrNull()?.let { ((it.coerceIn(0f, 100f) / 100f) * 255f).roundToInt() }
        } else {
            token.toFloatOrNull()?.roundToInt()?.coerceIn(0, 255)
        }
    }

    private fun parseAlpha(token: String?): Float {
        if (token.isNullOrBlank()) return 1f
        return if (token.endsWith("%")) {
            (token.dropLast(1).toFloatOrNull() ?: 100f).coerceIn(0f, 100f) / 100f
        } else {
            (token.toFloatOrNull() ?: 1f).coerceIn(0f, 1f)
        }
    }

    private fun parseRgb(m: MatchResult): Color? {
        val r = parseChannel(m.groupValues[1]) ?: return null
        val g = parseChannel(m.groupValues[2]) ?: return null
        val b = parseChannel(m.groupValues[3]) ?: return null
        val a = parseAlpha(m.groupValues.getOrNull(4))
        return Color(r / 255f, g / 255f, b / 255f, a)
    }

    private fun parseHsl(m: MatchResult): Color? {
        val hRaw = m.groupValues[1].toFloatOrNull() ?: return null
        val s = (m.groupValues[2].toFloatOrNull() ?: return null).coerceIn(0f, 100f) / 100f
        val l = (m.groupValues[3].toFloatOrNull() ?: return null).coerceIn(0f, 100f) / 100f
        val a = parseAlpha(m.groupValues.getOrNull(4))
        return hslToColor(hRaw, s, l, a)
    }

    fun hslToColor(hue: Float, saturation: Float, lightness: Float, alpha: Float = 1f): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val c = (1f - abs(2f * lightness - 1f)) * saturation
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = lightness - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = alpha.coerceIn(0f, 1f)
        )
    }

    fun colorToHsl(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val l = (max + min) / 2f
        val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f)).coerceAtLeast(0.0001f)
        val h = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun formatHex(color: Color, includeAlpha: Boolean = color.alpha < 0.995f): String {
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
        val a = (color.alpha * 255f).roundToInt().coerceIn(0, 255)
        return if (includeAlpha) "#%02x%02x%02x%02x".format(r, g, b, a)
        else "#%02x%02x%02x".format(r, g, b)
    }

    fun formatReplacement(newColor: Color, originalText: String): String {
        val lower = originalText.trim().lowercase()
        val r = (newColor.red * 255f).roundToInt().coerceIn(0, 255)
        val g = (newColor.green * 255f).roundToInt().coerceIn(0, 255)
        val b = (newColor.blue * 255f).roundToInt().coerceIn(0, 255)
        val alphaRounded = (newColor.alpha * 100f).roundToInt() / 100f
        return when {
            lower.startsWith("rgba(") || (lower.startsWith("rgb(") && alphaRounded < 1f) ->
                "rgba($r, $g, $b, ${formatAlpha(alphaRounded)})"
            lower.startsWith("rgb(") -> "rgb($r, $g, $b)"
            lower.startsWith("hsla(") || (lower.startsWith("hsl(") && alphaRounded < 1f) -> {
                val hsl = colorToHsl(newColor)
                "hsla(${hsl[0].roundToInt()}, ${(hsl[1] * 100f).roundToInt()}%, ${(hsl[2] * 100f).roundToInt()}%, ${formatAlpha(alphaRounded)})"
            }
            lower.startsWith("hsl(") -> {
                val hsl = colorToHsl(newColor)
                "hsl(${hsl[0].roundToInt()}, ${(hsl[1] * 100f).roundToInt()}%, ${(hsl[2] * 100f).roundToInt()}%)"
            }
            else -> formatHex(newColor, includeAlpha = alphaRounded < 1f)
        }
    }

    private fun formatAlpha(alpha: Float): String {
        val s = "%.2f".format(alpha).trimEnd('0').trimEnd('.')
        return s.ifEmpty { "0" }
    }
}
