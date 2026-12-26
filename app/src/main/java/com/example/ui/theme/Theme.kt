package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Extended FitLife semantic color tokens matched to the FitLife emerald runner logo.
 */
@Immutable
data class FitLifeExtendedColors(
    val isDark: Boolean,
    val surfaceRaised: Color,
    val surfaceGlass: Color,
    val border: Color,
    val borderHighlight: Color,
    val textDisabled: Color,
    val accent: Color,
    val accentBright: Color,
    val accentForText: Color,
    val onAccent: Color,
    val accentGlow: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val chartSecondary: Color
)

val LocalFitLifeColors = staticCompositionLocalOf {
    FitLifeExtendedColors(
        isDark = true,
        surfaceRaised = FitSurfaceRaisedDark,
        surfaceGlass = FitSurfaceGlassDark,
        border = FitBorderDark,
        borderHighlight = FitBorderHighlightDark,
        textDisabled = FitTextDisabledDark,
        accent = FitBrandGreen,
        accentBright = FitBrandGreenBright,
        accentForText = FitBrandGreen,
        onAccent = FitTextOnBrandDark,
        accentGlow = FitBrandGreen.copy(alpha = 0.14f),
        success = FitSuccess,
        warning = FitWarning,
        error = FitError,
        chartSecondary = FitChartSecondary
    )
}

private val DarkExtendedColors = FitLifeExtendedColors(
    isDark = true,
    surfaceRaised = FitSurfaceRaisedDark,
    surfaceGlass = FitSurfaceGlassDark,
    border = FitBorderDark,
    borderHighlight = FitBorderHighlightDark,
    textDisabled = FitTextDisabledDark,
    accent = FitBrandGreen,
    accentBright = FitBrandGreenBright,
    accentForText = FitBrandGreen,
    onAccent = FitTextOnBrandDark,
    accentGlow = FitBrandGreen.copy(alpha = 0.14f),
    success = FitSuccess,
    warning = FitWarning,
    error = FitError,
    chartSecondary = FitChartSecondary
)

private val LightExtendedColors = FitLifeExtendedColors(
    isDark = false,
    surfaceRaised = FitSurfaceRaisedLight,
    surfaceGlass = FitSurfaceGlassLight,
    border = FitBorderLight,
    borderHighlight = FitBorderHighlightLight,
    textDisabled = FitTextDisabledLight,
    accent = FitBrandGreenLight,
    accentBright = FitBrandGreenLightBright,
    accentForText = FitBrandGreenLight,
    onAccent = FitTextOnBrandLight,
    accentGlow = FitBrandGreenLight.copy(alpha = 0.10f),
    success = FitBrandGreenLight,
    warning = Color(0xFFB86E00),
    error = Color(0xFFD93647),
    chartSecondary = Color(0xFF4464D9)
)

private val DarkColorScheme = darkColorScheme(
    primary = FitBrandGreen,
    onPrimary = FitTextOnBrandDark,
    primaryContainer = FitSurfaceRaisedDark,
    onPrimaryContainer = FitBrandGreen,
    secondary = FitTextSecondaryDark,
    onSecondary = FitBgDark,
    secondaryContainer = FitSurfaceRaisedDark,
    onSecondaryContainer = FitTextPrimaryDark,
    tertiary = FitChartSecondary,
    onTertiary = FitBgDark,
    tertiaryContainer = FitSurfaceRaisedDark,
    onTertiaryContainer = FitTextPrimaryDark,
    error = FitError,
    onError = FitBgDark,
    errorContainer = FitSurfaceRaisedDark,
    onErrorContainer = FitError,
    background = FitBgDark,
    onBackground = FitTextPrimaryDark,
    surface = FitSurfaceDark,
    onSurface = FitTextPrimaryDark,
    surfaceVariant = FitSurfaceRaisedDark,
    onSurfaceVariant = FitTextSecondaryDark,
    outline = FitTextDisabledDark,
    outlineVariant = FitBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = FitBrandGreenLight,
    onPrimary = FitTextOnBrandLight,
    primaryContainer = ElectricLimeContainerLight,
    onPrimaryContainer = FitBrandGreenLight,
    secondary = FitTextSecondaryLight,
    onSecondary = FitSurfaceLight,
    secondaryContainer = FitSurfaceRaisedLight,
    onSecondaryContainer = FitTextPrimaryLight,
    tertiary = Color(0xFF4464D9),
    onTertiary = FitSurfaceLight,
    tertiaryContainer = FitSurfaceRaisedLight,
    onTertiaryContainer = FitTextPrimaryLight,
    error = Color(0xFFD93647),
    onError = FitSurfaceLight,
    errorContainer = FitSurfaceRaisedLight,
    onErrorContainer = Color(0xFFD93647),
    background = FitBgLight,
    onBackground = FitTextPrimaryLight,
    surface = FitSurfaceLight,
    onSurface = FitTextPrimaryLight,
    surfaceVariant = FitSurfaceRaisedLight,
    onSurfaceVariant = FitTextSecondaryLight,
    outline = FitTextDisabledLight,
    outlineVariant = FitBorderLight
)

val FitLifeShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object FitLifeTheme {
    val colors: FitLifeExtendedColors
        @Composable get() = LocalFitLifeColors.current
}

/**
 * Calm atmospheric radial sheen (Whoop/Oura obsidian depth + whisper-soft emerald glow)
 * applied behind app screens without sacrificing WCAG contrast.
 */
fun Modifier.fitLifeAtmosphereBackground(): Modifier = composed {
    val bgColor = MaterialTheme.colorScheme.background
    val accent = FitLifeTheme.colors.accent
    val chartAccent = FitLifeTheme.colors.chartSecondary
    val isDark = FitLifeTheme.colors.isDark
    val topGlowAlpha = if (isDark) 0.11f else 0.06f
    val secondaryGlowAlpha = if (isDark) 0.06f else 0.03f

    this
        .background(bgColor)
        .drawBehind {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = topGlowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                    radius = size.maxDimension * 0.62f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        chartAccent.copy(alpha = secondaryGlowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.72f),
                    radius = size.maxDimension * 0.55f
                )
            )
        }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val responsive = LocalFitLifeResponsive.current
    val fluidTypography = rememberFluidTypography(responsive)

    CompositionLocalProvider(LocalFitLifeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = fluidTypography,
            shapes = FitLifeShapes,
            content = content
        )
    }
}
