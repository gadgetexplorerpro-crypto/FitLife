package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensors.AutomaticStepTracker
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class StepBadgeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepsDetailScreen(
    viewModel: FitLifeViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val haptics = LocalHapticFeedback.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val todayStepEntry by viewModel.todayStepEntry.collectAsStateWithLifecycle()
    val allStepEntries by viewModel.stepEntries.collectAsStateWithLifecycle()
    val hourlyBuckets by viewModel.todayHourlySteps.collectAsStateWithLifecycle()
    val stepSourceLabel by viewModel.stepSourceLabel.collectAsStateWithLifecycle()
    val healthConnectConnected by viewModel.healthConnectConnected.collectAsStateWithLifecycle()

    LaunchedEffect(selectedDay, todayStepEntry?.steps) {
        viewModel.refreshHourlyStepsForSelectedDay()
    }

    var hasMotionPermission by remember { mutableStateOf(viewModel.hasMotionPermission()) }
    var showMotionExplanationSheet by remember { mutableStateOf(false) }
    var showAddStepsSheet by remember { mutableStateOf(false) }
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var chartTab by remember { mutableStateOf("Hourly") } // Hourly, Weekly, Monthly

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMotionPermission = granted
        viewModel.markMotionPermissionExplained(granted)
        showMotionExplanationSheet = false
    }

    val rawSteps = todayStepEntry?.steps ?: 0
    val animatedSteps by animateIntAsState(
        targetValue = rawSteps,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "steps_count_up"
    )

    val stepGoal = profile.stepGoal.coerceAtLeast(1000)
    val ringProgress = (rawSteps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)

    // Auto-calculate distance = steps * stride length (height cm * 0.415) & calories from weight
    val computedMetrics = remember(rawSteps, profile.heightCm, profile.currentWeightKg) {
        AutomaticStepTracker.calculateMetrics(
            steps = rawSteps,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg
        )
    }

    // Compute streak of goal days, best day, daily average, 7-day total, and lifetime total
    val stepMapByDay = remember(allStepEntries, selectedDay, rawSteps) {
        val map = allStepEntries.associate { it.dateEpochDay to it.steps }.toMutableMap()
        if (rawSteps > (map[selectedDay] ?: 0)) {
            map[selectedDay] = rawSteps
        }
        map
    }

    val goalStreakDays = remember(stepMapByDay, selectedDay, stepGoal) {
        var streak = 0
        var d = selectedDay
        while ((stepMapByDay[d] ?: 0) >= stepGoal) {
            streak++
            d--
        }
        if (streak == 0 && (stepMapByDay[selectedDay - 1] ?: 0) >= stepGoal) {
            var y = selectedDay - 1
            while ((stepMapByDay[y] ?: 0) >= stepGoal) {
                streak++
                y--
            }
        }
        streak
    }

    val bestDayEntry = remember(allStepEntries, todayStepEntry) {
        val list = if (todayStepEntry != null && allStepEntries.none { it.dateEpochDay == todayStepEntry?.dateEpochDay }) {
            allStepEntries + listOfNotNull(todayStepEntry)
        } else {
            allStepEntries
        }
        list.maxByOrNull { it.steps }
    }
    val bestDaySteps = maxOf(bestDayEntry?.steps ?: 0, rawSteps)

    val last7DaysSteps = remember(stepMapByDay, selectedDay) {
        (6 downTo 0).map { offset ->
            val day = selectedDay - offset
            day to (stepMapByDay[day] ?: 0)
        }
    }

    val last30DaysSteps = remember(stepMapByDay, selectedDay) {
        (29 downTo 0).map { offset ->
            val day = selectedDay - offset
            day to (stepMapByDay[day] ?: 0)
        }
    }

    val weeklyTotalSteps = last7DaysSteps.sumOf { it.second }
    val activeDaysValues = stepMapByDay.values.filter { it > 0 }
    val dailyAverageSteps = if (activeDaysValues.isNotEmpty()) {
        activeDaysValues.sum() / activeDaysValues.size
    } else {
        rawSteps
    }
    val lifetimeTotalSteps = stepMapByDay.values.sum()

    // Smart goal: suggest raising by +500 if user hits goal 5 days in a row
    val showSmartGoalSuggestion = goalStreakDays >= 5

    val stepBadges = remember(bestDaySteps, goalStreakDays, weeklyTotalSteps, lifetimeTotalSteps) {
        listOf(
            StepBadgeItem(
                id = "10k_day",
                title = "10K Day",
                subtitle = "Walk 10,000 steps in a day",
                unlocked = bestDaySteps >= 10_000,
                progressLabel = "${String.format(Locale.US, "%,d", bestDaySteps.coerceAtMost(10_000))} / 10,000"
            ),
            StepBadgeItem(
                id = "7d_streak",
                title = "7-Day Streak",
                subtitle = "Hit step goal 7 days in a row",
                unlocked = goalStreakDays >= 7,
                progressLabel = "${goalStreakDays.coerceAtMost(7)} / 7 days"
            ),
            StepBadgeItem(
                id = "100k_week",
                title = "100K Week",
                subtitle = "Walk 100,000 steps in 7 days",
                unlocked = weeklyTotalSteps >= 100_000,
                progressLabel = "${String.format(Locale.US, "%,d", weeklyTotalSteps.coerceAtMost(100_000))} / 100K"
            ),
            StepBadgeItem(
                id = "1m_total",
                title = "1M Total Steps",
                subtitle = "Reach 1,000,000 lifetime steps",
                unlocked = lifetimeTotalSteps >= 1_000_000,
                progressLabel = "${String.format(Locale.US, "%,d", lifetimeTotalSteps)} / 1M"
            )
        )
    }

    val responsive = LocalFitLifeResponsive.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("steps_detail_screen"),
        contentPadding = PaddingValues(start = responsive.screenPadding, top = 16.dp, end = responsive.screenPadding, bottom = responsive.bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        // 1. Top Header Bar: Back + Title + Source + "+ Add steps" Backup Button
        item {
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
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onBack() }
                            .testTag("steps_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Steps",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MintPrimary)
                            )
                            Text(
                                text = stepSourceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FitLifeOutlinedButton(
                    text = "+ Add steps",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddStepsSheet = true },
                    modifier = Modifier.testTag("add_steps_backup_button")
                )
            }
        }

        // Friendly Motion Permission Explanation Card if not yet granted on Android Q+
        if (!hasMotionPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            item {
                FitLifeCard(selected = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MintPrimary.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = MintPrimary)
                                }
                            }
                            Column {
                                Text(
                                    "Enable Automatic Step Counting",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Allow motion access so FitLife counts your steps automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { showMotionExplanationSheet = true }) {
                            SingleLineButtonText("Enable", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2. Big Animated Ring Hero Card
        item {
            FitLifeCard(contentPadding = PaddingValues(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showEditGoalDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Goal ${String.format(Locale.US, "%,d", stepGoal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit step goal",
                                tint = MintPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedCircularRing(
                        progress = ringProgress,
                        ringColor = MintPrimary,
                        modifier = Modifier.size(192.dp),
                        strokeWidth = 16.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%,d", animatedSteps),
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "of ${String.format(Locale.US, "%,d", stepGoal)} steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 3 Metrics Row: km walked, kcal burned, active minutes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StepMetricColumn(
                        value = String.format(Locale.US, "%.2f km", computedMetrics.distanceKm),
                        label = "Distance (${computedMetrics.strideLengthMeters}m stride)"
                    )
                    StepMetricColumn(
                        value = "${computedMetrics.caloriesBurned} kcal",
                        label = "Active Burn"
                    )
                    StepMetricColumn(
                        value = "${computedMetrics.activeMinutes} min",
                        label = "Active Time"
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Source & Health Connect Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stepSourceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { viewModel.setHealthConnectConnected(!healthConnectConnected) }
                    ) {
                        SingleLineButtonText(
                            text = if (healthConnectConnected) "Sync Now" else "Connect Health Connect",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Smart Goal Suggestion (when user hits goal 5 days in a row)
        if (showSmartGoalSuggestion) {
            item {
                FitLifeCard(selected = true, contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Goal Upgrade (+500)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MintPrimary
                            )
                            Text(
                                text = "You hit your goal $goalStreakDays days in a row! Raise goal to ${String.format(Locale.US, "%,d", stepGoal + 500)}?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        FitLifePrimaryButton(
                            text = "Raise +500",
                            onClick = { viewModel.acceptSmartStepGoalIncrease() }
                        )
                    }
                }
            }
        }

        // 3. Hourly / Weekly / Monthly Bar Charts Card
        item {
            FitLifeCard(contentPadding = PaddingValues(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (chartTab) {
                            "Hourly" -> "Today Hourly Steps"
                            "Weekly" -> "Last 7 Days"
                            else -> "Last 30 Days"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Hourly", "Weekly", "Monthly").forEach { tab ->
                            val selected = chartTab == tab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MintPrimary else Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        chartTab = tab
                                    }
                            ) {
                                Text(
                                    text = tab,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MintPrimaryDarkText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                when (chartTab) {
                    "Hourly" -> HourlyStepsBarChart(
                        hourlyBuckets = hourlyBuckets,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                    "Weekly" -> PeriodStepsBarChart(
                        daySteps = last7DaysSteps,
                        stepGoal = stepGoal,
                        showDayLabels = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                    else -> PeriodStepsBarChart(
                        daySteps = last30DaysSteps,
                        stepGoal = stepGoal,
                        showDayLabels = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
            }
        }

        // 4. Best Day, Daily Average, Goal Streak Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepSummaryStatTile(
                    label = "Best Day",
                    value = String.format(Locale.US, "%,d", bestDaySteps),
                    modifier = Modifier.weight(1f)
                )
                StepSummaryStatTile(
                    label = "Daily Avg",
                    value = String.format(Locale.US, "%,d", dailyAverageSteps),
                    modifier = Modifier.weight(1f)
                )
                StepSummaryStatTile(
                    label = "Goal Streak",
                    value = "$goalStreakDays days",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Step Badges (10K Day, 7-Day Streak, 100K Week, 1M Total Steps)
        item {
            FitLifeCard(contentPadding = PaddingValues(20.dp)) {
                Text(
                    text = "Step Milestones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    stepBadges.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (badge.unlocked) MintPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (badge.unlocked) MintPrimary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (badge.unlocked) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = badge.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (badge.unlocked) MintPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = badge.progressLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    // Friendly Motion Permission Explanation Modal Sheet
    if (showMotionExplanationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMotionExplanationSheet = false },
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
                    .padding(horizontal = responsive.screenPadding, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MintPrimary.copy(alpha = 0.16f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = MintPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = "Automatic Step Counting",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "FitLife uses your phone's built-in pedometer and motion sensor to count your walking steps, distance, and active calories automatically without draining your battery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                FitLifePrimaryButton(
                    text = "Allow Motion Permission",
                    icon = Icons.Rounded.Check,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        } else {
                            viewModel.markMotionPermissionExplained(true)
                            showMotionExplanationSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = { showMotionExplanationSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SingleLineButtonText("Not now")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Manual Step Backup Bottom Sheet ("+ Add steps")
    if (showAddStepsSheet) {
        var manualStepsText by remember { mutableStateOf("1000") }
        ModalBottomSheet(
            onDismissRequest = { showAddStepsSheet = false },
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
                    text = "Add Manual Steps",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Backup entry when walking without your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(500, 1000, 2500, 5000).forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { manualStepsText = preset.toString() }
                        ) {
                            Text(
                                text = "+$preset",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = manualStepsText,
                    onValueChange = { manualStepsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Steps to add") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                FitLifePrimaryButton(
                    text = "Add Steps",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        val toAdd = manualStepsText.toIntOrNull() ?: 0
                        if (toAdd > 0) {
                            viewModel.logStepsManual(toAdd, "Manual entry")
                        }
                        showAddStepsSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Edit Step Goal Dialog
    if (showEditGoalDialog) {
        var goalInput by remember { mutableStateOf(stepGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            title = { Text("Daily Step Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Default smart goal is 8,000 steps. FitLife automatically suggests +500 after a 5-day streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Step goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Save Goal",
                    onClick = {
                        val parsed = goalInput.toIntOrNull() ?: 8000
                        viewModel.updateStepGoal(parsed)
                        showEditGoalDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) {
                    SingleLineButtonText("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StepMetricColumn(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepSummaryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    FitLifeCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HourlyStepsBarChart(
    hourlyBuckets: List<Int>,
    modifier: Modifier = Modifier
) {
    val maxHourVal = (hourlyBuckets.maxOrNull() ?: 0).coerceAtLeast(500)
    val barColor = MintPrimary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val count = 24
            val spacing = 4.dp.toPx()
            val totalSpacing = spacing * (count - 1)
            val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(3.dp.toPx())

            for (hour in 0 until count) {
                val steps = hourlyBuckets.getOrElse(hour) { 0 }
                val fraction = (steps.toFloat() / maxHourVal.toFloat()).coerceIn(0f, 1f)
                val barHeight = (size.height * fraction).coerceAtLeast(4.dp.toPx())
                val x = hour * (barWidth + spacing)

                // Track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                // Active bar
                if (steps > 0) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PeriodStepsBarChart(
    daySteps: List<Pair<Long, Int>>,
    stepGoal: Int,
    showDayLabels: Boolean,
    modifier: Modifier = Modifier
) {
    val maxSteps = maxOf(daySteps.maxOfOrNull { it.second } ?: 0, stepGoal, 1000)
    val barColor = MintPrimary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val count = daySteps.size.coerceAtLeast(1)
            val spacing = if (count <= 7) 10.dp.toPx() else 3.dp.toPx()
            val totalSpacing = spacing * (count - 1)
            val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(3.dp.toPx())

            daySteps.forEachIndexed { idx, (_, steps) ->
                val fraction = (steps.toFloat() / maxSteps.toFloat()).coerceIn(0f, 1f)
                val barHeight = (size.height * fraction).coerceAtLeast(4.dp.toPx())
                val x = idx * (barWidth + spacing)

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (steps > 0) {
                    drawRoundRect(
                        color = if (steps >= stepGoal) barColor else barColor.copy(alpha = 0.65f),
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            // Goal dashed line
            val goalY = size.height * (1f - (stepGoal.toFloat() / maxSteps.toFloat()).coerceIn(0f, 1f))
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        if (showDayLabels) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                daySteps.forEach { (epochDay, _) ->
                    val label = SimpleDateFormat("EEE", Locale.US)
                        .format(Date(TimeUnit.DAYS.toMillis(epochDay)))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
