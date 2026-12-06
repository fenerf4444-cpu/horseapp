package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DerbiColorScheme = darkColorScheme(
    primary = ArenaGold,
    onPrimary = NightNavy,
    primaryContainer = ArenaGoldDeep,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = NightNavy,
    secondaryContainer = Color(0xFF0C3559),
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldOk,
    background = NightNavy,
    onBackground = TextPrimary,
    surface = NightGlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = NightNavyElevated,
    onSurfaceVariant = TextSecondary,
    error = CrimsonDanger,
    onError = Color.White,
    outline = GlassBorderLight
)

@Composable
fun DerbiArenaTheme(
    largeTextMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val scale = if (largeTextMode) 1.14f else 1.0f
    MaterialTheme(
        colorScheme = DerbiColorScheme,
        typography = buildDerbiTypography(scale),
        content = content
    )
}
