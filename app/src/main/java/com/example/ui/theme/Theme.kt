package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BakeryLightColorScheme = lightColorScheme(
    primary = BerryRosePrimary,
    onPrimary = Color.White,
    primaryContainer = BerryRoseContainer,
    onPrimaryContainer = BerryRoseOnContainer,
    secondary = CocoaSecondary,
    onSecondary = Color.White,
    secondaryContainer = CocoaContainer,
    onSecondaryContainer = CocoaOnContainer,
    tertiary = CaramelTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CaramelContainer,
    onTertiaryContainer = CaramelOnContainer,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = WarmWhiteSurface,
    onSurface = EspressoInk,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = MutedCocoaInk,
    surfaceContainerLow = CreamContainerLow,
    surfaceContainer = CreamContainer,
    surfaceContainerHigh = CreamContainerHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = ExpenseRedContainer
)

private val BakeryDarkColorScheme = darkColorScheme(
    primary = BerryRoseLight,
    onPrimary = Color(0xFF5D122C),
    primaryContainer = Color(0xFF832747),
    onPrimaryContainer = BerryRoseContainer,
    secondary = CocoaLight,
    onSecondary = Color(0xFF3E2218),
    secondaryContainer = Color(0xFF553529),
    onSecondaryContainer = CocoaContainer,
    tertiary = CaramelLight,
    onTertiary = Color(0xFF472404),
    tertiaryContainer = Color(0xFF683B0E),
    onTertiaryContainer = CaramelContainer,
    background = DarkChocolateBg,
    onBackground = DarkCreamText,
    surface = DarkChocolateSurface,
    onSurface = DarkCreamText,
    surfaceVariant = DarkChocolateContainer,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLow = Color(0xFF221714),
    surfaceContainer = DarkChocolateSurface,
    surfaceContainerHigh = DarkChocolateContainer,
    outline = Color(0xFF6F564F),
    outlineVariant = Color(0xFF47342E),
    error = Color(0xFFFFB3B8),
    onError = Color(0xFF680015),
    errorContainer = Color(0xFF911C2E)
)

val BakeryShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PoonamCakeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BakeryDarkColorScheme else BakeryLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BakeryShapes,
        content = content
    )
}
