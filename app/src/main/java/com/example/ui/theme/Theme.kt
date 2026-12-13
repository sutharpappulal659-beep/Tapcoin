package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TapCoinDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldWin,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldWin,
    tertiary = AmberGlow,
    onTertiary = ObsidianBg,
    error = RubyAccent,
    onError = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = VaultSurface,
    onSurface = TextPrimary,
    surfaceVariant = VaultCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = VaultSurface,
    surfaceContainer = VaultCard,
    surfaceContainerHigh = VaultCardElevated,
    outline = VaultOutline,
    outlineVariant = GoldBorder
)

val TapCoinShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TapCoinTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TapCoinDarkColorScheme,
        typography = TapCoinTypography,
        shapes = TapCoinShapes,
        content = content
    )
}
