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

private val TrustLightColorScheme = lightColorScheme(
    primary = TrustBluePrimary,
    onPrimary = Color.White,
    primaryContainer = TrustBlueContainer,
    onPrimaryContainer = OnTrustBlueContainer,
    secondary = TrustTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TrustTealContainer,
    onSecondaryContainer = OnTrustTealContainer,
    tertiary = TrustAmberTertiary,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = TrustAmberContainer,
    onTertiaryContainer = OnTrustAmberContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ProblemRed,
    onError = Color.White,
    errorContainer = ProblemRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val TrustDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4CC3F7),
    onPrimary = Color(0xFF002E47),
    primaryContainer = Color(0xFF004B73),
    onPrimaryContainer = Color(0xFFCAE9FA),
    secondary = Color(0xFF33D4C1),
    onSecondary = Color(0xFF003730),
    secondaryContainer = Color(0xFF00574D),
    onSecondaryContainer = Color(0xFFBBF7EC),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3B2200),
    tertiaryContainer = Color(0xFF5C3500),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val TrustMeterShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TrustMeterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TrustDarkColorScheme else TrustLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrustMeterTypography,
        shapes = TrustMeterShapes,
        content = content
    )
}
