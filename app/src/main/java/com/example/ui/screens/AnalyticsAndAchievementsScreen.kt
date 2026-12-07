package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel

data class ChallengeMilestone(
    val title: String,
    val description: String,
    val currentVal: Int,
    val targetVal: Int,
    val isUnlocked: Boolean
)

@Composable
fun AnalyticsAndAchievementsScreen(viewModel: FitLifeViewModel) {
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
    val mealPlans by viewModel.mealPlanEntries.collectAsState()

    var selectedRange by remember { mutableStateOf("Weekly (7 Days)") }

    val totalWorkouts = workoutSessions.size
    val totalWaterMl = waterEntries.sumOf { it.amountMl }
    val maxDailySteps = stepEntries.maxOfOrNull { it.steps } ?: 0
    val totalStepsAllTime = stepEntries.sumOf { it.steps }
    val maxHabitStreak = habits.maxOfOrNull { it.currentStreak } ?: 0
    val hasPr = workoutSessions.any { it.isPersonalRecord }
    val mealPlanDays = mealPlans.map { it.dateEpochDay }.distinct().size

    // Real Achievements Unlocked Strictly from Saved Activity (Section 25: No fabricated achievements)
    val achievements = remember(
        totalWorkouts, totalWaterMl, maxDailySteps, totalStepsAllTime, maxHabitStreak, hasPr, mealPlanDays, weightEntries.size
    ) {
        listOf(
            ChallengeMilestone(
                title = "First Workout Completed",
                description = "Finish and save your first workout session in FitLife.",
                currentVal = totalWorkouts.coerceAtMost(1),
                targetVal = 1,
                isUnlocked = totalWorkouts >= 1
            ),
            ChallengeMilestone(
                title = "Hydration Goal Achieved",
                description = "Log at least ${profile.waterGoalMl} ml of water in your hydration tracker.",
                currentVal = totalWaterMl.coerceAtMost(profile.waterGoalMl),
                targetVal = profile.waterGoalMl,
                isUnlocked = totalWaterMl >= profile.waterGoalMl
            ),
            ChallengeMilestone(
                title = "First 1,000 Steps Milestone",
                description = "Record at least 1,000 walking steps via sensor or manual activity log.",
                currentVal = totalStepsAllTime.coerceAtMost(1000),
                targetVal = 1000,
                isUnlocked = totalStepsAllTime >= 1000
            ),
            ChallengeMilestone(
                title = "Daily Step Challenge (${profile.stepGoal} Steps)",
                description = "Reach your full daily step target in a single day.",
                currentVal = maxDailySteps.coerceAtMost(profile.stepGoal),
                targetVal = profile.stepGoal,
                isUnlocked = maxDailySteps >= profile.stepGoal
            ),
            ChallengeMilestone(
                title = "Weekly Workout Consistency (3+ Sessions)",
                description = "Complete 3 or more structured training sessions.",
                currentVal = totalWorkouts.coerceAtMost(3),
                targetVal = 3,
                isUnlocked = totalWorkouts >= 3
            ),
            ChallengeMilestone(
                title = "Meal Planning Streak",
                description = "Schedule meals across your synchronized Meal Calendar.",
                currentVal = mealPlanDays.coerceAtMost(3),
                targetVal = 3,
                isUnlocked = mealPlanDays >= 1
            ),
            ChallengeMilestone(
                title = "Personal Record Breaker",
                description = "Set a new Personal Record (PR) in weight lifted or cardio distance.",
                currentVal = if (hasPr) 1 else 0,
                targetVal = 1,
                isUnlocked = hasPr
            ),
            ChallengeMilestone(
                title = "Healthy Habit Streak (5+ Days)",
                description = "Maintain a 5-day streak on any daily healthy habit.",
                currentVal = maxHabitStreak.coerceAtMost(5),
                targetVal = 5,
                isUnlocked = maxHabitStreak >= 5
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Progress Analytics & Achievements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("All charts & badges are computed from actual saved database records.", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = {
                    val report = buildString {
                        appendLine("FitLife Analytics & Progress Report (${profile.name})")
                        appendLine("Date Range: $selectedRange")
                        appendLine("Current Weight: ${profile.currentWeightKg} kg (Target: ${profile.targetWeightKg} kg)")
                        appendLine("Total Logged Food Entries: ${allDiary.size} (${allDiary.sumOf { it.calories }} kcal)")
                        appendLine("Total Water Logged: $totalWaterMl ml")
                        appendLine("Total Steps Logged: $totalStepsAllTime steps")
                        appendLine("Completed Workouts: $totalWorkouts")
                        appendLine("Sleep Logs: ${sleepEntries.size}")
                        appendLine("Unlocked Achievements: ${achievements.count { it.isUnlocked }}/${achievements.size}")
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "FitLife Progress Report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Export Progress Report"))
                }) {
                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Weekly (7 Days)", "Monthly (30 Days)", "Yearly (365 Days)").forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { selectedRange = range },
                        label = { Text(range) }
                    )
                }
            }
        }

        // 1. Calorie & Macro Trend Chart
        item {
            val dailyCalValues = allDiary
                .groupBy { it.dateEpochDay }
                .entries
                .sortedBy { it.key }
                .takeLast(7)
                .map { it.value.sumOf { e -> e.calories }.toFloat() }
            AnalyticsBarChartCard(
                title = "Calorie Intake History (kcal)",
                subtitle = if (dailyCalValues.isEmpty()) "Log meals in Food Diary to populate chart" else "Recent daily calorie totals vs ${profile.dailyCalorieTarget} kcal target",
                values = dailyCalValues,
                barColor = EmeraldPrimary
            )
        }

        // 2. Weight Trend Chart
        item {
            val weightValues = weightEntries
                .sortedBy { it.dateEpochDay }
                .takeLast(7)
                .map { it.weightKg.toFloat() }
            AnalyticsBarChartCard(
                title = "Weight Progress Trend (kg)",
                subtitle = "Current: ${profile.currentWeightKg} kg • Target: ${profile.targetWeightKg} kg",
                values = weightValues,
                barColor = ProteinColor
            )
        }

        // 3. Water Consumption & Steps Charts
        item {
            val waterByDay = waterEntries
                .groupBy { it.dateEpochDay }
                .entries
                .sortedBy { it.key }
                .takeLast(7)
                .map { it.value.sumOf { w -> w.amountMl }.toFloat() }
            AnalyticsBarChartCard(
                title = "Hydration Trend (ml)",
                subtitle = "Daily water intake vs ${profile.waterGoalMl} ml goal",
                values = waterByDay,
                barColor = WaterColor
            )
        }

        item {
            val stepValues = stepEntries
                .sortedBy { it.dateEpochDay }
                .takeLast(7)
                .map { it.steps.toFloat() }
            AnalyticsBarChartCard(
                title = "Daily Steps & Activity Trend",
                subtitle = "Measured & logged daily steps vs ${profile.stepGoal} step goal",
                values = stepValues,
                barColor = StepsColor
            )
        }

        // 4. Sleep Duration & Workout Frequency Summary
        item {
            val sleepValues = sleepEntries
                .sortedBy { it.dateEpochDay }
                .takeLast(7)
                .map { it.durationHours.toFloat() }
            AnalyticsBarChartCard(
                title = "Sleep Duration History (Hours)",
                subtitle = "Logged sleep hours vs ${profile.sleepGoalHours}h target",
                values = sleepValues,
                barColor = SleepColor
            )
        }

        // 5. Challenges & Real Achievements Section
        item {
            val unlockedCount = achievements.count { it.isUnlocked }
            Text(
                "Challenges & Real Activity Achievements ($unlockedCount/${achievements.size} Unlocked)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Unlocked strictly from your real saved database records.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        items(achievements, key = { it.title }) { ach ->
            val progress = (ach.currentVal.toFloat() / ach.targetVal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (ach.isUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (ach.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (ach.isUnlocked) CoralTertiary else MaterialTheme.colorScheme.outline
                            )
                            Text(ach.title, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            if (ach.isUnlocked) "UNLOCKED ✓" else "${ach.currentVal}/${ach.targetVal}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ach.isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(ach.description, style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsBarChartCard(
    title: String,
    subtitle: String,
    values: List<Float>,
    barColor: Color
) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
            if (values.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No entries recorded yet—log data to visualize trend", style = MaterialTheme.typography.bodySmall)
                }
            } else {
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
                        val barH = size.height * ratio
                        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barWidth, barH)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    values.forEach { v ->
                        Text("${v.toInt()}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
