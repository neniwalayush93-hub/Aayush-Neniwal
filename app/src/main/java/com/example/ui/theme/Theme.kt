package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class StoreExtendedColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val accentCyan: Color,
    val accentViolet: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val starGold: Color,
    val isDark: Boolean
)

val LocalStoreColors = staticCompositionLocalOf {
    StoreExtendedColors(
        glassSurface = NavyCard.copy(alpha = 0.78f),
        glassBorder = NavyBorder,
        accentCyan = ElectricCyan,
        accentViolet = VibrantViolet,
        success = EmeraldSuccess,
        warning = AmberWarning,
        danger = RoseError,
        starGold = StarGold,
        isDark = true
    )
}

private val StoreDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = NavyVoid,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = ElectricCyan,
    secondary = VibrantViolet,
    onSecondary = TextPrimaryDark,
    secondaryContainer = VioletContainerDark,
    onSecondaryContainer = VioletSoft,
    tertiary = EmeraldSuccess,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    outline = NavyBorder,
    outlineVariant = NavyBorder.copy(alpha = 0.6f),
    error = RoseError,
    onError = NavyVoid
)

private val StoreLightColorScheme = lightColorScheme(
    primary = CyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F4FA),
    onPrimaryContainer = Color(0xFF003642),
    secondary = VioletDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE2FF),
    onSecondaryContainer = Color(0xFF2A1B5E),
    tertiary = Color(0xFF00894B),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightCard,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.7f),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

@Composable
fun AayushAppStoreTheme(
    darkTheme: Boolean = true,
    isHindi: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StoreDarkColorScheme else StoreLightColorScheme
    val extendedColors = if (darkTheme) {
        StoreExtendedColors(
            glassSurface = NavyCard.copy(alpha = 0.82f),
            glassBorder = NavyBorder,
            accentCyan = ElectricCyan,
            accentViolet = VibrantViolet,
            success = EmeraldSuccess,
            warning = AmberWarning,
            danger = RoseError,
            starGold = StarGold,
            isDark = true
        )
    } else {
        StoreExtendedColors(
            glassSurface = LightSurface.copy(alpha = 0.94f),
            glassBorder = LightBorder,
            accentCyan = CyanDark,
            accentViolet = VioletDark,
            success = Color(0xFF00894B),
            warning = Color(0xFFE68A00),
            danger = Color(0xFFD32F2F),
            starGold = Color(0xFFF59E0B),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalStoreColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildStoreTypography(isHindi = isHindi),
            content = content
        )
    }
}
