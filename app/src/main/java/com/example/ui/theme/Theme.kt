package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AmanDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = VoidDeep,
    primaryContainer = ArcCyanContainer,
    onPrimaryContainer = IceWhite,
    secondary = SignalEmerald,
    onSecondary = VoidDeep,
    secondaryContainer = SignalEmeraldContainer,
    onSecondaryContainer = SignalEmerald,
    tertiary = AmberGold,
    onTertiary = VoidDeep,
    tertiaryContainer = AmberGoldContainer,
    onTertiaryContainer = AmberGold,
    error = CoralRed,
    onError = IceWhite,
    errorContainer = CoralRedContainer,
    onErrorContainer = CoralRed,
    background = VoidObsidian,
    onBackground = IceWhite,
    surface = MidnightSlate,
    onSurface = IceWhite,
    surfaceVariant = GlassCharcoal,
    onSurfaceVariant = CoolSlate,
    outline = SlateBorder,
    outlineVariant = SlateBorderBright
)

val AmanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AmanChipherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AmanDarkColorScheme,
        typography = AmanTypography,
        shapes = AmanShapes,
        content = content
    )
}
