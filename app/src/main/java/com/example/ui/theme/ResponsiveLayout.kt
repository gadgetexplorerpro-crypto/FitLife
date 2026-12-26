package com.example.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Window breakpoint categories matching all target mobile, foldable, and tablet screens:
 * - SMALL_PHONE:   320..359dp (320x568, narrow split-screen)
 * - COMPACT_PHONE: 360..479dp (360x640, 375x667, 390x844, 393x851, 412x915, 430x932)
 * - MEDIUM:        480..767dp (480x1000, small foldables, landscape phones)
 * - EXPANDED:      768dp+     (600/768/820 tablets & unfolded foldables -> NavigationRail + 2-pane / 720dp centered max-width)
 */
enum class FitLifeBreakpoint {
    SMALL_PHONE,
    COMPACT_PHONE,
    MEDIUM,
    EXPANDED
}

@Immutable
data class FitLifeResponsiveMetrics(
    val widthDp: Dp = 390.dp,
    val heightDp: Dp = 844.dp,
    val fontScale: Float = 1f,
    val breakpoint: FitLifeBreakpoint = FitLifeBreakpoint.COMPACT_PHONE,
    val isLandscape: Boolean = false,
    val isLandscapePhone: Boolean = false,
    val isSmallPhone: Boolean = false,
    val isHighFontScale: Boolean = false,
    val useNavigationRail: Boolean = false,
    val useTwoColumnGrid: Boolean = false,
    val useTwoPaneLayout: Boolean = false,
    val screenPadding: Dp = 18.dp,
    val cardPadding: Dp = 18.dp,
    val sectionGap: Dp = 14.dp,
    val cardRadius: Dp = 22.dp,
    val heroMinHeight: Dp = 200.dp,
    val ringSize: Dp = 132.dp,
    val streakCircleSize: Dp = 34.dp,
    val bottomContentPadding: Dp = 112.dp,
    val contentMaxWidth: Dp = 720.dp,
    val modalMaxHeight: Dp = 680.dp
)

val LocalFitLifeResponsive = staticCompositionLocalOf { FitLifeResponsiveMetrics() }

/**
 * Fluid clamp helper (Compose equivalent of CSS clamp(min, preferredFraction * width, max)).
 */
fun clampDp(min: Dp, preferred: Dp, max: Dp): Dp =
    preferred.coerceIn(min, max)

fun clampFloat(min: Float, preferred: Float, max: Float): Float =
    preferred.coerceIn(min, max)

/**
 * Computes responsive layout tokens from the real container bounds (`BoxWithConstraints`),
 * ensuring multi-window, foldables, rotation, font scale (100%–150%), and Device Preview
 * all adapt seamlessly without hardcoded screen dimensions.
 */
fun computeResponsiveMetrics(
    maxWidth: Dp,
    maxHeight: Dp,
    fontScale: Float
): FitLifeResponsiveMetrics {
    val w = maxWidth.value.coerceAtLeast(280f)
    val h = maxHeight.value.coerceAtLeast(320f)
    val isLandscape = w > h
    val isLandscapePhone = isLandscape && h < 540f

    val breakpoint = when {
        w >= 768f -> FitLifeBreakpoint.EXPANDED
        w >= 480f -> FitLifeBreakpoint.MEDIUM
        w < 360f -> FitLifeBreakpoint.SMALL_PHONE
        else -> FitLifeBreakpoint.COMPACT_PHONE
    }

    val isSmallPhone = breakpoint == FitLifeBreakpoint.SMALL_PHONE
    val isHighFontScale = fontScale >= 1.25f

    // Use side NavigationRail on tablets/foldables (>= 768dp) or wide landscape (>= 600dp wide & landscape)
    val useNavigationRail = w >= 768f || (isLandscape && w >= 600f)
    val useTwoColumnGrid = w >= 480f && !isHighFontScale
    val useTwoPaneLayout = w >= 768f

    // Generous calm spacing: 16dp..24dp screen padding, 16-20dp gaps between cards
    val screenPadding = clampDp(16.dp, (w * 0.052f).dp, 24.dp)
    val cardPadding = when {
        isSmallPhone || isLandscapePhone -> 16.dp
        w >= 600f -> 24.dp
        else -> clampDp(18.dp, (w * 0.050f).dp, 22.dp)
    }
    val sectionGap = if (isLandscapePhone || isSmallPhone) 16.dp else 18.dp
    val heroMinHeight = when {
        isLandscapePhone -> 152.dp
        isSmallPhone -> 182.dp
        else -> 204.dp
    }
    val ringSize = when {
        isSmallPhone -> 108.dp
        isLandscapePhone -> 114.dp
        w >= 480f -> 144.dp
        else -> clampDp(122.dp, (w * 0.34f).dp, 140.dp)
    }
    val streakCircleSize = when {
        isSmallPhone -> 28.dp
        w >= 480f -> 38.dp
        else -> 34.dp
    }
    val bottomContentPadding = if (useNavigationRail) 32.dp else 108.dp
    val modalMaxHeight = (h * 0.90f).coerceAtLeast(300.dp.value).dp

    return FitLifeResponsiveMetrics(
        widthDp = maxWidth,
        heightDp = maxHeight,
        fontScale = fontScale,
        breakpoint = breakpoint,
        isLandscape = isLandscape,
        isLandscapePhone = isLandscapePhone,
        isSmallPhone = isSmallPhone,
        isHighFontScale = isHighFontScale,
        useNavigationRail = useNavigationRail,
        useTwoColumnGrid = useTwoColumnGrid,
        useTwoPaneLayout = useTwoPaneLayout,
        screenPadding = screenPadding,
        cardPadding = cardPadding,
        sectionGap = sectionGap,
        cardRadius = if (isSmallPhone) 20.dp else 22.dp,
        heroMinHeight = heroMinHeight,
        ringSize = ringSize,
        streakCircleSize = streakCircleSize,
        bottomContentPadding = bottomContentPadding,
        contentMaxWidth = 720.dp,
        modalMaxHeight = modalMaxHeight
    )
}

