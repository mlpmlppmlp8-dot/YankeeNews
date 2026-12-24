package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NewsprintLightColorScheme = lightColorScheme(
    primary = BreakingCrimson,
    onPrimary = Color.White,
    primaryContainer = BreakingCrimsonContainer,
    onPrimaryContainer = OnBreakingCrimsonContainer,
    secondary = CivicCobalt,
    onSecondary = Color.White,
    secondaryContainer = CivicCobaltContainer,
    onSecondaryContainer = OnCivicCobaltContainer,
    tertiary = CivicForest,
    onTertiary = Color.White,
    background = NewsprintPaper,
    onBackground = BroadsheetInk,
    surface = NewsprintPaper,
    onSurface = BroadsheetInk,
    surfaceVariant = NewsprintSurfaceVariant,
    onSurfaceVariant = BroadsheetInkMuted,
    surfaceContainerLowest = NewsprintCard,
    surfaceContainerLow = NewsprintCard,
    surfaceContainer = NewsprintCard,
    surfaceContainerHigh = NewsprintSurfaceVariant,
    outline = NewsprintOutline,
    outlineVariant = NewsprintOutline
)

private val MidnightDarkColorScheme = darkColorScheme(
    primary = BreakingCrimsonDark,
    onPrimary = Color(0xFF280609),
    primaryContainer = BreakingCrimsonContainerDark,
    onPrimaryContainer = OnBreakingCrimsonContainerDark,
    secondary = CivicCobaltDark,
    onSecondary = Color(0xFF071B36),
    secondaryContainer = CivicCobaltContainerDark,
    onSecondaryContainer = OnCivicCobaltContainerDark,
    tertiary = Color(0xFF4ADEA0),
    onTertiary = Color(0xFF05291A),
    background = MidnightPaper,
    onBackground = MidnightInk,
    surface = MidnightPaper,
    onSurface = MidnightInk,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MidnightInkMuted,
    surfaceContainerLowest = MidnightCard,
    surfaceContainerLow = MidnightCard,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightSurfaceVariant,
    outline = MidnightOutline,
    outlineVariant = MidnightOutline
)

private val LocalWireShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LocalWireTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MidnightDarkColorScheme else NewsprintLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LocalWireTypography,
        shapes = LocalWireShapes,
        content = content
    )
}
