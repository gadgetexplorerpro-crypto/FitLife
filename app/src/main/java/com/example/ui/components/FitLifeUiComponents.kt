package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import kotlin.math.cos
import kotlin.math.sin

/**
 * English-only label helper (Urdu option removed per specification; keeps existing call-sites clean).
 */
fun tr(isUrdu: Boolean, en: String, ur: String = ""): String = en

/**
 * Clean readable button label that sizes naturally to content without ugly mid-word truncation.
 */
@Composable
fun SingleLineButtonText(
    text: String,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.SemiBold,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        fontWeight = fontWeight,
        style = style
    )
}

/**
 * Luxury Editorial FitLife Card (Apple Fitness / Whoop / Oura aesthetic):
 * - Top-lit specular hairline border gradient + crisp surface layering
 * - Luminous emerald border glow when selected; subtle elevation on raised/light cards.
 */
@Composable
fun FitLifeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    raised: Boolean = false,
    containerColor: Color = if (raised) FitLifeTheme.colors.surfaceRaised else MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(LocalFitLifeResponsive.current.cardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val responsive = LocalFitLifeResponsive.current
    val shape = RoundedCornerShape(responsive.cardRadius)
    val extColors = FitLifeTheme.colors

    val borderBrush = when {
        borderColor != null -> Brush.verticalGradient(listOf(borderColor.copy(alpha = 0.55f), borderColor.copy(alpha = 0.30f)))
        selected -> Brush.verticalGradient(
            listOf(
                extColors.accentBright.copy(alpha = 0.55f),
                extColors.accent.copy(alpha = 0.25f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                extColors.borderHighlight.copy(alpha = if (extColors.isDark) 0.32f else 0.48f),
                extColors.border.copy(alpha = if (extColors.isDark) 0.28f else 0.42f)
            )
        )
    }

    val effectiveElevation = when {
        raised && !extColors.isDark -> 2.dp
        raised -> 3.dp
        !extColors.isDark -> 1.dp
        else -> 0.dp
    }

    val effectiveBorderWidth = if (selected || borderColor != null) borderWidth else 0.5.dp

    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else Modifier
            ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = effectiveElevation,
        border = BorderStroke(effectiveBorderWidth, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (selected && extColors.isDark) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    extColors.accent.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else if (raised && extColors.isDark) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.025f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else Modifier
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Reusable editorial section header: uppercase tracked eyebrow + Outfit headline + optional trailing action.
 */
@Composable
fun FitLifeSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = FitLifeTheme.colors.accentForText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FitLifeTheme.colors.accentForText
                )
            }
        }
    }
}

/**
 * Primary Brand Emerald Pill Button with top-lit luminous sheen, crisp press spring, and tactile haptics.
 */
@Composable
fun FitLifePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = FitLifeTheme.colors.accent,
    contentColor: Color = FitLifeTheme.colors.onAccent
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_scale"
    )

    val responsive = LocalFitLifeResponsive.current
    val extColors = FitLifeTheme.colors
    val isDefaultBrand = containerColor == extColors.accent

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = if (!enabled) extColors.surfaceRaised else containerColor,
        contentColor = if (!enabled) extColors.textDisabled else contentColor,
        shadowElevation = if (enabled && isDefaultBrand) 6.dp else 0.dp,
        border = if (enabled) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDefaultBrand) 0.35f else 0.18f),
                        Color.Transparent
                    )
                )
            )
        } else null,
        modifier = modifier
            .scale(scale)
            .widthIn(min = 64.dp)
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (enabled && isDefaultBrand) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    extColors.accentBright,
                                    extColors.accent
                                )
                            )
                        )
                    } else Modifier
                )
                .padding(
                    horizontal = if (responsive.isSmallPhone) 16.dp else 20.dp,
                    vertical = 14.dp
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            SingleLineButtonText(text = text, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Secondary Pill Outlined Button (48dp+ height, frosted surface tint + specular hairline border).
 */
@Composable
fun FitLifeOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    borderColor: Color = FitLifeTheme.colors.border,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val haptics = LocalHapticFeedback.current
    val responsive = LocalFitLifeResponsive.current
    val extColors = FitLifeTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "outlined_btn_scale"
    )

    OutlinedButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .widthIn(min = 64.dp)
            .heightIn(min = 44.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            width = 1.dp,
            brush = if (borderColor == extColors.border) {
                Brush.verticalGradient(listOf(extColors.borderHighlight, extColors.border))
            } else {
                Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.6f)))
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = extColors.surfaceRaised.copy(alpha = 0.55f),
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(
            horizontal = if (responsive.isSmallPhone) 14.dp else 18.dp,
            vertical = 10.dp
        )
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = contentColor)
                Spacer(Modifier.width(6.dp))
            }
            SingleLineButtonText(text = text)
        }
    }
}

