package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.data.EditorSettings
import com.example.data.FindState
import com.example.data.OpenTab
import com.example.editor.ColorMatch
import com.example.editor.ColorParser
import com.example.editor.ColorSlotOffsetMapping
import com.example.editor.CompletionItem
import com.example.editor.CompletionState
import com.example.editor.SyntaxHighlightTransformation
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun CodeEditorPane(
    activeTab: OpenTab?,
    settings: EditorSettings,
    findState: FindState,
    onValueChange: (TextFieldValue) -> Unit,
    onNewFile: () -> Unit,
    onOpenSidebar: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceTextChange: (String) -> Unit,
    onToggleFindCase: () -> Unit,
    onToggleFindRegex: () -> Unit,
    onToggleShowReplace: () -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onCloseFind: () -> Unit,
    completionState: CompletionState = CompletionState(),
    onAcceptCompletion: (CompletionItem) -> Unit = {},
    diagnostics: List<DiagnosticItem> = emptyList(),
    onDiagnosticClick: (DiagnosticItem) -> Unit = {},
    onColorSwatchClick: (ColorMatch) -> Unit = {},
    scrollTargetLine: Int? = null,
    scrollTargetToken: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = EditorPalette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.editorBg)
    ) {
        AnimatedVisibility(visible = findState.isVisible && activeTab != null) {
            FindReplaceBar(
                findState = findState,
                onQueryChange = onFindQueryChange,
                onReplaceChange = onReplaceTextChange,
                onToggleCase = onToggleFindCase,
                onToggleRegex = onToggleFindRegex,
                onToggleReplaceRow = onToggleShowReplace,
                onPrev = onFindPrev,
                onNext = onFindNext,
                onReplaceOne = onReplaceOne,
                onReplaceAll = onReplaceAll,
                onClose = onCloseFind
            )
        }

        if (activeTab == null) {
            EmptyEditorState(
                onNewFile = onNewFile,
                onOpenSidebar = onOpenSidebar
            )
        } else {
            val density = LocalDensity.current
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val fontSize = settings.fontSizeSp.sp
            val lineHeight = (settings.fontSizeSp * 1.52f).sp
            val lineCount = activeTab.lineCount
            val activeLineNumber = activeTab.cursorLineCol.first
            var textLayoutResult by remember(activeTab.relativePath) { mutableStateOf<TextLayoutResult?>(null) }

            val diagsByLine = remember(diagnostics) {
                diagnostics.groupBy { it.line }
            }
            val hasAnyDiag = diagnostics.isNotEmpty()

            val gutterWidth = when {
                lineCount >= 1000 -> 58.dp
                lineCount >= 100 -> 50.dp
                hasAnyDiag -> 48.dp
                else -> 36.dp
            }

            // Compute start offset of each logical line so gutter tracks wrapped lines accurately
            val lineStartOffsets = remember(activeTab.value.text) {
                val list = mutableListOf(0)
                val t = activeTab.value.text
                for (i in t.indices) {
                    if (t[i] == '\n') list.add(i + 1)
                }
                list
            }

            // Detect inline color values in CSS, HTML, JS/TS, JSON, etc.
            val colorMatches = remember(activeTab.value.text, activeTab.language) {
                ColorParser.findColors(activeTab.value.text, activeTab.language)
            }
            val colorMapping = remember(activeTab.value.text.length, colorMatches) {
                if (colorMatches.isEmpty()) null
                else ColorSlotOffsetMapping(
                    originalLength = activeTab.value.text.length,
                    insertOffsets = IntArray(colorMatches.size) { colorMatches[it].start }
                )
            }

            val transformation = remember(
                activeTab.language,
                palette,
                findState.isVisible,
                findState.matches,
                findState.activeIndex,
                colorMatches
            ) {
                SyntaxHighlightTransformation(
                    language = activeTab.language,
                    palette = palette,
                    searchMatches = if (findState.isVisible) findState.matches else emptyList(),
                    activeMatchIndex = if (findState.isVisible) findState.activeIndex else -1,
                    colorMatches = colorMatches
                )
            }

            // Smoothly scroll the editor viewport when jumping to an error/line
            LaunchedEffect(scrollTargetToken) {
                if (scrollTargetToken <= 0) return@LaunchedEffect
                val targetLine = scrollTargetLine ?: return@LaunchedEffect
                val layout = textLayoutResult ?: return@LaunchedEffect
                val idx = (targetLine - 1).coerceIn(0, (lineStartOffsets.size - 1).coerceAtLeast(0))
                val rawOffset = lineStartOffsets[idx]
                val transformed = (colorMapping?.originalToTransformed(rawOffset) ?: rawOffset)
                    .coerceIn(0, layout.layoutInput.text.length)
                val visualLine = layout.getLineForOffset(transformed)
                val lineTopPx = layout.getLineTop(visualLine)
                val targetScroll = (lineTopPx - with(density) { 48.dp.toPx() }).coerceAtLeast(0f).roundToInt()
                vScroll.animateScrollTo(targetScroll.coerceIn(0, vScroll.maxValue))
            }

            val codeTextStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = fontSize,
                lineHeight = lineHeight,
                color = palette.textPrimary
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // Automatically hide minimap on narrow phone screens so code is NEVER clipped or cramped
                val showMinimapNow = settings.showMinimap && maxWidth >= 520.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(vScroll)
                    ) {
                        if (settings.showLineNumbers) {
                            Column(
                                modifier = Modifier
                                    .width(gutterWidth)
                                    .background(palette.gutterBg)
                                    .padding(top = 12.dp, bottom = 96.dp, end = 6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                val layout = textLayoutResult
                                for (idx in lineStartOffsets.indices) {
                                    val lineNumber = idx + 1
                                    val isCurrent = lineNumber == activeLineNumber
                                    val lineDiags = diagsByLine[lineNumber]
                                    val worstDiag = lineDiags?.firstOrNull()
                                    val hasError = lineDiags?.any { it.severity == DiagnosticSeverity.ERROR } == true
                                    val hasWarning = !hasError && lineDiags?.any { it.severity == DiagnosticSeverity.WARNING } == true

                                    val rowHeightDp = if (layout != null && idx < lineStartOffsets.size) {
                                        val maxLen = layout.layoutInput.text.length
                                        val rawStart = lineStartOffsets[idx]
                                        val rawEnd = if (idx + 1 < lineStartOffsets.size) {
                                            (lineStartOffsets[idx + 1] - 1).coerceAtLeast(rawStart)
                                        } else {
                                            activeTab.value.text.length
                                        }
                                        val startOff = (colorMapping?.originalToTransformed(rawStart) ?: rawStart).coerceIn(0, maxLen)
                                        val endOff = (colorMapping?.originalToTransformed(rawEnd) ?: rawEnd).coerceIn(startOff, maxLen)
                                        val firstVisual = layout.getLineForOffset(startOff)
                                        val lastVisual = layout.getLineForOffset(endOff)
                                        val pxH = (layout.getLineBottom(lastVisual) - layout.getLineTop(firstVisual))
                                            .coerceAtLeast(with(density) { lineHeight.toPx() })
                                        with(density) { pxH.toDp() }
                                    } else {
                                        with(density) { lineHeight.toDp() }
                                    }

                                    val rowBg = when {
                                        hasError -> palette.error.copy(alpha = 0.14f)
                                        isCurrent && settings.highlightActiveLine -> palette.activeLineBg
                                        else -> palette.gutterBg
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeightDp)
                                            .background(rowBg)
                                            .then(
                                                if (worstDiag != null) {
                                                    Modifier
                                                        .clickable { onDiagnosticClick(worstDiag) }
                                                        .testTag("gutter_error_line_$lineNumber")
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(start = 2.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        if (hasError) {
                                            Icon(
                                                imageVector = Icons.Default.Error,
                                                contentDescription = "Error on line $lineNumber",
                                                tint = palette.error,
                                                modifier = Modifier
                                                    .padding(top = 3.dp, end = 2.dp)
                                                    .size(11.dp)
                                            )
                                        } else if (hasWarning) {
                                            Icon(
                                                imageVector = Icons.Default.WarningAmber,
                                                contentDescription = "Warning on line $lineNumber",
                                                tint = palette.warning,
                                                modifier = Modifier
                                                    .padding(top = 3.dp, end = 2.dp)
                                                    .size(11.dp)
                                            )
                                        }
                                        Text(
                                            text = lineNumber.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = fontSize,
                                            lineHeight = lineHeight,
                                            textAlign = TextAlign.End,
                                            fontWeight = if (isCurrent || hasError) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                hasError -> palette.error
                                                hasWarning -> palette.warning
                                                isCurrent -> palette.lineNumberActive
                                                else -> palette.lineNumber
                                            }
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(palette.border.copy(alpha = 0.6f))
                            )
                        }

                        val boxModifier = if (settings.wordWrap) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 12.dp, top = 12.dp, bottom = 96.dp)
                        } else {
                            Modifier
                                .weight(1f)
                                .horizontalScroll(hScroll)
                                .widthIn(min = 240.dp)
                                .padding(start = 10.dp, end = 24.dp, top = 12.dp, bottom = 96.dp)
                        }

                        Box(modifier = boxModifier) {
                            BasicTextField(
                                value = activeTab.value,
                                onValueChange = onValueChange,
                                textStyle = codeTextStyle,
                                cursorBrush = SolidColor(palette.accent),
                                visualTransformation = transformation,
                                onTextLayout = { textLayoutResult = it },
                                keyboardOptions = KeyboardOptions(
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Ascii
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        val layout = textLayoutResult ?: return@drawBehind
                                        val maxLen = layout.layoutInput.text.length

                                        // 1. Active line highlight (drawn underneath error indicators)
                                        if (settings.highlightActiveLine) {
                                            val rawCursor = activeTab.value.selection.start.coerceIn(0, activeTab.value.text.length)
                                            val tCursor = (colorMapping?.originalToTransformed(rawCursor) ?: rawCursor).coerceIn(0, maxLen)
                                            val visualLine = layout.getLineForOffset(tCursor)
                                            val topY = layout.getLineTop(visualLine)
                                            val lineH = layout.getLineBottom(visualLine) - topY
                                            drawRect(
                                                color = palette.activeLineBg,
                                                topLeft = Offset(x = -16f, y = topY),
                                                size = Size(width = size.width + 48f, height = lineH)
                                            )
                                        }

                                        // 2. Subtle error/warning line highlights & crisp wavy underlines
                                        diagsByLine.forEach { (lineNumber, lineDiags) ->
                                            val lineIdx = lineNumber - 1
                                            if (lineIdx in lineStartOffsets.indices) {
                                                val rawStart = lineStartOffsets[lineIdx]
                                                val rawEnd = if (lineIdx + 1 < lineStartOffsets.size) {
                                                    (lineStartOffsets[lineIdx + 1] - 1).coerceAtLeast(rawStart)
                                                } else {
                                                    activeTab.value.text.length
                                                }
                                                val tStart = (colorMapping?.originalToTransformed(rawStart) ?: rawStart).coerceIn(0, maxLen)
                                                val tEnd = (colorMapping?.originalToTransformed(rawEnd) ?: rawEnd).coerceIn(tStart, maxLen)
                                                val firstV = layout.getLineForOffset(tStart)
                                                val lastV = layout.getLineForOffset(tEnd)
                                                val isErr = lineDiags.any { it.severity == DiagnosticSeverity.ERROR }
                                                val isWarn = !isErr && lineDiags.any { it.severity == DiagnosticSeverity.WARNING }
                                                if (isErr || isWarn) {
                                                    val lineColor = if (isErr) palette.error else palette.warning
                                                    for (vl in firstV..lastV) {
                                                        val topY = layout.getLineTop(vl)
                                                        val bottomY = layout.getLineBottom(vl)
                                                        if (isErr) {
                                                            drawRect(
                                                                color = lineColor.copy(alpha = 0.13f),
                                                                topLeft = Offset(x = -12f, y = topY),
                                                                size = Size(width = size.width + 32f, height = bottomY - topY)
                                                            )
                                                        }
                                                        val leftX = layout.getLineLeft(vl)
                                                        val rightX = layout.getLineRight(vl).coerceAtLeast(leftX + 28f)
                                                        drawWavyUnderline(
                                                            startX = leftX,
                                                            endX = rightX,
                                                            y = bottomY - 2f,
                                                            color = lineColor.copy(alpha = if (isErr) 0.92f else 0.8f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .testTag("code_editor_input")
                            )

                            // Inline clickable square color swatches rendered inside reserved 2-space slots
                            val layout = textLayoutResult
                            if (layout != null && colorMatches.isNotEmpty()) {
                                val maxLen = layout.layoutInput.text.length
                                val swatchDp = 10.5.dp
                                val tapDp = 18.dp
                                val swatchPx = with(density) { swatchDp.toPx() }
                                val tapPx = with(density) { tapDp.toPx() }

                                colorMatches.forEachIndexed { idx, match ->
                                    val slotStart = match.start + idx * ColorSlotOffsetMapping.SLOT_WIDTH
                                    if (slotStart + 1 < maxLen) {
                                        val b0 = layout.getBoundingBox(slotStart)
                                        val b1 = layout.getBoundingBox(slotStart + 1)
                                        if (b0.bottom > b0.top && b1.right >= b0.left) {
                                            val slotCenterX = (b0.left + b1.right) / 2f
                                            val slotCenterY = (b0.top + b0.bottom) / 2f
                                            val clampedSwatch = swatchPx.coerceAtMost((b0.bottom - b0.top - 2f).coerceAtLeast(6f))
                                            val clampedSwatchDp = with(density) { clampedSwatch.toDp() }
                                            Box(
                                                modifier = Modifier
                                                    .offset {
                                                        IntOffset(
                                                            (slotCenterX - tapPx / 2f).roundToInt(),
                                                            (slotCenterY - tapPx / 2f).roundToInt()
                                                        )
                                                    }
                                                    .size(tapDp)
                                                    .clickable { onColorSwatchClick(match) }
                                                    .testTag("color_swatch_${match.start}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(clampedSwatchDp)
                                                        .clip(RoundedCornerShape(2.5.dp))
                                                        .border(
                                                            width = 0.8.dp,
                                                            color = palette.textPrimary.copy(alpha = 0.55f),
                                                            shape = RoundedCornerShape(2.5.dp)
                                                        )
                                                ) {
                                                    CheckerboardColorBox(
                                                        color = match.color,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showMinimapNow) {
                        CodeMinimap(
                            code = activeTab.value.text,
                            language = activeTab.language,
                            activeLine = activeLineNumber,
                            onJumpToFraction = { /* future drag scroll */ }
                        )
                    }
                }

                // Compact floating autocomplete dropdown anchored tightly below the current typing line
                val layout = textLayoutResult
                if (completionState.isVisible && layout != null) {
                    val rawCursor = activeTab.value.selection.start.coerceIn(0, activeTab.value.text.length)
                    val safeCursor = (colorMapping?.originalToTransformed(rawCursor) ?: rawCursor)
                        .coerceIn(0, layout.layoutInput.text.length)
                    val cursorRect = layout.getCursorRect(safeCursor)
                    val visualLine = layout.getLineForOffset(safeCursor)
                    val gutterPx = if (settings.showLineNumbers) with(density) { (gutterWidth + 1.dp).toPx() } else 0f
                    val topPadPx = with(density) { 12.dp.toPx() }
                    val startPadPx = with(density) { 10.dp.toPx() }
                    val gapPx = with(density) { 3.dp.toPx() }
                    val edgePadPx = with(density) { 8.dp.toPx() }
                    val popupWidthPx = with(density) { 210.dp.toPx() }
                    val visibleRows = completionState.suggestions.size.coerceAtMost(5)
                    val estPopupHeightPx = with(density) { (visibleRows * 30 + 8).dp.toPx() }
                    val viewportW = with(density) { maxWidth.toPx() }
                    val viewportH = with(density) { maxHeight.toPx() }

                    val lineTopY = topPadPx + layout.getLineTop(visualLine) - vScroll.value
                    val lineBottomY = topPadPx + layout.getLineBottom(visualLine) - vScroll.value
                    val cursorX = gutterPx + startPadPx + cursorRect.left - (if (settings.wordWrap) 0f else hScroll.value.toFloat())

                    val showBelow = (lineBottomY + gapPx + estPopupHeightPx <= viewportH - edgePadPx) ||
                        (lineTopY - gapPx - estPopupHeightPx < edgePadPx)
                    val rawY = if (showBelow) {
                        lineBottomY + gapPx
                    } else {
                        lineTopY - gapPx - estPopupHeightPx
                    }
                    val clampedX = cursorX.coerceIn(edgePadPx, (viewportW - popupWidthPx - edgePadPx).coerceAtLeast(edgePadPx))
                    val clampedY = rawY.coerceIn(edgePadPx, (viewportH - estPopupHeightPx - edgePadPx).coerceAtLeast(edgePadPx))

                    AutocompletePopup(
                        state = completionState,
                        language = activeTab.language,
                        onSelect = onAcceptCompletion,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .zIndex(20f)
                            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawWavyUnderline(
    startX: Float,
    endX: Float,
    y: Float,
    color: Color
) {
    if (endX <= startX) return
    val waveLen = 7f
    val amplitude = 2.2f
    val path = Path()
    path.moveTo(startX, y)
    var x = startX
    var up = true
    while (x < endX) {
        val nextX = (x + waveLen / 2f).coerceAtMost(endX)
        val peakY = if (up) y - amplitude else y + amplitude
        path.lineTo(nextX, peakY)
        x = nextX
        up = !up
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 1.6f)
    )
}

@Composable
private fun FindReplaceBar(
    findState: FindState,
    onQueryChange: (String) -> Unit,
    onReplaceChange: (String) -> Unit,
    onToggleCase: () -> Unit,
    onToggleRegex: () -> Unit,
    onToggleReplaceRow: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    val palette = EditorPalette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.chromeBg)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleReplaceRow) {
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = "Toggle replace row",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (findState.query.isEmpty()) {
                    Text("Find…", color = palette.textMuted, fontSize = 12.5.sp)
                }
                BasicTextField(
                    value = findState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("find_query_input")
                )
            }

            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (findState.matches.isEmpty()) "0/0" else "${findState.activeIndex + 1}/${findState.matches.size}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = palette.textMuted
            )

            MiniTogglePill("Aa", findState.caseSensitive, onToggleCase)
            MiniTogglePill(".*", findState.useRegex, onToggleRegex)

            IconButton(onClick = onPrev, enabled = findState.matches.isNotEmpty()) {
                Icon(Icons.Default.KeyboardArrowUp, "Previous match", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onNext, enabled = findState.matches.isNotEmpty()) {
                Icon(Icons.Default.KeyboardArrowDown, "Next match", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, "Close find bar", tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
        }

        AnimatedVisibility(visible = findState.showReplace) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.editorBg)
                        .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (findState.replaceText.isEmpty()) {
                        Text("Replace with…", color = palette.textMuted, fontSize = 12.5.sp)
                    }
                    BasicTextField(
                        value = findState.replaceText,
                        onValueChange = onReplaceChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            color = palette.textPrimary
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("replace_query_input")
                    )
                }
                MiniActionPill("Replace", findState.matches.isNotEmpty(), onReplaceOne)
                MiniActionPill("All", findState.matches.isNotEmpty(), onReplaceAll)
            }
        }
    }
    HorizontalDivider(color = palette.border, thickness = 1.dp)
}

@Composable
private fun MiniTogglePill(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = EditorPalette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) palette.accentContainer else palette.editorBg)
            .border(1.dp, if (active) palette.accent else palette.border, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) palette.accent else palette.textMuted
        )
    }
}

@Composable
private fun MiniActionPill(label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = EditorPalette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) palette.accentContainer else palette.border.copy(alpha = 0.25f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) palette.accent else palette.textMuted
        )
    }
}

@Composable
private fun EmptyEditorState(
    onNewFile: () -> Unit,
    onOpenSidebar: () -> Unit
) {
    val palette = EditorPalette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "CodeCraft",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Open a file from the explorer or create a new source file to begin coding.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onNewFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.testTag("empty_new_file_button")
                ) {
                    Text("+ New File")
                }
                Button(
                    onClick = onOpenSidebar,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.activeLineBg,
                        contentColor = palette.textPrimary
                    ),
                    modifier = Modifier.testTag("empty_browse_button")
                ) {
                    Text("Browse Files")
                }
            }
        }
    }
}
