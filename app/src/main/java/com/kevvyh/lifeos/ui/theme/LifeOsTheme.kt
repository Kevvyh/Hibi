package com.kevvyh.lifeos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LifeOsSky = Color(0xFFA8DFFF)
val LifeOsSkyContainer = Color(0xFF284357)
val LifeOsInk = Color(0xFF10202A)

private val LifeOsColors = darkColorScheme(
    primary = Color(0xFFC4D0AE),
    onPrimary = Color(0xFF1A2116),
    primaryContainer = Color(0xFF30382B),
    onPrimaryContainer = Color(0xFFE9E9E2),
    secondary = Color(0xFFC9785B),
    onSecondary = Color(0xFF24130D),
    secondaryContainer = Color(0xFF30382B),
    onSecondaryContainer = Color(0xFFE9E9E2),
    tertiary = LifeOsSky,
    onTertiary = LifeOsInk,
    tertiaryContainer = LifeOsSkyContainer,
    onTertiaryContainer = LifeOsSky,
    background = Color(0xFF111310),
    onBackground = Color(0xFFE9E9E2),
    surface = Color(0xFF1A1D19),
    surfaceDim = Color(0xFF10120F),
    surfaceBright = Color(0xFF292D27),
    surfaceContainerLowest = Color(0xFF0C0E0B),
    surfaceContainerLow = Color(0xFF151814),
    surfaceContainer = Color(0xFF1A1D19),
    surfaceContainerHigh = Color(0xFF20231F),
    surfaceContainerHighest = Color(0xFF252923),
    onSurface = Color(0xFFE9E9E2),
    surfaceVariant = Color(0xFF252923),
    onSurfaceVariant = Color(0xFFB9BDB3),
    outline = Color(0xFF41473E)
)

@Composable
fun LifeOsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LifeOsColors, content = content)
}

