package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================
// FitLife Brand Color System — Matched to FitLife Emerald Runner + ECG Logo
// Strict single-source tokens: Calm neutral dark/light + FitLife Logo Green accent.
// =============================================================================

// --- Dark Theme Neutrals (Luxury Obsidian Graphite) ---
val FitBgDark = Color(0xFF080A0F)            // Deep obsidian canvas
val FitSurfaceDark = Color(0xFF12151C)       // Surface (cards): #12151C
val FitSurfaceRaisedDark = Color(0xFF1A1E28) // Surface raised (modals, selected): #1A1E28
val FitBorderDark = Color(0x16FFFFFF)        // Crisp 8.5% neutral border
val FitBorderHighlightDark = Color(0x2BFFFFFF) // Top-edge specular hairline (17%)
val FitSurfaceGlassDark = Color(0xD912151C)  // Frosted dock & overlay glass (85%)
val FitTextPrimaryDark = Color(0xFFF5F7FA)   // Text primary: crisp alabaster
val FitTextSecondaryDark = Color(0xFF9AA1B0) // Text secondary: cool slate
val FitTextDisabledDark = Color(0xFF5A6171)  // Text disabled

// --- Light Theme Neutrals (WCAG AA compliant editorial daylight) ---
val FitBgLight = Color(0xFFF4F6F9)            // Cool mineral paper canvas
val FitSurfaceLight = Color(0xFFFFFFFF)       // Surface (cards): #FFFFFF
val FitSurfaceRaisedLight = Color(0xFFEAEFF5) // Surface raised (modals, selected)
val FitBorderLight = Color(0x140A0B0F)        // Subtle 8% dark border on light
val FitBorderHighlightLight = Color(0xCCFFFFFF) // Soft top highlight on light
val FitSurfaceGlassLight = Color(0xEBFFFFFF)  // Frosted dock on light
val FitTextPrimaryLight = Color(0xFF0A0D14)   // Text primary
val FitTextSecondaryLight = Color(0xFF535B6B) // Text secondary (WCAG AA > 5.8:1)
val FitTextDisabledLight = Color(0xFF8C93A3)  // Text disabled

// --- ONE Brand Accent Color (Matched to FitLife App Logo Green) ---
val FitBrandGreen = Color(0xFF12C955)        // Vibrant FitLife logo emerald green (dark surfaces, primary CTAs, rings)
val FitBrandGreenBright = Color(0xFF1BE062)  // Top specular highlight stop for emerald CTAs
val FitBrandGreenDeep = Color(0xFF0CA845)    // Bottom gradient stop for emerald CTAs
val FitBrandGreenLight = Color(0xFF009B3B)   // Deep crisp FitLife logo green (WCAG AA on white/light surfaces)
val FitBrandGreenLightBright = Color(0xFF00B345)
val FitTextOnBrandDark = Color(0xFF04140A)   // High-contrast ink on bright green (#04140A on #12C955 = 9.4:1)
val FitTextOnBrandLight = Color(0xFFFFFFFF)  // Crisp white text on deep logo green

// Unified accent aliases so every existing screen inherits the FitLife logo green automatically
val FitAccentLime = FitBrandGreen
val FitAccentLimeLight = FitBrandGreenLight
val FitTextOnAccent = FitTextOnBrandDark

// --- Status Colors (use ONLY for status indicators) ---
val FitSuccess = Color(0xFF12C955)           // Success aligned with brand green
val FitWarning = Color(0xFFFFB84D)           // Warning: #FFB84D
val FitError = Color(0xFFFF5C6C)             // Error: #FF5C6C

// --- Optional Secondary Chart Color (use ONLY inside charts) ---
val FitChartSecondary = Color(0xFF6C8CFF)    // Chart secondary: #6C8CFF

