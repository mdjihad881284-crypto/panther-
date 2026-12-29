package com.example.data

import androidx.compose.ui.graphics.Color

enum class CodeLanguage(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val badgeColor: Color,
    val extensions: List<String>,
    val lineComment: String,
    val supportsPreview: Boolean = false,
    val runModeLabel: String = "Inspect"
) {
    // Web
    HTML("html", "HTML", "HT", Color(0xFFE34F26), listOf("html", "htm"), "<!--", supportsPreview = true, runModeLabel = "Live Web"),
    CSS("css", "CSS", "CS", Color(0xFF38BDF8), listOf("css", "scss"), "/*", supportsPreview = true, runModeLabel = "Live Web"),
    JAVASCRIPT("javascript", "JavaScript", "JS", Color(0xFFF7DF1E), listOf("js", "mjs", "cjs", "jsx"), "//", supportsPreview = true, runModeLabel = "Run JS"),
    TYPESCRIPT("typescript", "TypeScript", "TS", Color(0xFF3178C6), listOf("ts", "tsx"), "//", supportsPreview = true, runModeLabel = "Run TS"),
    JSON("json", "JSON", "{}", Color(0xFF9ECE6A), listOf("json"), "", supportsPreview = true, runModeLabel = "Validate"),
    MARKDOWN("markdown", "Markdown", "MD", Color(0xFF7DCFFF), listOf("md", "markdown"), "", supportsPreview = true, runModeLabel = "Render"),
    XML("xml", "XML", "XM", Color(0xFFF7768E), listOf("xml", "svg", "gradle"), "<!--", supportsPreview = true, runModeLabel = "Inspect"),

    // Backend & General
    PYTHON("python", "Python", "PY", Color(0xFF4B8BBE), listOf("py"), "#", supportsPreview = true, runModeLabel = "Inspect"),
    PHP("php", "PHP", "PH", Color(0xFF8892BE), listOf("php"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    JAVA("java", "Java", "JV", Color(0xFFF89820), listOf("java"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    C("c", "C", "C", Color(0xFF659AD2), listOf("c", "h"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    CPP("cpp", "C++", "C+", Color(0xFF00599C), listOf("cpp", "hpp", "cc", "cxx"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    CSHARP("csharp", "C#", "C#", Color(0xFF9B4F96), listOf("cs"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    GO("go", "Go", "GO", Color(0xFF00ADD8), listOf("go"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    RUST("rust", "Rust", "RS", Color(0xFFDEA584), listOf("rs"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    RUBY("ruby", "Ruby", "RB", Color(0xFFCC342D), listOf("rb"), "#", supportsPreview = true, runModeLabel = "Inspect"),
    SWIFT("swift", "Swift", "SW", Color(0xFFF05138), listOf("swift"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    KOTLIN("kotlin", "Kotlin", "KT", Color(0xFFA97BFF), listOf("kt", "kts"), "//", supportsPreview = true, runModeLabel = "Inspect"),
    DART("dart", "Dart", "DT", Color(0xFF0175C2), listOf("dart"), "//", supportsPreview = true, runModeLabel = "Inspect"),

    // Data & Scripts
    SQL("sql", "SQL", "SQ", Color(0xFF2AC3DE), listOf("sql"), "--", supportsPreview = true, runModeLabel = "Run SQL"),
    BASH("bash", "Shell", "SH", Color(0xFF89E051), listOf("sh", "bash", "zsh"), "#", supportsPreview = true, runModeLabel = "Inspect"),
    YAML("yaml", "YAML", "YM", Color(0xFFCB171E), listOf("yaml", "yml", "toml", "properties", "env"), "#", supportsPreview = true, runModeLabel = "Inspect"),
    PLAIN("plain", "Plain Text", "TX", Color(0xFF787C99), listOf("txt", "log", "csv", "gitignore"), "", supportsPreview = false, runModeLabel = "Preview");

    companion object {
        fun fromFileName(fileName: String): CodeLanguage {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            if (ext.isEmpty()) return PLAIN
            return entries.firstOrNull { ext in it.extensions } ?: PLAIN
        }

        fun fromId(id: String): CodeLanguage {
            return entries.firstOrNull { it.id == id } ?: PLAIN
        }
    }
}
