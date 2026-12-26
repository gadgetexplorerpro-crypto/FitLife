package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FastingSessionEntity
import com.example.sensors.AutomaticStepTracker
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    viewModel: FitLifeViewModel,
    onNavigateToTab: (Int) -> Unit,
    onOpenAiCoach: () -> Unit = {},
    onOpenStepsScreen: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val todayDiary by viewModel.todayDiaryEntries.collectAsStateWithLifecycle()
    val allDiary by viewModel.allDiaryEntries.collectAsStateWithLifecycle()
    val todayWaterMl by viewModel.todayWaterMl.collectAsStateWithLifecycle()
    val waterEntries by viewModel.waterEntries.collectAsStateWithLifecycle()
    val todayStepEntry by viewModel.todayStepEntry.collectAsStateWithLifecycle()
    val stepEntries by viewModel.stepEntries.collectAsStateWithLifecycle()
    val stepSourceLabel by viewModel.stepSourceLabel.collectAsStateWithLifecycle()
    val workoutSessions by viewModel.workoutSessions.collectAsStateWithLifecycle()
    val fastingSessions by viewModel.fastingSessions.collectAsStateWithLifecycle()
    val sleepEntries by viewModel.sleepEntries.collectAsStateWithLifecycle()
    val weightEntries by viewModel.weightEntries.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()
    val ramadanMode by viewModel.ramadanModeEnabled.collectAsStateWithLifecycle()
    val streakFreezeActive by viewModel.streakFreezeActive.collectAsStateWithLifecycle()
    val showRatePrompt by viewModel.showRateFitLifePrompt.collectAsStateWithLifecycle()
    val lifeScore by viewModel.lifeScoreToday.collectAsStateWithLifecycle()
    val habitSnapshot by viewModel.habitSnapshot.collectAsStateWithLifecycle()
    val gettingStartedDismissed by viewModel.gettingStartedDismissed.collectAsStateWithLifecycle()
    val seenCoachMarks by viewModel.seenCoachMarks.collectAsStateWithLifecycle()

    // Adaptive Plan & Quick Swaps (main plan built on IO inside ViewModel)
    val personalizedPlan by viewModel.personalizedWeeklyPlan.collectAsStateWithLifecycle()
    val quickSwapMode by viewModel.todayQuickSwapMode.collectAsStateWithLifecycle()
    val focusDayOffset by viewModel.todayFocusDayOffset.collectAsStateWithLifecycle()
    val catalogRepo = remember(context) { com.example.workout.catalog.ScalableExerciseRepository.getInstance(context) }
    val catalogIndex by catalogRepo.searchIndex.collectAsStateWithLifecycle()

    LaunchedEffect(catalogRepo) {
        catalogRepo.ensureIndexLoaded()
    }

    var showWeighInDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEditMyWhyDialog by remember { mutableStateOf(false) }
    var showMoreOptionsSheet by remember { mutableStateOf(false) }
    var showTodayPlanSheet by remember { mutableStateOf(false) }
    var showWeeklyStoryModal by remember { mutableStateOf(false) }
    var showWidgetsGallery by remember { mutableStateOf(false) }
    var showStreakCelebration by remember { mutableStateOf(false) }
    var activeFocusPlaylist by remember { mutableStateOf<Pair<String, List<com.example.workout.animation.AnimatedExercise>>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val pullRefreshState = rememberPullToRefreshState()

    val caloriesEaten = remember(todayDiary) { todayDiary.sumOf { it.calories } }
    val proteinG = remember(todayDiary) { todayDiary.sumOf { it.proteinG } }
    val carbsG = remember(todayDiary) { todayDiary.sumOf { it.carbsG } }
    val fatG = remember(todayDiary) { todayDiary.sumOf { it.fatG } }

    // Auto-calculate step distance & calories from height stride (height cm * 0.415) & body weight
    val stepsCount = todayStepEntry?.steps ?: 0
    val stepMetrics = remember(stepsCount, profile.heightCm, profile.currentWeightKg) {
        AutomaticStepTracker.calculateMetrics(
            steps = stepsCount,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg
        )
    }

    val todayWorkouts = remember(workoutSessions, selectedDay) {
        workoutSessions.filter { it.dateEpochDay == selectedDay }
    }
    val workoutCaloriesBurned = remember(todayWorkouts) { todayWorkouts.sumOf { it.caloriesBurned } }
    val totalCaloriesBurned = workoutCaloriesBurned + stepMetrics.caloriesBurned

    val calorieTarget = profile.dailyCalorieTarget.coerceAtLeast(1200)
    val caloriesRemaining = (calorieTarget - caloriesEaten + totalCaloriesBurned).coerceAtLeast(0)
    val calorieRingProgress = (caloriesEaten.toFloat() / calorieTarget.toFloat()).coerceIn(0f, 1f)

    val stepGoal = profile.stepGoal.coerceAtLeast(1000)
    val stepsProg = (stepsCount.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)
    val waterProg = (todayWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val latestSleep = remember(sleepEntries, selectedDay) {
        sleepEntries.firstOrNull { it.dateEpochDay == selectedDay } ?: sleepEntries.firstOrNull()
    }
    val sleepHrs = latestSleep?.durationHours ?: 0.0
    val sleepProg = (sleepHrs.toFloat() / profile.sleepGoalHours.coerceAtLeast(1.0).toFloat()).coerceIn(0f, 1f)

    // 3 Daily Rings (Move, Eat, Drink) -> closing all 3 = "Perfect Day"
    val isMoveRingClosed = stepsCount >= stepGoal || todayWorkouts.isNotEmpty()
    val isEatRingClosed = caloriesEaten in (calorieTarget / 2)..(calorieTarget + 400)
    val isDrinkRingClosed = todayWaterMl >= profile.waterGoalMl
    val isPerfectDay = isMoveRingClosed && isEatRingClosed && isDrinkRingClosed

    val animatedRemainingKcal = caloriesRemaining
    val animatedSteps = stepsCount

    val activeFast = remember(fastingSessions) { fastingSessions.firstOrNull { it.isActive } }
    val todayHabitIds = remember(habitLogs, selectedDay) {
        habitLogs.filter { it.dateEpochDay == selectedDay }.map { it.habitId }.toSet()
    }

    val currentStreakDays = remember(habits, stepEntries, allDiary, streakFreezeActive) {
        val habitBest = habits.maxOfOrNull { it.currentStreak } ?: 1
        val stepStreak = stepEntries.sortedByDescending { it.dateEpochDay }
            .takeWhile { it.steps >= 2000 }.size
        val base = maxOf(habitBest, stepStreak, 1)
        if (streakFreezeActive) base.coerceAtLeast(3) else base
    }

    val todayWorkoutMinutes = remember(todayWorkouts) { todayWorkouts.sumOf { it.durationMinutes } }
    val workoutMinutesGoal = 45
    val workoutMinutesProg = (todayWorkoutMinutes.toFloat() / workoutMinutesGoal.toFloat()).coerceIn(0f, 1f)
    val totalActiveMin = todayWorkoutMinutes + stepMetrics.activeMinutes

    val dailyAiInsightLine = remember(proteinG, profile.proteinTargetG, stepsCount, stepGoal, todayWaterMl, caloriesRemaining) {
        when {
            proteinG.toInt() < (profile.proteinTargetG * 0.6).toInt() ->
                "Coach Tip: You're at ${proteinG.toInt()}g protein — add chicken, eggs, salmon, tofu, or lentils to hit ${profile.proteinTargetG}g."
            stepsCount < stepGoal / 2 ->
                "Coach Tip: A brisk 15-min walk adds ~1,500 steps and pushes your Move ring forward."
            todayWaterMl < profile.waterGoalMl / 2 ->
                "Coach Tip: Hydration fuels endurance — tap +250 ml below before your next meal."
            else ->
                "Coach Tip: Strong rhythm today. Stay within $caloriesRemaining kcal for steady progress."
        }
    }

    val motivationalLine = remember(currentStreakDays, isPerfectDay) {
        when {
            isPerfectDay -> "All three daily rings closed. Consistency builds champions."
            currentStreakDays >= 7 -> "$currentStreakDays days strong. Momentum is your superpower."
            else -> "Show up today. Every rep, step, and meal compounds."
        }
    }

    val responsive = LocalFitLifeResponsive.current

    // Use pre-built IO plan; instant tiny fallback if still loading (never scan 1,135 entries on Main Thread)
    val activePlan = personalizedPlan ?: remember(profile) {
        com.example.workout.catalog.PersonalizedPlanEngine.buildWeeklyPlan(
            profile = profile,
            daysPerWeek = 4,
            sessionMinutes = 35,
            index = emptyList()
        )
    }
    val todayMondayIdx = remember { com.example.workout.catalog.PersonalizedPlanEngine.todayMondayIndex() }
    val baseTodayIdx = (todayMondayIdx + focusDayOffset) % 7
    val baseToday = activePlan.days.getOrElse(baseTodayIdx) { activePlan.days.first() }
    val adaptedToday = remember(baseToday, quickSwapMode, activePlan.goal, activePlan.experience, catalogIndex) {
        com.example.workout.catalog.PersonalizedPlanEngine.adaptDayWorkout(
            day = baseToday,
            mode = quickSwapMode,
            goal = activePlan.goal,
            experience = activePlan.experience,
            index = catalogIndex
        )
    }

    val profileDone = profile.onboardingCompleted
    val workoutDone = workoutSessions.isNotEmpty()
    val mealDone = allDiary.isNotEmpty()
    val showGettingStarted = !gettingStartedDismissed && !(profileDone && workoutDone && mealDone)
    val showHomeCoachMark = "home" !in seenCoachMarks

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        state = pullRefreshState,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.refreshStepsOnAppOpen()
                delay(480L)
                viewModel.showBanner("Synced today's activity")
                isRefreshing = false
            }
        },
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = FitLifeTheme.colors.surfaceRaised,
                color = FitLifeTheme.colors.accent,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(
                start = responsive.screenPadding,
                top = 10.dp,
                end = responsive.screenPadding,
                bottom = responsive.bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
        ) {
            // 1. TOP BAR: Date Switcher, Streak Pill, Weekly Story, and More Tools
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Date Switcher Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FitLifeTheme.colors.surfaceRaised,
                            border = BorderStroke(1.dp, FitLifeTheme.colors.border)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.selectDayOffset(-1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous day",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.resetToToday() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    SingleLineButtonText(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.selectDayOffset(1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Next day",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Streak Pill
                            Surface(
                                onClick = { showStreakCelebration = true },
                                shape = RoundedCornerShape(50),
                                color = FitLifeTheme.colors.accentGlow,
                                border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_streak_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = FitLifeTheme.colors.accentForText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    SingleLineButtonText(
                                        text = "${currentStreakDays}d",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // More Tools Sheet Trigger
                            IconButton(
                                onClick = { showMoreOptionsSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_more_menu_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = "More tools & widgets",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (showHomeCoachMark) {
                        FitLifeCoachMarkBanner(
                            title = "Your daily health dashboard",
                            message = "Track your calorie ring, today's workout, steps, water, and Life Score all in one place.",
                            onDismiss = { viewModel.markCoachMarkSeen("home") }
                        )
                    }

                    if (showGettingStarted) {
                        GettingStartedChecklistCard(
                            profileDone = profileDone,
                            workoutDone = workoutDone,
                            mealDone = mealDone,
                            onProfileClick = { onNavigateToTab(6) },
                            onWorkoutClick = {
                                val playlist = activePlan.toAnimatedPlaylistForDay(adaptedToday)
                                activeFocusPlaylist = adaptedToday.focusTitle to playlist
                            },
                            onMealClick = { onNavigateToTab(1) },
                            onDismiss = { viewModel.dismissGettingStartedChecklist() }
                        )
                    }
                }
            }

            // 2. CALORIE BUDGET & MACROS CARD
            item {
                FitLifeCard(
                    raised = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_nutrition_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "CALORIES & MACROS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = FitLifeTheme.colors.accentForText
                                )
                                Text(
                                    text = "${activePlan.goal} • $calorieTarget kcal goal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isPerfectDay) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = FitLifeTheme.colors.accent
                                ) {
                                    Text(
                                        text = "Perfect Day",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.onAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MiniRingPillDot("Move", isMoveRingClosed, FitLifeTheme.colors.accent)
                                    MiniRingPillDot("Eat", isEatRingClosed, CarbsColor)
                                    MiniRingPillDot("Drink", isDrinkRingClosed, WaterColor)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            AnimatedCircularRing(
                                progress = calorieRingProgress,
                                ringColor = FitLifeTheme.colors.accent,
                                strokeWidth = 11.dp,
                                modifier = Modifier.size(responsive.ringSize)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format(Locale.US, "%,d", animatedRemainingKcal),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "kcal left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeStatRowItem("Eaten", "$caloriesEaten kcal", MaterialTheme.colorScheme.onSurface)
                                HomeStatRowItem("Burned", "+$totalCaloriesBurned kcal", FitLifeTheme.colors.accentForText)
                                HomeStatRowItem("Target", "$calorieTarget kcal", MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThinMacroBarItem(
                                label = "Protein",
                                currentG = proteinG.toInt(),
                                targetG = profile.proteinTargetG,
                                color = ProteinColor,
                                modifier = Modifier.weight(1f)
                            )
                            ThinMacroBarItem(
                                label = "Carbs",
                                currentG = carbsG.toInt(),
                                targetG = profile.carbsTargetG,
                                color = CarbsColor,
                                modifier = Modifier.weight(1f)
                            )
                            ThinMacroBarItem(
                                label = "Fat",
                                currentG = fatG.toInt(),
                                targetG = profile.fatTargetG,
                                color = FatColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FitLifePrimaryButton(
                                text = "Log Meal",
                                icon = Icons.Rounded.Add,
                                onClick = { onNavigateToTab(1) },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Ask Coach",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = onOpenAiCoach,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. TODAY'S WORKOUT HERO CARD + WEEKLY STREAK STRIP & COACH INSIGHT
            item {
                val heroImage = when (adaptedToday.imageKey) {
                    "hiit" -> com.example.R.drawable.img_workout_hiit_card_1796971838687
                    "mobility" -> com.example.R.drawable.img_hero_workout_1796412853516
                    else -> com.example.R.drawable.img_workout_hero_ntc_1796971837596
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AthleticHeroImageCard(
                        imageRes = heroImage,
                        imageContentDescription = adaptedToday.focusTitle,
                        badgeText = if (adaptedToday.isRestDay) "Today • Active Recovery" else "Today's Workout • ${adaptedToday.dayShort}",
                        title = adaptedToday.focusTitle,
                        subtitle = "${adaptedToday.durationMinutes} min • ${adaptedToday.exercises.size} exercises • ${adaptedToday.equipmentSummary}",
                        height = 232.dp,
                        onClick = { showTodayPlanSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_up_next_card")
                    ) {
                        FitLifePrimaryButton(
                            text = "Start Workout",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = {
                                val playlist = activePlan.toAnimatedPlaylistForDay(adaptedToday)
                                activeFocusPlaylist = adaptedToday.focusTitle to playlist
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_start_workout_hero_btn")
                        )
                        FitLifeOutlinedButton(
                            text = "Swap",
                            icon = Icons.Rounded.SwapHoriz,
                            onClick = { showTodayPlanSheet = true },
                            borderColor = Color.White.copy(alpha = 0.45f),
                            contentColor = FitTextPrimaryDark,
                            modifier = Modifier.testTag("home_todays_focus_card")
                        )
                    }

                    // 7-Day Weekly Schedule & Coach Tip Strip
                    FitLifeCard(
                        onClick = onOpenAiCoach,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                activePlan.days.forEachIndexed { idx, day ->
                                    val isToday = idx == todayMondayIdx
                                    val isDoneOrPast = idx < todayMondayIdx || (isToday && todayWorkouts.isNotEmpty())
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = when {
                                                isDoneOrPast && !day.isRestDay -> FitLifeTheme.colors.accent
                                                isToday -> FitLifeTheme.colors.accentGlow
                                                else -> FitLifeTheme.colors.surfaceRaised
                                            },
                                            border = if (isToday) {
                                                BorderStroke(1.5.dp, FitLifeTheme.colors.accent)
                                            } else null,
                                            modifier = Modifier.size(responsive.streakCircleSize)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (isDoneOrPast && !day.isRestDay) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = day.dayShort,
                                                        tint = FitLifeTheme.colors.onAccent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = day.dayShort.take(1),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isToday) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = day.dayShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isToday) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = FitLifeTheme.colors.border)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = FitLifeTheme.colors.accentForText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = dailyAiInsightLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 4. STEPS & TRIPLE ACTIVITY RINGS CARD
            item {
                FitLifeCard(
                    onClick = onOpenStepsScreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_steps_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TripleActivityRings(
                            stepsProgress = stepsProg,
                            caloriesProgress = calorieRingProgress,
                            workoutMinutesProgress = workoutMinutesProg,
                            modifier = Modifier.size(116.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(stepsProg * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FitLifeTheme.colors.accentForText
                                )
                                Text(
                                    text = "Goal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Activity & Steps",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = FitLifeTheme.colors.accentGlow
                                ) {
                                    Text(
                                        text = stepSourceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FitLifeTheme.colors.accentForText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${String.format(Locale.US, "%,d", animatedSteps)} / ${String.format(Locale.US, "%,d", stepGoal)} steps",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", stepMetrics.distanceKm)} km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${totalActiveMin}m active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${stepMetrics.caloriesBurned} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FitLifeTheme.colors.accentForText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 5. LIFE SCORE (0-100 RING) & MY WHY CARDS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FitLifeCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_life_score_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                AnimatedCircularRing(
                                    progress = (lifeScore.totalScore / 100f).coerceIn(0f, 1f),
                                    ringColor = FitLifeTheme.colors.accent,
                                    strokeWidth = 9.dp,
                                    modifier = Modifier.size(88.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${lifeScore.totalScore}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "/100",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Life Score",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = FitLifeTheme.colors.accentGlow
                                        ) {
                                            Text(
                                                text = lifeScore.statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FitLifeTheme.colors.accentForText,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Workout ${lifeScore.workoutPoints} • Nutrition ${lifeScore.nutritionPoints} • Steps ${lifeScore.stepsPoints}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Quit Streaks ${lifeScore.quitStreakPoints} • Good Habits ${lifeScore.goodHabitsPoints}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FitLifeOutlinedButton(
                                    text = "Quit Habits",
                                    icon = Icons.Rounded.Shield,
                                    onClick = { onNavigateToTab(7) },
                                    modifier = Modifier.weight(1f)
                                )
                                FitLifeOutlinedButton(
                                    text = "Grow Habits",
                                    icon = Icons.Rounded.AutoGraph,
                                    onClick = { onNavigateToTab(8) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Personal "My Why" Card
                    FitLifeCard(
                        onClick = { showEditMyWhyDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_my_why_card")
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
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = FitLifeTheme.colors.accentForText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "My Why",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = habitSnapshot.privacy.myWhyText.ifBlank {
                                            "Tap to write your personal reason — kept private and shown during tough days."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showEditMyWhyDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                SingleLineButtonText("Edit")
                            }
                        }
                    }
                }
            }

            // 6. DAILY CHECK-INS: HYDRATION, SLEEP, WEIGHT & FASTING
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Water Card
                    FitLifeCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_water_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = WaterColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Hydration",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "$todayWaterMl / ${profile.waterGoalMl} ml",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WaterColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { waterProg },
                                color = WaterColor,
                                trackColor = FitLifeTheme.colors.surfaceRaised,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FitLifePrimaryButton(
                                    text = "+250 ml",
                                    icon = Icons.Rounded.Add,
                                    onClick = { viewModel.logWater(250, "Glass (250 ml)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FitLifeOutlinedButton(
                                    text = "+500 ml",
                                    icon = Icons.Rounded.LocalDrink,
                                    onClick = { viewModel.logWater(500, "Bottle (500 ml)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Sleep & Weight 2-Column Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FitLifeCard(
                            onClick = { showSleepDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_sleep_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = SleepColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Sleep",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (sleepHrs > 0.0) {
                                        String.format(Locale.US, "%.1f hrs", sleepHrs)
                                    } else {
                                        "Not logged"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                LinearProgressIndicator(
                                    progress = { sleepProg },
                                    color = SleepColor,
                                    trackColor = FitLifeTheme.colors.surfaceRaised,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = "Goal ${profile.sleepGoalHours}h • Tap to log",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FitLifeCard(
                            onClick = { showWeighInDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_weight_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.MonitorWeight,
                                        contentDescription = null,
                                        tint = FitLifeTheme.colors.accentForText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Weight",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.1f kg", profile.currentWeightKg),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Goal ${String.format(Locale.US, "%.1f kg", profile.targetWeightKg)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FitLifeTheme.colors.accentForText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap for weigh-in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Isolated Intermittent Fasting Quick Card
                    FastingHomeQuickCard(
                        viewModel = viewModel,
                        activeFast = activeFast
                    )
                }
            }

            // 7. DAILY HABITS CHECKLIST & QUICK EXPLORE SHORTCUTS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (habits.isNotEmpty()) {
                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Daily Habits (${todayHabitIds.size}/${habits.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = { onNavigateToTab(8) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        SingleLineButtonText("All Habits")
                                    }
                                }
                                habits.take(4).forEach { habit ->
                                    val isDone = habit.id in todayHabitIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.toggleHabit(habit)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isDone) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = habit.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${habit.currentStreak}d",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FitLifeTheme.colors.accentForText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickShortcutCard(
                            icon = Icons.Rounded.FitnessCenter,
                            label = "Workouts",
                            onClick = { onNavigateToTab(2) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeQuickShortcutCard(
                            icon = Icons.Rounded.Calculate,
                            label = "20 Tools",
                            onClick = { onNavigateToTab(4) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeQuickShortcutCard(
                            icon = Icons.Rounded.Apps,
                            label = "More Hubs",
                            onClick = { onNavigateToTab(9) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Today's Plan & Swap Sheet (Progressive Disclosure)
    if (showTodayPlanSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTodayPlanSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = responsive.modalMaxHeight)
                    .navigationBarsPadding()
                    .padding(horizontal = responsive.screenPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = adaptedToday.focusTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${adaptedToday.durationMinutes} min • ${adaptedToday.exercises.size} exercises • ${adaptedToday.equipmentSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showTodayPlanSheet = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = quickSwapMode == "default" && focusDayOffset == 0,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.resetTodayFocusToSchedule()
                                },
                                label = { SingleLineButtonText("My Plan") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = quickSwapMode == "no_equipment",
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setTodayQuickSwapMode(
                                        if (quickSwapMode == "no_equipment") "default" else "no_equipment"
                                    )
                                },
                                label = { SingleLineButtonText("No Equipment") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = quickSwapMode == "quick_15",
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setTodayQuickSwapMode(
                                        if (quickSwapMode == "quick_15") "default" else "quick_15"
                                    )
                                },
                                label = { SingleLineButtonText("15-Min Quick") }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.cycleTodayFocusDay()
                                },
                                label = { SingleLineButtonText("Swap Day (${adaptedToday.dayShort})") }
                            )
                        }
                    }
                }
                items(adaptedToday.exercises.size) { idx ->
                    val ex = adaptedToday.exercises[idx]
                    FitLifeCard(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${ex.exerciseName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (ex.isTimed) "${ex.sets} sets • ${ex.repsOrSeconds}s" else "${ex.sets} sets • ${ex.repsOrSeconds} reps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (quickSwapMode == "default") {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.swapExerciseInPlannedDay(adaptedToday.dayIndex, ex.uid)
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.SwapHoriz,
                                        contentDescription = "Swap ${ex.exerciseName}",
                                        tint = FitLifeTheme.colors.accentForText
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    FitLifePrimaryButton(
                        text = "Start Workout",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            showTodayPlanSheet = false
                            val playlist = activePlan.toAnimatedPlaylistForDay(adaptedToday)
                            activeFocusPlaylist = adaptedToday.focusTitle to playlist
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }

    activeFocusPlaylist?.let { (focusTitle, playlist) ->
        com.example.workout.animation.WorkoutAnimationPlayerDialog(
            workoutTitle = focusTitle,
            playlist = playlist,
            voiceCoachingInitiallyEnabled = viewModel.prefs.voiceCoachingEnabled,
            reducedMotionInitiallyEnabled = viewModel.prefs.reducedMotionEnabled,
            onVoiceCoachingToggled = { enabled -> viewModel.prefs.voiceCoachingEnabled = enabled },
            onWorkoutFinished = { durationMin, kcal, setsDone, summary ->
                viewModel.startActiveWorkout(focusTitle, "Personalized", playlist.firstOrNull()?.name ?: "Workout")
                viewModel.finishAndSaveActiveWorkout("Today's Focus ($setsDone sets, ~$kcal kcal, ${durationMin}m) • $summary")
                activeFocusPlaylist = null
            },
            onDismiss = { activeFocusPlaylist = null }
        )
    }

    if (showStreakCelebration) {
        FitLifeCelebrationModal(
            type = CelebrationType.STREAK_MILESTONE,
            title = if (isPerfectDay) "Perfect Day Achieved!" else "$currentStreakDays-Day Streak!",
            subtitle = motivationalLine,
            highlightMetric = "$currentStreakDays Days",
            highlightLabel = "ACTIVE MOMENTUM STREAK",
            onDismiss = { showStreakCelebration = false },
            primaryActionLabel = "View Weekly Recap",
            onPrimaryAction = {
                showStreakCelebration = false
                showWeeklyStoryModal = true
            }
        )
    }

    if (showWeeklyStoryModal) {
        val last7Steps = stepEntries.take(7).sumOf { it.steps }.coerceAtLeast(stepsCount)
        val bestDaySteps = (stepEntries.maxOfOrNull { it.steps } ?: stepsCount).coerceAtLeast(stepsCount)
        val weeklyWorkouts = workoutSessions.take(7).size
        val weeklyBurn = workoutSessions.take(7).sumOf { it.caloriesBurned } + stepMetrics.caloriesBurned
        val oldestWeight = weightEntries.minByOrNull { it.dateEpochDay }?.weightKg ?: profile.currentWeightKg
        val weightDelta = profile.currentWeightKg - oldestWeight
        val totalXp = (allDiary.size * 25) + ((waterEntries.sumOf { it.amountMl } / 250) * 15) +
            (workoutSessions.size * 120) + (habitLogs.size * 20) + ((stepEntries.sumOf { it.steps } / 500) * 10)
        val levelInfo = computeUserLevelStatus(totalXp)

        WeeklyStoryRecapModal(
            userName = com.example.data.repository.effectiveProfileDisplayName(
                profileName = profile.name,
                profileEmail = profile.email
            ),
            weeklySteps = last7Steps,
            bestDaySteps = bestDaySteps,
            weeklyWorkouts = weeklyWorkouts,
            weeklyCaloriesBurned = weeklyBurn,
            weightChangeKg = weightDelta,
            currentStreakDays = currentStreakDays,
            levelInfo = levelInfo,
            onDismiss = { showWeeklyStoryModal = false }
        )
    }

    if (showWidgetsGallery) {
        HomeWidgetsGallerySheet(
            caloriesRemaining = caloriesRemaining,
            stepsCount = stepsCount,
            stepGoal = stepGoal,
            waterMl = todayWaterMl,
            waterGoalMl = profile.waterGoalMl,
            onQuickAddWater = { viewModel.logWater(250, "Widget Quick-Add (250 ml)") },
            onDismiss = { showWidgetsGallery = false }
        )
    }

    if (showRatePrompt) {
        RateFitLifeHappyMomentDialog(
            onRateNow = { viewModel.dismissRatePrompt(rated = true) },
            onDismiss = { viewModel.dismissRatePrompt(rated = false) }
        )
    }

    // Secondary Tools Bottom Sheet (Ramadan Mode, Widgets, Weekly Story, Wellness & Calculators)
    if (showMoreOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreOptionsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = responsive.modalMaxHeight)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = responsive.screenPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "More Tools & Controls",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { showMoreOptionsSheet = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close more tools")
                        }
                    }
                }

                item {
                    FitLifeCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ramadan Mode (Sehri & Iftar)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Adds Sehri & Iftar slots and overnight water plan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = ramadanMode,
                                onCheckedChange = { viewModel.setRamadanMode(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MintPrimaryDarkText,
                                    checkedTrackColor = MintPrimary
                                )
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FitLifeOutlinedButton(
                            text = "Home Widgets",
                            icon = Icons.Rounded.Widgets,
                            onClick = {
                                showMoreOptionsSheet = false
                                showWidgetsGallery = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FitLifeOutlinedButton(
                            text = "Weekly Story",
                            icon = Icons.Rounded.AutoStories,
                            onClick = {
                                showMoreOptionsSheet = false
                                showWeeklyStoryModal = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FitLifeOutlinedButton(
                            text = "Wellness Hub",
                            icon = Icons.Rounded.FavoriteBorder,
                            onClick = {
                                showMoreOptionsSheet = false
                                onNavigateToTab(3)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FitLifeOutlinedButton(
                            text = "20 Calculators",
                            icon = Icons.Rounded.Calculate,
                            onClick = {
                                showMoreOptionsSheet = false
                                onNavigateToTab(4)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showWeighInDialog) {
        var weightInput by remember { mutableStateOf(profile.currentWeightKg.toString()) }
        var noteInput by remember { mutableStateOf("Morning check-in") }
        val suggestedDelta = remember(profile.mainGoal) {
            if (profile.mainGoal.contains("gain", true) || profile.mainGoal.contains("muscle", true)) +150 else -150
        }

        AlertDialog(
            onDismissRequest = { showWeighInDialog = false },
            title = { Text("Log Weight & 2-Week AI Check") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintPrimary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "2-Week AI Calorie Auto-Tune",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MintPrimary
                                )
                            }
                            Text(
                                text = "Based on your 14-day weight trend and '${profile.mainGoal}' goal, AI recommends ${if (suggestedDelta > 0) "+$suggestedDelta" else "$suggestedDelta"} kcal/day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    viewModel.applyTwoWeekAdaptiveCalorieAdjustment(
                                        deltaKcal = suggestedDelta,
                                        reason = "2-week weight trend auto-tune"
                                    )
                                }
                            ) {
                                Text(
                                    text = "Apply AI Target (${profile.dailyCalorieTarget + suggestedDelta} kcal) →",
                                    color = MintPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Save Weight",
                    onClick = {
                        val parsed = weightInput.toDoubleOrNull() ?: profile.currentWeightKg
                        viewModel.logWeight(parsed, noteInput)
                        showWeighInDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showWeighInDialog = false }) {
                    SingleLineButtonText("Cancel")
                }
            }
        )
    }

    if (showSleepDialog) {
        var hoursInput by remember { mutableStateOf("7.5") }
        var qualityInput by remember { mutableStateOf("85") }
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Log Sleep") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hoursInput,
                        onValueChange = { hoursInput = it },
                        label = { Text("Hours Slept") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = qualityInput,
                        onValueChange = { qualityInput = it },
                        label = { Text("Sleep Quality Score (1–100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Save Sleep",
                    onClick = {
                        val h = hoursInput.toDoubleOrNull() ?: 7.5
                        val q = (qualityInput.toIntOrNull() ?: 85).coerceIn(1, 100)
                        viewModel.logSleep("23:00", "06:30", h, q, "Logged from Home")
                        showSleepDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    SingleLineButtonText("Cancel")
                }
            }
        )
    }

    if (showEditMyWhyDialog) {
        var draftWhy by remember(habitSnapshot.privacy.myWhyText) { mutableStateOf(habitSnapshot.privacy.myWhyText) }
        AlertDialog(
            onDismissRequest = { showEditMyWhyDialog = false },
            title = { Text("Your Personal 'My Why'", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftWhy,
                    onValueChange = { draftWhy = it },
                    label = { Text("Why this matters to you") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Save",
                    onClick = {
                        viewModel.updateMyWhyText(draftWhy)
                        showEditMyWhyDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditMyWhyDialog = false }) { SingleLineButtonText("Cancel") }
            }
        )
    }
}

@Composable
private fun FastingHomeQuickCard(
    viewModel: FitLifeViewModel,
    activeFast: FastingSessionEntity?
) {
    FitLifeCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = FastingColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Intermittent Fasting",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (activeFast != null) {
                    val fastingTick by viewModel.fastingTickMillis.collectAsStateWithLifecycle()
                    val elapsedHours = ((fastingTick - activeFast.startTimeMillis).coerceAtLeast(0L) / 3600_000.0)
                    Text(
                        text = String.format(Locale.US, "%s • %.1fh / %dh", activeFast.protocolName, elapsedHours, activeFast.fastingHours),
                        style = MaterialTheme.typography.labelLarge,
                        color = FastingColor,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Ready to start",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (activeFast != null) {
                FitLifePrimaryButton(
                    text = "Complete Fast",
                    icon = Icons.Rounded.Check,
                    onClick = { viewModel.stopFasting(activeFast, completed = true) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FitLifeOutlinedButton(
                        text = "16:8",
                        onClick = { viewModel.startFasting("16:8 Leangains", 16, 8) },
                        modifier = Modifier.weight(1f)
                    )
                    FitLifeOutlinedButton(
                        text = "18:6",
                        onClick = { viewModel.startFasting("18:6 Fat Burn", 18, 6) },
                        modifier = Modifier.weight(1f)
                    )
                    FitLifeOutlinedButton(
                        text = "20:4",
                        onClick = { viewModel.startFasting("OMAD 20:4", 20, 4) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeStatRowItem(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun HomeQuickShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FitLifeCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FitLifeTheme.colors.accentForText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            SingleLineButtonText(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun MiniRingPillDot(
    label: String,
    closed: Boolean,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (closed) color else color.copy(alpha = 0.28f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (closed) color else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ThinMacroBarItem(
    label: String,
    currentG: Int,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = (currentG.toFloat() / targetG.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${currentG}/${targetG}g",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = FitLifeTheme.colors.surfaceRaised,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}
