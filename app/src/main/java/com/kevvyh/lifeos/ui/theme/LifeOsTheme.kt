package com.kevvyh.lifeos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LifeOsSky = Color(0xFFA9DBF4)
val LifeOsSkyContainer = Color(0xFF233F53)
val LifeOsInk = Color(0xFF0F1B24)

private val LifeOsColors = darkColorScheme(
    primary = Color(0xFFB8E4F7),
    onPrimary = Color(0xFF10202A),
    primaryContainer = Color(0xFF1D3B50),
    onPrimaryContainer = Color(0xFFE8F5FB),
    secondary = Color(0xFF7DC3E8),
    onSecondary = Color(0xFF0F1E28),
    secondaryContainer = Color(0xFF1C3446),
    onSecondaryContainer = Color(0xFFE5F4FC),
    tertiary = Color(0xFFD9EDF7),
    onTertiary = Color(0xFF15232D),
    tertiaryContainer = LifeOsSkyContainer,
    onTertiaryContainer = Color(0xFFD6EFFA),
    background = Color(0xFF101318),
    onBackground = Color(0xFFEFF5F8),
    surface = Color(0xFF181E24),
    surfaceDim = Color(0xFF0F1318),
    surfaceBright = Color(0xFF29323A),
    surfaceContainerLowest = Color(0xFF0B1015),
    surfaceContainerLow = Color(0xFF141B21),
    surfaceContainer = Color(0xFF192129),
    surfaceContainerHigh = Color(0xFF202A33),
    surfaceContainerHighest = Color(0xFF28343E),
    onSurface = Color(0xFFEFF4F8),
    surfaceVariant = Color(0xFF26333D),
    onSurfaceVariant = Color(0xFFB9C8D2),
    outline = Color(0xFF4B5D6A)
)

@Composable
fun LifeOsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LifeOsColors, content = content)
}
