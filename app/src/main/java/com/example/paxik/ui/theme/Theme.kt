package com.example.paxik.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GraphiteColorScheme = darkColorScheme(
    primary = PaxAccent,
    onPrimary = PaxOnAccent,
    primaryContainer = PaxAccentDark,
    onPrimaryContainer = PaxText,
    secondary = ColorCompat.muted,
    onSecondary = PaxOnAccent,
    secondaryContainer = ColorCompat.selection,
    onSecondaryContainer = PaxText,
    tertiary = ColorCompat.tertiary,
    onTertiary = PaxOnAccent,
    background = PaxBackground,
    onBackground = PaxText,
    surface = PaxSurface,
    onSurface = PaxText,
    surfaceVariant = PaxSurfaceVariant,
    onSurfaceVariant = PaxMuted,
    surfaceContainerLowest = PaxBackground,
    surfaceContainerLow = PaxSurface,
    surfaceContainer = PaxSurfaceVariant,
    surfaceContainerHigh = PaxSurfaceRaised,
    surfaceContainerHighest = ColorCompat.highest,
    outline = PaxOutline,
    outlineVariant = ColorCompat.outlineVariant,
    error = PaxError,
    onError = PaxOnAccent
)

private object ColorCompat {
    val muted = androidx.compose.ui.graphics.Color(0xFF9CA3AA)
    val selection = androidx.compose.ui.graphics.Color(0xFF292E33)
    val tertiary = androidx.compose.ui.graphics.Color(0xFF89949D)
    val highest = androidx.compose.ui.graphics.Color(0xFF292E33)
    val outlineVariant = androidx.compose.ui.graphics.Color(0xFF252A2E)
}

@Composable
fun PaxikTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GraphiteColorScheme,
        typography = Typography,
        content = content
    )
}
