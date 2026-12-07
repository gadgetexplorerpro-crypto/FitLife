package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    viewModel: FitLifeViewModel,
    onNavigateToTab: (Int) -> Unit
) {
    val profile by viewModel.userProfile.collectAsState()
    val selectedDay by viewModel.selectedEpochDay.collectAsState()
    val todayDiary by viewModel.todayDiaryEntries.collectAsState()
    val todayWaterMl by viewModel.todayWaterMl.collectAsState()
    val todayStepEntry by viewModel.todayStepEntry.collectAsState()
    val workoutSessions by viewModel.workoutSessions.collectAsState()
    val sleepEntries by viewModel.sleepEntries.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val habitLogs by viewModel.habitLogs.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val mealPlanEntries by viewModel.mealPlanEntries.collectAsState()
    val fastingSessions by viewModel.fastingSessions.collectAsState()

    var showQuickWeightDialog by remember { mutableStateOf(false) }
    var showQuickStepDialog by remember { mutableStateOf(false) }
    var showCustomizeDashboardDialog by remember { mutableStateOf(false) }

    val caloriesConsumed = todayDiary.sumOf { it.calories }
    val proteinConsumed = todayDiary.sumOf { it.proteinG }
    val carbsConsumed = todayDiary.sumOf { it.carbsG }
    val fatConsumed = todayDiary.sumOf { it.fatG }
    val todayWorkouts = workoutSessions.filter { it.dateEpochDay == selectedDay }
    val caloriesBurnedWorkout = todayWorkouts.sumOf { it.caloriesBurned } + (todayStepEntry?.caloriesBurned ?: 0)
    val caloriesRemaining = (profile.dailyCalorieTarget - caloriesConsumed + caloriesBurnedWorkout).coerceAtLeast(0)

    val formattedDate = remember(selectedDay) {
        val millis = TimeUnit.DAYS.toMillis(selectedDay)
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(millis))
    }

    val activeFast = fastingSessions.firstOrNull { it.isActive }
    val latestSleep = sleepEntries.firstOrNull { it.dateEpochDay == selectedDay } ?: sleepEntries.firstOrNull()
    val todayHabitIds = habitLogs.filter { it.dateEpochDay == selectedDay }.map { it.habitId }.toSet()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Welcome & Date Selector
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Hello, ${profile.name}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Eat Better. Move Better. Live Better.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showCustomizeDashboardDialog = true },
                            modifier = Modifier.testTag("customize_dashboard_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Customize Dashboard")
                        }
                    }

                    // Date switcher bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.selectDayOffset(-1) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Day")
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { viewModel.resetToToday() }
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(formattedDate, style = MaterialTheme.typography.titleSmall)
                            }
                            IconButton(onClick = { viewModel.selectDayOffset(1) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next Day")
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Action Strip (9 Actions from Prompt)
        item {
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionButton(
                        icon = Icons.Default.Restaurant,
                        label = "Add Food",
                        tint = EmeraldPrimary,
                        onClick = { onNavigateToTab(1) }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.WaterDrop,
                        label = "+250ml Water",
                        tint = WaterColor,
                        onClick = { viewModel.logWater(250, "Quick Glass (250 ml)") }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.FitnessCenter,
                        label = "Start Workout",
                        tint = CoralTertiary,
                        onClick = { onNavigateToTab(2) }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.MonitorWeight,
                        label = "Log Weight",
                        tint = ProteinColor,
                        onClick = { showQuickWeightDialog = true }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.Timer,
                        label = if (activeFast != null) "Fasting Active" else "Start 16:8 Fast",
                        tint = FastingColor,
                        onClick = {
                            if (activeFast == null) viewModel.startFasting("16:8", 16, 8)
                            onNavigateToTab(3)
                        }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.DirectionsWalk,
                        label = "Add Steps",
                        tint = StepsColor,
                        onClick = { showQuickStepDialog = true }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.Bedtime,
                        label = "Track Sleep",
                        tint = SleepColor,
                        onClick = { onNavigateToTab(3) }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.Straighten,
                        label = "Measurements",
                        tint = CarbsColor,
                        onClick = { onNavigateToTab(3) }
                    )
                }
                item {
                    QuickActionButton(
                        icon = Icons.Default.QrCodeScanner,
                        label = "Scan Barcode",
                        tint = FatColor,
                        onClick = { onNavigateToTab(1) }
                    )
                }
            }
        }

        // 3. Calorie & Macro Ring Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Calories & Macros", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { onNavigateToTab(1) }) {
                            Text("Open Diary")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Consumed", style = MaterialTheme.typography.bodySmall)
                            Text("$caloriesConsumed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("kcal", style = MaterialTheme.typography.labelMedium)
                        }

                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
                            val progress = (caloriesConsumed.toFloat() / profile.dailyCalorieTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            val ringColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(modifier = Modifier.size(124.dp)) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "$caloriesRemaining",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Remaining", style = MaterialTheme.typography.labelMedium)
                                Text("Target: ${profile.dailyCalorieTarget}", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Burned", style = MaterialTheme.typography.bodySmall)
                            Text("$caloriesBurnedWorkout", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = CoralTertiary)
                            Text("kcal", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    HorizontalDivider()

                    // Protein / Carbs / Fat Bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressPill(
                            label = "Protein",
                            consumedG = proteinConsumed.toInt(),
                            targetG = profile.proteinTargetG,
                            color = ProteinColor,
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressPill(
                            label = "Carbs",
                            consumedG = carbsConsumed.toInt(),
                            targetG = profile.carbsTargetG,
                            color = CarbsColor,
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressPill(
                            label = "Fat",
                            consumedG = fatConsumed.toInt(),
                            targetG = profile.fatTargetG,
                            color = FatColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4. 2x2 Bento Grid: Water, Steps, Weight, Sleep
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Water Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(3) },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = WaterColor)
                            Text("${(todayWaterMl * 100 / profile.waterGoalMl.coerceAtLeast(1)).coerceAtMost(100)}%", style = MaterialTheme.typography.labelLarge, color = WaterColor)
                        }
                        Text("Water Intake", style = MaterialTheme.typography.titleMedium)
                        Text("$todayWaterMl / ${profile.waterGoalMl} ml", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FilledTonalButton(
                            onClick = { viewModel.logWater(250, "Glass (250 ml)") },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Text("+250 ml")
                        }
                    }
                }

                // Steps Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(3) },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    val steps = todayStepEntry?.steps ?: 0
                    val stepSource = todayStepEntry?.source ?: "No steps logged today"
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = StepsColor)
                            Text(stepSource, style = MaterialTheme.typography.bodySmall, color = StepsColor)
                        }
                        Text("Daily Steps", style = MaterialTheme.typography.titleMedium)
                        Text("$steps / ${profile.stepGoal}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FilledTonalButton(
                            onClick = { showQuickStepDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Text("+ Log Steps")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Weight Goal Progress Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showQuickWeightDialog = true },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    val unitLabel = if (profile.useMetricUnits) "kg" else "lbs"
                    val displayCurrent = if (profile.useMetricUnits) profile.currentWeightKg else kotlin.math.round(profile.currentWeightKg * 2.20462 * 10) / 10.0
                    val displayTarget = if (profile.useMetricUnits) profile.targetWeightKg else kotlin.math.round(profile.targetWeightKg * 2.20462 * 10) / 10.0
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = ProteinColor)
                        Text("Weight & Goal", style = MaterialTheme.typography.titleMedium)
                        Text("Now: $displayCurrent $unitLabel", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("Target: $displayTarget $unitLabel", style = MaterialTheme.typography.bodySmall)
                        Text("Tap to log weigh-in", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Sleep Summary Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(3) },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, tint = SleepColor)
                        Text("Sleep Summary", style = MaterialTheme.typography.titleMedium)
                        if (latestSleep != null) {
                            Text("${latestSleep.durationHours} hrs (${latestSleep.qualityRating}★)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("${latestSleep.bedtimeFormatted} – ${latestSleep.wakeTimeFormatted}", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Goal: ${profile.sleepGoalHours} hrs", style = MaterialTheme.typography.bodyMedium)
                            Text("Tap to log last night", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 5. Today's Meals & Planned Schedule
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's Food Diary & Meal Plan", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigateToTab(1) }) { Text("Log Meal") }
                    }
                    listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { slot ->
                        val itemsForSlot = todayDiary.filter { it.mealType.equals(slot, ignoreCase = true) }
                        val slotCalories = itemsForSlot.sumOf { it.calories }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot, fontWeight = FontWeight.SemiBold)
                                val summary = if (itemsForSlot.isEmpty()) "No items logged yet" else itemsForSlot.joinToString { it.foodName }
                                Text(summary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            Text("$slotCalories kcal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    val plannedToday = mealPlanEntries.filter { it.dateEpochDay == selectedDay }
                    if (plannedToday.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Planned Calendar Meals (${plannedToday.size}):", style = MaterialTheme.typography.labelLarge)
                        plannedToday.forEach { planned ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${planned.mealSlot}: ${planned.recipeTitle}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.logMealPlanEntryToFoodDiary(planned) }) {
                                    Text(if (planned.isLoggedToDiary) "Synced ✓" else "Sync to Diary")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Today's Workout & Daily Habits Checklist
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Healthy Habits (${todayHabitIds.size}/${habits.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigateToTab(3) }) { Text("All Habits") }
                    }
                    habits.take(5).forEach { habit ->
                        val done = todayHabitIds.contains(habit.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleHabit(habit) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = done, onCheckedChange = { viewModel.toggleHabit(habit) })
                                Column {
                                    Text(habit.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("🔥 ${habit.currentStreak} day streak • ${habit.category}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Upcoming Reminders Summary
        item {
            val activeReminders = reminders.filter { it.isEnabled }.take(4)
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Daily Reminders", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigateToTab(6) }) { Text("Configure") }
                    }
                    activeReminders.forEach { rem ->
                        val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", rem.timeHour, rem.timeMinute)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("🔔 ${rem.type} (${rem.frequencyLabel})", style = MaterialTheme.typography.bodyMedium)
                            Text(timeFormatted, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showQuickWeightDialog) {
        var weightInput by remember { mutableStateOf(profile.currentWeightKg.toString()) }
        var noteInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickWeightDialog = false },
            title = { Text("Log Today's Weight") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note (e.g. Morning fasted)") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = weightInput.toDoubleOrNull()
                    if (w != null && w in 25.0..350.0) {
                        viewModel.logWeight(w, noteInput)
                        showQuickWeightDialog = false
                    }
                }) {
                    Text("Save Weight")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickWeightDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showQuickStepDialog) {
        var stepsInput by remember { mutableStateOf("1500") }
        AlertDialog(
            onDismissRequest = { showQuickStepDialog = false },
            title = { Text("Add Walking Steps") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Log manual steps or activate the hardware step counter sensor.")
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { stepsInput = it },
                        label = { Text("Steps to add") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.startHardwareStepTracking()
                            showQuickStepDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sensors, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Activate Device Step Sensor")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = stepsInput.toIntOrNull()
                    if (s != null && s > 0) {
                        viewModel.addManualSteps(s)
                        showQuickStepDialog = false
                    }
                }) {
                    Text("Add Manual Steps")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickStepDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomizeDashboardDialog) {
        var calInput by remember { mutableStateOf(profile.dailyCalorieTarget.toString()) }
        var waterInput by remember { mutableStateOf(profile.waterGoalMl.toString()) }
        var stepInput by remember { mutableStateOf(profile.stepGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomizeDashboardDialog = false },
            title = { Text("Customize Daily Targets & Layout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = calInput,
                        onValueChange = { calInput = it },
                        label = { Text("Daily Calorie Target (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = waterInput,
                        onValueChange = { waterInput = it },
                        label = { Text("Daily Water Goal (ml)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = stepInput,
                        onValueChange = { stepInput = it },
                        label = { Text("Daily Step Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(
                        profile.copy(
                            dailyCalorieTarget = (calInput.toIntOrNull() ?: profile.dailyCalorieTarget).coerceIn(1200, 6000),
                            waterGoalMl = (waterInput.toIntOrNull() ?: profile.waterGoalMl).coerceIn(1000, 6000),
                            stepGoal = (stepInput.toIntOrNull() ?: profile.stepGoal).coerceIn(1000, 50000)
                        )
                    )
                    showCustomizeDashboardDialog = false
                }) {
                    Text("Save Dashboard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDashboardDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .widthIn(min = 104.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint)
            }
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun MacroProgressPill(
    label: String,
    consumedG: Int,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = (consumedG.toFloat() / targetG.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("${consumedG}/${targetG}g", style = MaterialTheme.typography.bodySmall)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = color.copy(alpha = 0.2f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}
