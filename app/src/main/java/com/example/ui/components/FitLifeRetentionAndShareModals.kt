package com.example.ui.components

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.ui.screens.ChallengeMilestone
import com.example.ui.theme.*
import com.example.widget.FitLifeHomeWidgetProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class LevelStatusInfo(
    val level: Int,
    val title: String,
    val currentXp: Int,
    val xpInCurrentLevel: Int,
    val xpRequiredForNextLevel: Int,
    val progressFraction: Float
)

/**
 * Computes Level 1 Beginner -> Level 50 Legend progression from total XP.
 */
fun computeUserLevelStatus(totalXp: Int): LevelStatusInfo {
    val xpPerLevel = 250
    val rawLevel = (totalXp / xpPerLevel) + 1
    val level = rawLevel.coerceIn(1, 50)
    val xpInLevel = if (level >= 50) xpPerLevel else (totalXp % xpPerLevel)
    val progress = (xpInLevel.toFloat() / xpPerLevel.toFloat()).coerceIn(0f, 1f)
    val title = when {
        level >= 50 -> "Legend"
        level >= 42 -> "Icon"
        level >= 35 -> "Titan"
        level >= 28 -> "Grandmaster"
        level >= 22 -> "Master"
        level >= 16 -> "Champion"
        level >= 11 -> "Elite"
        level >= 7 -> "Pro Athlete"
        level >= 4 -> "Contender"
        else -> "Beginner"
    }
    return LevelStatusInfo(
        level = level,
        title = title,
        currentXp = totalXp,
        xpInCurrentLevel = xpInLevel,
        xpRequiredForNextLevel = xpPerLevel,
        progressFraction = progress
    )
}

/**
 * Generates 62 distinct badges across 6 categories (Steps, Workouts, Nutrition, Hydration, Streaks, Milestones).
 */
