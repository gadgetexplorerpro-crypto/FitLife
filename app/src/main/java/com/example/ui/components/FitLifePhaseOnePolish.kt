package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// =============================================================================
// Phase 1: Premium Design Polish Components
// - Bounce micro-interactions + haptics
// - Shimmer skeleton loaders
// - Custom Canvas vector empty states
// - Swipeable cinematic hero workout carousel
// - Celebration modal (confetti burst + springing badge for PR / Streak / Completion)
// - Animated ECG + Runner splash screen
// =============================================================================

/**
 * Press-scale micro-interaction (0.97f spring) + optional tactile haptic feedback.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    withHaptic: Boolean = true,
    scaleDown: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounce_click_scale"
    )
    this
        .scale(scale)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null
        ) {
            if (withHaptic) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * Diagonal shimmering placeholder block using FitLife surface tokens.
 */
@Composable
fun FitLifeShimmerBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    val base = FitLifeTheme.colors.surfaceRaised
    val highlight = MaterialTheme.colorScheme.onSurface.copy(
        alpha = if (FitLifeTheme.colors.isDark) 0.11f else 0.08f
    )
    val transition = rememberInfiniteTransition(label = "fitlife_shimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = -350f,
        targetValue = 1150f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    val brush = Brush.linearGradient(
        colors = listOf(base, base.copy(alpha = 0.65f), highlight, base),
        start = Offset(shimmerOffset - 260f, 0f),
        end = Offset(shimmerOffset + 260f, 220f)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

/**
 * Skeleton placeholder list mimicking Exercise / Workout cards while data loads lazily.
 */
@Composable
fun ExerciseListSkeletonPlaceholder(
    count: Int = 4,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FitLifeShimmerBox(
                        modifier = Modifier.size(72.dp),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitLifeShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(16.dp)
                        )
                        FitLifeShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .height(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FitLifeShimmerBox(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(18.dp),
                                shape = RoundedCornerShape(50)
                            )
                            FitLifeShimmerBox(
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(18.dp),
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                    FitLifeShimmerBox(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }
    }
}

enum class FitLifeEmptyIllustration {
    WORKOUT,
    FOOD,
    SEARCH,
    HISTORY,
    PROGRESS
}

/**
 * Friendly, calm empty state card with custom geometric emerald/neutral vector artwork.
 */
@Composable
fun FitLifeEmptyStateCard(
    illustrationType: FitLifeEmptyIllustration,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val accent = FitLifeTheme.colors.accent
    val secondary = FitLifeTheme.colors.chartSecondary
    val surfaceRaised = FitLifeTheme.colors.surfaceRaised

    FitLifeCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(88.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w / 2f, h / 2f)

                    // Soft concentric halo
                    drawCircle(
                        color = accent.copy(alpha = 0.08f),
                        radius = w * 0.48f,
                        center = center
                    )
                    drawCircle(
                        color = surfaceRaised,
                        radius = w * 0.35f,
                        center = center
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.45f),
                        startAngle = -55f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.72f, h * 0.72f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    when (illustrationType) {
                        FitLifeEmptyIllustration.SEARCH -> {
                            // Lens circle + handle
                            drawCircle(
                                color = accent,
                                radius = w * 0.14f,
                                center = Offset(w * 0.45f, h * 0.45f),
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                            drawLine(
                                color = accent,
                                start = Offset(w * 0.55f, h * 0.55f),
                                end = Offset(w * 0.68f, h * 0.68f),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        FitLifeEmptyIllustration.FOOD -> {
                            // Balanced plate + fork accent
                            drawCircle(
                                color = accent,
                                radius = w * 0.17f,
                                center = center,
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawArc(
                                color = secondary,
                                startAngle = 180f,
                                sweepAngle = 140f,
                                useCenter = true,
                                topLeft = Offset(w * 0.38f, h * 0.38f),
                                size = Size(w * 0.24f, h * 0.24f)
                            )
                        }
                        FitLifeEmptyIllustration.WORKOUT, FitLifeEmptyIllustration.HISTORY -> {
                            // Dumbbell geometric glyph
                            drawLine(
                                color = accent,
                                start = Offset(w * 0.31f, h * 0.5f),
                                end = Offset(w * 0.69f, h * 0.5f),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(w * 0.27f, h * 0.36f),
                                size = Size(w * 0.09f, h * 0.28f),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(w * 0.64f, h * 0.36f),
                                size = Size(w * 0.09f, h * 0.28f),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                        }
                        FitLifeEmptyIllustration.PROGRESS -> {
                            // Ascending 3-bar spark + pulse
                            val barXs = listOf(0.32f, 0.46f, 0.60f)
                            val barHs = listOf(0.16f, 0.26f, 0.36f)
                            barXs.forEachIndexed { idx, rx ->
                                val bh = h * barHs[idx]
                                drawRoundRect(
                                    color = if (idx == 2) accent else secondary.copy(alpha = 0.8f),
                                    topLeft = Offset(w * rx, h * 0.66f - bh),
                                    size = Size(w * 0.09f, bh),
                                    cornerRadius = CornerRadius(4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            if (actionLabel != null && onActionClick != null) {
                FitLifeOutlinedButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    borderColor = FitLifeTheme.colors.accent.copy(alpha = 0.55f),
                    contentColor = FitLifeTheme.colors.accentForText
                )
            }
        }
    }
}

/**
 * Data item for the swipeable Cinematic Hero Workout Carousel.
 */
data class CinematicHeroSlide(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val firstExercise: String,
    val imageRes: Int,
    val durationBadge: String,
    val caloriesBadge: String
)

/**
 * Swipeable Cinematic Hero Workout Carousel (Nike Training Club / Apple Fitness quality):
 * - Full-width workout photography with dark vignette scrim
 * - Swipe gesture with subtle parallax scale micro-interaction
 * - Big bold headline + single emerald Start pill CTA + page indicator dots
 */
@Composable
fun CinematicHeroWorkoutPager(
    slides: List<CinematicHeroSlide>,
    onStartWorkout: (CinematicHeroSlide) -> Unit,
    onOpenDetails: (CinematicHeroSlide) -> Unit,
    modifier: Modifier = Modifier
) {
    if (slides.isEmpty()) return
    val responsive = LocalFitLifeResponsive.current
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(responsive.cardRadius)
    val heroHeight = if (responsive.isLandscapePhone) 172.dp else if (responsive.isSmallPhone) 222.dp else 248.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val slide = slides[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
            val cardScale = lerp(0.95f, 1f, 1f - abs(pageOffset))

            val extColors = FitLifeTheme.colors
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = lerp(0.75f, 1f, 1f - abs(pageOffset))
                    }
                    .clip(shape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDetails(slide)
                    },
                shape = shape,
                color = FitSurfaceDark,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            extColors.borderHighlight,
                            FitBrandGreen.copy(alpha = 0.25f)
                        )
                    )
                ),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = heroHeight)
                        .height(IntrinsicSize.Min)
                ) {
                    val heroCtx = LocalContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(heroCtx)
                            .data(slide.imageRes)
                            .size(960, 540)
                            .crossfade(false)
                            .build(),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    // Cinematic dark multi-stop gradient overlay + subtle emerald rim
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        FitBgDark.copy(alpha = 0.16f),
                                        FitBgDark.copy(alpha = 0.56f),
                                        FitBgDark.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(responsive.cardPadding),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top metadata row: Badge pill + duration/kcal chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = FitBgDark.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, FitBrandGreen.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(FitBrandGreen)
                                    )
                                    Text(
                                        text = slide.badge.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FitBrandGreenBright,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HeroStatChip(slide.durationBadge)
                                HeroStatChip(slide.caloriesBadge)
                            }
                        }

                        // Bottom big bold title + single bold Start CTA
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = slide.title,
                                    style = if (responsive.isSmallPhone) {
                                        MaterialTheme.typography.titleLarge
                                    } else {
                                        MaterialTheme.typography.headlineSmall
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FitTextPrimaryDark,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FitTextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FitLifePrimaryButton(
                                text = "Start Workout",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onStartWorkout(slide) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (page == 0) "home_start_workout_hero_btn" else "hero_start_btn_${slide.id}")
                            )
                        }
                    }
                }
            }
        }

        if (slides.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 24.dp else 7.dp,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "hero_dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (selected) FitLifeTheme.colors.accent
                                else FitLifeTheme.colors.textDisabled.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = FitBgDark.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, FitBorderHighlightDark)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FitTextPrimaryDark,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

