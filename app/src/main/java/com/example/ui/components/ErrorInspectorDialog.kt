package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiagnosticItem
import com.example.data.DiagnosticSeverity
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ErrorInspectorDialog(
    diagnostic: DiagnosticItem,
    codeLinePreview: String,
    onJumpToEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = EditorPalette
    val severityColor = when (diagnostic.severity) {
        DiagnosticSeverity.ERROR -> palette.error
        DiagnosticSeverity.WARNING -> palette.warning
        DiagnosticSeverity.INFO -> palette.type
    }
    val severityLabel = when (diagnostic.severity) {
        DiagnosticSeverity.ERROR -> "ERROR"
        DiagnosticSeverity.WARNING -> "WARNING"
        DiagnosticSeverity.INFO -> "INFO"
    }
    val severityIcon = when (diagnostic.severity) {
        DiagnosticSeverity.ERROR -> Icons.Default.ErrorOutline
        DiagnosticSeverity.WARNING -> Icons.Default.WarningAmber
        DiagnosticSeverity.INFO -> Icons.Default.Info
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panelBg,
        modifier = Modifier.testTag("error_inspector_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = severityIcon,
                    contentDescription = severityLabel,
                    tint = severityColor,
                    modifier = Modifier.size(20.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(severityColor.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = severityLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = severityColor
                    )
                }
                Text(
                    text = "Ln ${diagnostic.line}, Col ${diagnostic.column}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    color = palette.textMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = diagnostic.message,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary
                )
                if (codeLinePreview.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(palette.editorBg)
                            .border(0.8.dp, severityColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Line ${diagnostic.line}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = palette.textMuted
                        )
                        Text(
                            text = codeLinePreview.trim(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                    }
                }
                if (diagnostic.hint.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(palette.accentContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Tip",
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = diagnostic.hint,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("error_inspector_dismiss")) {
                Text("Close", color = palette.textMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = onJumpToEditor,
                colors = ButtonDefaults.buttonColors(
                    containerColor = severityColor,
                    contentColor = palette.editorBg
                ),
                modifier = Modifier.testTag("error_inspector_jump")
            ) {
                Text("Go to line")
            }
        }
    )
}
