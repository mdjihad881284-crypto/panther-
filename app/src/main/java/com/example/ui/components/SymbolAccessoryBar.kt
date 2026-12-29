package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

private val CodingSymbols = listOf(
    "TAB", "{", "}", "(", ")", "[", "]", ";", ":", "=", "<", ">",
    "\"", "'", "`", "/", "\\", "_", "$", "!", "->", "=>", "&&", "||", "#"
)

@Composable
fun SymbolAccessoryBar(
    enabled: Boolean,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onInsertSymbol: (String) -> Unit,
    onMoveCursor: (Int) -> Unit,
    onOpenFind: () -> Unit,
    onToggleComment: () -> Unit = {},
    onDuplicateLine: () -> Unit = {},
    onSelectLine: () -> Unit = {}
) {
    val palette = EditorPalette
    HorizontalDivider(color = palette.border, thickness = 1.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.chromeBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onUndo,
            enabled = enabled && canUndo,
            modifier = Modifier.testTag("symbol_bar_undo")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.cd_undo),
                tint = if (enabled && canUndo) palette.accent else palette.textMuted.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onRedo,
            enabled = enabled && canRedo,
            modifier = Modifier.testTag("symbol_bar_redo")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.cd_redo),
                tint = if (enabled && canRedo) palette.accent else palette.textMuted.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Find chip
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accentContainer.copy(alpha = 0.55f))
                    .border(0.5.dp, palette.border, RoundedCornerShape(7.dp))
                    .clickable(enabled = enabled, onClick = onOpenFind)
                    .padding(horizontal = 8.dp)
                    .testTag("symbol_bar_find"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Find in file",
                    tint = if (enabled) palette.accent else palette.textMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
            // Quick comment toggle chip
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accentContainer.copy(alpha = 0.65f))
                    .border(0.5.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                    .clickable(enabled = enabled, onClick = onToggleComment)
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "//",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) palette.accent else palette.textMuted.copy(alpha = 0.4f)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accentContainer.copy(alpha = 0.45f))
                    .border(0.5.dp, palette.border, RoundedCornerShape(7.dp))
                    .clickable(enabled = enabled, onClick = onDuplicateLine)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DUP",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) palette.type else palette.textMuted.copy(alpha = 0.4f)
                )
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accentContainer.copy(alpha = 0.5f))
                    .border(0.5.dp, palette.success.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                    .clickable(enabled = enabled, onClick = onSelectLine)
                    .padding(horizontal = 8.dp)
                    .testTag("symbol_bar_select_line"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SelectAll,
                    contentDescription = "Select current line",
                    tint = if (enabled) palette.success else palette.textMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "SEL",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) palette.success else palette.textMuted.copy(alpha = 0.4f)
                )
            }

            CodingSymbols.forEach { sym ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.activeLineBg)
                        .border(0.5.dp, palette.border, RoundedCornerShape(7.dp))
                        .clickable(enabled = enabled) { onInsertSymbol(sym) }
                        .padding(horizontal = if (sym.length > 1) 10.dp else 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sym,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (sym == "TAB") 11.sp else 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (!enabled) palette.textMuted.copy(alpha = 0.4f)
                        else if (sym == "TAB") palette.accent
                        else palette.textPrimary
                    )
                }
            }
        }

        IconButton(
            onClick = { onMoveCursor(-1) },
            enabled = enabled,
            modifier = Modifier.testTag("cursor_left_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Move cursor left",
                tint = if (enabled) palette.textPrimary else palette.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = { onMoveCursor(1) },
            enabled = enabled,
            modifier = Modifier.testTag("cursor_right_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Move cursor right",
                tint = if (enabled) palette.textPrimary else palette.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
