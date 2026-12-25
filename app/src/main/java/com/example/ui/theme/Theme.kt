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

private val LightColors = lightColorScheme(
    primary = PulseCoral,
    onPrimary = Color.White,
    primaryContainer = PulseCoralSoft,
    onPrimaryContainer = PulseCoralDark,
    secondary = VitalityTeal,
    onSecondary = Color.White,
    secondaryContainer = VitalityTealSoft,
    onSecondaryContainer = Color(0xFF065F4A),
    tertiary = SolarAmber,
    onTertiary = Color(0xFF1F1600),
    tertiaryContainer = SolarAmberSoft,
    onTertiaryContainer = SolarAmberDark,
    background = StudioBackgroundLight,
    onBackground = StudioInkLight,
    surface = StudioSurfaceLight,
    onSurface = StudioInkLight,
    surfaceVariant = StudioSurfaceVariantLight,
    onSurfaceVariant = StudioInkMutedLight,
    outline = StudioOutlineLight,
    outlineVariant = StudioOutlineStrongLight,
    error = PulseErrorLight,
    onError = Color.White,
    errorContainer = PulseErrorSoftLight,
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColors = darkColorScheme(
    primary = PulseCoralLight,
    onPrimary = Color(0xFF1E0500),
    primaryContainer = Color(0xFF47160C),
    onPrimaryContainer = Color(0xFFFFD8D0),
    secondary = VitalityTealLight,
    onSecondary = Color(0xFF002119),
    secondaryContainer = Color(0xFF0B3A2F),
    onSecondaryContainer = Color(0xFFB3F3E2),
    tertiary = SolarAmber,
    onTertiary = Color(0xFF1F1600),
    tertiaryContainer = Color(0xFF3E2A00),
    onTertiaryContainer = Color(0xFFFFDFA0),
    background = StudioBackgroundDark,
    onBackground = StudioInkDark,
    surface = StudioSurfaceDark,
    onSurface = StudioInkDark,
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = StudioInkMutedDark,
    outline = StudioOutlineDark,
    outlineVariant = Color(0xFF3E4552),
    error = PulseErrorDark,
    onError = Color(0xFF2D0404),
    errorContainer = Color(0xFF4C1111),
    onErrorContainer = Color(0xFFFECACA)
)

val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseHomeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PulseShapes,
        content = content
    )
}
