package com.oneandonly.dsagym.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val DarkColors = darkColorScheme(
    primary = SageDark,
    onPrimary = DarkBackground,
    secondary = SageDark,
    onSecondary = DarkBackground,
    tertiary = ClayDark,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = WrongDark,
    onError = DarkBackground
)

private val LightColors = lightColorScheme(
    primary = SageLight,
    onPrimary = LightSurface,
    secondary = SageLight,
    onSecondary = LightSurface,
    tertiary = ClayLight,
    onTertiary = LightSurface,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextMuted,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = WrongLight,
    onError = LightSurface
)

/** Restrained radii. The old 20 to 50dp pills were what made everything feel like bubblegum. */
private val CalmShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

val LocalProgressPalette = staticCompositionLocalOf { DarkProgress }
val LocalIsDark = staticCompositionLocalOf { true }

object AppTheme {
    val progress: ProgressPalette
        @Composable @ReadOnlyComposable
        get() = LocalProgressPalette.current
}

@Composable
fun DSAGymTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    CompositionLocalProvider(
        LocalProgressPalette provides if (dark) DarkProgress else LightProgress,
        LocalIsDark provides dark
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = Typography,
            shapes = CalmShapes,
            content = content
        )
    }
}
