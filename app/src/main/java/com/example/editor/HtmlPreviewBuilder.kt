package com.example.editor

import android.database.sqlite.SQLiteDatabase
import com.example.data.CodeLanguage
import com.example.data.DiagnosticSeverity
import com.example.data.WorkspaceRepository
import org.json.JSONArray
import org.json.JSONObject

data class MissingAssetWarning(
    val kind: String, // "CSS" or "JS"
    val href: String,
    val line: Int,
    val suggestion: String? = null
) {
    val displayMessage: String
        get() = if (suggestion != null) {
            "Missing $kind file \"$href\" — did you mean \"$suggestion\"?"
        } else {
            "Missing $kind file \"$href\" in workspace"
        }
}

data class PreviewBuildResult(
    val html: String,
    val missingAssets: List<MissingAssetWarning> = emptyList(),
    val inlinedAssets: List<String> = emptyList()
)

object HtmlPreviewBuilder {
    private val linkTagRegex = Regex("""<link\b[^>]*\/?>""", RegexOption.IGNORE_CASE)
    private val scriptTagRegex = Regex("""<script\b([^>]*)>([\s\S]*?)<\/script>|<script\b([^>]*)\/>""", RegexOption.IGNORE_CASE)
    // Accepts straight quotes, curly/smart mobile quotes, and unquoted values
    private val attrRegex = Regex("""([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*=\s*(?:["“”]([^"“”]*)["“”]|['‘’]([^'‘’]*)['‘’]|([^\s"'“”‘’=<>`]+))""")
    private val cssImportSimpleRegex = Regex("""@import\s+(?:url\(\s*["'“”‘’]?([^"'“”‘’)]+)["'“”‘’]?\s*\)|["'“”‘’]([^"'“”‘’]+)["'“”‘’])\s*([^;]*);""", RegexOption.IGNORE_CASE)
    private val headOpenTagRegex = Regex("""<head\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val htmlOpenTagRegex = Regex("""<html\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val closingStyleRegex = Regex("""</style""", RegexOption.IGNORE_CASE)
    private val closingScriptRegex = Regex("""</script""", RegexOption.IGNORE_CASE)

    suspend fun buildPreviewResult(
        relativePath: String,
        content: String,
        language: CodeLanguage,
        isDark: Boolean,
        repository: WorkspaceRepository,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): PreviewBuildResult {
        val consoleShim = """
<script>
(function(){
  if (window.__ccShimInstalled) return;
  window.__ccShimInstalled = true;
  const send = function(level, args) {
    try {
      const msg = Array.from(args).map(function(a) {
        if (typeof a === 'object' && a !== null) {
          try { return JSON.stringify(a); } catch(_) { return String(a); }
        }
        return String(a);
      }).join(' ');
      if (window.CodeCraftBridge) window.CodeCraftBridge.log(level, msg);
    } catch(_) {}
  };
  ['log','info','warn','error'].forEach(function(lvl) {
    const orig = console[lvl].bind(console);
    console[lvl] = function() {
      send(lvl, arguments);
      orig.apply(console, arguments);
    };
  });
  window.addEventListener('error', function(e) {
    send('error', [e.message + ' (line ' + (e.lineno || '?') + ')']);
  });
  window.addEventListener('unhandledrejection', function(e) {
    send('error', ['Unhandled Promise Rejection: ' + (e.reason && e.reason.message ? e.reason.message : e.reason)]);
  });
})();
</script>
""".trimIndent()

        return when (language) {
            CodeLanguage.HTML -> buildWebHtmlResult(relativePath, content, consoleShim, repository, inMemoryFiles)
            CodeLanguage.JAVASCRIPT -> PreviewBuildResult(buildJsSandboxHtml(relativePath, content, "JavaScript Runtime", consoleShim, isDark))
            CodeLanguage.TYPESCRIPT -> {
                val transpiled = transpileTypeScriptBasic(content)
                PreviewBuildResult(
                    buildJsSandboxHtml(
                        relativePath = relativePath,
                        jsCode = transpiled,
                        runtimeLabel = "TypeScript → JS Runtime",
                        consoleShim = consoleShim,
                        isDark = isDark
                    )
                )
            }
            CodeLanguage.SQL -> PreviewBuildResult(buildSqlExecutionHtml(relativePath, content, isDark))
            CodeLanguage.MARKDOWN -> PreviewBuildResult(renderMarkdownHtml(content, isDark))
            CodeLanguage.JSON -> PreviewBuildResult(renderJsonPreviewHtml(content, isDark))
            CodeLanguage.PYTHON,
            CodeLanguage.C,
            CodeLanguage.CPP,
            CodeLanguage.CSHARP,
            CodeLanguage.GO,
            CodeLanguage.RUST,
            CodeLanguage.RUBY,
            CodeLanguage.SWIFT,
            CodeLanguage.DART,
            CodeLanguage.JAVA,
            CodeLanguage.PHP,
            CodeLanguage.KOTLIN,
            CodeLanguage.XML,
            CodeLanguage.BASH,
            CodeLanguage.YAML -> PreviewBuildResult(buildStaticAnalysisHtml(relativePath, content, language, isDark))
            else -> {
                val bg = if (isDark) "#1a1b26" else "#ffffff"
                val fg = if (isDark) "#c0caf5" else "#1f2328"
                PreviewBuildResult(
                    """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                    <style>body{background:$bg;color:$fg;font-family:monospace;padding:16px;white-space:pre-wrap;font-size:13px;line-height:1.55}</style>
                    </head><body>${escapeHtml(content)}</body></html>"""
                )
            }
        }
    }

    suspend fun buildPreviewHtml(
        relativePath: String,
        content: String,
        language: CodeLanguage,
        isDark: Boolean,
        repository: WorkspaceRepository,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): String = buildPreviewResult(relativePath, content, language, isDark, repository, inMemoryFiles).html

    /** Scans an HTML document for linked CSS/JS files missing from the workspace (used for Problems tab warnings). */
    suspend fun inspectMissingWebAssets(
        relativePath: String,
        htmlContent: String,
        repository: WorkspaceRepository,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): List<MissingAssetWarning> {
        val warnings = mutableListOf<MissingAssetWarning>()
        linkTagRegex.findAll(htmlContent).forEach { match ->
            val attrs = parseHtmlAttributes(match.value)
            val href = attrs["href"].orEmpty().trim()
            if (!isStylesheetLink(attrs, href) || isRemoteOrInlineUrl(href)) return@forEach
            val resolved = repository.resolveWebAsset(relativePath, href, inMemoryFiles)
            if (resolved == null) {
                val suggestion = repository.findClosestAssetName(href, "css", inMemoryFiles)
                warnings += MissingAssetWarning("CSS", href, lineNumberAt(htmlContent, match.range.first), suggestion)
            }
        }
        scriptTagRegex.findAll(htmlContent).forEach { match ->
            val attrText = match.groupValues[1].ifEmpty { match.groupValues[3] }
            val attrs = parseHtmlAttributes(attrText)
            val src = attrs["src"].orEmpty().trim()
            if (src.isEmpty() || isRemoteOrInlineUrl(src)) return@forEach
            val resolved = repository.resolveWebAsset(relativePath, src, inMemoryFiles)
            if (resolved == null) {
                val suggestion = repository.findClosestAssetName(src, "js", inMemoryFiles)
                warnings += MissingAssetWarning("JS", src, lineNumberAt(htmlContent, match.range.first), suggestion)
            }
        }
        return warnings
    }

    private fun lineNumberAt(text: String, offset: Int): Int {
        var line = 1
        val end = offset.coerceIn(0, text.length)
        for (i in 0 until end) {
            if (text[i] == '\n') line++
        }
        return line
    }

    private fun isStylesheetLink(attrs: Map<String, String>, href: String): Boolean {
        if (href.isEmpty()) return false
        val relTokens = attrs["rel"].orEmpty().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (relTokens.contains("stylesheet")) return true
        // Support omitted rel when href clearly points to a .css file
        val cleanHref = href.substringBefore('?').substringBefore('#').lowercase()
        return relTokens.isEmpty() && cleanHref.endsWith(".css")
    }

    private fun parseHtmlAttributes(rawTag: String): Map<String, String> {
        val attrs = mutableMapOf<String, String>()
        attrRegex.findAll(rawTag).forEach { m ->
            val name = m.groupValues[1].lowercase()
            val value = when {
                m.groups[2] != null -> m.groupValues[2]
                m.groups[3] != null -> m.groupValues[3]
                else -> m.groupValues[4]
            }
            attrs[name] = value
        }
        return attrs
    }

    private fun isRemoteOrInlineUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.isEmpty() ||
            lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("//") ||
            lower.startsWith("data:") ||
            lower.startsWith("blob:")
    }