/**
 * Backwards-compatible tonal button mapped to the clean Secondary Outlined style.
 */
@Composable
fun FitLifeTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    FitLifeOutlinedButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        enabled = enabled
    )
}

/**
 * Danger status button strictly for Delete / Logout actions.
 */
@Composable
fun FitLifeDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    FitLifePrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        containerColor = FitLifeTheme.colors.error,
        contentColor = FitTextPrimaryDark
    )
}

/**
 * Sleek Segmented Capsule Tab Bar with luminous active pill, frosted inactive pills, and right-edge scroll fade.
 */
@Composable
fun ScrollablePillTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabIcons: List<ImageVector>? = null
) {
    val haptics = LocalHapticFeedback.current
    val extColors = FitLifeTheme.colors
    val fadeBg = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = LocalFitLifeResponsive.current.screenPadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tabs) { index, title ->
                val selected = index == selectedIndex
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) extColors.accent else extColors.surfaceRaised.copy(alpha = 0.72f),
                    shadowElevation = if (selected) 4.dp else 0.dp,
                    border = BorderStroke(
                        1.dp,
                        if (selected) extColors.accentBright.copy(alpha = 0.8f) else extColors.border
                    ),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(index)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tabIcons != null && index < tabIcons.size) {
                            Icon(
                                imageVector = tabIcons[index],
                                contentDescription = null,
                                tint = if (selected) extColors.onAccent else extColors.accentForText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = title,
                            color = if (selected) extColors.onAccent else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        // Subtle right fade edge indicating horizontal scrollability
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .height(48.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, fadeBg)
                    )
                )
        )
    }
}

/**
 * Horizontal chip row with fade edge on the right so users see more items can be scrolled.
 */
@Composable
fun FadeEdgeLazyRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(end = 24.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    content: LazyListScope.() -> Unit
) {
    val fadeBg = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = contentPadding,
            horizontalArrangement = horizontalArrangement,
            content = content
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(20.dp)
                .height(44.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, fadeBg.copy(alpha = 0.85f))
                    )
                )
        )
    }
}

/**
 * Animated circular ring indicator that fills smoothly on load.
 */
