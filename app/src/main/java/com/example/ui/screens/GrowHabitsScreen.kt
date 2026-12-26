package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habits.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GrowHabitsScreen(
    viewModel: FitLifeViewModel
) {
    val vaultState by viewModel.habitVaultState.collectAsStateWithLifecycle()
    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Good Habits", "Journal", "Meditation", "Weekly Reflection")

    var showAddGrowDialog by remember { mutableStateOf(false) }

    when (val state = vaultState) {
        is HabitVaultUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(color = FitLifeTheme.colors.accent)
                    Text(
                        "Loading your daily growth routines...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is HabitVaultUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FitLifeCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = FitLifeTheme.colors.warning, modifier = Modifier.size(36.dp))
                        Text("Could not load Grow habits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        FitLifePrimaryButton(
                            text = "Retry",
                            onClick = { viewModel.reloadHabitVault() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is HabitVaultUiState.Ready -> {
            val snapshot = state.snapshot
            val todayEpoch = remember { java.time.LocalDate.now().toEpochDay() }
            val responsive = LocalFitLifeResponsive.current

            Column(modifier = Modifier.fillMaxSize()) {
                ScrollablePillTabBar(
                    tabs = subTabs,
                    selectedIndex = subTab,
                    onTabSelected = { subTab = it }
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("grow_habits_list"),
                    contentPadding = PaddingValues(
                        start = responsive.screenPadding,
                        end = responsive.screenPadding,
                        top = 12.dp,
                        bottom = responsive.bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
                ) {
                    when (subTab) {
                        0 -> {
                            val completedToday = snapshot.growHabits.count { todayEpoch in it.completedEpochDays }
                            val totalHabits = snapshot.growHabits.size
                            val topStreak = snapshot.growHabits.maxOfOrNull { it.currentStreak(todayEpoch) } ?: 0

                            item {
                                FitLifeCard(raised = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "BUILD GOOD HABITS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FitLifeTheme.colors.accentForText
                                            )
                                            Text(
                                                if (totalHabits == 0) "Create Your Daily Rhythm"
                                                else "$completedToday of $totalHabits completed today • ${topStreak}d top streak",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        FitLifeOutlinedButton(
                                            text = "Add Habit",
                                            icon = Icons.Rounded.Add,
                                            onClick = { showAddGrowDialog = true },
                                            modifier = Modifier.testTag("grow_add_habit_btn")
                                        )
                                    }
                                    if (totalHabits > 0) {
                                        LinearProgressIndicator(
                                            progress = { (completedToday.toFloat() / totalHabits.toFloat()).coerceIn(0f, 1f) },
                                            color = FitLifeTheme.colors.accent,
                                            trackColor = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }

                            if (snapshot.growHabits.isEmpty()) {
                                item {
                                    FitLifeCard {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoGraph,
                                                contentDescription = null,
                                                tint = FitLifeTheme.colors.accentForText,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Text(
                                                "Start Building Positive Habits",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Track water, sleep, prayer/meditation, reading, journaling, morning routine, walking, or create your own.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            FitLifePrimaryButton(
                                                text = "Pick Good Habits",
                                                icon = Icons.Rounded.AddCircleOutline,
                                                onClick = { showAddGrowDialog = true },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(snapshot.growHabits, key = { it.id }) { habit ->
                                    GrowHabitRowCard(
                                        habit = habit,
                                        todayEpoch = todayEpoch,
                                        onToggleToday = { viewModel.toggleGrowHabitForDay(habit.id, todayEpoch) },
                                        onToggleReminder = { enabled ->
                                            viewModel.updateGrowHabitReminder(
                                                habit.id,
                                                enabled,
                                                habit.reminderHour,
                                                habit.reminderMinute
                                            )
                                        },
                                        onRemove = { viewModel.removeGrowHabit(habit.id) }
                                    )
                                }

                                // 28-Day Good Habit Calendar Heatmap
                                item {
                                    GrowCalendarHeatmapCard(
                                        growHabits = snapshot.growHabits,
                                        todayEpochDay = todayEpoch
                                    )
                                }
                            }
                        }

                        1 -> {
                            item {
                                DailyJournalSection(
                                    entries = snapshot.journalEntries,
                                    onSaveEntry = { mood, prompt, gratitude, reflection ->
                                        viewModel.saveJournalEntry(mood, prompt, gratitude, reflection)
                                    }
                                )
                            }
                        }

                        2 -> {
                            item {
                                MeditationBreathingSection(
                                    logs = snapshot.meditationLogs,
                                    onCompleteSession = { style, mins ->
                                        viewModel.logMeditationSession(style, mins)
                                    }
                                )
                            }
                        }

                        3 -> {
                            item {
                                WeeklyReflectionSection(
                                    reflections = snapshot.weeklyReflections,
                                    onSaveReflection = { wins, challenges, nextFocus ->
                                        viewModel.saveWeeklyReflection(wins, challenges, nextFocus)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showAddGrowDialog) {
                AddGrowHabitDialog(
                    existingKeys = snapshot.growHabits.map { it.presetKey }.toSet(),
                    onAddPreset = { preset, withReminder ->
                        viewModel.addGrowHabit(
                            name = preset.displayName,
                            presetKey = preset.key,
                            targetLabel = preset.defaultTargetLabel,
                            reminderEnabled = withReminder,
                            hour = preset.defaultHour,
                            minute = preset.defaultMinute
                        )
                    },
                    onAddCustom = { name, target, withReminder ->
                        viewModel.addGrowHabit(
                            name = name,
                            presetKey = "custom",
                            targetLabel = target,
                            reminderEnabled = withReminder
                        )
                    },
                    onDismiss = { showAddGrowDialog = false }
                )
            }
        }
    }
}

@Composable
private fun GrowHabitRowCard(
    habit: GrowHabit,
    todayEpoch: Long,
    onToggleToday: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val doneToday = todayEpoch in habit.completedEpochDays
    val streak = habit.currentStreak(todayEpoch)

    FitLifeCard(selected = doneToday) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleToday()
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (doneToday) "Completed" else "Mark complete",
                tint = if (doneToday) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${habit.targetLabel} • ${streak}d streak (Best ${habit.bestStreak()}d)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove habit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = FitLifeTheme.colors.border)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "Daily check-in reminder (%02d:%02d)",
                        habit.reminderHour,
                        habit.reminderMinute
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = habit.reminderEnabled,
                onCheckedChange = onToggleReminder,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = FitLifeTheme.colors.onAccent,
                    checkedTrackColor = FitLifeTheme.colors.accent
                )
            )
        }
    }
}

@Composable
private fun GrowCalendarHeatmapCard(
    growHabits: List<GrowHabit>,
    todayEpochDay: Long
) {
    val total = growHabits.size.coerceAtLeast(1)
    FitLifeCard {
        Text("28-Day Good-Habit Heatmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Brighter blocks show days with more good habits completed.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (dayIdx in 0 until 7) {
                        val offset = (3 - week) * 7 + (6 - dayIdx)
                        val day = todayEpochDay - offset
                        val doneCount = growHabits.count { day in it.completedEpochDays }
                        val ratio = doneCount.toFloat() / total.toFloat()
                        val cellColor = when {
                            doneCount == 0 -> FitLifeTheme.colors.surfaceRaised
                            ratio < 0.4f -> FitLifeTheme.colors.accent.copy(alpha = 0.28f)
                            ratio < 0.75f -> FitLifeTheme.colors.accent.copy(alpha = 0.62f)
                            else -> FitLifeTheme.colors.accent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.3f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(cellColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (offset == 0) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (ratio >= 0.75f) FitLifeTheme.colors.onAccent else FitLifeTheme.colors.accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyJournalSection(
    entries: List<JournalEntry>,
    onSaveEntry: (mood: String, prompt: String, gratitude: String, reflection: String) -> Unit
) {
    val prompts = remember {
        listOf(
            "What is one small win or blessing you're grateful for today?",
            "Who or what brought calm or kindness into your day?",
            "What did your body or mind handle well today?"
        )
    }
    var promptIdx by remember { mutableIntStateOf(0) }
    var selectedMood by remember { mutableStateOf("Calm") }
    var gratitudeText by remember { mutableStateOf("") }
    var reflectionText by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FitLifeCard {
            Text("Daily Mood & Gratitude Journal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Mood Check-In", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Calm", "Grateful", "Focused", "Energized", "Tired", "Stressed", "Hopeful").forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        label = { Text(mood) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    prompts[promptIdx],
                    style = MaterialTheme.typography.labelMedium,
                    color = FitLifeTheme.colors.accentForText,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { promptIdx = (promptIdx + 1) % prompts.size }) {
                    Text("New Prompt")
                }
            }

            OutlinedTextField(
                value = gratitudeText,
                onValueChange = { gratitudeText = it },
                label = { Text("Gratitude note") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reflectionText,
                onValueChange = { reflectionText = it },
                label = { Text("Thoughts or today's reflection") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            FitLifePrimaryButton(
                text = "Save Journal Entry",
                icon = Icons.Rounded.BookmarkAdded,
                onClick = {
                    if (gratitudeText.isNotBlank() || reflectionText.isNotBlank()) {
                        onSaveEntry(selectedMood, prompts[promptIdx], gratitudeText, reflectionText)
                        gratitudeText = ""
                        reflectionText = ""
                    }
                },
                enabled = gratitudeText.isNotBlank() || reflectionText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (entries.isEmpty()) {
            FitLifeCard {
                Text("No Journal Entries Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Your reflections stay private and locally encrypted. Write even two lines above to begin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.US) }
            FitLifeCard {
                Text("Recent Entries (${entries.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                entries.take(10).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(entry.mood, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = FitLifeTheme.colors.accentForText)
                                Text(fmt.format(Date(entry.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (entry.gratitudeText.isNotBlank()) {
                                Text("Grateful for: ${entry.gratitudeText}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            if (entry.reflectionText.isNotBlank()) {
                                Text(entry.reflectionText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeditationBreathingSection(
    logs: List<MeditationSessionLog>,
    onCompleteSession: (style: String, minutes: Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedStyle by remember { mutableStateOf("Box Breathing (4-4-4-4)") }
    var durationMinutes by remember { mutableIntStateOf(5) }
    var isRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember(durationMinutes) { mutableIntStateOf(durationMinutes * 60) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, durationMinutes) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            elapsedSeconds++
            if (remainingSeconds == 0) {
                isRunning = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onCompleteSession(selectedStyle, durationMinutes)
                remainingSeconds = durationMinutes * 60
                elapsedSeconds = 0
            }
        }
    }

    val cycle = elapsedSeconds % 16
    val cueText = when {
        !isRunning -> "Tap Start to Begin"
        selectedStyle.startsWith("Box") -> when {
            cycle < 4 -> "Inhale (4s)"
            cycle < 8 -> "Hold (4s)"
            cycle < 12 -> "Exhale (4s)"
            else -> "Hold Empty (4s)"
        }
        selectedStyle.contains("4-7-8") -> {
            val c = elapsedSeconds % 19
            when {
                c < 4 -> "Inhale (4s)"
                c < 11 -> "Hold (7s)"
                else -> "Exhale (8s)"
            }
        }
        else -> if ((elapsedSeconds % 10) < 5) "Slow Inhale" else "Gentle Exhale"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "med_breath")
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "med_orb"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FitLifeCard(raised = true) {
            Text("Meditation & Breathing Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Box Breathing (4-4-4-4)", "Calm 4-7-8", "Quiet Stillness").forEach { style ->
                    val sel = selectedStyle == style
                    FilterChip(
                        selected = sel,
                        onClick = {
                            if (!isRunning) selectedStyle = style
                        },
                        label = { Text(style.substringBefore(" ("), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 5, 10, 15).forEach { mins ->
                    val sel = durationMinutes == mins
                    Surface(
                        onClick = {
                            if (!isRunning) {
                                durationMinutes = mins
                                remainingSeconds = mins * 60
                                elapsedSeconds = 0
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) FitLifeTheme.colors.accent else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (sel) FitLifeTheme.colors.accent else FitLifeTheme.colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${mins}m",
                                fontWeight = FontWeight.Bold,
                                color = if (sel) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .scale(if (isRunning) orbScale else 1f)
                        .clip(CircleShape)
                        .background(FitLifeTheme.colors.accentGlow)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, FitLifeTheme.colors.accent),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val mm = remainingSeconds / 60
                            val ss = remainingSeconds % 60
                            Text(
                                String.format(Locale.US, "%02d:%02d", mm, ss),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = FitLifeTheme.colors.accentForText
                            )
                            Text(
                                cueText,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FitLifePrimaryButton(
                    text = if (isRunning) "Pause" else "Start Session",
                    icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier.weight(1f)
                )
                FitLifeOutlinedButton(
                    text = "Finish & Log",
                    icon = Icons.Rounded.Check,
                    onClick = {
                        val minsDone = ((elapsedSeconds / 60).coerceAtLeast(1))
                        isRunning = false
                        remainingSeconds = durationMinutes * 60
                        elapsedSeconds = 0
                        onCompleteSession(selectedStyle, minsDone)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val totalMins = logs.sumOf { it.durationMinutes }
        FitLifeCard {
            Text(
                "Mindfulness History (${logs.size} sessions • ${totalMins} min total)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (logs.isEmpty()) {
                Text(
                    "Complete a 2-minute or 5-minute breathing session above to log your calm minutes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                logs.take(5).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.style, style = MaterialTheme.typography.bodySmall)
                        Text("${log.durationMinutes} min", style = MaterialTheme.typography.labelMedium, color = FitLifeTheme.colors.accentForText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyReflectionSection(
    reflections: List<WeeklyReflection>,
    onSaveReflection: (wins: String, challenges: String, nextFocus: String) -> Unit
) {
    var wins by remember { mutableStateOf("") }
    var challenges by remember { mutableStateOf("") }
    var nextFocus by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FitLifeCard {
            Text("Weekly Reflection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Review your week with curiosity and kindness—never judgment.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = wins,
                onValueChange = { wins = it },
                label = { Text("1. Biggest wins or proud moments this week") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = challenges,
                onValueChange = { challenges = it },
                label = { Text("2. What challenged me & what did I learn?") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nextFocus,
                onValueChange = { nextFocus = it },
                label = { Text("3. One clear focus for next week") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            FitLifePrimaryButton(
                text = "Save Weekly Reflection",
                icon = Icons.Rounded.DoneAll,
                onClick = {
                    if (wins.isNotBlank() || challenges.isNotBlank() || nextFocus.isNotBlank()) {
                        onSaveReflection(wins, challenges, nextFocus)
                        wins = ""
                        challenges = ""
                        nextFocus = ""
                    }
                },
                enabled = wins.isNotBlank() || challenges.isNotBlank() || nextFocus.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (reflections.isEmpty()) {
            FitLifeCard {
                Text("No Weekly Reflections Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Take 3 minutes once a week to capture your wins and next focus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
            FitLifeCard {
                Text("Past Reflections (${reflections.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                reflections.take(8).forEach { r ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(fmt.format(Date(r.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = FitLifeTheme.colors.accentForText, fontWeight = FontWeight.Bold)
                            if (r.wins.isNotBlank()) Text("Wins: ${r.wins}", style = MaterialTheme.typography.bodySmall)
                            if (r.challenges.isNotBlank()) Text("Lessons: ${r.challenges}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (r.nextWeekFocus.isNotBlank()) Text("Next Focus: ${r.nextWeekFocus}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddGrowHabitDialog(
    existingKeys: Set<String>,
    onAddPreset: (GrowHabitPreset, Boolean) -> Unit,
    onAddCustom: (name: String, target: String, withReminder: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var customTarget by remember { mutableStateOf("Daily routine") }
    var enableReminder by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Good Habit", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GROW_HABIT_PRESETS.forEach { preset ->
                        val added = preset.key in existingKeys
                        FilterChip(
                            selected = added,
                            onClick = { if (!added) onAddPreset(preset, enableReminder) },
                            label = { Text(preset.displayName, maxLines = 1) },
                            leadingIcon = if (added) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Schedule neutral daily reminder", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
                }
                HorizontalDivider(color = FitLifeTheme.colors.border)
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Custom good habit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customTarget,
                    onValueChange = { customTarget = it },
                    label = { Text("Daily target (e.g. 20 pages)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FitLifePrimaryButton(
                text = if (customName.isNotBlank()) "Add Custom & Done" else "Done",
                onClick = {
                    if (customName.isNotBlank()) {
                        onAddCustom(customName, customTarget, enableReminder)
                    }
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { SingleLineButtonText("Close") }
        }
    )
}
