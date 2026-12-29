package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.ColorMatch
import com.example.editor.ColorParser
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

private val QuickColorSwatches = listOf(
    Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFF59E0B), Color(0xFFEAB308),
    Color(0xFF22C55E), Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF06B6D4),
    Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFFA855F7),
    Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFFFFFFFF), Color(0xFF94A3B8),
    Color(0xFF334155), Color(0xFF000000)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    colorMatch: ColorMatch,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = EditorPalette
    val initialHsl = remember(colorMatch) { ColorParser.colorToHsl(colorMatch.color) }
    var hue by remember(colorMatch) { mutableFloatStateOf(initialHsl[0]) }
    var sat by remember(colorMatch) { mutableFloatStateOf(initialHsl[1]) }
    var light by remember(colorMatch) { mutableFloatStateOf(initialHsl[2]) }
    var alpha by remember(colorMatch) { mutableFloatStateOf(colorMatch.color.alpha) }
    val selectedColor = remember(hue, sat, light, alpha) { ColorParser.hslToColor(hue, sat, light, alpha) }
    var hexInput by remember(colorMatch) { mutableStateOf(ColorParser.formatHex(colorMatch.color)) }
    val formattedOutput = remember(selectedColor, colorMatch.rawText) {
        ColorParser.formatReplacement(selectedColor, colorMatch.rawText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panelBg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Color Picker",
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = colorMatch.rawText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = palette.textMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Old vs New preview + Hex input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .width(84.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    ) {
                        CheckerboardColorBox(color = colorMatch.color, modifier = Modifier.weight(1f).fillMaxSize())
                        CheckerboardColorBox(color = selectedColor, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { text ->
                            hexInput = text
                            val parsed = ColorParser.parseHex(if (text.startsWith("#")) text else "#$text")
                            if (parsed != null) {
                                val hsl = ColorParser.colorToHsl(parsed)
                                hue = hsl[0]
                                sat = hsl[1]
                                light = hsl[2]
                                alpha = parsed.alpha
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = palette.textPrimary
                        ),
                        label = { Text("Hex", fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            cursorColor = palette.accent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_picker_hex_input")
                    )
                }

                // Quick swatches
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickColorSwatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(swatch)
                                .border(
                                    width = if (swatch == selectedColor) 2.dp else 0.7.dp,
                                    color = if (swatch == selectedColor) palette.accent else palette.border,
                                    shape = RoundedCornerShape(5.dp)
                                )
                                .clickable {
                                    val hsl = ColorParser.colorToHsl(swatch)
                                    hue = hsl[0]
                                    sat = hsl[1]
                                    light = hsl[2]
                                    alpha = 1f
                                    hexInput = ColorParser.formatHex(swatch, includeAlpha = false)
                                }
                        )
                    }
                }

                // Hue bar + slider
                ColorSliderRow(
                    label = "H",
                    valueText = "${hue.roundToInt()}°",
                    value = hue,
                    valueRange = 0f..360f,
                    onValueChange = {
                        hue = it
                        hexInput = ColorParser.formatHex(ColorParser.hslToColor(it, sat, light, alpha))
                    },
                    trackBrush = Brush.horizontalGradient(
                        listOf(
                            Color.Red, Color.Yellow, Color.Green,
                            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    )
                )
                ColorSliderRow(
                    label = "S",
                    valueText = "${(sat * 100f).roundToInt()}%",
                    value = sat,
                    valueRange = 0f..1f,
                    onValueChange = {
                        sat = it
                        hexInput = ColorParser.formatHex(ColorParser.hslToColor(hue, it, light, alpha))
                    }
                )
                ColorSliderRow(
                    label = "L",
                    valueText = "${(light * 100f).roundToInt()}%",
                    value = light,
                    valueRange = 0f..1f,
                    onValueChange = {
                        light = it
                        hexInput = ColorParser.formatHex(ColorParser.hslToColor(hue, sat, it, alpha))
                    }
                )
                ColorSliderRow(
                    label = "A",
                    valueText = "${(alpha * 100f).roundToInt()}%",
                    value = alpha,
                    valueRange = 0f..1f,
                    onValueChange = {
                        alpha = it
                        hexInput = ColorParser.formatHex(ColorParser.hslToColor(hue, sat, light, it))
                    }
                )

                Text(
                    text = "Output: $formattedOutput",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = palette.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("color_picker_cancel")) {
                Text("Cancel", color = palette.textMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(formattedOutput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("color_picker_apply")
            ) {
                Text("Apply")
            }
        }
    )
}

@Composable
private fun ColorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    trackBrush: Brush? = null
) {
    val palette = EditorPalette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textMuted
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = palette.textPrimary
            )
        }
        if (trackBrush != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(trackBrush)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.activeLineBg
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
fun CheckerboardColorBox(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (color.alpha < 0.999f) {
            val cell = (size.minDimension / 4f).coerceAtLeast(3f)
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val shade = if ((r + c) % 2 == 0) Color(0xFFE2E8F0) else Color(0xFF94A3B8)
                    drawRect(
                        color = shade,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
        drawRect(color = color)
    }
}
