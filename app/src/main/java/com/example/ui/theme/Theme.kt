package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalEditorPalette = staticCompositionLocalOf { TokyoNightPalette }

val EditorPalette: EditorThemePalette
    @Composable
    @ReadOnlyComposable
    get() = LocalEditorPalette.current

@Composable
fun CodeCraftTheme(
    palette: EditorThemePalette = TokyoNightPalette,
    content: @Composable () -> Unit
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.type,
            onSecondary = palette.onAccent,
            tertiary = palette.keyword,
            background = palette.editorBg,
            onBackground = palette.textPrimary,
            surface = palette.chromeBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.activeLineBg,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.6f),
            error = palette.error,
            onError = palette.onAccent
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.type,
            onSecondary = palette.onAccent,
            tertiary = palette.keyword,
            background = palette.editorBg,
            onBackground = palette.textPrimary,
            surface = palette.chromeBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.activeLineBg,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            outlineVariant = palette.border.copy(alpha = 0.6f),
            error = palette.error,
            onError = palette.onAccent
        )
    }

    CompositionLocalProvider(LocalEditorPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
