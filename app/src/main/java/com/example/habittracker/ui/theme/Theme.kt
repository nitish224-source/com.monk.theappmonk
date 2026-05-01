package com.example.habittracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.habittracker.data.preferences.ThemeOption

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    outline = LightOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color.White,
    secondary = DarkSecondary,
    onSecondary = Color.White,
    tertiary = DarkTertiary,
    onTertiary = Color.White,
    background = TrueBlack,
    onBackground = DarkOnBackground,
    surface = SurfaceDark,
    onSurface = DarkOnSurface,
    surfaceVariant = SurfaceVariantDark,
    outline = DarkOutline
)

@Composable
fun HabitTrackerTheme(
    themeOption: ThemeOption = ThemeOption.System,
    content: @Composable () -> Unit
) {
    val useDark = when (themeOption) {
        ThemeOption.Dark -> true
        ThemeOption.Light -> false
        ThemeOption.System -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