    private suspend fun inlineCssImports(
        baseRelPath: String,
        css: String,
        repository: WorkspaceRepository,
        inMemoryFiles: Map<String, String>,
        visited: MutableSet<String>
    ): String {
        val matches = cssImportSimpleRegex.findAll(css).toList()
        if (matches.isEmpty()) return css
        var result = css
        for (match in matches.asReversed()) {
            val importHref = match.groupValues[1].ifBlank { match.groupValues[2] }.trim()
            if (isRemoteOrInlineUrl(importHref)) continue
            val media = match.groupValues[3].trim()
            val resolved = repository.resolveWebAsset(baseRelPath, importHref, inMemoryFiles)
            if (resolved != null && visited.add(resolved.relativePath)) {
                val nested = inlineCssImports(resolved.relativePath, resolved.content, repository, inMemoryFiles, visited)
                val replacement = if (media.isNotEmpty()) {
                    "@media $media {\n/* @import $importHref */\n$nested\n}"
                } else {
                    "/* @import $importHref */\n$nested"
                }
                result = result.replaceRange(match.range, replacement)
            }
        }
        return result
    }

    private suspend fun buildWebHtmlResult(
        relativePath: String,
        content: String,
        consoleShim: String,
        repository: WorkspaceRepository,
        inMemoryFiles: Map<String, String>
    ): PreviewBuildResult {
        var html = content.removePrefix("\uFEFF")
        val missingAssets = mutableListOf<MissingAssetWarning>()
        val inlinedAssets = mutableListOf<String>()
        val headMatchInitial = headOpenTagRegex.find(html)
        val headCloseIdx = html.indexOf("</head>", ignoreCase = true)
        val headStylesToInject = mutableListOf<String>()

        // 1. Bundle all local <link rel="stylesheet" href="..."> tags into inline <style> tags
        val linkMatches = linkTagRegex.findAll(html).toList()
        for (match in linkMatches.asReversed()) {
            val attrs = parseHtmlAttributes(match.value)
            val href = attrs["href"].orEmpty().trim()
            if (!isStylesheetLink(attrs, href) || isRemoteOrInlineUrl(href)) continue

            val resolved = repository.resolveWebAsset(relativePath, href, inMemoryFiles)
            if (resolved != null) {
                val visited = mutableSetOf(resolved.relativePath)
                val expandedCss = inlineCssImports(resolved.relativePath, resolved.content, repository, inMemoryFiles, visited)
                val safeCss = closingStyleRegex.replace(expandedCss, "<\\/style")
                val mediaAttr = attrs["media"]?.takeIf { it.isNotBlank() }?.let { " media=\"${escapeHtml(it)}\"" } ?: ""
                val styleBlock = "<style$mediaAttr data-source=\"${escapeHtml(resolved.relativePath)}\">\n/* Inlined: ${resolved.relativePath} */\n$safeCss\n</style>"
                inlinedAssets += resolved.relativePath

                val isInsideHead = headMatchInitial != null && headCloseIdx > headMatchInitial.range.last &&
                    match.range.first in headMatchInitial.range.last..headCloseIdx
                if (isInsideHead) {
                    html = html.replaceRange(match.range, styleBlock)
                } else {
                    // Move stray stylesheet link into <head> so styles apply before body renders
                    html = html.removeRange(match.range)
                    headStylesToInject.add(0, styleBlock)
                }
            } else {
                val suggestion = repository.findClosestAssetName(href, "css", inMemoryFiles)
                missingAssets += MissingAssetWarning("CSS", href, lineNumberAt(html, match.range.first), suggestion)
            }
        }

        // 2. Bundle all local <script src="..."></script> tags into inline <script> tags
        val scriptMatches = scriptTagRegex.findAll(html).toList()
        for (match in scriptMatches.asReversed()) {
            val attrText = match.groupValues[1].ifEmpty { match.groupValues[3] }
            val attrs = parseHtmlAttributes(attrText)
            val src = attrs["src"].orEmpty().trim()
            if (src.isEmpty() || isRemoteOrInlineUrl(src)) continue

            val resolved = repository.resolveWebAsset(relativePath, src, inMemoryFiles)
            if (resolved != null) {
                val safeJs = closingScriptRegex.replace(resolved.content, "<\\/script")
                val typeAttr = attrs["type"]?.takeIf { it.isNotBlank() }?.let { " type=\"${escapeHtml(it)}\"" } ?: ""
                val replacement = "<script$typeAttr data-source=\"${escapeHtml(resolved.relativePath)}\">\n/* Inlined: ${resolved.relativePath} */\n$safeJs\n</script>"
                html = html.replaceRange(match.range, replacement)
                inlinedAssets += resolved.relativePath
            } else {
                val suggestion = repository.findClosestAssetName(src, "js", inMemoryFiles)
                missingAssets += MissingAssetWarning("JS", src, lineNumberAt(html, match.range.first), suggestion)
            }
        }

        // 3. Inject console shim + any moved <style> blocks into <head> (creating <head> if needed)
        val extraHeadStyles = if (headStylesToInject.isEmpty()) "" else "\n" + headStylesToInject.joinToString("\n")
        val injection = consoleShim + extraHeadStyles
        val headMatch = headOpenTagRegex.find(html)
        html = when {
            headMatch != null -> html.replaceRange(headMatch.range, "${headMatch.value}\n$injection")
            htmlOpenTagRegex.find(html) != null -> {
                val hm = htmlOpenTagRegex.find(html)!!
                html.replaceRange(hm.range, "${hm.value}\n<head>\n$injection\n</head>")
            }
            else -> "<head>\n$injection\n</head>\n$html"
        }

        return PreviewBuildResult(
            html = html,
            missingAssets = missingAssets.reversed(),
            inlinedAssets = inlinedAssets.reversed()
        )
    }