fun buildSixtyPlusBadgesCatalog(
    maxDailySteps: Int,
    totalStepsAllTime: Int,
    last7DaysSteps: Int,
    stepGoalStreakDays: Int,
    totalWorkouts: Int,
    totalWorkoutMinutes: Int,
    hasPr: Boolean,
    diaryEntriesCount: Int,
    proteinDaysHit: Int,
    totalWaterMl: Int,
    waterGoalMl: Int,
    maxHabitStreak: Int,
    weightLogsCount: Int,
    activeChallengesCount: Int
): List<ChallengeMilestone> {
    val badges = mutableListOf<ChallengeMilestone>()

    // 1. Steps & Walking Badges (14 badges)
    val dailyStepTargets = listOf(
        1000 to "First 1K Walk",
        3000 to "3K Morning Mover",
        5000 to "5K Active Stride",
        8000 to "8K Smart Goal",
        10000 to "10K Step Day",
        12000 to "12K Pace Setter",
        15000 to "15K Urban Explorer",
        20000 to "20K Marathon Walker"
    )
    dailyStepTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Walk ${String.format(Locale.US, "%,d", target)} steps in a single day.",
                currentVal = maxDailySteps.coerceAtMost(target),
                targetVal = target,
                isUnlocked = maxDailySteps >= target
            )
        )
    }

    val lifetimeStepTargets = listOf(
        25000 to "25K Lifetime Steps",
        50000 to "50K Step Club",
        100000 to "100K Step Week",
        250000 to "250K Quarter-Million",
        500000 to "500K Half-Million",
        1000000 to "1M Total Steps"
    )
    lifetimeStepTargets.forEach { (target, title) ->
        val refVal = if (target == 100000) maxOf(last7DaysSteps, totalStepsAllTime) else totalStepsAllTime
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Accumulate ${String.format(Locale.US, "%,d", target)} steps.",
                currentVal = refVal.coerceAtMost(target),
                targetVal = target,
                isUnlocked = refVal >= target
            )
        )
    }

    // 2. Step & Habit Streak Badges (10 badges)
    val streakTargets = listOf(
        3 to "3-Day Spark",
        5 to "5-Day Smart Streak",
        7 to "7-Day Step Streak",
        10 to "10-Day Unstoppable",
        14 to "14-Day Fortnight",
        21 to "21-Day Habit Forged",
        30 to "30-Day Iron Discipline",
        60 to "60-Day Relentless",
        90 to "90-Day Transformation",
        180 to "180-Day Half-Year Hero"
    )
    val bestStreak = maxOf(stepGoalStreakDays, maxHabitStreak, 1)
    streakTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Maintain a $target-day active streak.",
                currentVal = bestStreak.coerceAtMost(target),
                targetVal = target,
                isUnlocked = bestStreak >= target
            )
        )
    }

    // 3. Workouts & Strength Badges (12 badges)
    val workoutCountTargets = listOf(
        1 to "First Workout",
        3 to "3 Workouts Logged",
        5 to "5-Session Starter",
        10 to "10-Workout Warrior",
        20 to "20-Session Dedicated",
        35 to "35-Session Athlete",
        50 to "50-Workout Centurion",
        75 to "75-Workout Elite",
        100 to "100-Workout Legend"
    )
    workoutCountTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Complete $target structured training sessions.",
                currentVal = totalWorkouts.coerceAtMost(target),
                targetVal = target,
                isUnlocked = totalWorkouts >= target
            )
        )
    }
    badges.add(
        ChallengeMilestone(
            title = "PR Breaker",
            description = "Set a new Personal Record (PR) in any lift.",
            currentVal = if (hasPr) 1 else 0,
            targetVal = 1,
            isUnlocked = hasPr
        )
    )
    badges.add(
        ChallengeMilestone(
            title = "300 Min Active",
            description = "Train for 300+ total workout minutes.",
            currentVal = totalWorkoutMinutes.coerceAtMost(300),
            targetVal = 300,
            isUnlocked = totalWorkoutMinutes >= 300
        )
    )
    badges.add(
        ChallengeMilestone(
            title = "1,000 Min Iron Club",
            description = "Reach 1,000 total minutes of strength or cardio.",
            currentVal = totalWorkoutMinutes.coerceAtMost(1000),
            targetVal = 1000,
            isUnlocked = totalWorkoutMinutes >= 1000
        )
    )

    // 4. Nutrition & Protein Badges (10 badges)
    val diaryTargets = listOf(
        1 to "First Meal Logged",
        5 to "5 Meals Tracked",
        15 to "15 Meals Mindful",
        30 to "30 Meals Consistent",
        60 to "60 Meals Master",
        100 to "100 Meals Pro",
        200 to "200 Meals Nutritionist",
        365 to "365 Meals Year-Round"
    )
    diaryTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Log $target meals in your Food Diary.",
                currentVal = diaryEntriesCount.coerceAtMost(target),
                targetVal = target,
                isUnlocked = diaryEntriesCount >= target
            )
        )
    }
    badges.add(
        ChallengeMilestone(
            title = "Protein Target Hit",
            description = "Hit your daily protein macro target.",
            currentVal = proteinDaysHit.coerceAtMost(1),
            targetVal = 1,
            isUnlocked = proteinDaysHit >= 1
        )
    )
    badges.add(
        ChallengeMilestone(
            title = "7-Day Macro Champion",
            description = "Hit your protein target on 7 days.",
            currentVal = proteinDaysHit.coerceAtMost(7),
            targetVal = 7,
            isUnlocked = proteinDaysHit >= 7
        )
    )

    // 5. Hydration Badges (8 badges)
    val waterTargets = listOf(
        1000 to "First 1L Hydrated",
        waterGoalMl.coerceAtLeast(2000) to "Daily Water Goal",
        5000 to "5L Hydration Club",
        10000 to "10L Water Flow",
        25000 to "25L Aqua Athlete",
        50000 to "50L Hydration Hero",
        100000 to "100L Ocean Master",
        250000 to "250L Pure Vitality"
    )
    waterTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Log ${String.format(Locale.US, "%,d", target)} ml of water.",
                currentVal = totalWaterMl.coerceAtMost(target),
                targetVal = target,
                isUnlocked = totalWaterMl >= target
            )
        )
    }

    // 6. Body & Community Challenge Badges (8 badges)
    val weightTargets = listOf(
        1 to "First Weigh-In",
        5 to "5 Weight Check-Ins",
        10 to "10 Trend Tracker",
        25 to "25 Body Data Pro",
        50 to "50 Precision Logger"
    )
    weightTargets.forEach { (target, title) ->
        badges.add(
            ChallengeMilestone(
                title = title,
                description = "Record $target weight check-ins.",
                currentVal = weightLogsCount.coerceAtMost(target),
                targetVal = target,
                isUnlocked = weightLogsCount >= target
            )
        )
    }
    badges.add(
        ChallengeMilestone(
            title = "Challenge Contender",
            description = "Join your first monthly or community challenge.",
            currentVal = activeChallengesCount.coerceAtMost(1),
            targetVal = 1,
            isUnlocked = activeChallengesCount >= 1
        )
    )
    badges.add(
        ChallengeMilestone(
            title = "December 200K Club",
            description = "Make progress toward the Monthly 200K Steps Challenge.",
            currentVal = totalStepsAllTime.coerceAtMost(200000),
            targetVal = 200000,
            isUnlocked = totalStepsAllTime >= 200000
        )
    )
    badges.add(
        ChallengeMilestone(
            title = "Perfect Day Closer",
            description = "Close all 3 daily rings (Move, Eat, Drink) in one day.",
            currentVal = if (maxDailySteps >= 4000 && diaryEntriesCount >= 1 && totalWaterMl >= 1500) 1 else 0,
            targetVal = 1,
            isUnlocked = maxDailySteps >= 4000 && diaryEntriesCount >= 1 && totalWaterMl >= 1500
        )
    )

    return badges
}

