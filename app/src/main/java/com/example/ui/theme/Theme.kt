package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WatchDarkColorScheme = darkColorScheme(
    primary = WatchWhite,
    onPrimary = WatchBlack,
    primaryContainer = WatchKeyAction,
    onPrimaryContainer = WatchWhite,
    secondary = WatchAccentCyan,
    onSecondary = WatchBlack,
    tertiary = WatchAccentGreen,
    onTertiary = WatchBlack,
    background = WatchBlack,
    onBackground = WatchWhite,
    surface = WatchDeepSurface,
    onSurface = WatchWhite,
    surfaceVariant = WatchKeySurface,
    onSurfaceVariant = WatchSecondaryText,
    outline = WatchBorderSubtle,
    error = WatchAccentRed,
    onError = WatchWhite
)

@Composable
fun WatchKeyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WatchDarkColorScheme,
        typography = WatchTypography,
        content = content
    )
}