    private fun buildJsSandboxHtml(
        relativePath: String,
        jsCode: String,
        runtimeLabel: String,
        consoleShim: String,
        isDark: Boolean
    ): String {
        val bg = if (isDark) "#13141c" else "#f8fafc"
        val card = if (isDark) "#1a1b26" else "#ffffff"
        val fg = if (isDark) "#c0caf5" else "#1f2328"
        val muted = if (isDark) "#787c99" else "#57606a"
        val border = if (isDark) "#292e42" else "#d0d7de"
        val accent = if (isDark) "#7aa2f7" else "#0969da"
        val err = if (isDark) "#f7768e" else "#cf222e"
        val ok = if (isDark) "#9ece6a" else "#1a7f37"
        val safeJs = jsCode.replace("</script", "<\\/script")

        return """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        $consoleShim
        <style>
          *{box-sizing:border-box}
          body{font-family:-apple-system,Roboto,sans-serif;background:$bg;color:$fg;padding:16px;margin:0;line-height:1.5}
          .hdr{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px}
          .tag{font-family:monospace;font-size:11px;font-weight:700;color:$accent;background:rgba(122,162,247,.14);border:1px solid rgba(122,162,247,.3);padding:3px 9px;border-radius:999px}
          .card{background:$card;border:1px solid $border;border-radius:12px;padding:14px;overflow-x:auto}
          pre{font-family:monospace;font-size:13px;margin:0;white-space:pre-wrap;word-break:break-word}
          .err{color:$err;margin-top:8px;font-family:monospace;font-size:12.5px}
          .ok{color:$ok;font-size:12px;font-weight:600;margin-top:12px}
        </style>
        </head><body>
          <div class="hdr"><span class="tag">${escapeHtml(runtimeLabel)}</span><span style="font-family:monospace;font-size:11px;color:$muted">${escapeHtml(relativePath)}</span></div>
          <div class="card"><pre id="out"></pre><div id="errBox" class="err"></div></div>
          <div id="status" class="ok"></div>
          <script>
          (function(){
            const out = document.getElementById('out');
            const errBox = document.getElementById('errBox');
            const status = document.getElementById('status');
            const origLog = console.log;
            const origWarn = console.warn;
            const origErr = console.error;
            function fmt(args){
              return Array.from(args).map(function(a){
                if (typeof a === 'object' && a !== null){ try{ return JSON.stringify(a, null, 2); }catch(_){ return String(a); } }
                return String(a);
              }).join(' ');
            }
            console.log = function(){ out.textContent += fmt(arguments) + '\n'; origLog.apply(console, arguments); };
            console.warn = function(){ out.textContent += '⚠ ' + fmt(arguments) + '\n'; origWarn.apply(console, arguments); };
            console.error = function(){ errBox.textContent += '✕ ' + fmt(arguments) + '\n'; origErr.apply(console, arguments); };
            const t0 = performance.now();
            try {
              $safeJs
              if (!out.textContent && !errBox.textContent) {
                out.textContent = '(Script completed with no console output)';
              }
              status.textContent = '✓ Finished in ' + (performance.now() - t0).toFixed(1) + ' ms';
            } catch(e) {
              console.error(e && e.message ? e.message : String(e));
              status.textContent = '';
            }
          })();
          </script>
        </body></html>"""
    }

