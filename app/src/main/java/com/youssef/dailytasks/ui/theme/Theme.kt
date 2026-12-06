package com.youssef.dailytasks.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = TealMist,
    onPrimaryContainer = Color(0xFF04332D),
    secondary = Color(0xFF2E6B62),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEBE8),
    onSecondaryContainer = Color(0xFF10231F),
    tertiary = StatusBlue,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = Slate,
    outline = Line,
    outlineVariant = Color(0xFFEDF1F5),
    error = StatusRed,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF04211D),
    primaryContainer = Color(0xFF123A35),
    onPrimaryContainer = TealMist,
    secondary = Color(0xFF8FD3C8),
    onSecondary = Color(0xFF06201C),
    secondaryContainer = NavySurfaceHigh,
    onSecondaryContainer = Color(0xFFDCEDE9),
    tertiary = StatusBlue,
    background = Navy,
    onBackground = Color(0xFFE8EFF8),
    surface = NavySurface,
    onSurface = Color(0xFFE8EFF8),
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = Color(0xFF9BABC0),
    outline = NavyLine,
    outlineVariant = NavySurfaceHigh,
    error = StatusRed,
    onError = Color(0xFF2A0509)
)

@Composable
fun DailyTasksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content
    )
}
