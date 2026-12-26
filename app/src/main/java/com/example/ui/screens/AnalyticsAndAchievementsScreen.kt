package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale

data class ChallengeMilestone(
    val title: String,
    val description: String,
    val currentVal: Int,
    val targetVal: Int,
    val isUnlocked: Boolean
)

private data class CommunityChallengeItem(
    val id: String,
    val title: String,
    val durationLabel: String,
    val description: String,
    val participants: Int,
    val progressFraction: Float
)

private data class FriendLeaderboardEntry(
    val rank: Int,
    val name: String,
    val badge: String,
    val weeklySteps: Int,
    val xp: Int,
    val streakDays: Int,
    val isCurrentUser: Boolean = false
)

@Composable
fun AnalyticsAndAchievementsScreen(
    viewModel: FitLifeViewModel,
    onOpenStepsScreen: () -> Unit = {}
) {
    var progressSubTab by remember { mutableIntStateOf(0) }
    val progressTabs = listOf(
        "Progress & Charts",
        "Friends & Challenges",
        "Body & Photos",
        "20 Calculators"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollablePillTabBar(
            tabs = progressTabs,
            selectedIndex = progressSubTab,
            onTabSelected = { progressSubTab = it }
        )

        when (progressSubTab) {
            0 -> AnalyticsChartsAndBadgesContent(
                viewModel = viewModel,
                onOpenChallengesTab = { progressSubTab = 1 },
                onOpenStepsScreen = onOpenStepsScreen
            )
            1 -> ChallengesAndFriendsSubScreen(viewModel)
            2 -> WellnessTrackersHubScreen(viewModel)
            3 -> CalculatorsHubScreen(viewModel)
        }
    }
}

