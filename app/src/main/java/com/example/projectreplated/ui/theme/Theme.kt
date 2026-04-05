package com.example.projectreplated.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    secondary = Secondary,
    tertiary = Secondary,
    background = Background,
    surface = Surface,
    surfaceVariant = Surface,
    primaryContainer = Primary,
    secondaryContainer = Secondary,
    tertiaryContainer = Secondary,
    onPrimary = OnPrimaryText,
    onSecondary = SecondaryText,
    onTertiary = OnPrimaryText,
    onPrimaryContainer = OnPrimaryText,
    onSecondaryContainer = SecondaryText,
    onTertiaryContainer = OnPrimaryText,
    onBackground = OnBackgroundText,
    onSurface = OnBackgroundText,
    onSurfaceVariant = SecondaryText
)

@Composable
fun ProjectReplatedTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
