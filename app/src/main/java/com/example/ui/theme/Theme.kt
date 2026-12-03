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
import com.example.data.local.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueContainer,
    onPrimaryContainer = OnBrandBlueContainer,
    secondary = BrandGreen,
    onSecondary = Color.White,
    secondaryContainer = BrandGreenContainer,
    onSecondaryContainer = OnBrandGreenContainer,
    tertiary = BrandOrange,
    onTertiary = Color.White,
    tertiaryContainer = BrandOrangeContainer,
    onTertiaryContainer = OnBrandOrangeContainer,
    error = BrandSoftRed,
    onError = Color.White,
    errorContainer = BrandSoftRedContainer,
    onErrorContainer = OnBrandSoftRedContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBluePrimary,
    onPrimary = Color(0xFF062359),
    primaryContainer = DarkBlueContainer,
    onPrimaryContainer = Color(0xFFDCE9FF),
    secondary = DarkGreenSecondary,
    onSecondary = Color(0xFF003820),
    secondaryContainer = DarkGreenContainer,
    onSecondaryContainer = Color(0xFFD5F5E6),
    tertiary = DarkOrangeTertiary,
    onTertiary = Color(0xFF472100),
    tertiaryContainer = DarkOrangeContainer,
    onTertiaryContainer = Color(0xFFFFE7D1),
    error = DarkRedError,
    onError = Color(0xFF590D0D),
    errorContainer = DarkRedContainer,
    onErrorContainer = Color(0xFFFFE2E2),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LeMultiplicateurTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
