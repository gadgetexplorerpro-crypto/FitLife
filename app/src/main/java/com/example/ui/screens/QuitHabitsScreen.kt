package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habits.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import com.example.workout.animation.ExerciseAnimationLibrary
import com.example.workout.animation.WorkoutAnimationPlayerDialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun QuitHabitsScreen(
    viewModel: FitLifeViewModel,
    onOpenAiCoach: () -> Unit = {}
) {
    val vaultState by viewModel.habitVaultState.collectAsStateWithLifecycle()
    val milestoneCelebration by viewModel.unlockedQuitMilestoneCelebration.collectAsStateWithLifecycle()

    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Tracker", "Insights & Triggers", "Milestones")

    var showAddQuitDialog by remember { mutableStateOf(false) }
    var showUrgeSosDialog by remember { mutableStateOf(false) }
    var sosTargetHabit by remember { mutableStateOf<QuitHabit?>(null) }
    var relapseDialogHabit by remember { mutableStateOf<QuitHabit?>(null) }
    var triggerLogHabit by remember { mutableStateOf<QuitHabit?>(null) }

    // Live ticker for Days + Hours counter
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    milestoneCelebration?.let { (habitName, days) ->
        FitLifeCelebrationModal(
            type = CelebrationType.STREAK_MILESTONE,
            title = "$days-Day Milestone Reached!",
            subtitle = "Private win for $habitName. Every steady choice is rewiring your future.",
            highlightMetric = "$days Days",
            highlightLabel = "Private Milestone Unlocked",
            primaryActionLabel = "Keep Going",
            onDismiss = { viewModel.dismissQuitMilestoneCelebration() }
        )
    }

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
                        "Unlocking private encrypted habit vault...",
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
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = FitLifeTheme.colors.warning,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            "Could not open local encrypted storage",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FitLifePrimaryButton(
                                text = "Retry",
                                onClick = { viewModel.reloadHabitVault() },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Reset Vault",
                                onClick = { viewModel.resetCorruptedHabitVault() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        is HabitVaultUiState.Ready -> {
            val snapshot = state.snapshot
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
                        .testTag("quit_habits_list"),
                    contentPadding = PaddingValues(
                        start = responsive.screenPadding,
                        end = responsive.screenPadding,
                        top = 10.dp,
                        bottom = responsive.bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
                ) {
                    // URGE SOS Prominent Rescue Banner
                    item {
                        Surface(
                            onClick = {
                                sosTargetHabit = snapshot.quitHabits.firstOrNull()
                                showUrgeSosDialog = true
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.2.dp, FitLifeTheme.colors.error.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quit_urge_sos_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                FitLifeTheme.colors.error.copy(alpha = 0.24f),
                                                FitLifeTheme.colors.surfaceRaised
                                            )
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = FitLifeTheme.colors.error,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.EmergencyShare,
                                                contentDescription = "Urge SOS",
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "URGE SOS • 5-MINUTE RESCUE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FitLifeTheme.colors.error,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            "Feeling tempted right now?",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Guided breathing, 2-min quick workout, and your Why.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = FitLifeTheme.colors.error
                                    )
                                }
                            }
                        }
                    }

                    // Private, judgment-free first-open intro card
                    if (!snapshot.privacy.quitIntroSeen) {
                        item {
                            FitLifeCard(selected = true) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = FitLifeTheme.colors.accentForText
                                    )
                                    Text(
                                        "Private, Judgment-Free Space",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "Your habits, triggers, and streaks are encrypted locally on your device. No social sharing, no shame—only steady support one day at a time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FitLifePrimaryButton(
                                        text = "Add Habit to Quit",
                                        icon = Icons.Rounded.Add,
                                        onClick = { showAddQuitDialog = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FitLifeOutlinedButton(
                                        text = "Got It",
                                        onClick = { viewModel.dismissQuitIntro() }
                                    )
                                }
                            }
                        }
                    }

                    when (subTab) {
                        0 -> {
                            // Summary strip + Add button
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Active Commitments (${snapshot.quitHabits.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val beatenTotal = snapshot.urgeRescueLogs.count { it.beaten }
                                        Text(
                                            "$beatenTotal urges beaten • Encrypted locally",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FitLifeOutlinedButton(
                                        text = "Add Habit",
                                        icon = Icons.Rounded.Add,
                                        onClick = { showAddQuitDialog = true },
                                        modifier = Modifier.testTag("quit_add_habit_btn")
                                    )
                                }
                            }

                            if (snapshot.quitHabits.isEmpty()) {
                                item {
                                    FitLifeCard {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Spa,
                                                contentDescription = null,
                                                tint = FitLifeTheme.colors.accentForText,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Text(
                                                "Start Your First Clean Streak",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                "Pick habits like smoking, vaping, social media, junk food, sugar, gaming, or add your own private goal.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            FitLifePrimaryButton(
                                                text = "Choose Habits to Quit",
                                                icon = Icons.Rounded.AddCircleOutline,
                                                onClick = { showAddQuitDialog = true },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(snapshot.quitHabits, key = { it.id }) { habit ->
                                    QuitHabitTrackerCard(
                                        habit = habit,
                                        todayCheckIn = snapshot.quitCheckIns.firstOrNull {
                                            it.habitId == habit.id &&
                                                it.dateEpochDay == java.time.LocalDate.now().toEpochDay()
                                        },
                                        nowMillis = nowMillis,
                                        onCheckInClean = {
                                            viewModel.checkInQuitHabit(habit.id, QuitCheckInStatus.CLEAN)
                                        },
                                        onCheckInStruggled = {
                                            viewModel.checkInQuitHabit(habit.id, QuitCheckInStatus.STRUGGLED)
                                        },
                                        onCheckInRelapsed = { relapseDialogHabit = habit },
                                        onOpenSos = {
                                            sosTargetHabit = habit
                                            showUrgeSosDialog = true
                                        },
                                        onLogTrigger = { triggerLogHabit = habit },
                                        onRemove = { viewModel.removeQuitHabit(habit.id) }
                                    )
                                }
                            }
                        }

                        1 -> {
                            // Insights & Triggers sub-tab
                            item {
                                val insights = remember(snapshot.triggerLogs, snapshot.urgeRescueLogs) {
                                    LifeScoreEngine.analyzeTriggers(snapshot.triggerLogs, snapshot.urgeRescueLogs)
                                }
                                QuitInsightsSection(
                                    insights = insights,
                                    recentLogs = snapshot.triggerLogs,
                                    onLogTrigger = {
                                        triggerLogHabit = snapshot.quitHabits.firstOrNull()
                                            ?: QuitHabit(id = "general", name = "General Habit", presetKey = "custom")
                                    },
                                    onOpenAiCoach = onOpenAiCoach
                                )
                            }
                        }

                        2 -> {
                            // Milestones & Badges sub-tab
                            item {
                                QuitMilestonesSection(
                                    habits = snapshot.quitHabits,
                                    nowMillis = nowMillis
                                )
                            }
                        }
                    }

                    // Medical & Care Disclaimer (Always present on Quit tab)
                    item {
                        FitLifeCard(
                            containerColor = FitLifeTheme.colors.surfaceRaised.copy(alpha = 0.7f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Wellness Support Notice: FitLife supports personal habit change and is not medical or clinical treatment. For severe addiction or distress, please speak with a qualified doctor or counselor.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (showAddQuitDialog) {
                AddQuitHabitDialog(
                    existingKeys = snapshot.quitHabits.map { it.presetKey }.toSet(),
                    onAddPreset = { preset ->
                        viewModel.addQuitHabit(
                            name = preset.displayName,
                            presetKey = preset.key,
                            dailyMoneySaved = preset.defaultMoneyPerDay,
                            dailyMinutesSaved = preset.defaultMinutesPerDay
                        )
                    },
                    onAddCustom = { customName, moneyPerDay, minsPerDay ->
                        viewModel.addQuitHabit(
                            name = customName,
                            presetKey = "custom",
                            dailyMoneySaved = moneyPerDay,
                            dailyMinutesSaved = minsPerDay
                        )
                    },
                    onDismiss = { showAddQuitDialog = false }
                )
            }

            if (showUrgeSosDialog) {
                UrgeSosRescueDialog(
                    habit = sosTargetHabit,
                    myWhy = snapshot.privacy.myWhyText,
                    voiceCoachingEnabled = viewModel.prefs.voiceCoachingEnabled,
                    reducedMotionEnabled = viewModel.prefs.reducedMotionEnabled,
                    onVoiceToggled = { viewModel.prefs.voiceCoachingEnabled = it },
                    onSaveMyWhy = { viewModel.updateMyWhyText(it) },
                    onFinished = { beaten, durationSec ->
                        viewModel.recordUrgeRescueResult(sosTargetHabit?.id, beaten, durationSec)
                        showUrgeSosDialog = false
                        if (!beaten) {
                            triggerLogHabit = sosTargetHabit ?: QuitHabit(id = "general", name = "Habit", presetKey = "custom")
                        }
                    },
                    onDismiss = { showUrgeSosDialog = false }
                )
            }

            relapseDialogHabit?.let { habit ->
                RelapseSupportDialog(
                    habit = habit,
                    onConfirmRestart = { mood, place, triggerText ->
                        viewModel.checkInQuitHabit(
                            habitId = habit.id,
                            status = QuitCheckInStatus.RELAPSED,
                            triggerNote = triggerText,
                            mood = mood,
                            place = place
                        )
                        relapseDialogHabit = null
                    },
                    onDismiss = { relapseDialogHabit = null }
                )
            }

            triggerLogHabit?.let { habit ->
                TriggerLogModalDialog(
                    habit = habit,
                    onSave = { mood, place, beforeEvent, hour ->
                        viewModel.logTriggerEntry(habit.id, mood, place, beforeEvent, hour)
                        triggerLogHabit = null
                    },
                    onDismiss = { triggerLogHabit = null }
                )
            }
        }
    }
}

@Composable
private fun QuitHabitTrackerCard(
    habit: QuitHabit,
    todayCheckIn: QuitCheckIn?,
    nowMillis: Long,
    onCheckInClean: () -> Unit,
    onCheckInStruggled: () -> Unit,
    onCheckInRelapsed: () -> Unit,
    onOpenSos: () -> Unit,
    onLogTrigger: () -> Unit,
    onRemove: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val days = habit.currentStreakDays(nowMillis)
    val hours = habit.remainingHoursToday(nowMillis)
    val bestDays = habit.effectiveBestStreakDays(nowMillis)
    val moneySaved = habit.moneySavedTotal(nowMillis)
    val minsSaved = habit.minutesSavedTotal(nowMillis)
    var showMenu by remember { mutableStateOf(false) }

    FitLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Best streak: ${bestDays}d • Urges beaten: ${habit.urgesBeatenCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Habit options")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Urge SOS") },
                        leadingIcon = { Icon(Icons.Rounded.EmergencyShare, null) },
                        onClick = {
                            showMenu = false
                            onOpenSos()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Log Trigger") },
                        leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                        onClick = {
                            showMenu = false
                            onLogTrigger()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove Habit", color = DangerRed) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = DangerRed) },
                        onClick = {
                            showMenu = false
                            onRemove()
                        }
                    )
                }
            }
        }

        // Live streak banner + optional money/time saved
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = FitLifeTheme.colors.accentGlow,
            border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${days}d ${hours}h clean",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = FitLifeTheme.colors.accentForText
                    )
                    val nextM = habit.nextMilestoneDays(nowMillis)
                    Text(
                        text = if (nextM != null) "Next badge: $nextM days" else "All milestones reached!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (moneySaved > 0.0) {
                        Text(
                            text = String.format(Locale.US, "$%.2f saved", moneySaved),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = FitLifeTheme.colors.accentForText
                        )
                    }
                    if (minsSaved > 0) {
                        Text(
                            text = "${minsSaved / 60}h ${minsSaved % 60}m reclaimed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Daily Check-in Buttons: Clean / Struggled / Relapsed
        Text(
            text = if (todayCheckIn != null) "Today's check-in: ${todayCheckIn.status.label}" else "Daily Check-In",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isClean = todayCheckIn?.status == QuitCheckInStatus.CLEAN
            val isStruggled = todayCheckIn?.status == QuitCheckInStatus.STRUGGLED
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckInClean()
                },
                shape = RoundedCornerShape(14.dp),
                color = if (isClean) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                border = BorderStroke(1.dp, if (isClean) FitLifeTheme.colors.accent else FitLifeTheme.colors.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = "Clean",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isClean) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckInStruggled()
                },
                shape = RoundedCornerShape(14.dp),
                color = if (isStruggled) FitWarning.copy(alpha = 0.22f) else FitLifeTheme.colors.surfaceRaised,
                border = BorderStroke(1.dp, if (isStruggled) FitWarning else FitLifeTheme.colors.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = "Struggled",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isStruggled) FitWarning else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckInRelapsed()
                },
                shape = RoundedCornerShape(14.dp),
                color = FitLifeTheme.colors.surfaceRaised,
                border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = "Relapsed",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuitInsightsSection(
    insights: TriggerInsightsSummary,
    recentLogs: List<TriggerLogEntry>,
    onLogTrigger: () -> Unit,
    onOpenAiCoach: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FitLifeCard(raised = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Trigger Patterns & Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${insights.totalLogs} triggers logged • ${insights.urgesBeatenTotal} urges beaten",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FitLifeOutlinedButton(
                    text = "Log Trigger",
                    icon = Icons.Rounded.Add,
                    onClick = onLogTrigger
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightMiniTile("Risky Time", insights.riskyTimeWindow, Modifier.weight(1f))
                InsightMiniTile("Top Mood", insights.topMood, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightMiniTile("Top Place", insights.topPlace, Modifier.weight(1f))
                InsightMiniTile("Urges Beaten", "${insights.urgesBeatenTotal}", Modifier.weight(1f))
            }

            if (insights.topTriggers.isNotEmpty()) {
                HorizontalDivider(color = FitLifeTheme.colors.border)
                Text("Most Frequent Triggers", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                insights.topTriggers.forEach { (label, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(
                            "${count}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FitLifeTheme.colors.accentForText
                        )
                    }
                }
            }
        }

        FitLifeCard {
            Text("Supportive Action Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            insights.actionableTips.forEach { tip ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = FitLifeTheme.colors.accentForText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FitLifeOutlinedButton(
                text = "Talk Through Triggers with AI Coach",
                icon = Icons.Rounded.AutoAwesome,
                onClick = onOpenAiCoach,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (recentLogs.isEmpty()) {
            FitLifeCard {
                Text("No Triggers Logged Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Whenever an urge shows up, log the time, mood, place, and what happened right before—patterns become clear fast.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.US) }
            FitLifeCard {
                Text("Recent Trigger Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                recentLogs.take(8).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${entry.habitName} • ${entry.mood}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(fmt.format(Date(entry.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${entry.place} • ${entry.beforeEvent}",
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

@Composable
private fun InsightMiniTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitLifeTheme.colors.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuitMilestonesSection(
    habits: List<QuitHabit>,
    nowMillis: Long
) {
    var celebrateBadge by remember { mutableStateOf<Pair<String, Int>?>(null) }

    celebrateBadge?.let { (name, d) ->
        FitLifeCelebrationModal(
            type = CelebrationType.BADGE_UNLOCKED,
            title = "$d-Day Milestone Badge",
            subtitle = "You reached $d clean days on $name. Keep protecting your peace.",
            highlightMetric = "$d Days",
            highlightLabel = "Private Achievement",
            primaryActionLabel = "Close",
            onDismiss = { celebrateBadge = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (habits.isEmpty()) {
            FitLifeCard {
                Text("Milestones Unlock With Your Habits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Badges unlock at 1, 3, 7, 14, 30, 60, 90, 180, and 365 clean days. Add a habit in the Tracker tab to start earning them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            habits.forEach { habit ->
                val bestDays = habit.effectiveBestStreakDays(nowMillis)
                val unlocked = habit.unlockedMilestones(nowMillis)
                FitLifeCard {
                    Text(
                        "${habit.name} Milestones (${unlocked.size}/${QUIT_MILESTONE_DAYS.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Current: ${habit.currentStreakDays(nowMillis)}d • Best: ${bestDays}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QUIT_MILESTONE_DAYS.forEach { milestoneDays ->
                            val isUnlocked = bestDays >= milestoneDays
                            Surface(
                                onClick = { if (isUnlocked) celebrateBadge = habit.name to milestoneDays },
                                enabled = isUnlocked,
                                shape = RoundedCornerShape(14.dp),
                                color = if (isUnlocked) FitLifeTheme.colors.accentGlow else FitLifeTheme.colors.surfaceRaised,
                                border = BorderStroke(
                                    1.dp,
                                    if (isUnlocked) FitLifeTheme.colors.accent else FitLifeTheme.colors.border
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (isUnlocked) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "${milestoneDays}d",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isUnlocked) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun UrgeSosRescueDialog(
    habit: QuitHabit?,
    myWhy: String,
    voiceCoachingEnabled: Boolean,
    reducedMotionEnabled: Boolean,
    onVoiceToggled: (Boolean) -> Unit,
    onSaveMyWhy: (String) -> Unit,
    onFinished: (beaten: Boolean, durationSec: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var remainingSec by remember { mutableIntStateOf(300) } // 5-minute rescue timer
    var elapsedSec by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    var showCompletionQuestion by remember { mutableStateOf(false) }
    var showQuickWorkoutPlayer by remember { mutableStateOf(false) }
    var editingWhy by remember { mutableStateOf(false) }
    var whyDraft by remember(myWhy) { mutableStateOf(myWhy) }

    val motivationalLines = remember {
        listOf(
            "This feeling is a temporary wave. Ride it for 5 minutes and it loses its power.",
            "You are not giving something up—you are taking your energy and self-respect back.",
            "Change your room, move your body for 2 minutes, and breathe slowly.",
            "One pause right now protects the person you are becoming."
        )
    }

    LaunchedEffect(isRunning, showCompletionQuestion) {
        while (isRunning && !showCompletionQuestion && remainingSec > 0) {
            delay(1000L)
            remainingSec--
            elapsedSec++
            if (remainingSec == 0) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showCompletionQuestion = true
            }
        }
    }

    // Guided breathing phase (14-second cycle: 4s inhale, 4s hold, 6s exhale)
    val breathSec = elapsedSec % 14
    val breathLabel = when {
        breathSec < 4 -> "Breathe In Slowly (4s)"
        breathSec < 8 -> "Hold Gently (4s)"
        else -> "Long Exhale (6s)"
    }
    val infiniteTransition = rememberInfiniteTransition(label = "sos_breath")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_breath_scale"
    )

    if (showQuickWorkoutPlayer) {
        val quickPlaylist = remember {
            listOf(
                ExerciseAnimationLibrary.findBestMatch("jumping_jack").copy(defaultSets = 1, defaultRepsOrSeconds = 30, restSeconds = 5),
                ExerciseAnimationLibrary.findBestMatch("bodyweight_squat").copy(defaultSets = 1, defaultRepsOrSeconds = 12, restSeconds = 5),
                ExerciseAnimationLibrary.findBestMatch("push_up").copy(defaultSets = 1, defaultRepsOrSeconds = 10, restSeconds = 5),
                ExerciseAnimationLibrary.findBestMatch("plank").copy(defaultSets = 1, defaultRepsOrSeconds = 30, restSeconds = 5)
            )
        }
        WorkoutAnimationPlayerDialog(
            workoutTitle = "2-Min Urge Reset Circuit",
            playlist = quickPlaylist,
            voiceCoachingInitiallyEnabled = voiceCoachingEnabled,
            reducedMotionInitiallyEnabled = reducedMotionEnabled,
            onVoiceCoachingToggled = onVoiceToggled,
            onWorkoutFinished = { _, _, _, _ -> showQuickWorkoutPlayer = false },
            onDismiss = { showQuickWorkoutPlayer = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "URGE SOS • ${habit?.name ?: "Stay Steady"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FitLifeTheme.colors.error
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Urge SOS")
                    }
                }

                if (showCompletionQuestion) {
                    FitLifeCard(selected = true) {
                        Text(
                            "Did you get through it?",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Whether you pushed through or still feel shaky, logging honestly keeps you in control.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        FitLifePrimaryButton(
                            text = "Yes, I Got Through It!",
                            icon = Icons.Rounded.CheckCircle,
                            onClick = { onFinished(true, elapsedSec.coerceAtLeast(30)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FitLifeOutlinedButton(
                            text = "Not Yet — Log Trigger & Reset",
                            icon = Icons.Rounded.Refresh,
                            onClick = { onFinished(false, elapsedSec.coerceAtLeast(30)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    // 5-Minute Countdown + Breathing Circle
                    val mm = remainingSec / 60
                    val ss = remainingSec % 60
                    Text(
                        String.format(Locale.US, "%02d:%02d", mm, ss),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = FitLifeTheme.colors.accentForText
                    )
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .scale(if (isRunning) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(FitLifeTheme.colors.accentGlow)
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FitLifeTheme.colors.accent.copy(alpha = 0.25f),
                            border = BorderStroke(2.dp, FitLifeTheme.colors.accent),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                                Text(
                                    breathLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 2-Minute Quick Workout Button (reuses WorkoutAnimationPlayerDialog)
                    FitLifePrimaryButton(
                        text = "Do 2-Min Quick Workout Reset",
                        icon = Icons.Rounded.FitnessCenter,
                        onClick = { showQuickWorkoutPlayer = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Personal "My Why" Note
                    FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("My Why", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { editingWhy = !editingWhy }) {
                                Text(if (editingWhy) "Done" else "Edit", color = FitLifeTheme.colors.accentForText)
                            }
                        }
                        if (editingWhy) {
                            OutlinedTextField(
                                value = whyDraft,
                                onValueChange = { whyDraft = it },
                                label = { Text("Why this change matters to me") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FitLifeOutlinedButton(
                                text = "Save My Why",
                                onClick = {
                                    onSaveMyWhy(whyDraft)
                                    editingWhy = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = myWhy.ifBlank { "Add your personal 'My Why' note so you can read it here whenever an urge hits." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (myWhy.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Motivational Line
                    val line = motivationalLines[(elapsedSec / 20) % motivationalLines.size]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "\"$line\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FitLifeOutlinedButton(
                            text = if (isRunning) "Pause" else "Resume",
                            icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = { isRunning = !isRunning },
                            modifier = Modifier.weight(1f)
                        )
                        FitLifePrimaryButton(
                            text = "I'm Steady Now",
                            icon = Icons.Rounded.Check,
                            onClick = { showCompletionQuestion = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddQuitHabitDialog(
    existingKeys: Set<String>,
    onAddPreset: (QuitHabitPreset) -> Unit,
    onAddCustom: (name: String, moneyPerDay: Double, minsPerDay: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var moneyInput by remember { mutableStateOf("") }
    var minsInput by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Habit to Quit", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Stored privately & encrypted on your device only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUIT_HABIT_PRESETS.forEach { preset ->
                        val alreadyAdded = preset.key in existingKeys
                        FilterChip(
                            selected = alreadyAdded,
                            onClick = {
                                if (!alreadyAdded) onAddPreset(preset)
                            },
                            label = { Text(preset.displayName, maxLines = 1) },
                            leadingIcon = if (alreadyAdded) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }

                HorizontalDivider(color = FitLifeTheme.colors.border)
                Text("Or Add a Custom Habit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Custom habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = moneyInput,
                        onValueChange = { moneyInput = it },
                        label = { Text("$/day saved (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minsInput,
                        onValueChange = { minsInput = it },
                        label = { Text("Min/day saved") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            FitLifePrimaryButton(
                text = if (customName.isNotBlank()) "Add Custom & Done" else "Done",
                onClick = {
                    if (customName.isNotBlank()) {
                        onAddCustom(
                            customName,
                            moneyInput.toDoubleOrNull() ?: 0.0,
                            minsInput.toIntOrNull() ?: 30
                        )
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

@Composable
private fun RelapseSupportDialog(
    habit: QuitHabit,
    onConfirmRestart: (mood: String, place: String, triggerText: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMood by remember { mutableStateOf("Stressed") }
    var selectedPlace by remember { mutableStateOf("Home / Bedroom") }
    var triggerText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Restart. Every day is a new start.",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Setbacks happen on the road to change. Your best streak (${habit.effectiveBestStreakDays()} days) stays saved. Gently note what triggered it so you can spot the pattern:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = selectedMood,
                    onValueChange = { selectedMood = it },
                    label = { Text("How were you feeling? (Stressed, Tired, Bored...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = selectedPlace,
                    onValueChange = { selectedPlace = it },
                    label = { Text("Where were you?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = triggerText,
                    onValueChange = { triggerText = it },
                    label = { Text("What happened right before?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FitLifePrimaryButton(
                text = "Restart Clean Today",
                onClick = { onConfirmRestart(selectedMood, selectedPlace, triggerText) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { SingleLineButtonText("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TriggerLogModalDialog(
    habit: QuitHabit,
    onSave: (mood: String, place: String, beforeEvent: String, hour: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    var hour by remember { mutableIntStateOf(currentHour) }
    var mood by remember { mutableStateOf("Stressed") }
    var place by remember { mutableStateOf("Home") }
    var beforeEvent by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Trigger • ${habit.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Mood", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Stressed", "Bored", "Tired", "Anxious", "Lonely", "Restless").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }
                Text("Place", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Home", "Bedroom", "Work / Desk", "Outdoors", "Late Night Phone").forEach { p ->
                        FilterChip(selected = place == p, onClick = { place = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(
                    value = beforeEvent,
                    onValueChange = { beforeEvent = it },
                    label = { Text("What happened right before?") },
                    placeholder = { Text("e.g., Scrolling late after a tough day") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Time of day: ${String.format(Locale.US, "%02d:00", hour)}", style = MaterialTheme.typography.labelLarge)
                    Row {
                        IconButton(onClick = { hour = (hour + 23) % 24 }) { Icon(Icons.Rounded.Remove, "Earlier hour") }
                        IconButton(onClick = { hour = (hour + 1) % 24 }) { Icon(Icons.Rounded.Add, "Later hour") }
                    }
                }
            }
        },
        confirmButton = {
            FitLifePrimaryButton(
                text = "Save Trigger",
                onClick = { onSave(mood, place, beforeEvent, hour) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { SingleLineButtonText("Cancel") }
        }
    )
}