    /** Strips common TypeScript type syntax so scripts execute live inside the WebView JS runtime. */
    private fun transpileTypeScriptBasic(ts: String): String {
        var js = ts
        js = js.replace(Regex("""^\s*(?:export\s+)?interface\s+\w+[^{]*\{[\s\S]*?^\}""", setOf(RegexOption.MULTILINE)), "")
        js = js.replace(Regex("""^\s*(?:export\s+)?type\s+\w+\s*=\s*[^;]+;""", setOf(RegexOption.MULTILINE)), "")
        js = js.replace(Regex("""\bexport\s+"""), "")
        js = js.replace(Regex("""\b(public|private|protected|readonly)\s+"""), "")
        js = js.replace(Regex("""\s+as\s+[A-Za-z0-9_<>\[\]|&]+"""), "")
        js = js.replace(Regex("""(\b(?:let|const|var)\s+[A-Za-z_]\w*)\s*:\s*[^=;\n]+"""), "$1")
        js = js.replace(Regex("""(\([A-Za-z0-9_,\s:?\[\]<>|]+\))\s*:\s*[A-Za-z0-9_<>\[\]|&\s]+(?=\s*[{=>])"""), "$1")
        js = js.replace(Regex("""([A-Za-z_]\w*)\??\s*:\s*(?:string|number|boolean|any|void|unknown|never|object|Array<[^>]+>|[A-Za-z_]\w*\[\])"""), "$1")
        return js
    }

