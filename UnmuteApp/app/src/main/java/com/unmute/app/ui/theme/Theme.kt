package com.unmute.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = UnmutePurple,
    onPrimary = Color.White,
    primaryContainer = UnmutePurpleSoft,
    onPrimaryContainer = UnmutePurpleDark,
    secondary = UnmutePurpleDark,
    background = UnmuteLavenderBottom,
    onBackground = UnmuteInk,
    surface = Color.White,
    onSurface = UnmuteInk,
    surfaceVariant = UnmutePurpleMist,
    onSurfaceVariant = UnmuteMuted,
    outline = UnmuteBorder,
    error = LiveRed,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB3A9FF),
    onPrimary = Color(0xFF2A1F7A),
    primaryContainer = UnmutePurpleDark,
    onPrimaryContainer = UnmutePurpleSoft,
)

@Composable
fun UnmuteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
