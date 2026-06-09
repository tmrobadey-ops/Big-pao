package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = BigPaoBluePrimary,
    onPrimary = Color.White,
    primaryContainer = BigPaoBlueLight,
    onPrimaryContainer = BigPaoBlueDark,
    secondary = BigPaoYellowAccent,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    background = BigPaoWhiteBackground,
    onBackground = Color(0xFF1A202C),
    surface = BigPaoWhiteSurface,
    onSurface = Color(0xFF1A202C),
    error = BigPaoRedAlert,
    onError = Color.White,
    outline = BigPaoLightGray
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF0D47A1),
    primaryContainer = BigPaoBlueDark,
    onPrimaryContainer = Color(0xFFE3F2FD),
    secondary = BigPaoYellowAccent,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4527A0),
    onSecondaryContainer = Color(0xFFECEFF1),
    background = Color(0xFF121212),
    onBackground = Color(0xFFECEFF1),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFECEFF1),
    error = Color(0xFFEF5350),
    onError = Color.Black
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
