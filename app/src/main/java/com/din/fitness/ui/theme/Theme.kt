package com.din.fitness.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DinLightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = CoralDeep,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = SageSoft,
    onSecondaryContainer = SageGreen,
    tertiary = SkyWater,
    onTertiary = Color.White,
    tertiaryContainer = SkySoft,
    onTertiaryContainer = SkyWater,
    background = WarmBackground,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed
)

@Composable
fun DinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DinLightColorScheme,
        typography = DinTypography,
        content = content
    )
}