/**
 * Custom Flat Mint-Palette Vector Illustration (for empty states, achievements, and Perfect Day).
 */
@Composable
fun FitLifeFlatIllustration(
    type: String,
    modifier: Modifier = Modifier.size(84.dp),
    accentColor: Color = MintPrimary
) {
    val infiniteTransition = rememberInfiniteTransition(label = "illust_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val r = (minOf(w, h) / 2f) * pulse

        // Soft glowing backdrop circles
        drawCircle(
            color = accentColor.copy(alpha = 0.10f),
            radius = r,
            center = center
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.20f),
            radius = r * 0.72f,
            center = center
        )

        // Concentric fitness ring accent
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(center.x - r * 0.52f, center.y - r * 0.52f),
            size = Size(r * 1.04f, r * 1.04f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Center flat geometric badge symbol
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(center.x - r * 0.22f, center.y - r * 0.22f),
            size = Size(r * 0.44f, r * 0.44f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
    }
}

/**
 * Generates a high-resolution PNG share card with the FitLife logo, stats, and app link,
 * and opens the Android share sheet (or WhatsApp).
 */
fun shareFitLifeGraphicCard(
    context: Context,
    cardTitle: String,
    headlineStat: String,
    subtitleLine: String,
    metrics: List<Pair<String, String>>,
    userName: String,
    preferWhatsApp: Boolean = false
) {
    try {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)

        // 1. Background #0A0E0D
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0A0E0D")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Hero Card Surface #141A18
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#141A18")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#34D399")
            style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 95
        }
        val cardRect = RectF(64f, 80f, width - 64f, height - 100f)
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // 3. FitLife Logo Pill at Top
        val mintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#34D399")
        }
        canvas.drawCircle(154f, 180f, 36f, mintPaint)

        val logoTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F5F7F6")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("FitLife", 212f, 196f, logoTextPaint)

        val userPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8A9690")
            textSize = 32f
        }
        canvas.drawText("Athlete: $userName", 212f, 242f, userPaint)

        // 4. Card Title & Big Bold Headline Stat
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#34D399")
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(cardTitle.uppercase(Locale.US), 124f, 370f, titlePaint)

        val bigStatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F5F7F6")
            textSize = 96f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(headlineStat, 124f, 490f, bigStatPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8A9690")
            textSize = 34f
        }
        canvas.drawText(subtitleLine, 124f, 555f, subPaint)

        // 5. 2x2 Metric Tiles inside Card
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1D2623")
        }
        val tileLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8A9690")
            textSize = 30f
        }
        val tileValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F5F7F6")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        metrics.take(4).forEachIndexed { index, (label, value) ->
            val col = index % 2
            val row = index / 2
            val left = if (col == 0) 124f else 560f
            val top = 630f + row * 220f
            val rect = RectF(left, top, left + 396f, top + 185f)
            canvas.drawRoundRect(rect, 32f, 32f, tilePaint)
            canvas.drawText(label, left + 32f, top + 64f, tileLabelPaint)
            canvas.drawText(value, left + 32f, top + 138f, tileValPaint)
        }

        // 6. Footer App Link
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#34D399")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Track steps, Desi nutrition & workouts • https://fitlife.app", 124f, 1175f, footerPaint)

        val shareDir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(shareDir, "fitlife_share_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val shareCaption = buildString {
            appendLine("🌿 FitLife — $cardTitle")
            appendLine("🏆 $headlineStat ($subtitleLine)")
            metrics.forEach { (k, v) -> appendLine("• $k: $v") }
            appendLine("Join me on FitLife: https://fitlife.app/join")
        }

        val uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            if (uri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_SUBJECT, "FitLife — $cardTitle")
            putExtra(Intent.EXTRA_TEXT, shareCaption)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
        }
        try {
            context.startActivity(Intent.createChooser(sendIntent, "Share FitLife Milestone Card"))
        } catch (_: Exception) {
            sendIntent.setPackage(null)
            context.startActivity(Intent.createChooser(sendIntent, "Share FitLife Milestone Card"))
        }
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "FitLife — $cardTitle: $headlineStat ($subtitleLine) • https://fitlife.app")
        }
        context.startActivity(Intent.createChooser(fallback, "Share FitLife Card"))
    }
}

