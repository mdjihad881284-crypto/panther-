package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CodeLanguage
import com.example.ui.theme.EditorPalette

@Composable
fun CodeMinimap(
    code: String,
    language: CodeLanguage,
    activeLine: Int,
    onJumpToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    val lines = remember(code) { code.lines().take(240) }
    val commentPrefix = language.lineComment

    Box(
        modifier = modifier
            .width(44.dp)
            .fillMaxHeight()
            .background(palette.gutterBg.copy(alpha = 0.85f))
            .clickable { onJumpToFraction(0f) }
            .testTag("code_minimap")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalLines = lines.size.coerceAtLeast(1)
            val lineStep = (size.height / totalLines.coerceAtLeast(45)).coerceIn(2.2f, 6.5f)
            val maxContentWidth = size.width - 8f

            // Highlight active line region
            val activeY = ((activeLine - 1).coerceAtLeast(0) * lineStep)
                .coerceIn(0f, (size.height - lineStep * 2f).coerceAtLeast(0f))
            drawRect(
                color = palette.accent.copy(alpha = 0.16f),
                topLeft = Offset(0f, activeY),
                size = Size(size.width, (lineStep * 3f).coerceAtLeast(6f))
            )

            // Draw left border hairline
            drawLine(
                color = palette.border.copy(alpha = 0.55f),
                start = Offset(0f, 0f),
                end = Offset(0f, size.height),
                strokeWidth = 1f
            )

            lines.forEachIndexed { idx, raw ->
                val y = idx * lineStep + 4f
                if (y > size.height - 2f) return@forEachIndexed
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return@forEachIndexed

                val indentChars = raw.takeWhile { it == ' ' || it == '\t' }.length
                val xStart = (4f + indentChars * 0.7f).coerceAtMost(size.width * 0.5f)
                val barWidth = (trimmed.length * 0.85f).coerceIn(3f, maxContentWidth - xStart + 4f)

                val color = when {
                    commentPrefix.isNotEmpty() && trimmed.startsWith(commentPrefix) ->
                        palette.comment.copy(alpha = 0.55f)
                    trimmed.startsWith("import ") || trimmed.startsWith("package ") || trimmed.startsWith("from ") ->
                        palette.keyword.copy(alpha = 0.55f)
                    trimmed.startsWith("fun ") || trimmed.startsWith("def ") || trimmed.startsWith("function ") ||
                        trimmed.startsWith("class ") || trimmed.startsWith("const ") ->
                        palette.function.copy(alpha = 0.7f)
                    trimmed.startsWith("<") || trimmed.startsWith("#") ->
                        palette.tag.copy(alpha = 0.65f)
                    trimmed.contains("\"") || trimmed.contains("'") ->
                        palette.string.copy(alpha = 0.55f)
                    else ->
                        palette.textMuted.copy(alpha = 0.45f)
                }

                drawRect(
                    color = color,
                    topLeft = Offset(xStart, y),
                    size = Size(barWidth, (lineStep * 0.55f).coerceAtLeast(1.4f))
                )
            }
        }
    }
}
