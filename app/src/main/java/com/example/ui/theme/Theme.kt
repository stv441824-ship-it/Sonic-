package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SonicDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = CyanGlowContainer,
    onPrimaryContainer = NeonCyan,
    secondary = SignalTeal,
    onSecondary = ObsidianCanvas,
    secondaryContainer = TealContainer,
    onSecondaryContainer = SignalTeal,
    tertiary = ElectricIndigo,
    onTertiary = IceWhite,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = ElectricIndigo,
    background = ObsidianCanvas,
    onBackground = IceWhite,
    surface = StudioSurface,
    onSurface = IceWhite,
    surfaceVariant = ConsoleElevated,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = ConsoleElevated,
    surfaceContainerHigh = ConsoleHigh,
    surfaceContainerHighest = HairlineDivider,
    outline = HairlineDivider,
    outlineVariant = HairlineDivider.copy(alpha = 0.65f),
    error = ClipCoral,
    onError = ObsidianCanvas,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ClipCoral
)

val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun Sonic31Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonicDarkColorScheme,
        typography = SonicTypography,
        shapes = SonicShapes,
        content = content
    )
}
