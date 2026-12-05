package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MxColorScheme = darkColorScheme(
    primary = MxOrange,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF441D00),
    onPrimaryContainer = MxOrangeGlow,
    secondary = MxCyan,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF003344),
    onSecondaryContainer = MxCyan,
    tertiary = MxGreen,
    onTertiary = Color.Black,
    background = MxVoid,
    onBackground = MxTextPrimary,
    surface = MxSurfaceDark,
    onSurface = MxTextPrimary,
    surfaceVariant = MxCardDark,
    onSurfaceVariant = MxTextSecondary,
    outline = MxBorderSubtle,
    error = MxRed,
    onError = Color.White
)

@Composable
fun MetropolitanoMxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MxColorScheme,
        typography = MxTypography,
        content = content
    )
}
