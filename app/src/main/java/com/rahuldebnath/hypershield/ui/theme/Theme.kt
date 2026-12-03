package com.rahuldebnath.hypershield.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HyperShieldColorScheme = darkColorScheme(
    primary = HyperCyan,
    onPrimary = Color(0xFF001F24),
    primaryContainer = HyperCyanContainer,
    onPrimaryContainer = HyperCyan,
    secondary = HyperEmerald,
    onSecondary = Color(0xFF002116),
    secondaryContainer = HyperEmeraldContainer,
    onSecondaryContainer = HyperEmerald,
    tertiary = HyperAmber,
    onTertiary = Color(0xFF281800),
    tertiaryContainer = HyperAmberContainer,
    onTertiaryContainer = HyperAmber,
    error = HyperRed,
    onError = Color(0xFF2E0407),
    errorContainer = HyperRedContainer,
    onErrorContainer = HyperRed,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = Color(0xFF223044),
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderHighlight,
)

val HyperShieldShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HyperShieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HyperShieldColorScheme,
        typography = HyperShieldTypography,
        shapes = HyperShieldShapes,
        content = content,
    )
}