    /** Executes SQL scripts for real against a fresh in-memory Android SQLite database. */
    private fun buildSqlExecutionHtml(relativePath: String, sql: String, isDark: Boolean): String {
        val bg = if (isDark) "#13141c" else "#f8fafc"
        val card = if (isDark) "#1a1b26" else "#ffffff"
        val fg = if (isDark) "#c0caf5" else "#1f2328"
        val muted = if (isDark) "#787c99" else "#57606a"
        val border = if (isDark) "#292e42" else "#d0d7de"
        val accent = if (isDark) "#2ac3de" else "#0969da"
        val ok = if (isDark) "#9ece6a" else "#1a7f37"
        val err = if (isDark) "#f7768e" else "#cf222e"
        val thBg = if (isDark) "#23253a" else "#f0f4f8"

        val cleaned = sql
            .replace(Regex("""/\*[\s\S]*?\*/"""), "")
            .lines()
            .filterNot { it.trim().startsWith("--") }
            .joinToString("\n")
        val statements = cleaned.split(';').map { it.trim() }.filter { it.isNotEmpty() }

        val out = StringBuilder()
        var db: SQLiteDatabase? = null
        try {
            db = SQLiteDatabase.create(null)
            if (statements.isEmpty()) {
                out.append("""<div class="card" style="color:$muted">No SQL statements found to execute.</div>""")
            }
            statements.forEachIndexed { idx, stmt ->
                val isQuery = Regex("""^\s*(SELECT|PRAGMA|EXPLAIN|WITH)\b""", RegexOption.IGNORE_CASE).containsMatchIn(stmt)
                out.append("""<div class="card"><div class="stmt">#${idx + 1} • ${escapeHtml(stmt.take(120))}${if (stmt.length > 120) "…" else ""}</div>""")
                try {
                    if (isQuery) {
                        db.rawQuery(stmt, null).use { cursor ->
                            val cols = cursor.columnNames
                            var rows = 0
                            out.append("""<div class="tbl-wrap"><table><thead><tr>""")
                            cols.forEach { out.append("<th>${escapeHtml(it)}</th>") }
                            out.append("</tr></thead><tbody>")
                            while (cursor.moveToNext() && rows < 150) {
                                rows++
                                out.append("<tr>")
                                for (c in cols.indices) {
                                    val cell = if (cursor.isNull(c)) "NULL" else cursor.getString(c)
                                    out.append("<td>${escapeHtml(cell)}</td>")
                                }
                                out.append("</tr>")
                            }
                            out.append("</tbody></table></div>")
                            out.append("""<div class="ok">✓ Returned $rows row(s)</div>""")
                        }
                    } else {
                        db.execSQL(stmt)
                        out.append("""<div class="ok">✓ Statement executed</div>""")
                    }
                } catch (e: Exception) {
                    out.append("""<div class="err">✕ ${escapeHtml(e.message ?: "SQL error")}</div>""")
                }
                out.append("</div>")
            }
        } catch (e: Exception) {
            out.append("""<div class="card"><div class="err">✕ Database error: ${escapeHtml(e.message ?: "Unknown")}</div></div>""")
        } finally {
            db?.close()
        }

        return """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
          *{box-sizing:border-box}
          body{font-family:-apple-system,Roboto,sans-serif;background:$bg;color:$fg;padding:16px;margin:0;line-height:1.45}
          .hdr{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px}
          .tag{font-family:monospace;font-size:11px;font-weight:700;color:$accent;background:rgba(42,195,222,.14);border:1px solid rgba(42,195,222,.32);padding:3px 9px;border-radius:999px}
          .card{background:$card;border:1px solid $border;border-radius:12px;padding:12px;margin-bottom:12px}
          .stmt{font-family:monospace;font-size:11.5px;color:$muted;margin-bottom:8px;word-break:break-word}
          .tbl-wrap{overflow-x:auto;border-radius:8px;border:1px solid $border}
          table{width:100%;border-collapse:collapse;font-family:monospace;font-size:12px}
          th{background:$thBg;color:$accent;text-align:left;padding:7px 10px;border-bottom:1px solid $border;white-space:nowrap}
          td{padding:6px 10px;border-bottom:1px solid $border;white-space:nowrap}
          tr:last-child td{border-bottom:none}
          .ok{color:$ok;font-size:11.5px;font-weight:600;margin-top:8px}
          .err{color:$err;font-family:monospace;font-size:12px;margin-top:6px}
        </style></head><body>
          <div class="hdr"><span class="tag">SQLite In-Memory Engine</span><span style="font-family:monospace;font-size:11px;color:$muted">${escapeHtml(relativePath)}</span></div>
          $out
        </body></html>"""
    }