@Composable
fun AnimatedCircularRing(
    progress: Float,
    ringColor: Color,
    modifier: Modifier = Modifier.size(120.dp),
    strokeWidth: Dp = 12.dp,
    trackColor: Color = ringColor.copy(alpha = 0.14f),
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    var targetProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(progress) {
        targetProgress = progress.coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "ring_fill"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val diameter = size.minDimension - strokePx
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

/**
 * Celebratory Confetti Canvas Burst for milestones & first-run tour completion.
 */
@Composable
fun ConfettiCelebrationBanner(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "confetti")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "confetti_phase"
    )
    val confettiColors = listOf(MintPrimary, ProteinColor, CarbsColor, FatColor, WaterColor)

    FitLifeCard(
        selected = true,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {
                for (i in 0 until 24) {
                    val angle = (i * 15f) * (Math.PI / 180.0)
                    val radius = (20f + (i % 5) * 18f) * (0.4f + animPhase * 0.8f)
                    val cx = (size.width * ((i * 37 % 100) / 100f)) + (cos(angle) * radius).toFloat()
                    val cy = ((i * 19 % 70) + animPhase * 30f) % size.height
                    drawCircle(
                        color = confettiColors[i % confettiColors.size],
                        radius = 4.dp.toPx(),
                        center = Offset(cx.coerceIn(0f, size.width), cy.coerceIn(0f, size.height))
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MintPrimary.copy(alpha = 0.2f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Celebration, contentDescription = null, tint = MintPrimary)
                        }
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MintPrimary)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = onDismiss) {
                    SingleLineButtonText("Awesome!", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Redesigned FitLife Pro Paywall Screen / Modal:
 * - Monthly vs Yearly cards with "MOST POPULAR" badge
 * - 7-day free trial CTA
 * - Clear feature list
 * - "Not now" button that never blocks free features
 */
@Composable
fun FitLifeProPaywallCard(
    isProSubscriber: Boolean,
    onStartFreeTrial: (String) -> Unit,
    onDismissOrNotNow: (() -> Unit)? = null
) {
    var selectedBillingCycle by remember { mutableStateOf("Yearly") }

    FitLifeCard(
        selected = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ElectricLime.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ElectricLime)
                    }
                }
                Column {
                    Text("FitLife Pro", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (isProSubscriber) "Active Pro Member • All Perks Unlocked" else "7-Day Free Trial • Cancel Anytime",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricLime
                    )
                }
            }
            if (onDismissOrNotNow != null) {
                IconButton(
                    onClick = onDismissOrNotNow,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Paywall",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricLime.copy(alpha = 0.16f)
                ) {
                    Text(
                        if (isProSubscriber) "PRO ACTIVE" else "7 DAYS FREE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ElectricLime,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Yearly (Best Value) vs Monthly Pricing Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Yearly Card (Highlighted Best Value)
            val yearlySelected = selectedBillingCycle == "Yearly"
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (yearlySelected) ElectricLime.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (yearlySelected) 2.dp else 1.dp,
                    color = if (yearlySelected) ElectricLime else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { selectedBillingCycle = "Yearly" }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElectricLime
                    ) {
                        Text(
                            "BEST VALUE • SAVE 58%",
                            color = ElectricLimeOnPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text("Yearly Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$39.99 / yr", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = ElectricLime)
                    Text("Just $3.33/mo • 7-day free trial", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Monthly Card
            val monthlySelected = selectedBillingCycle == "Monthly"
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (monthlySelected) ElectricLime.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (monthlySelected) 2.dp else 1.dp,
                    color = if (monthlySelected) ElectricLime else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { selectedBillingCycle = "Monthly" }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            "FLEXIBLE",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text("Monthly Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$7.99 / mo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Billed monthly • Cancel anytime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Clean Benefits List
        val proFeatures = listOf(
            "Unlimited AI Meal Photo Scans for Any Country's Cuisine",
            "Personalized 24/7 AI Coach + Adaptive Weekly Training Reports",
            "Full-Screen Guided Workouts, Progressive Splits & Body-Map Analytics",
            "Cloud Backup Sync, Multi-Year Body Trends & Progress Comparisons",
            "Optional Ramadan Mode + Smart Hydration & Step Goal Reminders",
            "Core Food Diary, 1,020+ Global Recipes & Step Tracking Stay Free"
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            proFeatures.forEach { feature ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MintPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(feature, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        FitLifePrimaryButton(
            text = if (isProSubscriber) "FitLife Pro Active ✓" else "Start 7-Day Free Trial ($selectedBillingCycle)",
            onClick = { onStartFreeTrial("FitLife Pro $selectedBillingCycle (7-Day Trial Active)") },
            icon = Icons.Rounded.AutoAwesome,
            modifier = Modifier.fillMaxWidth()
        )

        if (onDismissOrNotNow != null) {
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onDismissOrNotNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    "Not now — continue with Free FitLife",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Compact circular FitLife app-logo emblem used cleanly for the AI Coach orb, headers, and tips.
 */
@Composable
fun FitLifeBrandMiniBadge(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    showAiBadge: Boolean = true,
    highlighted: Boolean = false
) {
    val extColors = FitLifeTheme.colors
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = FitSurfaceLight,
            border = BorderStroke(
                width = if (highlighted) 2.dp else 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        extColors.accentBright,
                        extColors.accent.copy(alpha = if (highlighted) 0.95f else 0.55f)
                    )
                )
            ),
            shadowElevation = if (highlighted) 10.dp else 4.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            val badgeContext = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(badgeContext)
                    .data(R.drawable.img_fitlife_brand_logo)
                    .size(144)
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding((size.value * 0.14f).dp)
            )
        }
        if (showAiBadge) {
            val badgeSize = (size.value * 0.34f).coerceIn(11f, 15f).dp
            Surface(
                shape = CircleShape,
                color = extColors.accent,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = extColors.onAccent,
                        modifier = Modifier.size((badgeSize.value * 0.62f).dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive AI Fitness & Nutrition Coach Modal BottomSheet (opened from the movable FitLife Coach orb).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachBottomSheet(
    viewModel: FitLifeViewModel,
    onDismiss: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val todayDiary by viewModel.todayDiaryEntries.collectAsStateWithLifecycle()
    val todayWater by viewModel.todayWaterMl.collectAsStateWithLifecycle()
    val todaySteps by viewModel.todayStepEntry.collectAsStateWithLifecycle()
    val messages by viewModel.aiCoachMessages.collectAsStateWithLifecycle()
    val isLoading by viewModel.aiCoachLoading.collectAsStateWithLifecycle()
    val weeklyReport by viewModel.weeklyAiReport.collectAsStateWithLifecycle()

    var inputMessage by remember { mutableStateOf("") }

    val quickPrompts = listOf(
        "I have an urge right now — help me",
        "How can I handle my top triggers?",
        "Pakistani High-Protein Meal Swaps",
        "How to fit Biryani & Roti in my Macros?",
        "Ramadan Sehri & Iftar Plan",
        "20-Min Fat Loss Home Workout",
        "How much protein & water do I need today?"
    )

    val responsive = LocalFitLifeResponsive.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = responsive.modalMaxHeight)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = responsive.screenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FitLifeBrandMiniBadge(
                        size = 40.dp,
                        showAiBadge = true
                    )
                    Column {
                        Text(
                            "FitLife AI Coach • 24/7",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Goal: ${profile.mainGoal} • ${todayDiary.sumOf { it.calories }}/${profile.dailyCalorieTarget} kcal • ${todayWater}ml water",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_ai_coach_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close AI Coach")
                }
            }

            // Weekly AI Report Card + Generator Button
            FitLifeCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Insights, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                "Weekly AI Report & 3 Tips",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Personalized summary of your meals, water & workouts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FitLifeOutlinedButton(
                        text = if (weeklyReport == null) "Generate" else "Refresh",
                        onClick = { viewModel.refreshWeeklyAiReport() },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("generate_weekly_ai_report_btn")
                    )
                }
                if (weeklyReport != null) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = weeklyReport!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Horizontal Quick-Ask Chips with fade edge
            FadeEdgeLazyRow {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { viewModel.sendMessageToAiCoach(prompt) },
                        label = {
                            SingleLineButtonText(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(15.dp))
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }

            // Messages List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.sender == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 18.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 18.dp
                            ),
                            color = if (isUser) MintPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isUser) MintPrimary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (!isUser) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.SmartToy,
                                            contentDescription = null,
                                            tint = MintPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            "FitLife AI Coach",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MintPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) MintPrimaryDarkText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                if (isLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MintPrimary)
                            Text("AI Coach is analyzing your profile & logs...", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputMessage,
                    onValueChange = { inputMessage = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    placeholder = {
                        Text(
                            "Ask about global meals, macros, fat loss, or workouts...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_coach_input")
                )
                FilledIconButton(
                    onClick = {
                        if (inputMessage.isNotBlank()) {
                            viewModel.sendMessageToAiCoach(inputMessage)
                            inputMessage = ""
                        }
                    },
                    enabled = !isLoading && inputMessage.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_coach_send_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = ElectricLime)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to AI Coach", tint = ElectricLimeOnPrimary)
                }
            }
        }
    }
}

/**
 * Apple Fitness-inspired animated Triple Activity Rings (Steps, Calories, Workout Minutes).
 */
@Composable
fun TripleActivityRings(
    stepsProgress: Float,
    caloriesProgress: Float,
    workoutMinutesProgress: Float,
    modifier: Modifier = Modifier.size(156.dp),
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    var targetSteps by remember { mutableFloatStateOf(0f) }
    var targetCalories by remember { mutableFloatStateOf(0f) }
    var targetMinutes by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(stepsProgress, caloriesProgress, workoutMinutesProgress) {
        targetSteps = stepsProgress.coerceIn(0f, 1f)
        targetCalories = caloriesProgress.coerceIn(0f, 1f)
        targetMinutes = workoutMinutesProgress.coerceIn(0f, 1f)
    }
    val animSteps by animateFloatAsState(
        targetValue = targetSteps,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "triple_steps"
    )
    val animCal by animateFloatAsState(
        targetValue = targetCalories,
        animationSpec = tween(920, easing = FastOutSlowInEasing),
        label = "triple_cal"
    )
    val animMin by animateFloatAsState(
        targetValue = targetMinutes,
        animationSpec = tween(980, easing = FastOutSlowInEasing),
        label = "triple_min"
    )

    val accentColor = FitLifeTheme.colors.accent
    val secondaryRingColor = FitLifeTheme.colors.chartSecondary
    val subtleRingColor = FitLifeTheme.colors.accent.copy(alpha = 0.58f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Scale stroke and ring gap proportionally with container size (like SVG viewBox)
            val strokePx = (size.minDimension * 0.072f).coerceIn(5.dp.toPx(), 11.dp.toPx())
            val gapPx = (size.minDimension * 0.042f).coerceIn(3.dp.toPx(), 6.dp.toPx())
            val specs = listOf(
                Triple(0f, animSteps, accentColor),
                Triple(strokePx + gapPx, animCal, secondaryRingColor),
                Triple((strokePx + gapPx) * 2f, animMin, subtleRingColor)
            )
            specs.forEach { (inset, prog, color) ->
                val diameter = (size.minDimension - strokePx - inset * 2f).coerceAtLeast(16f)
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                drawArc(
                    color = color.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (prog > 0.01f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * prog,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
        centerContent()
    }
}

/**
 * Staggered entrance animation wrapper (240ms ease-out fade + gentle rise).
 */
@Composable
fun StaggeredEntranceItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((index * 45L).coerceAtMost(240L))
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "stagger_alpha_$index"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 14f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "stagger_offset_$index"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = offsetY.dp)
            .let { base ->
                with(androidx.compose.ui.graphics.GraphicsLayerScope::class) {
                    base
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayerAlpha(alpha)
        ) {
            content()
        }
    }
}

private fun Modifier.graphicsLayerAlpha(alphaValue: Float): Modifier =
    this.alpha(alphaValue)

/**
 * Editorial Photography Hero Card with calm readability scrim, 24dp radius, badge, and action slot.
 */
@Composable
fun AthleticHeroImageCard(
    imageRes: Int,
    imageContentDescription: String,
    badgeText: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    height: Dp = 228.dp,
    onClick: (() -> Unit)? = null,
    actionContent: @Composable RowScope.() -> Unit = {}
) {
    val responsive = LocalFitLifeResponsive.current
    val shape = RoundedCornerShape(responsive.cardRadius)
    val effectiveMinHeight = if (responsive.isLandscapePhone) 152.dp else minOf(height, responsive.heroMinHeight)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = FitSurfaceDark,
        border = BorderStroke(1.dp, FitLifeTheme.colors.border),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = effectiveMinHeight)
                .height(IntrinsicSize.Min)
        ) {
            val heroContext = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(heroContext)
                    .data(imageRes)
                    .size(960, 540)
                    .crossfade(false)
                    .build(),
                contentDescription = imageContentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Calm neutral dark scrim for WCAG AA typography legibility
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                FitBgDark.copy(alpha = 0.36f),
                                FitBgDark.copy(alpha = 0.68f),
                                FitBgDark.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(responsive.cardPadding),
                verticalArrangement = Arrangement.spacedBy(if (responsive.isSmallPhone) 14.dp else 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FitBgDark.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, FitBorderDark)
                ) {
                    Text(
                        text = badgeText.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FitAccentLime,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = FitTextPrimaryDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FitTextSecondaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actionContent
                    )
                }
            }
        }
    }
}

/**
 * Clean Pulsing Skeleton Loader Card (replaces spinners with calm surface blocks).
 */
@Composable
fun FitLifeSkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 120.dp
) {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitLifeTheme.colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FitLifeTheme.colors.surfaceRaised.copy(alpha = pulseAlpha))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FitLifeTheme.colors.surfaceRaised.copy(alpha = pulseAlpha * 0.85f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FitLifeTheme.colors.surfaceRaised.copy(alpha = pulseAlpha * 0.65f))
            )
        }
    }
}