// =============================================================================
// Semantic Aliases (zero legacy rainbow or hardcoded hues anywhere in the app)
// =============================================================================
val ElectricLime = FitBrandGreen
val ElectricLimeDark = FitBrandGreenLight
val ElectricLimeOnPrimary = FitTextOnBrandDark
val ElectricLimeContainerDark = Color(0x2112C955)  // 13% subtle logo-green glow
val ElectricLimeOnContainerDark = FitBrandGreen
val ElectricLimeContainerLight = Color(0x1F009B3B) // 12% soft logo-green tint
val ElectricLimeOnContainerLight = FitBrandGreenLight

val ElectricCyan = FitChartSecondary
val ElectricViolet = FitChartSecondary

val MintPrimary = FitBrandGreen
val MintPrimaryDarkText = FitTextOnBrandDark
val MintPrimaryContainerDark = ElectricLimeContainerDark
val MintOnPrimaryContainerDark = FitBrandGreen
val MintPrimaryLight = FitBrandGreenLight
val MintPrimaryContainerLight = ElectricLimeContainerLight
val MintOnPrimaryContainerLight = FitBrandGreenLight

val DarkBackground = FitBgDark
val DeepObsidian = FitBgDark
val DarkSurface = FitSurfaceDark
val DarkSurfaceVariant = FitSurfaceRaisedDark
val DarkSurfaceElevated = FitSurfaceRaisedDark
val DarkCardBorder = FitBorderDark
val DarkTextMain = FitTextPrimaryDark
val DarkTextPrimary = FitTextPrimaryDark
val DarkTextSecondary = FitTextSecondaryDark
val ObsidianCard = FitSurfaceDark

val LightBackground = FitBgLight
val LightSurface = FitSurfaceLight
val LightSurfaceVariant = FitSurfaceRaisedLight
val LightCardBorder = FitBorderLight
val LightTextMain = FitTextPrimaryLight
val LightTextSecondary = FitTextSecondaryLight

// Chart & Data Tokens (strictly Brand Green + ChartSecondary + Neutral Secondary)
val ProteinColor = FitChartSecondary
val CarbsColor = FitBrandGreen
val FatColor = FitTextSecondaryDark
val WaterColor = FitChartSecondary
val StepsColor = FitBrandGreen
val DangerRed = FitError
val FastingColor = FitChartSecondary
val SleepColor = FitChartSecondary

// Legacy compatibility mappings (all unified to FitLife Logo Green palette)
val EmeraldPrimary = FitBrandGreen
val EmeraldOnPrimary = FitTextOnBrandDark
val EmeraldPrimaryContainer = ElectricLimeContainerLight
val EmeraldOnPrimaryContainer = FitBrandGreenLight

val LimeSecondary = FitBrandGreen
val LimeOnSecondary = FitTextOnBrandDark
val LimeSecondaryContainer = FitSurfaceRaisedDark
val LimeOnSecondaryContainer = FitTextPrimaryDark

val CoralTertiary = FitChartSecondary
val CoralOnTertiary = FitTextOnBrandDark
val CoralTertiaryContainer = FitSurfaceRaisedDark
val CoralOnTertiaryContainer = FitTextPrimaryDark
val SkySecondary = FitChartSecondary

val EmeraldDarkPrimary = FitBrandGreen
val EmeraldDarkOnPrimary = FitTextOnBrandDark
val EmeraldDarkPrimaryContainer = ElectricLimeContainerDark
val EmeraldDarkOnPrimaryContainer = FitBrandGreen

val LimeDarkSecondary = FitBrandGreen
val LimeDarkOnSecondary = FitTextOnBrandDark
val LimeDarkSecondaryContainer = FitSurfaceRaisedDark
val LimeDarkOnSecondaryContainer = FitTextPrimaryDark

val CoralDarkTertiary = FitChartSecondary
val CoralDarkOnTertiary = FitTextOnBrandDark
val CoralDarkTertiaryContainer = FitSurfaceRaisedDark
val CoralDarkOnTertiaryContainer = FitTextPrimaryDark

// Status & Brand Tokens
val GoogleBlue = FitChartSecondary
val GoogleGreen = FitBrandGreen
val GoogleYellow = FitWarning
val GoogleRed = FitError
