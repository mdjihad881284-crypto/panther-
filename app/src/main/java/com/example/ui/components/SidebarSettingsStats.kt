package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CodeLanguage
import com.example.data.EditorSettings
import com.example.data.WorkspaceStats
import com.example.ui.theme.AllEditorThemes
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun StatsTabContent(
    stats: WorkspaceStats,
    recentFiles: List<String>,
    onOpenFile: (String) -> Unit
) {
    val palette = EditorPalette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Files", stats.totalFiles.toString(), Modifier.weight(1f))
                StatTile("Lines", stats.totalLines.toString(), Modifier.weight(1f))
                StatTile("Folders", stats.totalFolders.toString(), Modifier.weight(1f))
            }
        }

        // Language Breakdown Donut + Legend
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LANGUAGE BREAKDOWN",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted,
                    letterSpacing = 0.8.sp
                )
                val totalLines = stats.totalLines.coerceAtLeast(1)
                if (stats.byLanguage.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                                var startAngle = -90f
                                stats.byLanguage.forEach { stat ->
                                    val sweep = (stat.lineCount.toFloat() / totalLines) * 360f
                                    drawArc(
                                        color = stat.language.badgeColor,
                                        startAngle = startAngle,
                                        sweepAngle = sweep.coerceAtLeast(2f),
                                        useCenter = false,
                                        style = stroke
                                    )
                                    startAngle += sweep
                                }
                            }
                            Text(
                                text = "${stats.byLanguage.size}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            stats.byLanguage.take(6).forEach { stat ->
                                val pct = ((stat.lineCount * 100f) / totalLines).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(stat.language.badgeColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stat.language.displayName,
                                        fontSize = 11.5.sp,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$pct%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text("No files analyzed yet.", fontSize = 12.sp, color = palette.textMuted)
                }
            }
        }

        // Recent files quick jump
        if (recentFiles.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RECENT FILES",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted,
                        letterSpacing = 0.8.sp
                    )
                }
            }
            items(recentFiles) { relPath ->
                val name = relPath.substringAfterLast('/')
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.editorBg)
                        .border(0.5.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onOpenFile(relPath) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageBadge(language = CodeLanguage.fromFileName(name))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = relPath,
                            fontSize = 10.sp,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = EditorPalette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.editorBg)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = palette.textMuted
        )
    }
}

@Composable
fun SettingsTabContent(
    settings: EditorSettings,
    onUpdateSettings: ((EditorSettings) -> EditorSettings) -> Unit,
    onRequestResetWorkspace: () -> Unit
) {
    val palette = EditorPalette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "EDITOR THEME",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textMuted,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AllEditorThemes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { theme ->
                            val selected = theme.id == settings.themeId
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) palette.accentContainer else palette.editorBg)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.border,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onUpdateSettings { it.copy(themeId = theme.id) } }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("theme_${theme.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(theme.editorBg)
                                        .border(2.dp, theme.accent, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = theme.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Font Size", fontSize = 13.sp, color = palette.textPrimary)
                    Text(
                        "${settings.fontSizeSp.toInt()} sp",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = palette.accent
                    )
                }
                Slider(
                    value = settings.fontSizeSp,
                    onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v) } },
                    valueRange = 11f..22f,
                    steps = 10,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tab Size", fontSize = 13.sp, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4).forEach { size ->
                            val selected = settings.tabSize == size
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) palette.accentContainer else palette.sidebarBg)
                                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                    .clickable { onUpdateSettings { it.copy(tabSize = size) } }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$size",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) palette.accent else palette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                SettingSwitchRow("Word wrap", settings.wordWrap) { v -> onUpdateSettings { it.copy(wordWrap = v) } }
                SettingSwitchRow("Code minimap", settings.showMinimap) { v -> onUpdateSettings { it.copy(showMinimap = v) } }
                SettingSwitchRow("Breadcrumbs bar", settings.showBreadcrumbs) { v -> onUpdateSettings { it.copy(showBreadcrumbs = v) } }
                SettingSwitchRow("Line numbers", settings.showLineNumbers) { v -> onUpdateSettings { it.copy(showLineNumbers = v) } }
                SettingSwitchRow("Auto indent", settings.autoIndent) { v -> onUpdateSettings { it.copy(autoIndent = v) } }
                SettingSwitchRow("Use spaces for Tab", settings.useSpaces) { v -> onUpdateSettings { it.copy(useSpaces = v) } }
                SettingSwitchRow("Auto-save on edit", settings.autoSave) { v -> onUpdateSettings { it.copy(autoSave = v) } }
                SettingSwitchRow("Highlight active line", settings.highlightActiveLine) { v -> onUpdateSettings { it.copy(highlightActiveLine = v) } }
                SettingSwitchRow("Symbol bar", settings.showSymbolBar) { v -> onUpdateSettings { it.copy(showSymbolBar = v) } }
                SettingSwitchRow("Keep screen on", settings.keepScreenOn) { v -> onUpdateSettings { it.copy(keepScreenOn = v) } }
            }
        }

        item {
            OutlinedButton(
                onClick = onRequestResetWorkspace,
                modifier = Modifier.fillMaxWidth().testTag("reset_workspace_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.error)
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Starter Workspace", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = EditorPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = palette.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent
            )
        )
    }
}