/**
 * Dismissible, single-use Coach Mark / Tooltip banner for first-time screen orientation.
 */
@Composable
fun FitLifeCoachMarkBanner(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = FitLifeTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ext.accent.copy(alpha = if (ext.isDark) 0.12f else 0.08f),
        border = BorderStroke(0.75.dp, ext.accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ext.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TipsAndUpdates,
                    contentDescription = null,
                    tint = ext.accentForText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("coach_mark_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss tip",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Calm Getting Started checklist card for first-time users.
 * Automatically disappears once all 3 steps are done or the user dismisses it.
 */
@Composable
fun GettingStartedChecklistCard(
    profileDone: Boolean,
    workoutDone: Boolean,
    mealDone: Boolean,
    onProfileClick: () -> Unit,
    onWorkoutClick: () -> Unit,
    onMealClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = listOf(profileDone, workoutDone, mealDone).count { it }
    val ext = FitLifeTheme.colors

    FitLifeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("getting_started_checklist_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Getting started",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$completedCount of 3 completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("getting_started_dismiss_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hide checklist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (completedCount / 3f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = ext.accent,
                trackColor = ext.surfaceRaised
            )

            ChecklistStepRow(
                label = "Complete your profile",
                done = profileDone,
                onClick = onProfileClick
            )
            ChecklistStepRow(
                label = "Do your first workout",
                done = workoutDone,
                onClick = onWorkoutClick
            )
            ChecklistStepRow(
                label = "Log your first meal",
                done = mealDone,
                onClick = onMealClick
            )
        }
    }
}

@Composable
private fun ChecklistStepRow(
    label: String,
    done: Boolean,
    onClick: () -> Unit
) {
    val ext = FitLifeTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (done) ext.accent.copy(alpha = 0.08f) else ext.surfaceRaised
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (done) "Completed" else "Not completed",
                tint = if (done) ext.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (done) FontWeight.Medium else FontWeight.SemiBold,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (!done) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