    /** Honest on-device inspector & diagnostic summary for compiled, server, and config/script languages. */
    private fun buildStaticAnalysisHtml(
        relativePath: String,
        content: String,
        language: CodeLanguage,
        isDark: Boolean
    ): String {
        val bg = if (isDark) "#13141c" else "#f8fafc"
        val card = if (isDark) "#1a1b26" else "#ffffff"
        val fg = if (isDark) "#c0caf5" else "#1f2328"
        val muted = if (isDark) "#787c99" else "#57606a"
        val border = if (isDark) "#292e42" else "#d0d7de"
        val accent = if (isDark) "#7aa2f7" else "#0969da"
        val ok = if (isDark) "#9ece6a" else "#1a7f37"
        val warn = if (isDark) "#e0af68" else "#9a6700"
        val err = if (isDark) "#f7768e" else "#cf222e"

        val diagnostics = CodeFormatter.analyzeDiagnostics(content, language)
        val errors = diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }
        val warnings = diagnostics.filter { it.severity != DiagnosticSeverity.ERROR }
        val outline = CodeFormatter.extractOutline(content, language)
        val lineCount = content.lines().size
        val fileName = relativePath.substringAfterLast('/')
        val baseName = fileName.substringBeforeLast('.', fileName)

        val cliCmd = when (language) {
            CodeLanguage.PYTHON -> "python3 $fileName"
            CodeLanguage.C -> "gcc $fileName -o $baseName && ./$baseName"
            CodeLanguage.CPP -> "g++ -std=c++17 $fileName -o $baseName && ./$baseName"
            CodeLanguage.CSHARP -> "dotnet run"
            CodeLanguage.GO -> "go run $fileName"
            CodeLanguage.RUST -> "rustc $fileName -o $baseName && ./$baseName"
            CodeLanguage.RUBY -> "ruby $fileName"
            CodeLanguage.SWIFT -> "swift $fileName"
            CodeLanguage.DART -> "dart run $fileName"
            CodeLanguage.JAVA -> "javac $fileName && java $baseName"
            CodeLanguage.PHP -> "php $fileName"
            CodeLanguage.KOTLIN -> "kotlinc $fileName -include-runtime -d $baseName.jar && java -jar $baseName.jar"
            CodeLanguage.BASH -> "bash $fileName"
            CodeLanguage.XML -> "xmllint --noout $fileName"
            CodeLanguage.YAML -> "python3 -c \"import yaml; print(yaml.safe_load(open('$fileName')))\""
            else -> fileName
        }

        val diagHtml = if (errors.isEmpty() && warnings.isEmpty()) {
            """<div class="ok">✓ Bracket & structure check passed (0 errors)</div>"""
        } else {
            diagnostics.joinToString("") { d ->
                val cls = when (d.severity) {
                    DiagnosticSeverity.ERROR -> "err"
                    DiagnosticSeverity.WARNING -> "warn"
                    DiagnosticSeverity.INFO -> "muted"
                }
                """<div class="row"><span class="$cls">${d.severity.name}</span> <span>Ln ${d.line}:${d.column} — ${escapeHtml(d.message)}</span></div>"""
            }
        }

        val symbolsHtml = if (outline.isEmpty()) {
            """<div class="muted" style="font-size:12px">No top-level functions, classes, or types detected.</div>"""
        } else {
            outline.take(24).joinToString("") { s ->
                """<div class="sym"><span class="kind">${escapeHtml(s.kind)}</span><span class="name">${escapeHtml(s.name)}</span><span class="ln">L${s.line}</span></div>"""
            }
        }

