package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.core.model.ThemeMode

@Immutable
data class VanRakshakSemanticColors(
    val deepForest: Color,
    val secondaryGreen: Color,
    val lightSage: Color,
    val border: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color
)

private val LightSemanticColors = VanRakshakSemanticColors(
    deepForest = DeepForest,
    secondaryGreen = SecondaryGreen,
    lightSage = LightSage,
    border = BorderHairline,
    warning = WarningAmber,
    warningContainer = WarningAmberContainer,
    onWarningContainer = OnWarningAmberContainer,
    danger = DangerRed,
    dangerContainer = DangerRedContainer,
    onDangerContainer = OnDangerRedContainer,
    success = SuccessGreen,
    successContainer = SuccessGreenContainer,
    onSuccessContainer = OnSuccessGreenContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer,
    onInfoContainer = OnInfoBlueContainer
)

private val DarkSemanticColors = VanRakshakSemanticColors(
    deepForest = Color(0xFF0A2619),
    secondaryGreen = Color(0xFF34A867),
    lightSage = Color(0xFF1A3124),
    border = DarkBorderHairline,
    warning = Color(0xFFFBBF24),
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkOnWarningContainer,
    danger = Color(0xFFF87171),
    dangerContainer = DarkDangerContainer,
    onDangerContainer = DarkOnDangerContainer,
    success = Color(0xFF4ADE80),
    successContainer = DarkSuccessContainer,
    onSuccessContainer = DarkOnSuccessContainer,
    info = Color(0xFF60A5FA),
    infoContainer = DarkInfoContainer,
    onInfoContainer = DarkOnInfoContainer
)

val LocalVanRakshakColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryForestGreen,
    onPrimary = Color.White,
    primaryContainer = LightSage,
    onPrimaryContainer = DeepForest,
    secondary = SecondaryGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9EDE0),
    onSecondaryContainer = DeepForest,
    tertiary = InfoBlue,
    onTertiary = Color.White,
    background = AppBackground,
    onBackground = PrimaryText,
    surface = SurfaceWhite,
    onSurface = PrimaryText,
    surfaceVariant = LightSage,
    onSurfaceVariant = SecondaryText,
    outline = BorderHairline,
    outlineVariant = BorderHairline,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = OnDangerRedContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryGreen,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFF4CAF76),
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0A1E44),
    background = DarkAppBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorderHairline,
    outlineVariant = DarkBorderHairline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = DarkDangerContainer,
    onErrorContainer = DarkOnDangerContainer
)

object VanRakshakThemeExtras {
    val colors: VanRakshakSemanticColors
        @Composable get() = LocalVanRakshakColors.current
}

@Composable
fun VanRakshakTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalVanRakshakColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VanRakshakTypography,
            shapes = VanRakshakShapes,
            content = content
        )
    }
}
