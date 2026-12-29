package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CodeLanguage
import com.example.editor.CompletionItem
import com.example.editor.CompletionKind
import com.example.editor.CompletionState
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AutocompletePopup(
    state: CompletionState,
    language: CodeLanguage,
    onSelect: (CompletionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    if (!state.isVisible) return

    val listState = rememberLazyListState()
    LaunchedEffect(state.prefix, state.tokenStart, state.suggestions.firstOrNull()?.kind) {
        listState.scrollToItem(0)
    }

    Surface(
        modifier = modifier
            .width(210.dp)
            .border(0.9.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .testTag("autocomplete_popup"),
        shape = RoundedCornerShape(8.dp),
        color = palette.panelBg,
        shadowElevation = 10.dp,
        tonalElevation = 6.dp
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 156.dp), // 5 slim single-line rows max, scrollable for all matches
            contentPadding = PaddingValues(vertical = 3.dp)
        ) {
            itemsIndexed(
                items = state.suggestions,
                key = { idx, item -> "${item.kind}_${item.trigger}_${item.label}_$idx" }
            ) { index, item ->
                val isSelected = index == 0
                val shortType = shortKindLabel(item, language)
                val rowBg = if (isSelected) palette.success.copy(alpha = 0.2f) else palette.panelBg
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(rowBg)
                        .clickable { onSelect(item) }
                        .padding(horizontal = 10.dp)
                        .testTag("completion_item_${item.trigger}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.trigger,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) palette.success else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = shortType,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (isSelected) palette.success.copy(alpha = 0.9f) else palette.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun shortKindLabel(item: CompletionItem, language: CodeLanguage): String {
    return when (item.kind) {
        CompletionKind.EMMET -> {
            if (item.label.startsWith("<") && !item.label.contains("class=") && item.trigger != "!") "tag"
            else "emmet"
        }
        CompletionKind.PROPERTY -> if (language == CodeLanguage.CSS) "css" else "prop"
        CompletionKind.VALUE -> "val"
        CompletionKind.FUNCTION -> "fn"
        CompletionKind.KEYWORD -> "kw"
        CompletionKind.SNIPPET -> when (language) {
            CodeLanguage.CSS -> "css"
            CodeLanguage.JAVASCRIPT -> "js"
            CodeLanguage.TYPESCRIPT -> "ts"
            CodeLanguage.PYTHON -> "py"
            CodeLanguage.HTML -> "html"
            CodeLanguage.SQL -> "sql"
            CodeLanguage.KOTLIN -> "kt"
            CodeLanguage.PHP -> "php"
            CodeLanguage.JAVA -> "java"
            CodeLanguage.C -> "c"
            CodeLanguage.CPP -> "cpp"
            CodeLanguage.CSHARP -> "cs"
            CodeLanguage.GO -> "go"
            CodeLanguage.RUST -> "rs"
            CodeLanguage.RUBY -> "rb"
            CodeLanguage.SWIFT -> "swift"
            CodeLanguage.DART -> "dart"
            CodeLanguage.BASH -> "sh"
            CodeLanguage.YAML -> "yml"
            CodeLanguage.JSON -> "json"
            CodeLanguage.MARKDOWN -> "md"
            else -> "snip"
        }
        CompletionKind.SYMBOL -> "sym"
    }
}
