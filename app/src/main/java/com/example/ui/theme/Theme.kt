package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = RacingBlueDark,
    secondary = SpeedTealDark,
    tertiary = CoralRedDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    onPrimary = BackgroundDark,
    onSecondary = BackgroundDark,
    onTertiary = TextLight,
    onBackground = TextLight,
    onSurface = TextLight,
    surfaceVariant = ColorDarkSleekSurface(),
    onSurfaceVariant = TextMutedDark
)

private val LightColorScheme = lightColorScheme(
    primary = RacingBlueLight,
    secondary = SpeedTealLight,
    tertiary = CoralRedLight,
    background = BackgroundLight,
    surface = SurfaceLight,
    onPrimary = SurfaceLight,
    onSecondary = SurfaceLight,
    onTertiary = SurfaceLight,
    onBackground = TextDark,
    onSurface = TextDark,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE9EEFA),
    onSurfaceVariant = TextMutedLight
)

// Helper to get consistent background colors in Compose code
fun ColorDarkSleekSurface() = androidx.compose.ui.graphics.Color(0xFF1B1E2B)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false, // Set false to ensure our premium bespoke design displays
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        ProvideTextStyle(value = Typography.bodyLarge) {
            content()
        }
    }
}
