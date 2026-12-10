package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class SmartSemanticColors(
    val safe: Color,
    val safeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color
)

val LocalSmartColors = staticCompositionLocalOf {
    SmartSemanticColors(
        safe = StatusGreen,
        safeContainer = StatusGreenContainerLight,
        warning = StatusOrange,
        warningContainer = StatusOrangeContainerLight,
        danger = StatusRed,
        dangerContainer = StatusRedContainerLight,
        heroStart = NavyDeep,
        heroMid = NavyMid,
        heroEnd = RoyalPurple,
        onHero = PureWhite,
        onHeroMuted = Color(0xFFD6DCFA)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = SoftLavender,
    onPrimaryContainer = NavyDeep,
    secondary = RoyalPurple,
    onSecondary = PureWhite,
    secondaryContainer = SoftLavender,
    onSecondaryContainer = PurpleDeep,
    tertiary = ElectricViolet,
    onTertiary = PureWhite,
    background = SnowBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFEEF1FA),
    onSurfaceVariant = InkSecondary,
    outline = SlateBorderLight,
    outlineVariant = Color(0xFFE9ECF6),
    error = StatusRed,
    onError = PureWhite,
    errorContainer = StatusRedContainerLight,
    onErrorContainer = StatusRed
)

private val DarkColorScheme = darkColorScheme(
    primary = LavenderLight,
    onPrimary = NavyDeep,
    primaryContainer = PurpleDeep,
    onPrimaryContainer = PureWhite,
    secondary = ElectricViolet,
    onSecondary = PureWhite,
    secondaryContainer = NavyCardDark,
    onSecondaryContainer = LavenderLight,
    tertiary = RoyalPurple,
    onTertiary = PureWhite,
    background = NavyMidnight,
    onBackground = TextLightPrimary,
    surface = NavySurfaceDark,
    onSurface = TextLightPrimary,
    surfaceVariant = NavyCardDark,
    onSurfaceVariant = TextLightSecondary,
    outline = SlateBorderDark,
    outlineVariant = Color(0xFF212B4D),
    error = Color(0xFFF87171),
    onError = NavyMidnight,
    errorContainer = StatusRedContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val SmartShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartStudentTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (isDark) {
        SmartSemanticColors(
            safe = Color(0xFF4ADE80),
            safeContainer = StatusGreenContainerDark,
            warning = Color(0xFFFB923C),
            warningContainer = StatusOrangeContainerDark,
            danger = Color(0xFFF87171),
            dangerContainer = StatusRedContainerDark,
            heroStart = Color(0xFF0E1838),
            heroMid = Color(0xFF1D245A),
            heroEnd = Color(0xFF4A2CB8),
            onHero = PureWhite,
            onHeroMuted = Color(0xFFCBD5F5)
        )
    } else {
        SmartSemanticColors(
            safe = StatusGreen,
            safeContainer = StatusGreenContainerLight,
            warning = StatusOrange,
            warningContainer = StatusOrangeContainerLight,
            danger = StatusRed,
            dangerContainer = StatusRedContainerLight,
            heroStart = NavyDeep,
            heroMid = NavyMid,
            heroEnd = RoyalPurple,
            onHero = PureWhite,
            onHeroMuted = Color(0xFFDCE2FF)
        )
    }

    CompositionLocalProvider(LocalSmartColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SmartShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    SmartStudentTheme(
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content
    )
}