/**
 * Provides container-measured [LocalFitLifeResponsive] metrics to its subtree.
 */
@Composable
fun FitLifeResponsiveContainer(
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable BoxWithConstraintsScope.(FitLifeResponsiveMetrics) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier) {
        val metrics = remember(maxWidth, maxHeight, fontScale) {
            computeResponsiveMetrics(maxWidth, maxHeight, fontScale)
        }
        CompositionLocalProvider(LocalFitLifeResponsive provides metrics) {
            content(metrics)
        }
    }
}

/**
 * Centers content cleanly up to 720dp max-width on tablets/foldables while staying
 * full-width on compact and medium phones.
 */
@Composable
fun ResponsiveCenteredPane(
    modifier: Modifier = Modifier,
    maxWidth: Dp = LocalFitLifeResponsive.current.contentMaxWidth,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}

/**
 * Fluid typography scaled like CSS clamp() based on viewport width — never below 12sp!
 * - Hero numbers: clamp(26sp, 7.6vw, 40sp)
 * - Section titles: clamp(18sp, 4.8vw, 22sp)
 * - Body: clamp(14sp, 3.8vw, 16sp)
 * - Captions: 12sp minimum (never shrinks below 12sp)
 */
@Composable
fun rememberFluidTypography(metrics: FitLifeResponsiveMetrics): Typography {
    return remember(metrics.widthDp, metrics.isLandscapePhone) {
        val w = metrics.widthDp.value
        val displayLg = clampFloat(28f, w * 0.082f, 40f).sp
        val displayMd = clampFloat(26f, w * 0.075f, 36f).sp
        val displaySm = clampFloat(24f, w * 0.068f, 32f).sp
        val headlineLg = clampFloat(22f, w * 0.062f, 28f).sp
        val headlineMd = clampFloat(18f, w * 0.050f, 22f).sp
        val titleLg = clampFloat(18f, w * 0.048f, 22f).sp
        val titleMd = clampFloat(14.5f, w * 0.039f, 16.5f).sp
        val bodyLg = clampFloat(14.5f, w * 0.039f, 16f).sp
        val bodyMd = clampFloat(14f, w * 0.037f, 15.5f).sp
        val caption = 12f.sp // Never below 12sp

        Typography(
            displayLarge = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = displayLg,
                lineHeight = (displayLg.value * 1.15f).sp,
                letterSpacing = (-0.6).sp
            ),
            displayMedium = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = displayMd,
                lineHeight = (displayMd.value * 1.16f).sp,
                letterSpacing = (-0.5).sp
            ),
            displaySmall = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = displaySm,
                lineHeight = (displaySm.value * 1.18f).sp,
                letterSpacing = (-0.4).sp
            ),
            headlineLarge = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = headlineLg,
                lineHeight = (headlineLg.value * 1.2f).sp,
                letterSpacing = (-0.35).sp
            ),
            headlineMedium = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = headlineMd,
                lineHeight = (headlineMd.value * 1.25f).sp,
                letterSpacing = (-0.25).sp
            ),
            headlineSmall = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = headlineMd,
                lineHeight = (headlineMd.value * 1.25f).sp,
                letterSpacing = (-0.2).sp
            ),
            titleLarge = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = titleLg,
                lineHeight = (titleLg.value * 1.26f).sp,
                letterSpacing = (-0.15).sp
            ),
            titleMedium = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = titleMd,
                lineHeight = (titleMd.value * 1.35f).sp
            ),
            titleSmall = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = titleMd,
                lineHeight = (titleMd.value * 1.32f).sp
            ),
            bodyLarge = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = bodyLg,
                lineHeight = (bodyLg.value * 1.42f).sp
            ),
            bodyMedium = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = bodyMd,
                lineHeight = (bodyMd.value * 1.42f).sp
            ),
            bodySmall = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = caption,
                lineHeight = 17.sp
            ),
            labelLarge = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = bodyMd,
                lineHeight = (bodyMd.value * 1.32f).sp
            ),
            labelMedium = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = caption,
                lineHeight = 16.sp
            ),
            labelSmall = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = caption,
                lineHeight = 16.sp
            )
        )
    }
}