/**
 * Swipeable Story-Style Weekly Recap Modal (Steps, Workouts, Weight Delta, Best Day, Level + Share Button).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyStoryRecapModal(
    userName: String,
    weeklySteps: Int,
    bestDaySteps: Int,
    weeklyWorkouts: Int,
    weeklyCaloriesBurned: Int,
    weightChangeKg: Double,
    currentStreakDays: Int,
    levelInfo: LevelStatusInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 4 })

    val responsive = LocalFitLifeResponsive.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DeepObsidian,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = responsive.modalMaxHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Story progress bars at top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(4) { idx ->
                    val active = idx <= pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (active) MintPrimary else MintPrimary.copy(alpha = 0.22f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintPrimary)
                    Text(
                        text = "Weekly Story Recap • Slide ${pagerState.currentPage + 1}/4",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkTextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close recap", tint = DarkTextSecondary)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) { page ->
                FitLifeCard(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    containerColor = ObsidianCard,
                    borderColor = MintPrimary.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (page) {
                            0 -> {
                                FitLifeFlatIllustration(type = "steps", modifier = Modifier.size(72.dp))
                                Text(
                                    text = "WEEKLY STEPS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MintPrimary
                                )
                                Text(
                                    text = String.format(Locale.US, "%,d", weeklySteps),
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextPrimary
                                )
                                Text(
                                    text = "Best Day: ${String.format(Locale.US, "%,d", bestDaySteps)} steps • Daily Avg: ${String.format(Locale.US, "%,d", weeklySteps / 7)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            1 -> {
                                FitLifeFlatIllustration(type = "workout", modifier = Modifier.size(72.dp), accentColor = ProteinColor)
                                Text(
                                    text = "WORKOUTS & MOVE RING",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ProteinColor
                                )
                                Text(
                                    text = "$weeklyWorkouts Sessions",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextPrimary
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%,d", weeklyCaloriesBurned)} kcal active burn this week",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            2 -> {
                                FitLifeFlatIllustration(type = "weight", modifier = Modifier.size(72.dp), accentColor = CarbsColor)
                                Text(
                                    text = "BODY & STREAK MOMENTUM",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CarbsColor
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%+.1f", weightChangeKg)} kg",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextPrimary
                                )
                                Text(
                                    text = "Active Streak: 🔥 $currentStreakDays days • Streak Freeze Ready",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            else -> {
                                FitLifeFlatIllustration(type = "level", modifier = Modifier.size(72.dp), accentColor = MintPrimary)
                                Text(
                                    text = "LEVEL ${levelInfo.level} ${levelInfo.title.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MintPrimary
                                )
                                Text(
                                    text = "${levelInfo.currentXp} XP",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextPrimary
                                )
                                Text(
                                    text = "On track toward Level 50 Legend • Share your recap card!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FitLifePrimaryButton(
                    text = "Share Story Card",
                    icon = Icons.Rounded.IosShare,
                    onClick = {
                        shareFitLifeGraphicCard(
                            context = context,
                            cardTitle = "Weekly Recap",
                            headlineStat = "${String.format(Locale.US, "%,d", weeklySteps)} Steps",
                            subtitleLine = "Best Day: ${String.format(Locale.US, "%,d", bestDaySteps)} • Level ${levelInfo.level} ${levelInfo.title}",
                            metrics = listOf(
                                "Workouts" to "$weeklyWorkouts sessions",
                                "Active Burn" to "$weeklyCaloriesBurned kcal",
                                "Streak" to "$currentStreakDays days",
                                "Weight Trend" to "${String.format(Locale.US, "%+.1f", weightChangeKg)} kg"
                            ),
                            userName = userName
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * Happy-Moment "Rate FitLife" Dialog (shown only after goal reached / badge unlocked, max once a month).
 */
