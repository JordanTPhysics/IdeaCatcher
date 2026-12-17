package com.ideacatcher

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Crimson = Color(0xFF91010B)
val Coral = Color(0xFFE64B48)
val Apricot = Color(0xFFFD8653)
val Cream = Color(0xFFFDD887)

private val Ink = Color(0xFF2C090B)

private val IdeaLight = lightColorScheme(
    primary = Crimson,
    onPrimary = Cream,
    primaryContainer = Color(0xFFF8D4C8),
    onPrimaryContainer = Crimson,
    secondary = Coral,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFF9D2C6),
    onSecondaryContainer = Crimson,
    tertiary = Apricot,
    onTertiary = Ink,
    tertiaryContainer = Apricot,
    onTertiaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Color(0xFFFFF8E8),
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4E0B0),
    onSurfaceVariant = Color(0xFF6E3A32),
    outline = Color(0xFFB56A3A),
    outlineVariant = Color(0xFFE4C090),
    error = Color(0xFF4A0510),
    onError = Cream,
    errorContainer = Color(0xFFF8D0C8),
    onErrorContainer = Color(0xFF4A0510),
)

@Composable
fun IdeaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IdeaLight,
        content = content,
    )
}
