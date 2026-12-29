package com.example.data

import android.content.Context
import org.json.JSONArray

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("codecraft_settings", Context.MODE_PRIVATE)

    fun load(): EditorSettings {
        val recentRaw = prefs.getString("recent_files", "") ?: ""
        return EditorSettings(
            themeId = prefs.getString("theme_id", "tokyo_night") ?: "tokyo_night",
            fontSizeSp = prefs.getFloat("font_size_sp", 13.5f).coerceIn(10f, 24f),
            tabSize = prefs.getInt("tab_size", 2).coerceIn(2, 8),
            useSpaces = prefs.getBoolean("use_spaces", true),
            wordWrap = prefs.getBoolean("word_wrap_v2", true),
            showLineNumbers = prefs.getBoolean("show_line_numbers", true),
            autoIndent = prefs.getBoolean("auto_indent", true),
            autoSave = prefs.getBoolean("auto_save", false),
            highlightActiveLine = prefs.getBoolean("highlight_active_line", true),
            keepScreenOn = prefs.getBoolean("keep_screen_on", false),
            showSymbolBar = prefs.getBoolean("show_symbol_bar", true),
            showMinimap = prefs.getBoolean("show_minimap", true),
            showBreadcrumbs = prefs.getBoolean("show_breadcrumbs", true),
            recentFiles = recentRaw.split('|').filter { it.isNotBlank() }
        )
    }

    fun save(settings: EditorSettings) {
        prefs.edit()
            .putString("theme_id", settings.themeId)
            .putFloat("font_size_sp", settings.fontSizeSp)
            .putInt("tab_size", settings.tabSize)
            .putBoolean("use_spaces", settings.useSpaces)
            .putBoolean("word_wrap_v2", settings.wordWrap)
            .putBoolean("show_line_numbers", settings.showLineNumbers)
            .putBoolean("auto_indent", settings.autoIndent)
            .putBoolean("auto_save", settings.autoSave)
            .putBoolean("highlight_active_line", settings.highlightActiveLine)
            .putBoolean("keep_screen_on", settings.keepScreenOn)
            .putBoolean("show_symbol_bar", settings.showSymbolBar)
            .putBoolean("show_minimap", settings.showMinimap)
            .putBoolean("show_breadcrumbs", settings.showBreadcrumbs)
            .putString("recent_files", settings.recentFiles.take(8).joinToString("|"))
            .apply()
    }

    fun loadOpenTabs(): Pair<List<String>, String?> {
        if (!prefs.getBoolean("has_saved_session", false)) {
            return emptyList<String>() to null
        }
        val rawTabs = prefs.getString("open_tabs", "[]") ?: "[]"
        val paths = mutableListOf<String>()
        runCatching {
            val arr = JSONArray(rawTabs)
            for (i in 0 until arr.length()) {
                val p = arr.optString(i)
                if (p.isNotBlank() && p !in paths) {
                    paths.add(p)
                }
            }
        }
        val active = prefs.getString("active_tab_path", null)?.takeIf { it.isNotBlank() }
        return paths to active
    }

    fun saveOpenTabs(openTabPaths: List<String>, activeTabPath: String?) {
        val arr = JSONArray()
        openTabPaths.distinct().forEach { arr.put(it) }
        prefs.edit()
            .putBoolean("has_saved_session", true)
            .putString("open_tabs", arr.toString())
            .putString("active_tab_path", activeTabPath ?: "")
            .apply()
    }
}
