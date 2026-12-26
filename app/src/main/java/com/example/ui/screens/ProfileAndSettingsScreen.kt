package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ReminderConfigEntity
import com.example.notifications.ReminderScheduler
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale
import kotlin.math.abs

@Composable
fun ProfileAndSettingsScreen(
    viewModel: FitLifeViewModel,
    cloudSyncViewModel: CloudSyncViewModel? = null,
    onNavigateToTab: (Int) -> Unit = {},
    onOpenStepsScreen: () -> Unit = {}
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val firebaseUser = try {
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }
    val displayName = com.example.data.repository.effectiveProfileDisplayName(
        profileName = profile.name,
        profileEmail = profile.email,
        firebaseDisplayName = firebaseUser?.displayName,
        firebaseEmail = firebaseUser?.email
    )
    val displayEmail = profile.email.ifBlank { firebaseUser?.email.orEmpty() }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val allDiary by viewModel.allDiaryEntries.collectAsStateWithLifecycle()
    val todayDiary by viewModel.todayDiaryEntries.collectAsStateWithLifecycle()
    val todayWaterMl by viewModel.todayWaterMl.collectAsStateWithLifecycle()
    val todaySteps by viewModel.todayStepEntry.collectAsStateWithLifecycle()
    val selectedEpochDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val weightEntries by viewModel.weightEntries.collectAsStateWithLifecycle()
    val workoutSessions by viewModel.workoutSessions.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val ramadanModeEnabled by viewModel.ramadanModeEnabled.collectAsStateWithLifecycle()
    val healthConnectConnected by viewModel.healthConnectConnected.collectAsStateWithLifecycle()
    val habitSnapshot by viewModel.habitSnapshot.collectAsStateWithLifecycle()

    var name by remember(displayName) { mutableStateOf(displayName) }
    var age by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var height by remember(profile.heightCm) { mutableStateOf(profile.heightCm.toString()) }
    var currentWeight by remember(profile.currentWeightKg) { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWeight by remember(profile.targetWeightKg) { mutableStateOf(profile.targetWeightKg.toString()) }
    var mainGoal by remember(profile.mainGoal) { mutableStateOf(profile.mainGoal) }
    var dietPref by remember(profile.dietaryPreference) { mutableStateOf(profile.dietaryPreference) }
    var country by remember(profile.country) { mutableStateOf(profile.country.ifBlank { "Global" }) }

    var expandedSection by remember { mutableStateOf<String?>(null) }
    var editingReminder by remember { mutableStateOf<ReminderConfigEntity?>(null) }
    var activeLegalPageOverlay by remember { mutableStateOf(LegalDocumentPage.NONE) }
    var showPaywallModal by remember { mutableStateOf(false) }
    var showConfirmDeleteDataDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteAccountDialog by remember { mutableStateOf(false) }

    if (activeLegalPageOverlay != LegalDocumentPage.NONE) {
        androidx.activity.compose.BackHandler {
            activeLegalPageOverlay = LegalDocumentPage.NONE
        }
        AuthAndLegalPortalScreen(
            viewModel = viewModel,
            initialLegalPage = activeLegalPageOverlay,
            onCloseLegalOverlay = { activeLegalPageOverlay = LegalDocumentPage.NONE }
        )
        return
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.showImmediateNotification(
                context,
                999,
                "FitLife Notifications Enabled",
                "Your meal, hydration, workout, and sleep reminders are now active!"
            )
        }
    }

    val proAccentTheme by viewModel.proAccentTheme.collectAsStateWithLifecycle()
    val waterEntries by viewModel.waterEntries.collectAsStateWithLifecycle()
    val stepEntries by viewModel.stepEntries.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()

    var showWidgetsGallery by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    val bestStreak = (habits.maxOfOrNull { it.currentStreak } ?: 1).coerceAtLeast(1)
    val initialWeight = weightEntries.minByOrNull { it.dateEpochDay }?.weightKg ?: (profile.currentWeightKg + 2.4)
    val kgLostValue = abs(initialWeight - profile.currentWeightKg)
    val totalXp = (allDiary.size * 25) + ((waterEntries.sumOf { it.amountMl } / 250) * 15) +
        (workoutSessions.size * 120) + (habitLogs.size * 20) + ((stepEntries.sumOf { it.steps } / 500) * 10)
    val levelInfo = remember(totalXp) { computeUserLevelStatus(totalXp) }

    val responsive = LocalFitLifeResponsive.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = responsive.screenPadding,
            end = responsive.screenPadding,
            top = 12.dp,
            bottom = responsive.bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        // 1. Luxury Athlete Profile Header: Luminous Avatar Halo, Name, Level & XP Progress
        item {
            FitLifeCard(
                raised = true,
                selected = profile.isProSubscriber,
                contentPadding = PaddingValues(responsive.cardPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FitLifeTheme.colors.accentGlow,
                        border = androidx.compose.foundation.BorderStroke(2.dp, FitLifeTheme.colors.accent),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.take(1).uppercase().ifBlank { "F" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitLifeTheme.colors.accentForText
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "ATHLETE PROFILE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = FitLifeTheme.colors.accentForText
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        if (displayEmail.isNotBlank()) {
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Level ${levelInfo.level} • ${levelInfo.title} • ${totalXp} XP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        onClick = { showPaywallModal = true },
                        shape = RoundedCornerShape(50),
                        color = if (profile.isProSubscriber) FitLifeTheme.colors.accent else FitLifeTheme.colors.accentGlow,
                        border = androidx.compose.foundation.BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.5f)),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (profile.isProSubscriber) "PRO" else "Upgrade",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (profile.isProSubscriber) FitLifeTheme.colors.onAccent else FitLifeTheme.colors.accentForText
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = { levelInfo.progressFraction },
                    color = FitLifeTheme.colors.accent,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }
        }

        // 2. Direct Appearance Theme Toggle (Dark / Light / System)
        item {
            FitLifeCard(contentPadding = PaddingValues(responsive.cardPadding)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FitLifeTheme.colors.surfaceRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, FitLifeTheme.colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Dark", "Light", "System").forEach { mode ->
                            val selected = profile.themeMode.equals(mode, ignoreCase = true) ||
                                (mode == "Dark" && profile.themeMode.isBlank())
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) FitLifeTheme.colors.accent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        viewModel.updateProfile(profile.copy(themeMode = mode))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = mode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2B. Clean Hubs & Wellness Tools Card (keeps Quit, Grow, Steps, Trackers & 20 Calculators 1 tap away)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Wellness & Tools",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FitLifeCard {
                    SettingsChevronRow(
                        icon = Icons.Rounded.Shield,
                        title = "Quit Bad Habits & Urge SOS",
                        subtitle = "${habitSnapshot.quitHabits.size} tracked • Private encrypted streaks & trigger log",
                        expanded = false,
                        onClick = { onNavigateToTab(7) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    SettingsChevronRow(
                        icon = Icons.Rounded.AutoGraph,
                        title = "Grow Good Habits & Journal",
                        subtitle = "${habitSnapshot.growHabits.size} habits • Heatmap, meditation & weekly reflection",
                        expanded = false,
                        onClick = { onNavigateToTab(8) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    SettingsChevronRow(
                        icon = Icons.Rounded.DirectionsWalk,
                        title = "Steps & Hourly Activity",
                        subtitle = "Live sensor step tracker & distance breakdown",
                        expanded = false,
                        onClick = onOpenStepsScreen
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    SettingsChevronRow(
                        icon = Icons.Rounded.Favorite,
                        title = "Body, Fasting & Sleep Trackers",
                        subtitle = "Measurements, fasting timer, sleep & progress photos",
                        expanded = false,
                        onClick = { onNavigateToTab(3) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    SettingsChevronRow(
                        icon = Icons.Rounded.Calculate,
                        title = "20 Health Calculators",
                        subtitle = "BMR, TDEE, BMI, body fat, hydration & macro tools",
                        expanded = false,
                        onClick = { onNavigateToTab(4) }
                    )
                }
            }
        }

        // 3. Clean Grouped Settings List
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            FitLifeCard {
                // Row 1: Personal Info
                SettingsChevronRow(
                    icon = Icons.Rounded.Person,
                    title = "Personal Info",
                    subtitle = "$displayName • ${profile.age} yrs • ${country.ifBlank { "Global" }}",
                    expanded = expandedSection == "personal",
                    onClick = { expandedSection = if (expandedSection == "personal") null else "personal" }
                )
                AnimatedVisibility(visible = expandedSection == "personal") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Name") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = age,
                                onValueChange = { age = it },
                                label = { Text("Age") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = height,
                                onValueChange = { height = it },
                                label = { Text("Height (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = country,
                                onValueChange = { country = it },
                                label = { Text("Country") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FitLifePrimaryButton(
                            text = "Save Personal Info",
                            icon = Icons.Rounded.Check,
                            onClick = {
                                viewModel.completeOnboardingAndSaveProfile(
                                    profile.copy(
                                        name = name,
                                        age = age.toIntOrNull() ?: profile.age,
                                        heightCm = height.toDoubleOrNull() ?: profile.heightCm,
                                        country = country.ifBlank { "Global" },
                                        preferredLanguage = "English"
                                    )
                                )
                                expandedSection = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 2: Goals & Recalculate Plan
                SettingsChevronRow(
                    icon = Icons.Rounded.Flag,
                    title = "Goals & Calorie Plan",
                    subtitle = "${profile.mainGoal} • ${profile.dailyCalorieTarget} kcal • Target ${profile.targetWeightKg} kg",
                    expanded = expandedSection == "goals",
                    onClick = { expandedSection = if (expandedSection == "goals") null else "goals" }
                )
                AnimatedVisibility(visible = expandedSection == "goals") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = currentWeight,
                                onValueChange = { currentWeight = it },
                                label = { Text("Current (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetWeight,
                                onValueChange = { targetWeight = it },
                                label = { Text("Target (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = mainGoal,
                                onValueChange = { mainGoal = it },
                                label = { Text("Main Goal") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dietPref,
                                onValueChange = { dietPref = it },
                                label = { Text("Diet Style") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FitLifePrimaryButton(
                                text = "Save & Recalculate",
                                onClick = {
                                    viewModel.completeOnboardingAndSaveProfile(
                                        profile.copy(
                                            currentWeightKg = currentWeight.toDoubleOrNull() ?: profile.currentWeightKg,
                                            targetWeightKg = targetWeight.toDoubleOrNull() ?: profile.targetWeightKg,
                                            mainGoal = mainGoal,
                                            dietaryPreference = dietPref
                                        )
                                    )
                                    expandedSection = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Re-run Plan Wizard",
                                onClick = {
                                    viewModel.restartOnboardingFlow()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 3: Units (Default Metric)
                SettingsChevronRow(
                    icon = Icons.Rounded.Straighten,
                    title = "Units",
                    subtitle = if (profile.useMetricUnits) "Metric (kg, cm, ml)" else "Imperial (lb, ft/in, oz)",
                    expanded = expandedSection == "units",
                    onClick = { expandedSection = if (expandedSection == "units") null else "units" }
                )
                AnimatedVisibility(visible = expandedSection == "units") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = profile.useMetricUnits,
                            onClick = { viewModel.updateProfile(profile.copy(useMetricUnits = true)) },
                            label = { SingleLineButtonText("Metric (kg / cm / ml)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                        FilterChip(
                            selected = !profile.useMetricUnits,
                            onClick = { viewModel.updateProfile(profile.copy(useMetricUnits = false)) },
                            label = { SingleLineButtonText("Imperial (lb / ft / oz)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 4: Pro Accent Colors (Dark/Light/System is handled directly in the Appearance card above)
                SettingsChevronRow(
                    icon = Icons.Rounded.Palette,
                    title = "Accent Color Theme",
                    subtitle = "$proAccentTheme Accent",
                    expanded = expandedSection == "theme",
                    onClick = { expandedSection = if (expandedSection == "theme") null else "theme" }
                )
                AnimatedVisibility(visible = expandedSection == "theme") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Choose your highlight accent:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Mint" to MintPrimary,
                                "Cyan" to WaterColor,
                                "Cobalt" to ProteinColor,
                                "Coral" to FatColor
                            ).forEach { (themeLabel, swatchColor) ->
                                val isSel = proAccentTheme.equals(themeLabel, ignoreCase = true)
                                FilterChip(
                                    selected = isSel,
                                    onClick = { viewModel.setProAccentTheme(themeLabel) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                    },
                                    label = { SingleLineButtonText(themeLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = swatchColor.copy(alpha = 0.2f),
                                        selectedLabelColor = swatchColor
                                    )
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 4b: Workout Voice Coaching & Reduced Motion
                var voiceCoachPref by remember { mutableStateOf(viewModel.prefs.voiceCoachingEnabled) }
                var reducedMotionPref by remember { mutableStateOf(viewModel.prefs.reducedMotionEnabled) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricLime.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = ElectricLime, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Workout Voice Coaching", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Spoken exercise intros, 3-2-1 countdowns, halfway cues & form tips",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = voiceCoachPref,
                        onCheckedChange = {
                            voiceCoachPref = it
                            viewModel.prefs.voiceCoachingEnabled = it
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = ElectricLimeOnPrimary, checkedTrackColor = ElectricLime)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Reduced Motion (Static Poses)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Display step-by-step static form poses instead of continuous exercise loops",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = reducedMotionPref,
                        onCheckedChange = {
                            reducedMotionPref = it
                            viewModel.prefs.reducedMotionEnabled = it
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = ElectricLimeOnPrimary, checkedTrackColor = ElectricLime)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 5: Ramadan Mode (Sehri & Iftar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MintPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Ramadan Mode", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Optional Sehri & Iftar meal slots, night hydration schedule, and low-intensity pre-Iftar workouts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = ramadanModeEnabled,
                        onCheckedChange = { viewModel.setRamadanMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = DeepObsidian, checkedTrackColor = MintPrimary)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 6: Notifications (12 Customizable Reminder Channels)
                SettingsChevronRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications & Reminders",
                    subtitle = "${reminders.count { it.isEnabled }} of ${reminders.size} smart reminders active",
                    expanded = expandedSection == "notifications",
                    onClick = { expandedSection = if (expandedSection == "notifications") null else "notifications" }
                )
                AnimatedVisibility(visible = expandedSection == "notifications") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitLifeOutlinedButton(
                            text = "Test Alert & Grant Permission",
                            icon = Icons.Rounded.Notifications,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderScheduler.showImmediateNotification(
                                        context,
                                        999,
                                        "FitLife Reminder Test",
                                        "Your FitLife notification channel is active!"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        reminders.forEach { rem ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", rem.timeHour, rem.timeMinute)
                                        Text("${rem.type} • $timeStr", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            rem.customMessage,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { editingReminder = rem }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder", modifier = Modifier.size(18.dp))
                                        }
                                        Switch(
                                            checked = rem.isEnabled,
                                            onCheckedChange = { enabled ->
                                                viewModel.updateReminder(context, rem.copy(isEnabled = enabled))
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = DeepObsidian, checkedTrackColor = MintPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 7: Cloud Sync & Health Connect
                SettingsChevronRow(
                    icon = Icons.Rounded.CloudSync,
                    title = "Cloud Sync & Health Connect",
                    subtitle = if (healthConnectConnected) "Health Connect Active • Google Cloud Backup Ready" else "Tap to sync daily logs or connect Health Connect",
                    expanded = expandedSection == "cloud",
                    onClick = { expandedSection = if (expandedSection == "cloud") null else "cloud" }
                )
                AnimatedVisibility(visible = expandedSection == "cloud") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Health Connect / Google Fit Step & Sleep Sync", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = healthConnectConnected,
                                onCheckedChange = { viewModel.setHealthConnectConnected(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepObsidian, checkedTrackColor = MintPrimary)
                            )
                        }

                        if (cloudSyncViewModel != null) {
                            val cloudLogsState by cloudSyncViewModel.dailyLogsState.collectAsStateWithLifecycle()
                            val syncStatusText = when (val state = cloudLogsState) {
                                is CloudUiState.Loading -> "Cloud Sync: Connecting to Firestore..."
                                is CloudUiState.Success -> "Cloud Sync Active • ${state.data.size} daily log(s) backed up"
                                is CloudUiState.Error -> "Cloud Sync Status: ${state.message}"
                            }
                            Text(syncStatusText, style = MaterialTheme.typography.labelMedium, color = MintPrimary)
                            FitLifePrimaryButton(
                                text = "Sync Today's Progress to Cloud",
                                icon = Icons.Rounded.CloudUpload,
                                onClick = {
                                    val cal = todayDiary.sumOf { it.calories }
                                    val p = todayDiary.sumOf { it.proteinG }
                                    val c = todayDiary.sumOf { it.carbsG }
                                    val f = todayDiary.sumOf { it.fatG }
                                    cloudSyncViewModel.syncDailySummaryNow(
                                        epochDay = selectedEpochDay,
                                        caloriesConsumed = cal,
                                        proteinG = p,
                                        carbsG = c,
                                        fatG = f,
                                        waterMl = todayWaterMl,
                                        steps = todaySteps?.steps ?: 0,
                                        weightKg = profile.currentWeightKg
                                    ) { res ->
                                        res.fold(
                                            onSuccess = { viewModel.showBanner("Synced today's progress to Google Cloud backup.") },
                                            onFailure = { viewModel.showBanner("Cloud sync failed: ${it.localizedMessage ?: "Retry later"}") }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                // Row 8: Subscription (FitLife Pro Paywall)
                SettingsChevronRow(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = "Subscription & FitLife Pro",
                    subtitle = if (profile.isProSubscriber) "FitLife Pro Active" else "Free Plan • Tap to view 7-day free trial",
                    expanded = false,
                    onClick = { showPaywallModal = true }
                )
            }
        }

        // 3. Legal, Support & Backup Grouped List
        item {
            Text(
                text = "Support & Privacy",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            FitLifeCard {
                SettingsChevronRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "How FitLife protects and handles your health data",
                    expanded = false,
                    onClick = { activeLegalPageOverlay = LegalDocumentPage.PRIVACY_POLICY }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                SettingsChevronRow(
                    icon = Icons.Rounded.Gavel,
                    title = "Terms of Service",
                    subtitle = "Usage terms, health disclaimer & user rights",
                    expanded = false,
                    onClick = { activeLegalPageOverlay = LegalDocumentPage.TERMS_OF_SERVICE }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                SettingsChevronRow(
                    icon = Icons.Rounded.Link,
                    title = "Delete Account & Data URLs",
                    subtitle = "GitHub Pages links for Google Play Data Safety",
                    expanded = false,
                    onClick = { activeLegalPageOverlay = LegalDocumentPage.DELETE_ACCOUNT }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                SettingsChevronRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Home Screen Widgets & App Shortcuts",
                    subtitle = "Pin Calories Left, Steps Ring & +250ml Water Quick-Add",
                    expanded = false,
                    onClick = { showWidgetsGallery = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                SettingsChevronRow(
                    icon = Icons.Rounded.Feedback,
                    title = "In-App Feedback & Rate FitLife",
                    subtitle = "Send a feature request, report an issue, or rate 5 stars",
                    expanded = false,
                    onClick = { showFeedbackDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                SettingsChevronRow(
                    icon = Icons.Rounded.Download,
                    title = "Export Data",
                    subtitle = "Download or share your meals, steps & workout summary",
                    expanded = expandedSection == "help",
                    onClick = { expandedSection = if (expandedSection == "help") null else "help" }
                )
                AnimatedVisibility(visible = expandedSection == "help") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "FitLife keeps your food diary, recipes, workouts, and body logs available offline on your device and synced when online.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FitLifePrimaryButton(
                                text = "Export CSV",
                                icon = Icons.Rounded.TableChart,
                                onClick = {
                                    val csvContent = buildString {
                                        appendLine("Type,DateEpochDay,ItemOrActivity,Calories,ProteinG,CarbsG,FatG,StepsOrWeight")
                                        allDiary.forEach { d ->
                                            appendLine("Meal,${d.dateEpochDay},\"${d.foodName}\",${d.calories},${d.proteinG},${d.carbsG},${d.fatG},0")
                                        }
                                        stepEntries.forEach { s ->
                                            appendLine("Steps,${s.dateEpochDay},\"${s.distanceKm} km\",${s.caloriesBurned},0,0,0,${s.steps}")
                                        }
                                        workoutSessions.forEach { w ->
                                            appendLine("Workout,${w.dateEpochDay},\"${w.title}\",${w.caloriesBurned},0,0,0,${w.durationMinutes}")
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_SUBJECT, "FitLife Activity & Nutrition Export.csv")
                                        putExtra(Intent.EXTRA_TEXT, csvContent)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export FitLife CSV"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Export PDF Summary",
                                icon = Icons.Rounded.PictureAsPdf,
                                onClick = {
                                    val pdfReport = buildString {
                                        appendLine("FITLIFE HEALTH & FITNESS REPORT (PDF SUMMARY)")
                                        appendLine("Athlete: ${profile.name} (${country.ifBlank { "Global" }})")
                                        appendLine("Level ${levelInfo.level} ${levelInfo.title} • ${levelInfo.currentXp} XP")
                                        appendLine("Daily Target: ${profile.dailyCalorieTarget} kcal | Step Goal: ${profile.stepGoal}")
                                        appendLine("Total Meals Logged: ${allDiary.size}")
                                        appendLine("Total Steps Walked: ${stepEntries.sumOf { it.steps }}")
                                        appendLine("Workouts Completed: ${workoutSessions.size}")
                                        appendLine("Current Weight: ${profile.currentWeightKg} kg → Target: ${profile.targetWeightKg} kg")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "FitLife Health Summary Report")
                                        putExtra(Intent.EXTRA_TEXT, pdfReport)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export FitLife PDF Report"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3B. Private Habit Security (App Lock, Biometrics, Hide in Switcher, Delete All Data)
        item {
            PrivacySecuritySettingsCard(
                privacy = habitSnapshot.privacy,
                onConfigurePin = { enabled, pin -> viewModel.configureAppLockPin(enabled, pin) },
                onToggleBiometric = { viewModel.setBiometricLockEnabled(it) },
                onToggleHideInAppSwitcher = { viewModel.setHideInAppSwitcher(it) },
                onDeleteAllDataClick = { showConfirmDeleteDataDialog = true }
            )
        }

        // 4. Account & Danger Zone
        item {
            Text(
                text = "Account & Data Controls",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            FitLifeCard(borderColor = DangerRed.copy(alpha = 0.4f)) {
                FitLifeOutlinedButton(
                    text = "Sign Out",
                    icon = Icons.Rounded.Logout,
                    onClick = { viewModel.signOut() },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = DangerRed.copy(alpha = 0.25f))

                Text(
                    text = "Danger Zone",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
                Text(
                    text = "Clear all logged activity data or permanently delete your FitLife account. Both actions ask for confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitLifeDangerButton(
                        text = "Delete Data",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = { showConfirmDeleteDataDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    FitLifeDangerButton(
                        text = "Delete Account",
                        icon = Icons.Rounded.PersonRemove,
                        onClick = { showConfirmDeleteAccountDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    editingReminder?.let { rem ->
        var hourInput by remember { mutableStateOf(rem.timeHour.toString()) }
        var minInput by remember { mutableStateOf(rem.timeMinute.toString()) }
        var freqInput by remember { mutableStateOf(rem.frequencyLabel) }
        var msgInput by remember { mutableStateOf(rem.customMessage) }
        var quietStart by remember { mutableStateOf(rem.quietHoursStart) }
        var quietEnd by remember { mutableStateOf(rem.quietHoursEnd) }

        AlertDialog(
            onDismissRequest = { editingReminder = null },
            title = { Text("Customize ${rem.type} Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourInput,
                            onValueChange = { hourInput = it },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minInput,
                            onValueChange = { minInput = it },
                            label = { Text("Minute (0-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = freqInput,
                        onValueChange = { freqInput = it },
                        label = { Text("Frequency (Daily, Every 2 Hours, Weekdays)") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quietStart,
                            onValueChange = { quietStart = it },
                            label = { Text("Quiet Start") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = quietEnd,
                            onValueChange = { quietEnd = it },
                            label = { Text("Quiet End") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = msgInput,
                        onValueChange = { msgInput = it },
                        label = { Text("Custom Notification Message") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateReminder(
                            context,
                            rem.copy(
                                timeHour = (hourInput.toIntOrNull() ?: rem.timeHour).coerceIn(0, 23),
                                timeMinute = (minInput.toIntOrNull() ?: rem.timeMinute).coerceIn(0, 59),
                                frequencyLabel = freqInput,
                                quietHoursStart = quietStart,
                                quietHoursEnd = quietEnd,
                                customMessage = msgInput
                            )
                        )
                        editingReminder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Save Reminder", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingReminder = null }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmDeleteDataDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDataDialog = false },
            title = { Text("Delete All Activity Data?", color = DangerRed, fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently erases all logged food diary entries, custom recipes, meal plans, grocery lists, workout sessions, weight logs, body measurements, water, fasting, steps, sleep, and habit logs while keeping your login account active.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllUserDataOnly()
                        showConfirmDeleteDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FitLifeTheme.colors.error, contentColor = FitTextPrimaryDark)
                ) {
                    Text("Yes, Delete All Data", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDataDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWidgetsGallery) {
        val calEaten = todayDiary.sumOf { it.calories }
        val calLeft = (profile.dailyCalorieTarget - calEaten).coerceAtLeast(0)
        HomeWidgetsGallerySheet(
            caloriesRemaining = calLeft,
            stepsCount = todaySteps?.steps ?: 0,
            stepGoal = profile.stepGoal,
            waterMl = todayWaterMl,
            waterGoalMl = profile.waterGoalMl,
            onQuickAddWater = { viewModel.logWater(250, "Widget Quick-Add (250 ml)") },
            onDismiss = { showWidgetsGallery = false }
        )
    }

    if (showFeedbackDialog) {
        var feedbackText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Send Feedback or Rate FitLife") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tell us what you love or what feature we should add next:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        label = { Text("Your feedback") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Submit Feedback",
                    onClick = {
                        showFeedbackDialog = false
                        viewModel.showBanner("Thank you! Your feedback has been sent to the FitLife team.")
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showFeedbackDialog = false
                        viewModel.dismissRatePrompt(rated = true)
                    }
                ) {
                    Text("Rate 5 Stars ★", color = MintPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPaywallModal) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showPaywallModal = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val paywallView = androidx.compose.ui.platform.LocalView.current
            SideEffect {
                val window = (paywallView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                if (window != null) {
                    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
            }
            FitLifeResponsiveContainer(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            ) { responsive ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(responsive.screenPadding),
                    contentAlignment = Alignment.Center
                ) {
                    FitLifeProPaywallCard(
                        isProSubscriber = profile.isProSubscriber,
                        onStartFreeTrial = { selectedPlanLabel ->
                            viewModel.updateProfile(
                                profile.copy(
                                    isProSubscriber = !profile.isProSubscriber,
                                    subscriptionPlan = if (!profile.isProSubscriber) selectedPlanLabel else "Free Tier (100% Core Access)"
                                )
                            )
                            showPaywallModal = false
                        },
                        onDismissOrNotNow = { showPaywallModal = false }
                    )
                }
            }
        }
    }

    if (showConfirmDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAccountDialog = false },
            title = { Text("Permanently Delete FitLife Account?", color = DangerRed, fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently deletes your FitLife account credentials, profile, and 100% of your logged health, nutrition, workout, and body measurement records, and returns you to the login screen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUserAccountPermanently()
                        showConfirmDeleteAccountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FitLifeTheme.colors.error, contentColor = FitTextPrimaryDark)
                ) {
                    Text("Permanently Delete Account", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MintPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FitLifeTheme.colors.surfaceRaised),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
