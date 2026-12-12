package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CosmicDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = SpaceVoidBlack,
    primaryContainer = CosmicIndigo,
    onPrimaryContainer = NeonCyan,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = NebulaSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CosmicPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = NebulaSurface,
    onTertiaryContainer = NebulaPink,
    background = SpaceVoidBlack,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = NebulaSurface,
    onSurfaceVariant = TextSecondary,
    outline = NeonBorder,
    error = WarningRed,
    onError = TextPrimary
)

@Composable
fun CosmicBreakerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = CosmicTypography,
        content = content
    )
}
