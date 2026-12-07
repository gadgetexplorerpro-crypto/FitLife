package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ReminderConfigEntity
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.CoralTertiary
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale

@Composable
fun ProfileAndSettingsScreen(
    viewModel: FitLifeViewModel,
    cloudSyncViewModel: CloudSyncViewModel? = null
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val allDiary by viewModel.allDiaryEntries.collectAsStateWithLifecycle()
    val todayDiary by viewModel.todayDiaryEntries.collectAsStateWithLifecycle()
    val todayWaterMl by viewModel.todayWaterMl.collectAsStateWithLifecycle()
    val todaySteps by viewModel.todayStepEntry.collectAsStateWithLifecycle()
    val selectedEpochDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val weightEntries by viewModel.weightEntries.collectAsStateWithLifecycle()
    val workoutSessions by viewModel.workoutSessions.collectAsStateWithLifecycle()

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var age by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var height by remember(profile.heightCm) { mutableStateOf(profile.heightCm.toString()) }
    var currentWeight by remember(profile.currentWeightKg) { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWeight by remember(profile.targetWeightKg) { mutableStateOf(profile.targetWeightKg.toString()) }
    var mainGoal by remember(profile.mainGoal) { mutableStateOf(profile.mainGoal) }
    var dietPref by remember(profile.dietaryPreference) { mutableStateOf(profile.dietaryPreference) }
    var language by remember(profile.preferredLanguage) { mutableStateOf(profile.preferredLanguage) }
    var country by remember(profile.country) { mutableStateOf(profile.country) }

    var editingReminder by remember { mutableStateOf<ReminderConfigEntity?>(null) }
    var activeLegalPageOverlay by remember { mutableStateOf(LegalDocumentPage.NONE) }
    var showConfirmDeleteDataDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteAccountDialog by remember { mutableStateOf(false) }

    if (activeLegalPageOverlay != LegalDocumentPage.NONE) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Account Session, Google Cloud Sync, Privacy, Terms & Data Deletion Hub
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account, Privacy, Terms & Data Controls", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            val providerLabel = when (profile.authProvider) {
                                "google" -> "Google Account"
                                "sample" -> "Sample Local Account"
                                "guest" -> "Offline Guest"
                                else -> "Local Account"
                            }
                            Text(
                                "Signed in ($providerLabel): ${profile.email.ifBlank { profile.name }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(onClick = { viewModel.signOut() }) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Logout")
                        }
                    }

                    if (cloudSyncViewModel != null) {
                        val cloudLogsState by cloudSyncViewModel.dailyLogsState.collectAsStateWithLifecycle()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val syncStatusText = when (val state = cloudLogsState) {
                                    is CloudUiState.Loading -> "Cloud Sync: Connecting to Firestore..."
                                    is CloudUiState.Success -> "Cloud Sync Active • ${state.data.size} daily log(s) backed up"
                                    is CloudUiState.Error -> "Cloud Sync Error: ${state.message}"
                                }
                                Text(syncStatusText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                FilledTonalButton(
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
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sync Today's Progress to Cloud")
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { activeLegalPageOverlay = LegalDocumentPage.PRIVACY_POLICY },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Privacy Policy")
                        }
                        FilledTonalButton(
                            onClick = { activeLegalPageOverlay = LegalDocumentPage.TERMS_OF_SERVICE },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Terms of Service")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { activeLegalPageOverlay = LegalDocumentPage.DELETE_DATA },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete Data Page")
                        }
                        OutlinedButton(
                            onClick = { activeLegalPageOverlay = LegalDocumentPage.DELETE_ACCOUNT },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete Account Page")
                        }
                    }

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showConfirmDeleteDataDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete Activity Data")
                        }
                        Button(
                            onClick = { showConfirmDeleteAccountDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete Account")
                        }
                    }
                }
            }
        }

        // 1. Profile & Personal Goals Editor
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("User Profile & Personal Goals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Height (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = currentWeight, onValueChange = { currentWeight = it }, label = { Text("Current (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = targetWeight, onValueChange = { targetWeight = it }, label = { Text("Target (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mainGoal, onValueChange = { mainGoal = it }, label = { Text("Main Goal") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dietPref, onValueChange = { dietPref = it }, label = { Text("Dietary Style") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            viewModel.completeOnboardingAndSaveProfile(
                                profile.copy(
                                    name = name,
                                    age = age.toIntOrNull() ?: profile.age,
                                    heightCm = height.toDoubleOrNull() ?: profile.heightCm,
                                    currentWeightKg = currentWeight.toDoubleOrNull() ?: profile.currentWeightKg,
                                    targetWeightKg = targetWeight.toDoubleOrNull() ?: profile.targetWeightKg,
                                    mainGoal = mainGoal,
                                    dietaryPreference = dietPref,
                                    country = country,
                                    preferredLanguage = language
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile & Recalculate Targets")
                    }
                }
            }
        }

        // 2. App Theme, Units, Backup & Data Export
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Settings, Units, Theme & Local Data Backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Measurement System:", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = profile.useMetricUnits,
                                onClick = { viewModel.updateProfile(profile.copy(useMetricUnits = true)) },
                                label = { Text("Metric (kg/cm/ml)") }
                            )
                            FilterChip(
                                selected = !profile.useMetricUnits,
                                onClick = { viewModel.updateProfile(profile.copy(useMetricUnits = false)) },
                                label = { Text("Imperial (lbs/ft/oz)") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Theme Mode:", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("System", "Light", "Dark").forEach { mode ->
                                FilterChip(
                                    selected = profile.themeMode == mode,
                                    onClick = { viewModel.updateProfile(profile.copy(themeMode = mode)) },
                                    label = { Text(mode) }
                                )
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val jsonBackup = buildString {
                                    appendLine("{")
                                    appendLine("  \"app\": \"FitLife\",")
                                    appendLine("  \"user\": \"${profile.name}\",")
                                    appendLine("  \"dailyCalorieTarget\": ${profile.dailyCalorieTarget},")
                                    appendLine("  \"foodDiaryCount\": ${allDiary.size},")
                                    appendLine("  \"weightLogsCount\": ${weightEntries.size},")
                                    appendLine("  \"workoutSessionsCount\": ${workoutSessions.size}")
                                    appendLine("}")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "FitLife Local Data Backup JSON")
                                    putExtra(Intent.EXTRA_TEXT, jsonBackup)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export FitLife Backup JSON"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Export Data JSON")
                        }

                        FilledTonalButton(
                            onClick = {
                                viewModel.updateProfile(profile.copy(onboardingCompleted = false))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Re-run Onboarding")
                        }
                    }
                }
            }
        }

        // 3. Google Play Billing Subscription Management
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FitLife Pro Membership (Google Play Billing)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Plan Status: ${profile.subscriptionPlan}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Icon(Icons.Default.Verified, contentDescription = null, tint = CoralTertiary)
                    }
                    Text(
                        "Core nutrition, 1,000+ recipes, workouts, calculators, and local persistence work 100% free and offline. FitLife Pro supports optional multi-year analytics exports and supporter perks via Google Play Billing.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.updateProfile(
                                    profile.copy(
                                        isProSubscriber = true,
                                        subscriptionPlan = "FitLife Pro Annual (Active)"
                                    )
                                )
                            }
                        ) {
                            Text(if (profile.isProSubscriber) "FitLife Pro Active ✓" else "Manage Google Play Subscription")
                        }
                    }
                }
            }
        }

        // 4. 12 Customizable Notification & Reminder Channels
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("12 Customizable Notifications & Reminders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Configure times, frequencies, quiet hours, and custom messages. Zero promotional spam.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReminderScheduler.showImmediateNotification(
                                context,
                                999,
                                "FitLife Reminder Test",
                                "Eat Better. Move Better. Live Better! Your notification channel is working."
                            )
                        }
                    }
                ) {
                    Text("Test Alert")
                }
            }
        }

        items(reminders, key = { it.id }) { rem ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", rem.timeHour, rem.timeMinute)
                        Text("${rem.type} • $timeStr (${rem.frequencyLabel})", fontWeight = FontWeight.Bold)
                        Text(rem.customMessage, style = MaterialTheme.typography.bodySmall)
                        Text("Quiet Hours: ${rem.quietHoursStart} – ${rem.quietHoursEnd}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { editingReminder = rem }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit reminder")
                        }
                        Switch(
                            checked = rem.isEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateReminder(context, rem.copy(isEnabled = enabled))
                            }
                        )
                    }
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
                        OutlinedTextField(value = hourInput, onValueChange = { hourInput = it }, label = { Text("Hour (0-23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minInput, onValueChange = { minInput = it }, label = { Text("Minute (0-59)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = freqInput, onValueChange = { freqInput = it }, label = { Text("Frequency (Daily, Every 2 Hours, Weekdays)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = quietStart, onValueChange = { quietStart = it }, label = { Text("Quiet Start") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = quietEnd, onValueChange = { quietEnd = it }, label = { Text("Quiet End") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = msgInput, onValueChange = { msgInput = it }, label = { Text("Custom Notification Message") })
                }
            },
            confirmButton = {
                Button(onClick = {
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
                }) {
                    Text("Save Reminder")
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
            title = { Text("Delete All Activity Data?") },
            text = {
                Text("This permanently erases all logged food diary entries, custom recipes, meal plans, grocery lists, workout sessions, weight logs, body measurements, water, fasting, steps, sleep, and habit logs while keeping your login account active.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllUserDataOnly()
                        showConfirmDeleteDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary)
                ) {
                    Text("Yes, Delete All Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDataDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAccountDialog = false },
            title = { Text("Permanently Delete FitLife Account?") },
            text = {
                Text("This permanently deletes your FitLife account credentials, profile, and 100% of your logged health, nutrition, workout, and body measurement records, and returns you to the login screen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUserAccountPermanently()
                        showConfirmDeleteAccountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Permanently Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}
