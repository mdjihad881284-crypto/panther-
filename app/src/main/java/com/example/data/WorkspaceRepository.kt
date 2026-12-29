package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class WorkspaceRepository(context: Context) {
    private val workspaceRoot: File = File(context.filesDir, "workspace").apply {
        if (!exists()) mkdirs()
    }
    private val prefs = context.getSharedPreferences("codecraft_workspace_meta", Context.MODE_PRIVATE)

    suspend fun ensureSeeded(): Unit = withContext(Dispatchers.IO) {
        val alreadySeeded = prefs.getBoolean("seeded_v1", false)
        val existingFiles = workspaceRoot.listFiles().orEmpty()
        if (!alreadySeeded && existingFiles.isEmpty()) {
            seedStarterFiles()
            prefs.edit().putBoolean("seeded_v1", true).apply()
        }
    }

    suspend fun resetStarterWorkspace(): Unit = withContext(Dispatchers.IO) {
        workspaceRoot.listFiles()?.forEach { it.deleteRecursively() }
        seedStarterFiles()
        prefs.edit().putBoolean("seeded_v1", true).apply()
    }

    private fun seedStarterFiles() {
        StarterWorkspace.files.forEach { (relPath, content) ->
            val target = resolveSafeFile(relPath) ?: return@forEach
            target.parentFile?.mkdirs()
            target.writeText(content)
        }
    }

    /** Prevents path traversal attacks by enforcing canonical containment inside workspaceRoot. */
    private fun resolveSafeFile(relativePath: String): File? {
        val clean = relativePath.trim().replace('\\', '/').trimStart('/')
        if (clean.isEmpty()) return workspaceRoot
        val candidate = File(workspaceRoot, clean)
        val rootCanonical = workspaceRoot.canonicalPath
        val candidateCanonical = candidate.canonicalPath
        return if (candidateCanonical == rootCanonical || candidateCanonical.startsWith("$rootCanonical/")) {
            candidate
        } else {
            null
        }
    }

    private fun toRelativePath(file: File): String {
        val rootPath = workspaceRoot.canonicalPath
        val filePath = file.canonicalPath
        return filePath.removePrefix(rootPath).trimStart('/').replace('\\', '/')
    }

    suspend fun listTree(expandedDirs: Set<String>): List<FileNode> = withContext(Dispatchers.IO) {
        val result = mutableListOf<FileNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles().orEmpty().sortedWith(
                compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) }
            )
            for (child in children) {
                val relPath = toRelativePath(child)
                val isDir = child.isDirectory
                result += FileNode(
                    relativePath = relPath,
                    name = child.name,
                    isDirectory = isDir,
                    depth = depth,
                    sizeBytes = if (isDir) 0L else child.length(),
                    lastModified = child.lastModified(),
                    childCount = if (isDir) child.listFiles()?.size ?: 0 else 0
                )
                if (isDir && relPath in expandedDirs) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(workspaceRoot, 0)
        result
    }

    suspend fun listAllDirectoryPaths(): List<String> = withContext(Dispatchers.IO) {
        val dirs = mutableListOf("")
        fun walk(dir: File) {
            dir.listFiles().orEmpty().filter { it.isDirectory }.forEach { sub ->
                dirs += toRelativePath(sub)
                walk(sub)
            }
        }
        walk(workspaceRoot)
        dirs.sorted()
    }

    suspend fun readFile(relativePath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafeFile(relativePath)
                ?: throw SecurityException("Invalid file path")
            if (!file.exists() || !file.isFile) {
                throw IllegalStateException("File not found: $relativePath")
            }
            file.readText()
        }
    }

    data class ResolvedWebAsset(val relativePath: String, val content: String)
    data class ResolvedAssetBytes(val bytes: ByteArray, val mimeType: String)

    private fun isExternalOrSpecialUrl(url: String): Boolean {
        val lower = url.trim().lowercase(Locale.ROOT)
        return lower.isEmpty() ||
            lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("//") ||
            lower.startsWith("data:") ||
            lower.startsWith("blob:") ||
            lower.startsWith("mailto:") ||
            lower.startsWith("javascript:") ||
            lower.startsWith("#")
    }

    private fun normalizeRelativeRef(baseFileRelPath: String, referencedPath: String): String? {
        val stripped = referencedPath
            .substringBefore('?')
            .substringBefore('#')
            .trim()
            .replace('\\', '/')
        if (isExternalOrSpecialUrl(stripped)) return null
        val decoded = runCatching {
            java.net.URLDecoder.decode(stripped, "UTF-8")
        }.getOrDefault(stripped)
        val baseDir = baseFileRelPath.replace('\\', '/').substringBeforeLast('/', "")
        val rawCombined = if (decoded.startsWith("/")) {
            decoded.trimStart('/')
        } else if (baseDir.isEmpty()) {
            decoded
        } else {
            "$baseDir/$decoded"
        }
        // Collapse "." and ".." segments safely without escaping root
        val parts = ArrayDeque<String>()
        rawCombined.split('/').forEach { segment ->
            when {
                segment.isEmpty() || segment == "." -> Unit
                segment == ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        val normalized = parts.joinToString("/")
        return normalized.ifEmpty { null }
    }

    private fun listAllFilesSync(): List<File> {
        val out = mutableListOf<File>()
        fun walk(dir: File) {
            dir.listFiles().orEmpty().forEach { child ->
                if (child.isDirectory) walk(child) else out += child
            }
        }
        walk(workspaceRoot)
        return out
    }

    private fun findWorkspaceFileFlexible(
        normalizedPath: String,
        baseDir: String,
        inMemoryFiles: Map<String, String>
    ): ResolvedWebAsset? {
        val normalizedInMemory = inMemoryFiles.entries.associate { (k, v) ->
            k.replace('\\', '/').trimStart('/') to v
        }

        // 1. Exact in-memory open tab match
        normalizedInMemory[normalizedPath]?.let { return ResolvedWebAsset(normalizedPath, it.removePrefix("\uFEFF")) }

        // 2. Exact on-disk file match
        resolveSafeFile(normalizedPath)?.let { f ->
            if (f.exists() && f.isFile) {
                return ResolvedWebAsset(toRelativePath(f), f.readText().removePrefix("\uFEFF"))
            }
        }

        // 3. Case-insensitive full relative path match (in-memory then disk)
        normalizedInMemory.entries.firstOrNull { it.key.equals(normalizedPath, ignoreCase = true) }?.let {
            return ResolvedWebAsset(it.key, it.value.removePrefix("\uFEFF"))
        }
        val allDiskFiles = listAllFilesSync()
        allDiskFiles.firstOrNull { toRelativePath(it).equals(normalizedPath, ignoreCase = true) }?.let { f ->
            val rel = toRelativePath(f)
            return ResolvedWebAsset(rel, (normalizedInMemory[rel] ?: f.readText()).removePrefix("\uFEFF"))
        }

        // 4. Fallback: match by file name (handles e.g. href="stayl.css" when saved under styles/stayl.css)
        val targetName = normalizedPath.substringAfterLast('/')
        if (targetName.isNotEmpty()) {
            val memByName = normalizedInMemory.keys
                .filter { it.substringAfterLast('/').equals(targetName, ignoreCase = true) }
                .sortedWith(compareBy<String>({ !it.startsWith(if (baseDir.isEmpty()) "" else "$baseDir/") }, { it.count { c -> c == '/' } }, { it.length }))
            if (memByName.isNotEmpty()) {
                val best = memByName.first()
                return ResolvedWebAsset(best, normalizedInMemory.getValue(best).removePrefix("\uFEFF"))
            }
            val diskByName = allDiskFiles
                .map { toRelativePath(it) to it }
                .filter { (rel, _) -> rel.substringAfterLast('/').equals(targetName, ignoreCase = true) }
                .sortedWith(compareBy({ !it.first.startsWith(if (baseDir.isEmpty()) "" else "$baseDir/") }, { it.first.count { c -> c == '/' } }, { it.first.length }))
            if (diskByName.isNotEmpty()) {
                val (rel, f) = diskByName.first()
                return ResolvedWebAsset(rel, (normalizedInMemory[rel] ?: f.readText()).removePrefix("\uFEFF"))
            }
        }
        return null
    }

    suspend fun findClosestAssetName(
        referencedPath: String,
        expectedExtension: String,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): String? = withContext(Dispatchers.IO) {
        val targetName = referencedPath
            .substringBefore('?')
            .substringBefore('#')
            .replace('\\', '/')
            .substringAfterLast('/')
            .lowercase(Locale.ROOT)
        if (targetName.isEmpty()) return@withContext null

        val candidates = (inMemoryFiles.keys + listAllFilesSync().map { toRelativePath(it) })
            .distinct()
            .filter { it.endsWith(".$expectedExtension", ignoreCase = true) }

        var bestMatch: String? = null
        var bestDist = Int.MAX_VALUE
        for (rel in candidates) {
            val candName = rel.substringAfterLast('/').lowercase(Locale.ROOT)
            val dist = levenshtein(targetName, candName)
            val maxAllowed = (maxOf(targetName.length, candName.length) / 2).coerceAtLeast(2).coerceAtMost(4)
            if (dist in 1..maxAllowed && dist < bestDist) {
                bestDist = dist
                bestMatch = rel
            }
        }
        bestMatch
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }

    suspend fun resolveWebAsset(
        baseFileRelPath: String,
        referencedPath: String,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): ResolvedWebAsset? = withContext(Dispatchers.IO) {
        val normalized = normalizeRelativeRef(baseFileRelPath, referencedPath) ?: return@withContext null
        val baseDir = baseFileRelPath.replace('\\', '/').substringBeforeLast('/', "")
        findWorkspaceFileFlexible(normalized, baseDir, inMemoryFiles)
    }

    suspend fun readSiblingFile(
        baseFileRelPath: String,
        referencedPath: String,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): String? = resolveWebAsset(baseFileRelPath, referencedPath, inMemoryFiles)?.content

    /** Synchronous asset lookup used by WebViewClient.shouldInterceptRequest for local preview resources. */
    fun readAssetBytesSync(
        baseFileRelPath: String,
        urlOrPath: String,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): ResolvedAssetBytes? {
        val normalized = normalizeRelativeRef(baseFileRelPath, urlOrPath) ?: return null
        val normalizedInMemory = inMemoryFiles.entries.associate { (k, v) ->
            k.replace('\\', '/').trimStart('/') to v
        }
        val mime = guessMimeType(normalized)

        // Check in-memory text buffers first so unsaved CSS/JS/JSON/SVG edits apply immediately
        normalizedInMemory[normalized]?.let {
            return ResolvedAssetBytes(it.toByteArray(Charsets.UTF_8), mime)
        }
        val exactFile = resolveSafeFile(normalized)
        if (exactFile != null && exactFile.exists() && exactFile.isFile) {
            return ResolvedAssetBytes(exactFile.readBytes(), mime)
        }

        // Case-insensitive / filename fallback for text web assets
        val baseDir = baseFileRelPath.replace('\\', '/').substringBeforeLast('/', "")
        val resolved = findWorkspaceFileFlexible(normalized, baseDir, inMemoryFiles)
        if (resolved != null) {
            val resolvedMime = guessMimeType(resolved.relativePath)
            val bytes = if (resolvedMime.startsWith("text/") || resolvedMime.contains("javascript") || resolvedMime.contains("json") || resolvedMime.contains("xml")) {
                resolved.content.toByteArray(Charsets.UTF_8)
            } else {
                resolveSafeFile(resolved.relativePath)?.takeIf { it.exists() && it.isFile }?.readBytes()
                    ?: resolved.content.toByteArray(Charsets.UTF_8)
            }
            return ResolvedAssetBytes(bytes, resolvedMime)
        }
        return null
    }

    /** Finds an HTML file in the workspace referencing the given CSS file, or falls back to index.html / first HTML file. */
    suspend fun findHtmlHostForCss(
        cssRelPath: String,
        inMemoryFiles: Map<String, String> = emptyMap()
    ): ResolvedWebAsset? = withContext(Dispatchers.IO) {
        val cssName = cssRelPath.substringAfterLast('/')
        val allHtmlPaths = (inMemoryFiles.keys + listAllFilesSync().map { toRelativePath(it) })
            .distinct()
            .filter { it.endsWith(".html", ignoreCase = true) || it.endsWith(".htm", ignoreCase = true) }
            .sortedWith(compareBy({ it != "index.html" }, { it.count { c -> c == '/' } }, { it }))

        for (htmlPath in allHtmlPaths) {
            val content = inMemoryFiles[htmlPath] ?: resolveSafeFile(htmlPath)?.takeIf { it.exists() }?.readText() ?: continue
            if (content.contains(cssRelPath, ignoreCase = true) || content.contains(cssName, ignoreCase = true)) {
                return@withContext ResolvedWebAsset(htmlPath, content)
            }
        }
        val fallback = allHtmlPaths.firstOrNull() ?: return@withContext null
        val content = inMemoryFiles[fallback] ?: resolveSafeFile(fallback)?.takeIf { it.exists() }?.readText() ?: return@withContext null
        ResolvedWebAsset(fallback, content)
    }

    private fun guessMimeType(path: String): String {
        return when (path.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs" -> "application/javascript"
            "json" -> "application/json"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "ico" -> "image/x-icon"
            "xml" -> "application/xml"
            "txt", "md" -> "text/plain"
            "woff2" -> "font/woff2"
            "woff" -> "font/woff"
            "ttf" -> "font/ttf"
            else -> "application/octet-stream"
        }
    }

    suspend fun writeFile(relativePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafeFile(relativePath)
                ?: throw SecurityException("Invalid file path")
            file.parentFile?.mkdirs()
            file.writeText(content)
        }
    }

    suspend fun createFile(parentDir: String, rawName: String, initialContent: String = ""): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val name = sanitizeName(rawName)
                val relPath = if (parentDir.isBlank()) name else "$parentDir/$name"
                val file = resolveSafeFile(relPath) ?: throw SecurityException("Invalid file path")
                if (file.exists()) throw IllegalStateException("'$name' already exists")
                file.parentFile?.mkdirs()
                file.writeText(initialContent)
                toRelativePath(file)
            }
        }

    suspend fun createFolder(parentDir: String, rawName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val name = sanitizeName(rawName)
            val relPath = if (parentDir.isBlank()) name else "$parentDir/$name"
            val dir = resolveSafeFile(relPath) ?: throw SecurityException("Invalid folder path")
            if (dir.exists()) throw IllegalStateException("'$name' already exists")
            if (!dir.mkdirs()) throw IllegalStateException("Could not create folder '$name'")
            toRelativePath(dir)
        }
    }

    suspend fun renameNode(oldRelPath: String, rawNewName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val newName = sanitizeName(rawNewName)
            val source = resolveSafeFile(oldRelPath) ?: throw SecurityException("Invalid source path")
            if (!source.exists()) throw IllegalStateException("Item not found")
            val parent = source.parentFile ?: workspaceRoot
            val target = File(parent, newName)
            val rootCanonical = workspaceRoot.canonicalPath
            if (!target.canonicalPath.startsWith("$rootCanonical/")) {
                throw SecurityException("Invalid target path")
            }
            if (target.exists()) throw IllegalStateException("'$newName' already exists")
            if (!source.renameTo(target)) throw IllegalStateException("Rename failed")
            toRelativePath(target)
        }
    }

    suspend fun duplicateFile(sourceRelPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val source = resolveSafeFile(sourceRelPath) ?: throw SecurityException("Invalid source path")
            if (!source.exists() || !source.isFile) throw IllegalStateException("File not found")
            val baseName = source.nameWithoutExtension
            val ext = source.extension.let { if (it.isEmpty()) "" else ".$it" }
            val parent = source.parentFile ?: workspaceRoot
            var idx = 1
            var candidate: File
            do {
                candidate = File(parent, "${baseName}_copy$idx$ext")
                idx++
            } while (candidate.exists())
            source.copyTo(candidate)
            toRelativePath(candidate)
        }
    }

    suspend fun deleteNode(relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = resolveSafeFile(relativePath) ?: throw SecurityException("Invalid path")
            if (target.canonicalPath == workspaceRoot.canonicalPath) {
                throw SecurityException("Cannot delete workspace root")
            }
            if (!target.deleteRecursively()) {
                throw IllegalStateException("Failed to delete $relativePath")
            }
        }
    }

    suspend fun searchWorkspace(query: String, caseSensitive: Boolean): List<SearchMatch> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val matches = mutableListOf<SearchMatch>()
            val needle = if (caseSensitive) query else query.lowercase(Locale.ROOT)
            val maxMatches = 120

            fun scan(dir: File) {
                if (matches.size >= maxMatches) return
                dir.listFiles().orEmpty().sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { f ->
                    if (matches.size >= maxMatches) return
                    if (f.isDirectory) {
                        scan(f)
                    } else if (f.length() < 512_000L) {
                        val relPath = toRelativePath(f)
                        runCatching {
                            f.useLines { seq ->
                                seq.forEachIndexed { lineIdx, lineText ->
                                    if (matches.size >= maxMatches) return@forEachIndexed
                                    val haystack = if (caseSensitive) lineText else lineText.lowercase(Locale.ROOT)
                                    val col = haystack.indexOf(needle)
                                    if (col >= 0) {
                                        matches += SearchMatch(
                                            relativePath = relPath,
                                            fileName = f.name,
                                            line = lineIdx + 1,
                                            column = col + 1,
                                            linePreview = lineText.trim().take(120),
                                            matchStartInLine = lineText.trimStart().let { trimmed ->
                                                val offset = lineText.length - trimmed.length
                                                (col - offset).coerceAtLeast(0)
                                            },
                                            matchLength = query.length
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            scan(workspaceRoot)
            matches
        }

    suspend fun computeStats(): WorkspaceStats = withContext(Dispatchers.IO) {
        var files = 0
        var folders = 0
        var lines = 0
        var sizeBytes = 0L
        val langFiles = mutableMapOf<CodeLanguage, Int>()
        val langLines = mutableMapOf<CodeLanguage, Int>()

        fun walk(dir: File) {
            dir.listFiles().orEmpty().forEach { f ->
                if (f.isDirectory) {
                    folders++
                    walk(f)
                } else {
                    files++
                    sizeBytes += f.length()
                    val lang = CodeLanguage.fromFileName(f.name)
                    val lc = if (f.length() < 1_000_000L) {
                        runCatching { f.useLines { it.count() } }.getOrDefault(0).coerceAtLeast(1)
                    } else 0
                    lines += lc
                    langFiles[lang] = (langFiles[lang] ?: 0) + 1
                    langLines[lang] = (langLines[lang] ?: 0) + lc
                }
            }
        }
        walk(workspaceRoot)
        val byLang = langFiles.entries
            .map { (lang, count) ->
                LanguageStat(
                    language = lang,
                    fileCount = count,
                    lineCount = langLines[lang] ?: 0
                )
            }
            .sortedByDescending { it.lineCount }

        WorkspaceStats(
            totalFiles = files,
            totalFolders = folders,
            totalLines = lines,
            totalSizeBytes = sizeBytes,
            byLanguage = byLang
        )
    }

    private fun sanitizeName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Name cannot be empty")
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed == "." || trimmed == "..") {
            throw IllegalArgumentException("Name cannot contain slashes or '..'")
        }
        return trimmed
    }
}
