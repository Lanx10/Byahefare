package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BrightColorScheme = lightColorScheme(
    primary = TransitTeal,
    onPrimary = Color.White,
    primaryContainer = TransitTealContainer,
    onPrimaryContainer = OnTransitTealContainer,
    secondary = TicketAmber,
    onSecondary = Color.White,
    secondaryContainer = TicketAmberContainer,
    onSecondaryContainer = OnTicketAmberContainer,
    tertiary = RouteCobalt,
    onTertiary = Color.White,
    tertiaryContainer = RouteCobaltContainer,
    onTertiaryContainer = OnRouteCobaltContainer,
    background = PaperBackground,
    onBackground = InkDark,
    surface = CardWhite,
    onSurface = InkDark,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    surfaceBright = CardWhite,
    surfaceDim = SurfaceMuted,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = SurfaceElevated,
    surfaceContainer = CardWhite,
    surfaceContainerHigh = CardWhite,
    surfaceContainerHighest = CardWhite,
    outline = HairlineLight,
    outlineVariant = HairlineLight,
    error = SignalCrimson,
    onError = Color.White,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = SignalCrimson
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ByaheFareTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BrightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

