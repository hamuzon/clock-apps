package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val ClockShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val PureBlackColorScheme = darkColorScheme(
    primary = ClockWhite,
    onPrimary = ClockBlack,
    primaryContainer = Color(0xFF242428),
    onPrimaryContainer = ClockWhite,
    secondary = Color(0xFFD4D4D8),
    onSecondary = ClockBlack,
    secondaryContainer = SurfaceBlackVariant,
    onSecondaryContainer = ClockWhite,
    background = ClockBlack,
    onBackground = ClockWhite,
    surface = SurfaceBlackElevated,
    onSurface = ClockWhite,
    surfaceVariant = SurfaceBlackVariant,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = SlowestCoral,
    onError = Color.White,
)

@Composable
fun ClockAppTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PureBlackColorScheme,
        typography = ClockTypography,
        shapes = ClockShapes,
        content = content,
    )
}