        return """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
          *{box-sizing:border-box}
          body{font-family:-apple-system,Roboto,sans-serif;background:$bg;color:$fg;padding:16px;margin:0;line-height:1.5}
          .hdr{display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;gap:8px;flex-wrap:wrap}
          .tag{font-family:monospace;font-size:11px;font-weight:700;color:$accent;background:rgba(122,162,247,.14);border:1px solid rgba(122,162,247,.3);padding:3px 10px;border-radius:999px}
          .card{background:$card;border:1px solid $border;border-radius:12px;padding:14px;margin-bottom:12px}
          h3{font-size:11px;letter-spacing:.08em;color:$muted;margin:0 0 10px;text-transform:uppercase}
          .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}
          .kpi{background:$bg;border:1px solid $border;border-radius:8px;padding:10px;text-align:center}
          .kpi b{display:block;font-family:monospace;font-size:18px;color:$accent}
          .kpi span{font-size:11px;color:$muted}
          .cmd{font-family:monospace;font-size:12.5px;background:$bg;border:1px solid $border;border-radius:8px;padding:10px 12px;overflow-x:auto;color:$ok}
          .note{font-size:12.5px;color:$muted;margin-top:8px}
          .row{font-family:monospace;font-size:12px;padding:5px 0;border-bottom:1px solid $border}
          .row:last-child{border-bottom:none}
          .sym{display:flex;align-items:center;gap:8px;padding:5px 0;border-bottom:1px solid $border;font-family:monospace;font-size:12px}
          .sym:last-child{border-bottom:none}
          .kind{font-size:10px;font-weight:700;color:$accent;background:rgba(122,162,247,.14);padding:1px 6px;border-radius:4px}
          .name{flex:1}
          .ln{color:$muted;font-size:11px}
          .ok{color:$ok;font-weight:600;font-size:12.5px}
          .warn{color:$warn;font-weight:700}
          .err{color:$err;font-weight:700}
          .muted{color:$muted}
        </style></head><body>
          <div class="hdr">
            <span class="tag">${escapeHtml(language.displayName)} Inspector</span>
            <span style="font-family:monospace;font-size:11.5px;color:$muted">${escapeHtml(relativePath)}</span>
          </div>
          <div class="card">
            <h3>Metrics</h3>
            <div class="grid">
              <div class="kpi"><b>$lineCount</b><span>Lines</span></div>
              <div class="kpi"><b>${outline.size}</b><span>Symbols</span></div>
              <div class="kpi"><b style="color:${if (errors.isEmpty()) ok else err}">${errors.size}</b><span>Errors</span></div>
            </div>
          </div>
          <div class="card">
            <h3>Syntax & Bracket Check</h3>
            $diagHtml
          </div>
          <div class="card">
            <h3>Detected Symbols</h3>
            $symbolsHtml
          </div>
          <div class="card">
            <h3>Terminal Run Command</h3>
            <div class="cmd">$ ${escapeHtml(cliCmd)}</div>
            <div class="note">Full native/server execution for ${escapeHtml(language.displayName)} requires a desktop/server toolchain (Android forbids bundling external compilers). HTML, CSS, JavaScript, TypeScript, SQL (SQLite), JSON, and Markdown execute directly on-device inside CodeCraft.</div>
          </div>
        </body></html>"""
    }

    private fun renderJsonPreviewHtml(content: String, isDark: Boolean): String {
        val bg = if (isDark) "#13141c" else "#f8fafc"
        val card = if (isDark) "#1a1b26" else "#ffffff"
        val fg = if (isDark) "#c0caf5" else "#1f2328"
        val accent = if (isDark) "#7aa2f7" else "#0969da"
        val border = if (isDark) "#292e42" else "#d0d7de"
        val errColor = if (isDark) "#f7768e" else "#cf222e"
        val okColor = if (isDark) "#9ece6a" else "#1a7f37"
        val trimmed = content.trim()
        val bodyHtml = try {
            val formatted = if (trimmed.startsWith("[")) JSONArray(trimmed).toString(2) else JSONObject(trimmed).toString(2)
            val meta = if (trimmed.startsWith("[")) {
                "Array • ${JSONArray(trimmed).length()} item(s)"
            } else {
                "Object • ${JSONObject(trimmed).length()} root key(s)"
            }
            """<div style="color:$okColor;font-weight:700;margin-bottom:8px">✓ Valid JSON — $meta</div>
               <div style="background:$card;border:1px solid $border;border-radius:12px;padding:14px;overflow-x:auto">
               <pre style="color:$accent;margin:0;white-space:pre">${escapeHtml(formatted)}</pre></div>"""
        } catch (e: Exception) {
            """<div style="background:$card;border:1px solid $errColor;border-radius:12px;padding:14px">
               <div style="color:$errColor;font-weight:700;margin-bottom:6px">✕ Invalid JSON</div>
               <div style="color:$errColor">${escapeHtml(e.message ?: "Parse error")}</div></div>"""
        }
        return """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>body{background:$bg;color:$fg;font-family:monospace;padding:16px;font-size:13px;line-height:1.5;margin:0}</style>
            </head><body>$bodyHtml</body></html>"""
    }

    private fun renderMarkdownHtml(md: String, isDark: Boolean): String {
        val bg = if (isDark) "#13141c" else "#f8fafc"
        val card = if (isDark) "#1a1b26" else "#ffffff"
        val fg = if (isDark) "#c0caf5" else "#1f2328"
        val muted = if (isDark) "#787c99" else "#57606a"
        val accent = if (isDark) "#7aa2f7" else "#0969da"
        val border = if (isDark) "#292e42" else "#d0d7de"

        val sb = StringBuilder()
        var inList = false
        var inOrdered = false
        var inCode = false
        fun closeLists() {
            if (inList) { sb.append("</ul>"); inList = false }
            if (inOrdered) { sb.append("</ol>"); inOrdered = false }
        }
        fun inlineFmt(s: String): String {
            return escapeHtml(s)
                .replace(Regex("""`([^`]+)`"""), "<code>$1</code>")
                .replace(Regex("""\*\*([^*]+)\*\*"""), "<strong>$1</strong>")
                .replace(Regex("""\*([^*]+)\*"""), "<em>$1</em>")
        }

        md.lines().forEach { line ->
            val t = line.trim()
            if (t.startsWith("```")) {
                closeLists()
                if (!inCode) { sb.append("<pre><code>"); inCode = true }
                else { sb.append("</code></pre>"); inCode = false }
                return@forEach
            }
            if (inCode) {
                sb.append(escapeHtml(line)).append("\n")
                return@forEach
            }
            if (t.isEmpty()) {
                closeLists()
                return@forEach
            }
            when {
                t.startsWith("### ") -> { closeLists(); sb.append("<h3>${inlineFmt(t.drop(4))}</h3>") }
                t.startsWith("## ") -> { closeLists(); sb.append("<h2>${inlineFmt(t.drop(3))}</h2>") }
                t.startsWith("# ") -> { closeLists(); sb.append("<h1>${inlineFmt(t.drop(2))}</h1>") }
                t.startsWith("> ") -> { closeLists(); sb.append("<blockquote>${inlineFmt(t.drop(2))}</blockquote>") }
                t.startsWith("- ") || t.startsWith("* ") -> {
                    if (inOrdered) { sb.append("</ol>"); inOrdered = false }
                    if (!inList) { sb.append("<ul>"); inList = true }
                    sb.append("<li>${inlineFmt(t.drop(2))}</li>")
                }
                Regex("""^\d+\.\s+""").containsMatchIn(t) -> {
                    if (inList) { sb.append("</ul>"); inList = false }
                    if (!inOrdered) { sb.append("<ol>"); inOrdered = true }
                    sb.append("<li>${inlineFmt(t.replaceFirst(Regex("""^\d+\.\s+"""), ""))}</li>")
                }
                else -> { closeLists(); sb.append("<p>${inlineFmt(t)}</p>") }
            }
        }
        closeLists()
        if (inCode) sb.append("</code></pre>")

        return """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
          body{background:$bg;color:$fg;font-family:-apple-system,Roboto,sans-serif;padding:18px;font-size:14.5px;line-height:1.65;margin:0}
          h1{font-size:23px;color:$accent;border-bottom:1px solid $border;padding-bottom:8px;margin:0 0 14px}
          h2{font-size:18px;margin:20px 0 8px}
          h3{font-size:15px;margin:14px 0 6px;color:$muted}
          p{margin:0 0 10px}
          ul,ol{padding-left:22px;margin:0 0 12px}
          li{margin-bottom:4px}
          blockquote{margin:10px 0;padding:8px 14px;border-left:3px solid $accent;background:$card;border-radius:0 8px 8px 0;color:$muted}
          code{background:$card;border:1px solid $border;padding:1px 6px;border-radius:5px;font-family:monospace;font-size:12.5px}
          pre{background:$card;border:1px solid $border;border-radius:10px;padding:12px;overflow-x:auto;margin:10px 0}
          pre code{border:none;padding:0;background:transparent}
        </style></head><body>$sb</body></html>"""
    }

    private fun escapeHtml(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