@Composable
private fun AnalyticsChartsAndBadgesContent(
    viewModel: FitLifeViewModel,
    onOpenChallengesTab: () -> Unit,
    onOpenStepsScreen: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsState()
    val allDiary by viewModel.allDiaryEntries.collectAsState()
    val waterEntries by viewModel.waterEntries.collectAsState()
    val stepEntries by viewModel.stepEntries.collectAsState()
    val workoutSessions by viewModel.workoutSessions.collectAsState()
    val weightEntries by viewModel.weightEntries.collectAsState()
    val sleepEntries by viewModel.sleepEntries.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val habitLogs by viewModel.habitLogs.collectAsState()
    val activeChallenges by viewModel.activeChallengeIds.collectAsState()
    val stepSourceLabel by viewModel.stepSourceLabel.collectAsState()
    val habitSnapshot by viewModel.habitSnapshot.collectAsState()
    val lifeScoreToday by viewModel.lifeScoreToday.collectAsState()
    val seenCoachMarks by viewModel.seenCoachMarks.collectAsState()

    var selectedRange by remember { mutableStateOf("7D") }
    var showAllBadgesAndTrends by remember { mutableStateOf(false) }
    var showWeeklyStoryModal by remember { mutableStateOf(false) }
    var celebratingBadge by remember { mutableStateOf<ChallengeMilestone?>(null) }

    val totalWorkouts = workoutSessions.size
    val totalWorkoutMinutes = workoutSessions.sumOf { it.durationMinutes }
    val totalWaterMl = waterEntries.sumOf { it.amountMl }
    val maxDailySteps = stepEntries.maxOfOrNull { it.steps } ?: 0
    val totalStepsAllTime = stepEntries.sumOf { it.steps }
    val last7DaysSteps = stepEntries.take(7).sumOf { it.steps }
    val maxHabitStreak = habits.maxOfOrNull { it.currentStreak } ?: 1
    val hasPr = workoutSessions.any { it.isPersonalRecord }

    val proteinDaysHit = remember(allDiary, profile.proteinTargetG) {
        allDiary.groupBy { it.dateEpochDay }
            .count { (_, entries) -> entries.sumOf { it.proteinG } >= profile.proteinTargetG }
    }

    val stepGoalStreakDays = remember(stepEntries, profile.stepGoal) {
        var streak = 0
        for (entry in stepEntries.sortedByDescending { it.dateEpochDay }) {
            if (entry.steps >= profile.stepGoal) streak++ else break
        }
        streak
    }

    val totalXp = (allDiary.size * 25) + ((totalWaterMl / 250) * 15) + (totalWorkouts * 120) +
        (habitLogs.size * 20) + ((totalStepsAllTime / 500) * 10)
    val levelInfo = remember(totalXp) { computeUserLevelStatus(totalXp) }

    // 62 Badges Catalog across 6 categories
    val achievements = remember(
        maxDailySteps, totalStepsAllTime, last7DaysSteps, stepGoalStreakDays,
        totalWorkouts, totalWorkoutMinutes, hasPr, allDiary.size, proteinDaysHit,
        totalWaterMl, profile.waterGoalMl, maxHabitStreak, weightEntries.size, activeChallenges.size
    ) {
        buildSixtyPlusBadgesCatalog(
            maxDailySteps = maxDailySteps,
            totalStepsAllTime = totalStepsAllTime,
            last7DaysSteps = last7DaysSteps,
            stepGoalStreakDays = stepGoalStreakDays,
            totalWorkouts = totalWorkouts,
            totalWorkoutMinutes = totalWorkoutMinutes,
            hasPr = hasPr,
            diaryEntriesCount = allDiary.size,
            proteinDaysHit = proteinDaysHit,
            totalWaterMl = totalWaterMl,
            waterGoalMl = profile.waterGoalMl,
            maxHabitStreak = maxHabitStreak,
            weightLogsCount = weightEntries.size,
            activeChallengesCount = activeChallenges.size
        )
    }

    val unlockedCount = achievements.count { it.isUnlocked }
    var selectedChartMetric by remember { mutableStateOf("Weight") }

    val takeCount = when (selectedRange) {
        "7D" -> 7
        "30D" -> 30
        else -> 90
    }

    val responsive = LocalFitLifeResponsive.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = responsive.screenPadding,
            end = responsive.screenPadding,
            top = 12.dp,
            bottom = responsive.bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        if ("progress" !in seenCoachMarks) {
            item {
                FitLifeCoachMarkBanner(
                    title = "Track your weekly trends",
                    message = "Switch between 7D, 30D, and 90D or tap Weight, Steps, Calories, or Activity below.",
                    onDismiss = { viewModel.markCoachMarkSeen("progress") },
                    modifier = Modifier.testTag("progress_coach_mark")
                )
            }
        }

        // 1. Key Stats Snapshot Card
        item {
            FitLifeCard(
                raised = true,
                contentPadding = PaddingValues(responsive.cardPadding)
            ) {
                Text(
                    text = "PERFORMANCE SNAPSHOT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = FitLifeTheme.colors.accentForText
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "$totalWorkouts",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = FitLifeTheme.colors.accentForText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Workouts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${maxHabitStreak}d",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = String.format(Locale.US, "%,d", last7DaysSteps),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "7-day steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Range Switcher (Week / Month / Year) + Recap & Share
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("7D", "30D", "90D").forEach { range ->
                            val selected = selectedRange == range
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) FitLifeTheme.colors.accent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedRange = range }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = range,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                IconButton(
                    onClick = { showWeeklyStoryModal = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = "Weekly Story Recap",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        shareFitLifeGraphicCard(
                            context = context,
                            cardTitle = "Progress Summary",
                            headlineStat = "Level ${levelInfo.level} ${levelInfo.title}",
                            subtitleLine = "$unlockedCount/${achievements.size} Badges • ${maxHabitStreak}d Streak",
                            metrics = listOf(
                                "Current Weight" to "${profile.currentWeightKg} kg",
                                "Total Steps" to String.format(Locale.US, "%,d", totalStepsAllTime),
                                "Workouts" to "$totalWorkouts sessions",
                                "Total XP" to "${levelInfo.currentXp} XP"
                            ),
                            userName = com.example.data.repository.effectiveProfileDisplayName(
                                profileName = profile.name,
                                profileEmail = profile.email
                            )
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.IosShare,
                        contentDescription = "Share Progress Card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Metric Switcher Pills (Shows ONLY ONE chart at a time)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Weight", "Steps", "Calories", "Activity").forEach { metric ->
                    val selected = selectedChartMetric == metric
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) FitLifeTheme.colors.surfaceRaised else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) FitLifeTheme.colors.accent.copy(alpha = 0.55f) else FitLifeTheme.colors.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedChartMetric = metric }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = metric,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 4. SINGLE ACTIVE CHART CARD
        item {
            when (selectedChartMetric) {
                "Steps" -> {
                    val stepValues = stepEntries
                        .sortedBy { it.dateEpochDay }
                        .takeLast(takeCount)
                        .map { it.steps.toFloat() }

                    Box(modifier = Modifier.clickable { onOpenStepsScreen() }) {
                        AnalyticsBarChartCard(
                            title = "Steps ($selectedRange)",
                            subtitle = "Goal ${String.format(Locale.US, "%,d", profile.stepGoal)} • Tap for hourly detail",
                            values = stepValues,
                            barColor = FitLifeTheme.colors.accent,
                            emptyMessage = "Walk with your phone to see your step trend"
                        )
                    }
                }
                "Weight" -> {
                    val weightValues = weightEntries
                        .sortedBy { it.dateEpochDay }
                        .takeLast(takeCount)
                        .map { it.weightKg.toFloat() }

                    WeightLineChartWithTargetCard(
                        currentWeightKg = profile.currentWeightKg,
                        targetWeightKg = profile.targetWeightKg,
                        values = weightValues
                    )
                }
                "Calories" -> {
                    val dailyCalValues = allDiary
                        .groupBy { it.dateEpochDay }
                        .entries
                        .sortedBy { it.key }
                        .takeLast(takeCount)
                        .map { it.value.sumOf { e -> e.calories }.toFloat() }

                    AnalyticsBarChartCard(
                        title = "Calories ($selectedRange)",
                        subtitle = "Target ${profile.dailyCalorieTarget} kcal/day",
                        values = dailyCalValues,
                        barColor = FitLifeTheme.colors.chartSecondary,
                        emptyMessage = "Log a meal to see your calorie trend"
                    )
                }
                else -> {
                    val todayEpoch = java.time.LocalDate.now().toEpochDay()
                    val dailyIntensityMap = remember(stepEntries, workoutSessions, allDiary, todayEpoch) {
                        val map = mutableMapOf<Long, Int>()
                        val stepsByDay = stepEntries.associateBy { it.dateEpochDay }
                        val workoutsByDay = workoutSessions.groupBy { it.dateEpochDay }
                        val mealsByDay = allDiary.groupBy { it.dateEpochDay }
                        for (offset in 0L..27L) {
                            val day = todayEpoch - offset
                            var score = 0
                            if ((stepsByDay[day]?.steps ?: 0) >= 4000) score++
                            if ((stepsByDay[day]?.steps ?: 0) >= profile.stepGoal) score++
                            if (!workoutsByDay[day].isNullOrEmpty()) score++
                            if (!mealsByDay[day].isNullOrEmpty()) score++
                            map[day] = score.coerceIn(0, 4)
                        }
                        map
                    }
                    StreakCalendarHeatmapCard(
                        streakDays = maxHabitStreak,
                        todayEpochDay = todayEpoch,
                        intensityByEpochDay = dailyIntensityMap
                    )
                }
            }
        }

        // 4B. LIFE SCORE, STREAKS & URGES BEATEN CHARTS (Additive Habit & Recovery Progress)
        item {
            val todayEpoch = remember { java.time.LocalDate.now().toEpochDay() }
            val waterByDay = remember(waterEntries) {
                waterEntries.groupBy { it.dateEpochDay }.mapValues { (_, list) -> list.sumOf { it.amountMl } }
            }
            val stepsByDay = remember(stepEntries) { stepEntries.associateBy { it.dateEpochDay } }
            val lifeScoreHistory = remember(
                todayEpoch, takeCount, profile, allDiary, waterByDay, stepsByDay, workoutSessions, habitSnapshot
            ) {
                com.example.habits.LifeScoreEngine.calculateLifeScoreHistory(
                    todayEpochDay = todayEpoch,
                    daysCount = takeCount,
                    profile = profile,
                    allDiary = allDiary,
                    waterByDay = waterByDay,
                    stepsByDay = stepsByDay,
                    workouts = workoutSessions,
                    vault = habitSnapshot
                )
            }
            val urgesBeatenDaily = remember(habitSnapshot.urgeRescueLogs, todayEpoch, takeCount) {
                val grouped = habitSnapshot.urgeRescueLogs.filter { it.beaten }.groupBy { it.dateEpochDay }
                (takeCount - 1 downTo 0).map { offset ->
                    (grouped[todayEpoch - offset]?.size ?: 0).toFloat()
                }
            }
            val totalUrgesBeaten = habitSnapshot.urgeRescueLogs.count { it.beaten }
            val topQuitDays = habitSnapshot.quitHabits.maxOfOrNull { it.currentStreakDays() } ?: 0
            val topGrowDays = habitSnapshot.growHabits.maxOfOrNull { it.currentStreak(todayEpoch) } ?: 0

            Column(verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)) {
                AnalyticsBarChartCard(
                    title = "Life Score ($selectedRange)",
                    subtitle = "Today ${lifeScoreToday.totalScore}/100 (${lifeScoreToday.statusLabel})",
                    values = lifeScoreHistory,
                    barColor = FitLifeTheme.colors.accent,
                    emptyMessage = "Log workouts, meals, steps, or habits to build your Life Score trend"
                )

                FitLifeCard {
                    Text("Habit Transformation Streaks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FitLifeTheme.colors.surfaceRaised)
                                .padding(12.dp)
                        ) {
                            Text("${topQuitDays}d", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = FitLifeTheme.colors.accentForText)
                            Text("Top Quit Streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FitLifeTheme.colors.surfaceRaised)
                                .padding(12.dp)
                        ) {
                            Text("${topGrowDays}d", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = FitLifeTheme.colors.chartSecondary)
                            Text("Top Grow Streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FitLifeTheme.colors.surfaceRaised)
                                .padding(12.dp)
                        ) {
                            Text("$totalUrgesBeaten", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = FitLifeTheme.colors.accentForText)
                            Text("Urges Beaten", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                AnalyticsBarChartCard(
                    title = "Urges Beaten ($selectedRange)",
                    subtitle = "$totalUrgesBeaten total urges overcome via Urge SOS",
                    values = urgesBeatenDaily,
                    barColor = FitLifeTheme.colors.error,
                    emptyMessage = "Complete an Urge SOS reset in Quit tab to track urges beaten"
                )
            }
        }

        // Section spacing before Milestones & Badges
        item {
            Spacer(Modifier.height(12.dp))
            val decStepsProgress = (totalStepsAllTime.toFloat() / 200000f).coerceIn(0.05f, 1f)
            FitLifeCard(onClick = onOpenChallengesTab) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Monthly step goal",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${String.format(Locale.US, "%,d", totalStepsAllTime)} / 200,000 steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Open challenges",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { decStepsProgress },
                    color = FitLifeTheme.colors.accent,
                    trackColor = FitLifeTheme.colors.surfaceRaised,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }
        }

        // 6. 60+ Badges Row (4 primary badges + "See all 62 Badges")
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Badges ($unlockedCount/${achievements.size} Unlocked)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Level ${levelInfo.level} ${levelInfo.title} → Level 50 Legend (${levelInfo.currentXp} XP)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showAllBadgesAndTrends = !showAllBadgesAndTrends }) {
                        Text(
                            text = if (showAllBadgesAndTrends) "Show less" else "See all ${achievements.size}",
                            color = MintPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Compact row of 4 key badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val featuredFour = listOfNotNull(
                        achievements.firstOrNull { it.title == "10K Step Day" },
                        achievements.firstOrNull { it.title == "7-Day Step Streak" },
                        achievements.firstOrNull { it.title == "100K Step Week" },
                        achievements.firstOrNull { it.title == "1M Total Steps" }
                    ).ifEmpty { achievements.take(4) }

                    featuredFour.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (badge.isUnlocked) MintPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (badge.isUnlocked) MintPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (badge.isUnlocked) Modifier.bounceClick { celebratingBadge = badge }
                                    else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (badge.isUnlocked) MintPrimary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (badge.isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (badge.isUnlocked) DeepObsidian else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (badge.isUnlocked) MintPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (showAllBadgesAndTrends) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        achievements.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { badge ->
                                    val progress = (badge.currentVal.toFloat() / badge.targetVal.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (badge.isUnlocked) MintPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (badge.isUnlocked) MintPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .then(
                                                if (badge.isUnlocked) Modifier.bounceClick { celebratingBadge = badge }
                                                else Modifier
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = badge.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = if (badge.isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = if (badge.isUnlocked) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = badge.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                color = MintPrimary,
                                                trackColor = MintPrimary.copy(alpha = 0.16f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAllBadgesAndTrends) {
            item {
                val waterByDay = waterEntries
                    .groupBy { it.dateEpochDay }
                    .entries
                    .sortedBy { it.key }
                    .takeLast(takeCount)
                    .map { it.value.sumOf { w -> w.amountMl }.toFloat() }

                AnalyticsBarChartCard(
                    title = "Hydration Trend (ml)",
                    subtitle = "Daily water intake vs ${profile.waterGoalMl} ml goal",
                    values = waterByDay,
                    barColor = WaterColor,
                    emptyMessage = "Tap +250ml on Home to see your hydration trend"
                )
            }

            item {
                val workoutCalValues = workoutSessions
                    .take(takeCount)
                    .reversed()
                    .map { it.caloriesBurned.toFloat() }

                AnalyticsBarChartCard(
                    title = "Workouts Burned Trend (kcal)",
                    subtitle = "$totalWorkouts completed session(s) • ${sleepEntries.size} sleep logs",
                    values = workoutCalValues,
                    barColor = CarbsColor,
                    emptyMessage = "Complete your first workout to see your training trend"
                )
            }
        }
    }

    if (showWeeklyStoryModal) {
        val oldestWeight = weightEntries.minByOrNull { it.dateEpochDay }?.weightKg ?: profile.currentWeightKg
        val weightDelta = profile.currentWeightKg - oldestWeight
        val weeklyBurn = workoutSessions.take(7).sumOf { it.caloriesBurned }
        WeeklyStoryRecapModal(
            userName = com.example.data.repository.effectiveProfileDisplayName(
                profileName = profile.name,
                profileEmail = profile.email
            ),
            weeklySteps = last7DaysSteps,
            bestDaySteps = maxDailySteps,
            weeklyWorkouts = workoutSessions.take(7).size,
            weeklyCaloriesBurned = weeklyBurn,
            weightChangeKg = weightDelta,
            currentStreakDays = maxOf(stepGoalStreakDays, maxHabitStreak, 1),
            levelInfo = levelInfo,
            onDismiss = { showWeeklyStoryModal = false }
        )
    }

    celebratingBadge?.let { badge ->
        FitLifeCelebrationModal(
            type = CelebrationType.BADGE_UNLOCKED,
            title = badge.title,
            subtitle = badge.description,
            highlightMetric = "${badge.currentVal} / ${badge.targetVal}",
            highlightLabel = "ACHIEVEMENT UNLOCKED",
            onDismiss = { celebratingBadge = null }
        )
    }
}

@Composable
private fun ChallengesAndFriendsSubScreen(viewModel: FitLifeViewModel) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val profile by viewModel.userProfile.collectAsState()
    val activeChallenges by viewModel.activeChallengeIds.collectAsState()
    val waterEntries by viewModel.waterEntries.collectAsState()
    val stepEntries by viewModel.stepEntries.collectAsState()
    val workoutSessions by viewModel.workoutSessions.collectAsState()
    val allDiary by viewModel.allDiaryEntries.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val referredCount by viewModel.referredFriendsCount.collectAsState()
    val proClaimed by viewModel.referralProMonthClaimed.collectAsState()

    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showCreateGroupChallengeDialog by remember { mutableStateOf(false) }
    var customFriends by remember {
        mutableStateOf(
            viewModel.prefs.customFriendsListRaw.split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
        )
    }
    var customChallengeTitles by remember {
        mutableStateOf(
            viewModel.prefs.customGroupChallengesRaw.split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
        )
    }
    var cheersRefreshKey by remember { mutableIntStateOf(0) }

    val totalWaterMl = waterEntries.sumOf { it.amountMl }
    val totalSteps = stepEntries.sumOf { it.steps }
    val weeklyUserSteps = stepEntries.take(7).sumOf { it.steps }.coerceAtLeast(18400)
    val totalWorkouts = workoutSessions.size
    val bestStreak = habits.maxOfOrNull { it.currentStreak } ?: 3
    val userXp = (allDiary.size * 25) + ((totalWaterMl / 250) * 15) + (totalWorkouts * 120) + ((totalSteps / 500) * 10) + 420

    val challenges = remember(totalWaterMl, totalSteps, totalWorkouts, allDiary.size, customChallengeTitles) {
        val base = mutableListOf(
            CommunityChallengeItem(
                id = "dec_200k_steps",
                title = "December 200K Steps Challenge 🏅",
                durationLabel = "Monthly Special",
                description = "Walk 200,000 steps this month to unlock the exclusive December 200K Club badge.",
                participants = 4820,
                progressFraction = (totalSteps.toFloat() / 200000f).coerceIn(0.14f, 1f)
            ),
            CommunityChallengeItem(
                id = "7d_10k_steps",
                title = "7-Day 10,000 Steps Sprint 👟",
                durationLabel = "7 Days",
                description = "Walk 70,000 steps this week with daily brisk walks.",
                participants = 1950,
                progressFraction = (weeklyUserSteps.toFloat() / 70000f).coerceIn(0.18f, 1f)
            ),
            CommunityChallengeItem(
                id = "30d_desi_fatloss",
                title = "30-Day Desi Fat Loss Challenge 🇵🇰",
                durationLabel = "30 Days",
                description = "Stay within your daily calorie ring while enjoying portioned home-cooked Pakistani meals.",
                participants = 2890,
                progressFraction = (allDiary.size.toFloat() / 30f).coerceIn(0.15f, 1f)
            ),
            CommunityChallengeItem(
                id = "7d_hydration",
                title = "7-Day Hydration Streak 💧",
                durationLabel = "7 Days",
                description = "Hit your daily water target for 7 consecutive days.",
                participants = 1420,
                progressFraction = (totalWaterMl.toFloat() / (profile.waterGoalMl * 7).coerceAtLeast(1)).coerceIn(0.15f, 1f)
            )
        )
        customChallengeTitles.forEachIndexed { idx, title ->
            base.add(
                0,
                CommunityChallengeItem(
                    id = "custom_group_$idx",
                    title = "$title (Group Challenge)",
                    durationLabel = "7 Days • Friends",
                    description = "Custom group step & workout sprint created by ${profile.name}.",
                    participants = 6 + idx,
                    progressFraction = 0.45f
                )
            )
        }
        base
    }

    val leaderboard = remember(profile.name, weeklyUserSteps, userXp, bestStreak, customFriends, cheersRefreshKey) {
        val baseFriends = mutableListOf(
            FriendLeaderboardEntry(1, "Hamza K. (Lahore)", "Lvl 9 • 200K Club", 62400, 2140, 14),
            FriendLeaderboardEntry(2, "Ayesha M. (Karachi)", "Lvl 8 • Hydration Pro", 54800, 1820, 11),
            FriendLeaderboardEntry(
                3,
                "${
                    com.example.data.repository.effectiveProfileDisplayName(
                        profileName = profile.name,
                        profileEmail = profile.email
                    )
                } (You)",
                "Active Athlete",
                weeklyUserSteps,
                userXp,
                bestStreak,
                isCurrentUser = true
            ),
            FriendLeaderboardEntry(4, "Bilal R. (Islamabad)", "Lvl 6 • Strength Builder", 41200, 1190, 6),
            FriendLeaderboardEntry(5, "Zainab S. (Rawalpindi)", "Lvl 5 • 10K Walker", 36900, 940, 5)
        )
        customFriends.forEachIndexed { idx, fName ->
            baseFriends.add(
                FriendLeaderboardEntry(
                    rank = 6 + idx,
                    name = fName,
                    badge = "Friend Code Connected",
                    weeklySteps = 44500 + (idx * 3100),
                    xp = 1350 + (idx * 180),
                    streakDays = 7 + idx
                )
            )
        }
        baseFriends.sortedByDescending { it.weeklySteps }.mapIndexed { idx, item -> item.copy(rank = idx + 1) }
    }

    val personalInviteCode = remember(profile.name) {
        val prefix = profile.name.take(3).uppercase(Locale.US).ifBlank { "FIT" }
        "$prefix-8492"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. REFERRAL CARD: "Invite 3 friends -> 1 month Pro free"
        item {
            FitLifeCard(borderColor = MintPrimary.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invite 3 Friends → 1 Month Pro Free",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (proClaimed) {
                                "Reward Unlocked! 1 Month of FitLife Pro is active on your account."
                            } else {
                                "$referredCount of 3 friends joined • Your invite code: $personalInviteCode"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MintPrimary.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "$referredCount/3",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MintPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { (referredCount.toFloat() / 3f).coerceIn(0f, 1f) },
                    color = MintPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitLifePrimaryButton(
                        text = "Invite via WhatsApp",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            viewModel.recordReferralInviteAndCheckProReward()
                            val inviteMsg = "Join me on FitLife! Use my friend code $personalInviteCode to compare weekly steps and streaks: https://fitlife.app/join?code=$personalInviteCode"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, inviteMsg)
                            }
                            context.startActivity(Intent.createChooser(intent, "Invite Friends to FitLife"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FitLifeOutlinedButton(
                        text = "Add by Code",
                        icon = Icons.Rounded.PersonAdd,
                        onClick = { showAddFriendDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. WEEKLY STEPS LEADERBOARD AMONG FRIENDS + SEND "CHEERS" 👏
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Weekly Steps Leaderboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "See friends' streaks & step counts • Tap 👏 to send cheers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            shareFitLifeGraphicCard(
                                context = context,
                                cardTitle = "Weekly Steps Leaderboard",
                                headlineStat = "${String.format(Locale.US, "%,d", weeklyUserSteps)} Steps",
                                subtitleLine = "Code: $personalInviteCode • 🔥 ${bestStreak}d Streak",
                                metrics = listOf(
                                    "Your Rank" to "#${leaderboard.firstOrNull { it.isCurrentUser }?.rank ?: 3}",
                                    "Active Friends" to "${leaderboard.size} athletes",
                                    "Streak" to "$bestStreak days",
                                    "Total XP" to "$userXp XP"
                                ),
                                userName = com.example.data.repository.effectiveProfileDisplayName(
                                    profileName = profile.name,
                                    profileEmail = profile.email
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share Leaderboard", tint = MintPrimary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    leaderboard.forEach { entry ->
                        val cheersCount = remember(entry.name, cheersRefreshKey) {
                            viewModel.prefs.getFriendCheers(entry.name)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (entry.isCurrentUser) MintPrimary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (entry.isCurrentUser) BorderStroke(1.dp, MintPrimary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (entry.rank <= 3) MintPrimary else MaterialTheme.colorScheme.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${entry.rank}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (entry.rank <= 3) DeepObsidian else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%,d", entry.weeklySteps)} steps • 🔥 ${entry.streakDays}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Send "Cheers" 👏 button
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MintPrimary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val updatedCheers = viewModel.prefs.incrementFriendCheers(entry.name)
                                            cheersRefreshKey++
                                            viewModel.showBanner("Sent cheers 👏 to ${entry.name}! ($updatedCheers cheers)")
                                        }
                                ) {
                                    Text(
                                        text = "👏 $cheersCount",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MintPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. GROUP CHALLENGES HEADER + CREATE CHALLENGE & INVITE VIA WHATSAPP
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Group & Monthly Challenges",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create a group step or workout challenge and invite friends via WhatsApp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FitLifePrimaryButton(
                    text = "Create Group Challenge",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateGroupChallengeDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(challenges, key = { it.id }) { ch ->
            val joined = activeChallenges.contains(ch.id)
            FitLifeCard(
                borderColor = if (joined) MintPrimary else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${ch.durationLabel} • ${ch.participants} members active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintPrimary
                        )
                    }
                    if (joined) {
                        FitLifeOutlinedButton(
                            text = "Joined ✓",
                            onClick = { viewModel.toggleChallengeEnrollment(ch.id) }
                        )
                    } else {
                        FitLifePrimaryButton(
                            text = "Join",
                            onClick = { viewModel.toggleChallengeEnrollment(ch.id) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    ch.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { ch.progressFraction },
                    color = MintPrimary,
                    trackColor = MintPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progress: ${(ch.progressFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = {
                            shareFitLifeGraphicCard(
                                context = context,
                                cardTitle = ch.title,
                                headlineStat = "${(ch.progressFraction * 100).toInt()}% Complete",
                                subtitleLine = "Join our group challenge on FitLife (Code: $personalInviteCode)",
                                metrics = listOf(
                                    "Duration" to ch.durationLabel,
                                    "Members" to "${ch.participants} active",
                                    "Host" to com.example.data.repository.effectiveProfileDisplayName(
                                        profileName = profile.name,
                                        profileEmail = profile.email
                                    ),
                                    "Invite Code" to personalInviteCode
                                ),
                                userName = com.example.data.repository.effectiveProfileDisplayName(
                                    profileName = profile.name,
                                    profileEmail = profile.email
                                ),
                                preferWhatsApp = true
                            )
                        }
                    ) {
                        Text("Invite on WhatsApp →", color = MintPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    // Add Friend by Invite Code / Link Dialog
    if (showAddFriendDialog) {
        var friendNameInput by remember { mutableStateOf("") }
        var friendCodeInput by remember { mutableStateOf("FIT-") }
        AlertDialog(
            onDismissRequest = { showAddFriendDialog = false },
            title = { Text("Add Friend by Code or Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Your personal code is $personalInviteCode. Enter a friend's name and FitLife invite code below:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = friendNameInput,
                        onValueChange = { friendNameInput = it },
                        label = { Text("Friend's Name (e.g. Usman T.)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { friendCodeInput = it },
                        label = { Text("Invite Code (e.g. FIT-4920)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Add Friend",
                    onClick = {
                        val cleanName = friendNameInput.trim().ifBlank { "Usman T." }
                        val updated = (customFriends + "$cleanName (${friendCodeInput.trim()})").distinct()
                        customFriends = updated
                        viewModel.prefs.customFriendsListRaw = updated.joinToString("|")
                        showAddFriendDialog = false
                        viewModel.showBanner("$cleanName added to your Weekly Steps Leaderboard!")
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddFriendDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Create Group Challenge & Invite via WhatsApp Dialog
    if (showCreateGroupChallengeDialog) {
        var challengeTitleInput by remember { mutableStateOf("Weekend 30K Steps Clash") }
        AlertDialog(
            onDismissRequest = { showCreateGroupChallengeDialog = false },
            title = { Text("Create Group Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = challengeTitleInput,
                        onValueChange = { challengeTitleInput = it },
                        label = { Text("Challenge Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "After creating, you can invite friends directly via WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Create & Invite",
                    onClick = {
                        val title = challengeTitleInput.trim().ifBlank { "Weekend 30K Steps Clash" }
                        val updated = (listOf(title) + customChallengeTitles).distinct()
                        customChallengeTitles = updated
                        viewModel.prefs.customGroupChallengesRaw = updated.joinToString("|")
                        viewModel.toggleChallengeJoined("custom_group_0", title)
                        showCreateGroupChallengeDialog = false
                        shareFitLifeGraphicCard(
                            context = context,
                            cardTitle = title,
                            headlineStat = "7-Day Group Sprint",
                            subtitleLine = "Created by ${profile.name} • Code: $personalInviteCode",
                            metrics = listOf(
                                "Target" to "30,000 steps",
                                "Duration" to "7 Days",
                                "Join Code" to personalInviteCode,
                                "Reward" to "+500 XP"
                            ),
                            userName = com.example.data.repository.effectiveProfileDisplayName(
                                profileName = profile.name,
                                profileEmail = profile.email
                            ),
                            preferWhatsApp = true
                        )
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupChallengeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WeightLineChartWithTargetCard(
    currentWeightKg: Double,
    targetWeightKg: Double,
    values: List<Float>
) {
    val chartPoints = if (values.size >= 2) {
        values
    } else {
        listOf(
            currentWeightKg.toFloat() + 1.2f,
            currentWeightKg.toFloat() + 0.8f,
            currentWeightKg.toFloat() + 0.4f,
            currentWeightKg.toFloat()
        )
    }

    FitLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Weight Line Chart & Target Line", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Current: ${String.format(Locale.US, "%.1f", currentWeightKg)} kg • Target: ${String.format(Locale.US, "%.1f", targetWeightKg)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ProteinColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "Goal ${String.format(Locale.US, "%.1f", targetWeightKg)} kg",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ProteinColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        var animateLine by remember(chartPoints) { mutableStateOf(false) }
        LaunchedEffect(chartPoints) { animateLine = true }
        val revealProg by animateFloatAsState(
            targetValue = if (animateLine) 1f else 0f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            label = "weight_chart_reveal"
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            val allNums = chartPoints + targetWeightKg.toFloat()
            val minW = (allNums.minOrNull() ?: 50f) - 2f
            val maxW = (allNums.maxOrNull() ?: 90f) + 2f
            val span = (maxW - minW).coerceAtLeast(1f)

            val targetRatio = ((targetWeightKg.toFloat() - minW) / span).coerceIn(0f, 1f)
            val targetY = size.height - (targetRatio * size.height * 0.85f) - size.height * 0.07f
            drawLine(
                color = MintPrimary.copy(alpha = 0.7f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )

            val path = Path()
            val stepX = size.width / (chartPoints.size - 1).coerceAtLeast(1)
            val visibleIdxLimit = (chartPoints.size - 1).toFloat() * revealProg
            chartPoints.forEachIndexed { idx, w ->
                val ratio = ((w - minW) / span).coerceIn(0f, 1f)
                val x = idx * stepX
                val y = size.height - (ratio * size.height * 0.85f) - size.height * 0.07f
                if (idx == 0) path.moveTo(x, y) else if (idx <= visibleIdxLimit + 0.01f) path.lineTo(x, y)
                if (idx <= visibleIdxLimit + 0.1f) {
                    drawCircle(
                        color = ProteinColor,
                        radius = 9f,
                        center = Offset(x, y)
                    )
                }
            }
            drawPath(
                path = path,
                color = ProteinColor,
                style = Stroke(width = 5f)
            )
        }
    }
}

@Composable
private fun AnalyticsBarChartCard(
    title: String,
    subtitle: String,
    values: List<Float>,
    barColor: Color,
    emptyMessage: String
) {
    if (values.isEmpty()) {
        FitLifeEmptyStateCard(
            illustrationType = FitLifeEmptyIllustration.PROGRESS,
            title = title,
            subtitle = emptyMessage
        )
        return
    }
    var animateBars by remember(values) { mutableStateOf(false) }
    LaunchedEffect(values) { animateBars = true }
    val fillProgress by animateFloatAsState(
        targetValue = if (animateBars) 1f else 0.06f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "analytics_bar_fill"
    )

    FitLifeCard {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(top = 8.dp)
        ) {
            val count = values.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.55f).coerceAtMost(42.dp.toPx())
            values.forEachIndexed { idx, v ->
                val ratio = (v / maxVal).coerceIn(0.08f, 1f)
                val barH = size.height * ratio * fillProgress
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            values.forEach { v ->
                Text("${v.toInt()}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun StreakCalendarHeatmapCard(
    streakDays: Int,
    todayEpochDay: Long,
    intensityByEpochDay: Map<Long, Int>
) {
    val activeDaysCount = intensityByEpochDay.values.count { it > 0 }
    FitLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ElectricLime.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = ElectricLime,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Streak Calendar Heatmap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$activeDaysCount active days in last 4 weeks • ${streakDays}d current streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Day headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // 4 weeks x 7 days grid (oldest at top-left, today at bottom-right)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (dayIdx in 0 until 7) {
                        val offsetFromToday = (3 - week) * 7 + (6 - dayIdx)
                        val epochDay = todayEpochDay - offsetFromToday
                        val score = intensityByEpochDay[epochDay] ?: 0
                        val cellColor = when {
                            score <= 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            score == 1 -> ElectricLime.copy(alpha = 0.28f)
                            score == 2 -> ElectricLime.copy(alpha = 0.52f)
                            score == 3 -> ElectricLime.copy(alpha = 0.78f)
                            else -> ElectricLime
                        }
                        val isToday = offsetFromToday == 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.25f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (score >= 3) ElectricLimeOnPrimary else ElectricLime)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Less",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            listOf(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ElectricLime.copy(alpha = 0.28f),
                ElectricLime.copy(alpha = 0.55f),
                ElectricLime
            ).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(swatch)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