enum class CelebrationType {
    WORKOUT_COMPLETE,
    STREAK_MILESTONE,
    PERSONAL_RECORD,
    BADGE_UNLOCKED
}

private data class ConfettiParticle(
    val xFraction: Float,
    val speedFactor: Float,
    val swayAmplitude: Float,
    val phaseOffset: Float,
    val sizeDp: Float,
    val colorIndex: Int,
    val rotationSpeed: Float
)

/**
 * Full-overlay Confetti + Springing Badge Celebration Modal
 * triggered on Workout Completion, Streak Milestones, and Personal Records.
 */
@Composable
fun FitLifeCelebrationModal(
    type: CelebrationType,
    title: String,
    subtitle: String,
    highlightMetric: String,
    highlightLabel: String,
    onDismiss: () -> Unit,
    onPrimaryAction: (() -> Unit)? = null,
    primaryActionLabel: String = "Keep Going"
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // Badge spring entrance
    var badgeAppeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        badgeAppeared = true
    }
    val badgeScale by animateFloatAsState(
        targetValue = if (badgeAppeared) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "celebration_badge_scale"
    )

    // Continuous smooth confetti stream
    val infiniteTransition = rememberInfiniteTransition(label = "celebration_confetti")
    val fallProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )

    val particles = remember {
        List(38) { idx ->
            ConfettiParticle(
                xFraction = ((idx * 29 + 7) % 100) / 100f,
                speedFactor = 0.65f + (idx % 5) * 0.14f,
                swayAmplitude = 14f + (idx % 4) * 8f,
                phaseOffset = (idx % 10) / 10f,
                sizeDp = 5f + (idx % 3) * 2.5f,
                colorIndex = idx % 4,
                rotationSpeed = if (idx % 2 == 0) 360f else -360f
            )
        }
    }

    val badgeIcon = when (type) {
        CelebrationType.WORKOUT_COMPLETE -> Icons.Rounded.FitnessCenter
        CelebrationType.STREAK_MILESTONE -> Icons.Rounded.LocalFireDepartment
        CelebrationType.PERSONAL_RECORD -> Icons.Rounded.EmojiEvents
        CelebrationType.BADGE_UNLOCKED -> Icons.Rounded.Verified
    }
    val badgeEyebrow = when (type) {
        CelebrationType.WORKOUT_COMPLETE -> "SESSION COMPLETE"
        CelebrationType.STREAK_MILESTONE -> "STREAK MILESTONE"
        CelebrationType.PERSONAL_RECORD -> "NEW PERSONAL RECORD"
        CelebrationType.BADGE_UNLOCKED -> "BADGE UNLOCKED"
    }

    val confettiPalette = listOf(
        FitBrandGreen,
        FitChartSecondary,
        FitWarning,
        FitTextPrimaryDark
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dlgView = LocalView.current
        SideEffect {
            val window = (dlgView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FitBgDark.copy(alpha = 0.84f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            // Animated Confetti Canvas layer behind card
            Canvas(modifier = Modifier.fillMaxSize()) {
                particles.forEach { p ->
                    val t = (fallProgress * p.speedFactor + p.phaseOffset) % 1f
                    val y = -40f + t * (size.height + 80f)
                    val x = size.width * p.xFraction +
                        sin((t * 4f + p.phaseOffset) * PI * 2).toFloat() * p.swayAmplitude
                    val rot = t * p.rotationSpeed
                    val pSize = p.sizeDp.dp.toPx()
                    val c = confettiPalette[p.colorIndex].copy(alpha = (1f - t * 0.35f).coerceIn(0.2f, 1f))
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        if (p.colorIndex % 2 == 0) {
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(x - pSize / 2f, y - pSize * 0.35f),
                                size = Size(pSize, pSize * 0.7f),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        } else {
                            drawCircle(
                                color = c,
                                radius = pSize * 0.42f,
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, FitBrandGreen.copy(alpha = 0.45f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Animated Spring Emblem
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(badgeScale),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(FitBrandGreen.copy(alpha = 0.14f))
                        )
                        Surface(
                            shape = CircleShape,
                            color = FitBrandGreen,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = badgeEyebrow,
                                    tint = FitTextOnBrandDark,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = FitBrandGreen.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badgeEyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = FitLifeTheme.colors.accentForText,
                            letterSpacing = 0.9.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = highlightMetric,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = FitLifeTheme.colors.accentForText
                            )
                            Text(
                                text = highlightLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FitLifePrimaryButton(
                        text = primaryActionLabel,
                        icon = Icons.Rounded.Check,
                        onClick = {
                            onPrimaryAction?.invoke() ?: onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celebration_dismiss_btn")
                    )
                }
            }
        }
    }
}

/**
 * Custom Animated Splash Screen with logo spring entrance + live ECG pulse wave trace.
 * Non-blocking: starts immediately after first frame commit so SurfaceSyncGroup never times out.
 */
@Composable
fun FitLifeAnimatedSplashScreen(
    logoResId: Int
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        started = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splash_logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "splash_content_alpha"
    )
    val ecgSweep by animateFloatAsState(
        targetValue = if (started) 1f else 0.15f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "splash_ecg_sweep"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FitBgDark
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            FitBrandGreen.copy(alpha = 0.14f * contentAlpha),
                            FitBgDark
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.graphicsLayer { alpha = contentAlpha }
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = FitSurfaceLight,
                    border = BorderStroke(1.5.dp, FitBrandGreen.copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(logoScale)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    val splashCtx = LocalContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(splashCtx)
                            .data(logoResId)
                            .size(256)
                            .crossfade(false)
                            .build(),
                        contentDescription = "FitLife Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "FitLife",
                        color = FitTextPrimaryDark,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    )
                    Text(
                        text = "TRAIN • FUEL • RECOVER",
                        color = FitBrandGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                // Animated ECG heartbeat pulse trace beneath logo
                Canvas(
                    modifier = Modifier
                        .width(176.dp)
                        .height(34.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val mid = h * 0.54f
                    val points = listOf(
                        Offset(0f, mid),
                        Offset(w * 0.24f, mid),
                        Offset(w * 0.31f, mid - h * 0.16f),
                        Offset(w * 0.38f, mid + h * 0.12f),
                        Offset(w * 0.46f, mid - h * 0.42f),
                        Offset(w * 0.54f, mid + h * 0.34f),
                        Offset(w * 0.61f, mid - h * 0.12f),
                        Offset(w * 0.68f, mid),
                        Offset(w, mid)
                    )
                    val path = Path()
                    val maxX = w * ecgSweep
                    points.forEachIndexed { idx, pt ->
                        val clampedX = pt.x.coerceAtMost(maxX)
                        if (idx == 0) {
                            path.moveTo(clampedX, pt.y)
                        } else if (points[idx - 1].x <= maxX) {
                            val prev = points[idx - 1]
                            if (pt.x > maxX && pt.x > prev.x) {
                                val frac = ((maxX - prev.x) / (pt.x - prev.x)).coerceIn(0f, 1f)
                                path.lineTo(maxX, prev.y + (pt.y - prev.y) * frac)
                            } else {
                                path.lineTo(pt.x, pt.y)
                            }
                        }
                    }
                    drawPath(
                        path = path,
                        color = FitBrandGreen,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}