@Composable
fun RateFitLifeHappyMomentDialog(
    onRateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CarbsColor)
                Text("Enjoying FitLife?", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Congratulations on hitting your milestone today! If FitLife is helping you stay consistent with your steps, nutrition, and workouts, a quick 5-star rating means the world to us."
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(5) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = CarbsColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            FitLifePrimaryButton(
                text = "Rate 5 Stars",
                onClick = onRateNow
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now")
            }
        }
    )
}

/**
 * Home Screen Widgets Gallery & 1-Tap Pin Sheet (Calories Left, Steps Ring, Water Quick-Add +250 ml).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeWidgetsGallerySheet(
    caloriesRemaining: Int,
    stepsCount: Int,
    stepGoal: Int,
    waterMl: Int,
    waterGoalMl: Int,
    onQuickAddWater: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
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
                .heightIn(max = responsive.modalMaxHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Home Screen Widgets",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Add FitLife widgets to your Android Home screen for 1-tap glanceable tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Widget 1 & 2 Side by Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Widget 1: Calories Left
                FitLifeCard(
                    modifier = Modifier.weight(1f),
                    borderColor = MintPrimary.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Calories Left", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = String.format(Locale.US, "%,d", caloriesRemaining),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MintPrimary
                    )
                    Text("kcal remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Widget 2: Steps Ring
                FitLifeCard(
                    modifier = Modifier.weight(1f),
                    borderColor = StepsColor.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Steps Ring", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = String.format(Locale.US, "%,d", stepsCount),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = StepsColor
                    )
                    Text("/ ${String.format(Locale.US, "%,d", stepGoal)} steps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Widget 3: Water Quick-Add (+250 ml)
            FitLifeCard(
                borderColor = WaterColor.copy(alpha = 0.4f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Water Quick-Add Widget", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$waterMl / $waterGoalMl ml",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = WaterColor
                        )
                    }
                    FitLifePrimaryButton(
                        text = "+250 ml",
                        icon = Icons.Rounded.WaterDrop,
                        onClick = onQuickAddWater
                    )
                }
            }

            FitLifePrimaryButton(
                text = "Pin Widget to Home Screen",
                icon = Icons.Rounded.Widgets,
                onClick = {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val provider = ComponentName(context, FitLifeHomeWidgetProvider::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
                        val pinnedIntent = Intent(context, FitLifeHomeWidgetProvider::class.java)
                        val successCallback = PendingIntent.getBroadcast(
                            context,
                            0,
                            pinnedIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        appWidgetManager.requestPinAppWidget(provider, null, successCallback)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
