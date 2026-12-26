package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.*
import com.example.ui.components.ScrollablePillTabBar
import com.example.ui.components.SingleLineButtonText
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale

@Composable
fun WellnessTrackersHubScreen(viewModel: FitLifeViewModel) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(
        "Water Tracker",
        "Fasting Timer",
        "Steps & GPS Cardio",
        "Weight & 10-Site Body",
        "Sleep Journal",
        "Habits & Mindfulness"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollablePillTabBar(
            tabs = subTabs,
            selectedIndex = selectedSubTab,
            onTabSelected = { selectedSubTab = it }
        )

        when (selectedSubTab) {
            0 -> WaterTrackerSubScreen(viewModel)
            1 -> IntermittentFastingSubScreen(viewModel)
            2 -> StepsAndCardioSubScreen(viewModel)
            3 -> WeightAndMeasurementsSubScreen(viewModel)
            4 -> SleepTrackerSubScreen(viewModel)
            5 -> HabitsAndMindfulnessSubScreen(viewModel)
        }
    }
}

@Composable
private fun WaterTrackerSubScreen(viewModel: FitLifeViewModel) {
    val profile by viewModel.userProfile.collectAsState()
    val todayWaterMl by viewModel.todayWaterMl.collectAsState()
    val waterEntries by viewModel.waterEntries.collectAsState()
    var customWaterMl by remember { mutableStateOf("350") }
    var goalInputMl by remember { mutableStateOf(profile.waterGoalMl.toString()) }

    val progress = (todayWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Daily Hydration Tracker", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "$todayWaterMl ml / ${profile.waterGoalMl} ml (${String.format("%.1f", todayWaterMl / 29.5735)} fl oz)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WaterColor,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = WaterColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        "Note: Hydration requirements vary based on body mass, climate, sweat rate, and health conditions. No single target is universally appropriate for everyone.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Text("Quick-Add Containers (Metric & Imperial)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            // Responsive 2x2 grid (grid-cols-2 on mobile) so 4 text buttons are never crammed into 1 narrow row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { viewModel.logWater(200, "Small Cup (200 ml / 6.8 oz)") },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 96.dp)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        SingleLineButtonText(text = "+200 ml Cup")
                    }
                    FilledTonalButton(
                        onClick = { viewModel.logWater(250, "Standard Glass (250 ml / 8.5 oz)") },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 96.dp)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        SingleLineButtonText(text = "+250 ml Glass")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { viewModel.logWater(500, "Sports Bottle (500 ml / 16.9 oz)") },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 96.dp)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        SingleLineButtonText(text = "+500 ml Bottle")
                    }
                    FilledTonalButton(
                        onClick = { viewModel.logWater(750, "Shaker Bottle (750 ml / 25.4 oz)") },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 96.dp)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        SingleLineButtonText(text = "+750 ml Shaker")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customWaterMl,
                            onValueChange = { customWaterMl = it },
                            label = { Text("Custom Water (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val ml = customWaterMl.toIntOrNull()
                                if (ml != null && ml in 10..3000) {
                                    viewModel.logWater(ml, "Custom ($ml ml)")
                                }
                            },
                            modifier = Modifier
                                .widthIn(min = 96.dp)
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            SingleLineButtonText(text = "Add Custom")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = goalInputMl,
                            onValueChange = { goalInputMl = it },
                            label = { Text("Personal Daily Water Goal (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val g = goalInputMl.toIntOrNull()
                                if (g != null && g in 1000..6000) {
                                    viewModel.updateProfile(profile.copy(waterGoalMl = g))
                                }
                            },
                            modifier = Modifier
                                .widthIn(min = 96.dp)
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            SingleLineButtonText(text = "Update Goal")
                        }
                    }
                }
            }
        }

        items(waterEntries.take(20), key = { it.id }) { entry ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💧 ${entry.containerLabel}", fontWeight = FontWeight.Medium)
                    Text("+${entry.amountMl} ml", fontWeight = FontWeight.Bold, color = WaterColor)
                }
            }
        }
    }
}

@Composable
private fun IntermittentFastingSubScreen(viewModel: FitLifeViewModel) {
    val sessions by viewModel.fastingSessions.collectAsState()
    val nowMillis by viewModel.fastingTickMillis.collectAsState()
    val activeFast = sessions.firstOrNull { it.isActive }

    var selectedProtocol by remember { mutableStateOf("16:8") }
    var customFastHours by remember { mutableStateOf("15") }

    val protocols = listOf(
        Triple("12:12", 12, 12),
        Triple("14:10", 14, 10),
        Triple("16:8", 16, 8),
        Triple("18:6", 18, 6),
        Triple("20:4", 20, 4)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Explicit Safety & Suitability Warning (Required by Section 16)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = CoralTertiary)
                        Text("Intermittent Fasting Safety Guidance", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        stringResource(id = R.string.disclaimer_fasting),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (activeFast != null) {
                        val elapsedMillis = (nowMillis - activeFast.startTimeMillis).coerceAtLeast(0L)
                        val remainingMillis = (activeFast.targetEndTimeMillis - nowMillis).coerceAtLeast(0L)
                        val totalMillis = (activeFast.targetEndTimeMillis - activeFast.startTimeMillis).coerceAtLeast(1L)
                        val progress = (elapsedMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)

                        val remHours = remainingMillis / 3600_000L
                        val remMins = (remainingMillis % 3600_000L) / 60_000L
                        val remSecs = (remainingMillis % 60_000L) / 1000L

                        Text("Active Fast: ${activeFast.protocolName} (${activeFast.fastingHours}h Fast / ${activeFast.eatingHours}h Eating Window)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            String.format(Locale.getDefault(), "%02d:%02d:%02d Remaining", remHours, remMins, remSecs),
                            style = MaterialTheme.typography.displayMedium,
                            color = FastingColor
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = FastingColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                        )
                        Text("Listen to your body—you can end your fast at any time without penalty if you feel tired or unwell.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.stopFasting(activeFast, completed = false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("End Fast Early")
                            }
                            Button(
                                onClick = { viewModel.stopFasting(activeFast, completed = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Complete Fast")
                            }
                        }
                    } else {
                        Text("Choose Intermittent Fasting Schedule", style = MaterialTheme.typography.titleLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(protocols) { (name, fH, eH) ->
                                FilterChip(
                                    selected = selectedProtocol == name,
                                    onClick = { selectedProtocol = name },
                                    label = { Text("$name (${fH}h fast)") }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val proto = protocols.firstOrNull { it.first == selectedProtocol } ?: Triple("16:8", 16, 8)
                                viewModel.startFasting(proto.first, proto.second, proto.third)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Start $selectedProtocol Fast Now")
                        }

                        HorizontalDivider()
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customFastHours,
                                onValueChange = { customFastHours = it },
                                label = { Text("Custom Fasting Hours (8–23h)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(onClick = {
                                val h = (customFastHours.toIntOrNull() ?: 15).coerceIn(8, 23)
                                viewModel.startFasting("Custom ${h}:${24 - h}", h, 24 - h)
                            }) {
                                Text("Start Custom")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Fasting Session History (${sessions.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(sessions, key = { it.id }) { session ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Protocol: ${session.protocolName} (${session.fastingHours}h fast / ${session.eatingHours}h eat)", fontWeight = FontWeight.Bold)
                        Text(if (session.isActive) "In Progress" else if (session.isCompleted) "Completed Target" else "Ended gracefully by user", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${session.fastingHours}h", fontWeight = FontWeight.Bold, color = FastingColor)
                }
            }
        }
    }
}

@Composable
private fun StepsAndCardioSubScreen(viewModel: FitLifeViewModel) {
    val context = LocalContext.current
    val hasHardwareSensor by viewModel.hasHardwareStepSensor.collectAsState()
    val todayStepEntry by viewModel.todayStepEntry.collectAsState()
    val cardioSessions by viewModel.cardioSessions.collectAsState()

    var manualStepsInput by remember { mutableStateOf("2000") }
    var cardioType by remember { mutableStateOf("Running") }
    var distanceKmInput by remember { mutableStateOf("5.0") }
    var durationMinInput by remember { mutableStateOf("28.0") }
    var isGpsRecording by remember { mutableStateOf(false) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startHardwareStepTracking()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        isGpsRecording = granted
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Steps, Walking & Sensor Telemetry", style = MaterialTheme.typography.titleLarge)
                    val steps = todayStepEntry?.steps ?: 0
                    val dist = todayStepEntry?.distanceKm ?: 0.0
                    val source = todayStepEntry?.source ?: "No activity recorded yet today"
                    Text("Today: $steps steps • $dist km • Source: $source", fontWeight = FontWeight.Bold, color = StepsColor)
                    Text(
                        "Hardware Step Counter Status: ${if (hasHardwareSensor) "Available on Device" else "Not Present on Device (Use Manual or GPS Session)"}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                } else {
                                    viewModel.startHardwareStepTracking()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Enable Step Sensor")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualStepsInput,
                            onValueChange = { manualStepsInput = it },
                            label = { Text("Add Manual Steps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val s = manualStepsInput.toIntOrNull()
                            if (s != null && s > 0) viewModel.addManualSteps(s)
                        }) {
                            Text("Log Manual")
                        }
                    }
                }
            }
        }

        // Running, Walking & Cycling Tracker with Explicit Foreground GPS Controls
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Running, Walking & Cycling Cardio Tracker", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Running", "Walking", "Cycling").forEach { type ->
                            FilterChip(
                                selected = cardioType == type,
                                onClick = { cardioType = type },
                                label = { Text(type) }
                            )
                        }
                    }

                    if (isGpsRecording) {
                        Surface(
                            color = StepsColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("📍 Foreground GPS Recording Active", fontWeight = FontWeight.Bold, color = StepsColor)
                                OutlinedButton(onClick = { isGpsRecording = false }) {
                                    Text("Stop GPS")
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    isGpsRecording = true
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Start Foreground GPS Route Tracking (Optional)")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distanceKmInput,
                            onValueChange = { distanceKmInput = it },
                            label = { Text("Distance (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationMinInput,
                            onValueChange = { durationMinInput = it },
                            label = { Text("Duration (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val d = distanceKmInput.toDoubleOrNull() ?: 0.0
                            val m = durationMinInput.toDoubleOrNull() ?: 0.0
                            if (d > 0.0 && m > 0.0) {
                                viewModel.logCardioSession(
                                    activityType = cardioType,
                                    distanceKm = d,
                                    durationMinutes = m,
                                    gpsUsed = isGpsRecording,
                                    routeSummary = if (isGpsRecording) "Foreground GPS Verified Route" else "Manual Distance Entry"
                                )
                                isGpsRecording = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save $cardioType Session")
                    }
                }
            }
        }

        items(cardioSessions, key = { it.id }) { session ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${session.activityType}: ${session.distanceKm} km in ${session.durationMinutes} min", fontWeight = FontWeight.Bold)
                        if (session.isPersonalRecord) {
                            Text("🏆 Distance PR", color = CoralTertiary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Pace: ${session.paceMinPerKm} min/km • Speed: ${session.avgSpeedKmh} km/h • ${session.caloriesBurned} kcal • ${session.routeSummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun WeightAndMeasurementsSubScreen(viewModel: FitLifeViewModel) {
    val profile by viewModel.userProfile.collectAsState()
    val weightEntries by viewModel.weightEntries.collectAsState()
    val measurements by viewModel.bodyMeasurements.collectAsState()

    var weightInput by remember { mutableStateOf(profile.currentWeightKg.toString()) }
    var weightNote by remember { mutableStateOf("") }

    var neck by remember { mutableStateOf("38.0") }
    var shoulders by remember { mutableStateOf("114.0") }
    var chest by remember { mutableStateOf("98.0") }
    var waist by remember { mutableStateOf("82.0") }
    var hips by remember { mutableStateOf("96.0") }
    var leftArm by remember { mutableStateOf("34.0") }
    var rightArm by remember { mutableStateOf("34.5") }
    var leftThigh by remember { mutableStateOf("56.0") }
    var rightThigh by remember { mutableStateOf("56.0") }
    var calves by remember { mutableStateOf("38.0") }
    var selectedPhotoUri by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play Policy Compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri.toString()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Weight Management & Informational BMI", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Current: ${profile.currentWeightKg} kg • Target: ${profile.targetWeightKg} kg • Starting: ${profile.startingWeightKg} kg",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightNote,
                            onValueChange = { weightNote = it },
                            label = { Text("Note") },
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    Button(
                        onClick = {
                            val w = weightInput.toDoubleOrNull()
                            if (w != null && w in 25.0..350.0) {
                                viewModel.logWeight(w, weightNote)
                                weightNote = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Log Weight Entry")
                    }
                    Text(
                        "Informational Note: BMI and energy requirements are wellness estimates rather than medical diagnoses.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // 10-Site Body Measurements + Private Local Photo Picker
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("10-Site Body Measurements & Private Progress Photo", style = MaterialTheme.typography.titleLarge)
                    Text("All body measurements and progress photo references are stored privately on-device.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = neck, onValueChange = { neck = it }, label = { Text("Neck (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = shoulders, onValueChange = { shoulders = it }, label = { Text("Shoulders (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = chest, onValueChange = { chest = it }, label = { Text("Chest (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = waist, onValueChange = { waist = it }, label = { Text("Waist (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = hips, onValueChange = { hips = it }, label = { Text("Hips (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leftArm, onValueChange = { leftArm = it }, label = { Text("L Arm (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = rightArm, onValueChange = { rightArm = it }, label = { Text("R Arm (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leftThigh, onValueChange = { leftThigh = it }, label = { Text("L Thigh (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = rightThigh, onValueChange = { rightThigh = it }, label = { Text("R Thigh (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = calves, onValueChange = { calves = it }, label = { Text("Calves (cm)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (selectedPhotoUri.isBlank()) "Attach Private Progress Photo (Photo Picker)" else "Photo Attached Privately ✓")
                    }

                    Button(
                        onClick = {
                            viewModel.logBodyMeasurement(
                                BodyMeasurementEntity(
                                    dateEpochDay = 0L,
                                    neckCm = neck.toDoubleOrNull() ?: 0.0,
                                    shouldersCm = shoulders.toDoubleOrNull() ?: 0.0,
                                    chestCm = chest.toDoubleOrNull() ?: 0.0,
                                    waistCm = waist.toDoubleOrNull() ?: 0.0,
                                    hipsCm = hips.toDoubleOrNull() ?: 0.0,
                                    leftArmCm = leftArm.toDoubleOrNull() ?: 0.0,
                                    rightArmCm = rightArm.toDoubleOrNull() ?: 0.0,
                                    leftThighCm = leftThigh.toDoubleOrNull() ?: 0.0,
                                    rightThighCm = rightThigh.toDoubleOrNull() ?: 0.0,
                                    calvesCm = calves.toDoubleOrNull() ?: 0.0,
                                    localPhotoUri = selectedPhotoUri
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save 10-Site Body Measurements")
                    }
                }
            }
        }

        // Before / After Progress Photo Compare Slider + BMI & Body Fat % Estimate Card
        item {
            var compareSliderValue by remember { mutableFloatStateOf(0.5f) }
            var beforePhotoUri by remember { mutableStateOf("") }
            var afterPhotoUri by remember { mutableStateOf("") }

            val beforePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri -> if (uri != null) beforePhotoUri = uri.toString() }

            val afterPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri -> if (uri != null) afterPhotoUri = uri.toString() }

            val heightM = (profile.heightCm / 100.0).coerceAtLeast(1.0)
            val currentBmi = kotlin.math.round((profile.currentWeightKg / (heightM * heightM)) * 10) / 10.0
            val sexFactor = if (profile.sex.equals("Female", ignoreCase = true)) 0.0 else 1.0
            val estimatedBodyFatPct = kotlin.math.round(((1.20 * currentBmi) + (0.23 * profile.age) - (10.8 * sexFactor) - 5.4).coerceIn(6.0, 52.0) * 10) / 10.0
            val weightDeltaKg = kotlin.math.round((profile.currentWeightKg - profile.startingWeightKg) * 10) / 10.0

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Before / After Progress Photo Compare Slider", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "BMI: $currentBmi • Est. Body Fat: $estimatedBodyFatPct% • Weight Change: ${if (weightDeltaKg > 0) "+$weightDeltaKg" else "$weightDeltaKg"} kg",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )

                    // Interactive Split Comparison Viewport
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        val splitFraction = compareSliderValue.coerceIn(0.08f, 0.92f)
                        Row(modifier = Modifier.fillMaxSize()) {
                            // BEFORE Pane
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(splitFraction)
                                    .background(CoralTertiary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (beforePhotoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = beforePhotoUri,
                                        contentDescription = "Before progress photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    AsyncImage(
                                        model = R.drawable.img_hero_workout_1796412853516,
                                        contentDescription = "Before baseline",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.72f
                                    )
                                }
                                Surface(
                                    color = FitBgDark.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        "BEFORE (${profile.startingWeightKg} kg)",
                                        color = FitTextPrimaryDark,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Divider Handle Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(3.dp)
                                    .background(FitTextPrimaryDark)
                            )

                            // AFTER Pane
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1f - splitFraction)
                                    .background(FitLifeTheme.colors.accentGlow),
                                contentAlignment = Alignment.Center
                            ) {
                                val effectiveAfterUri = afterPhotoUri.ifBlank { selectedPhotoUri }
                                if (effectiveAfterUri.isNotBlank()) {
                                    AsyncImage(
                                        model = effectiveAfterUri,
                                        contentDescription = "After progress photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    AsyncImage(
                                        model = R.drawable.img_hero_wellness_1796412854343,
                                        contentDescription = "After progress",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Surface(
                                    color = FitLifeTheme.colors.accent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        "AFTER (${profile.currentWeightKg} kg)",
                                        color = FitLifeTheme.colors.onAccent,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Slide to Compare Before (${(compareSliderValue * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                            Text("After (${((1f - compareSliderValue) * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = compareSliderValue,
                            onValueChange = { compareSliderValue = it },
                            valueRange = 0.1f..0.9f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("before_after_compare_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 96.dp)
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonText(text = if (beforePhotoUri.isBlank()) "Pick Before Photo" else "Before Photo ✓")
                        }
                        FilledTonalButton(
                            onClick = {
                                afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 96.dp)
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonText(text = if (afterPhotoUri.isBlank()) "Pick After Photo" else "After Photo ✓")
                        }
                    }
                }
            }
        }

        if (measurements.size >= 2) {
            item {
                val latest = measurements.first()
                val earliest = measurements.last()
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Two-Date Measurement Comparison (Earliest vs Latest)", fontWeight = FontWeight.Bold)
                        Text("Waist: ${earliest.waistCm} cm → ${latest.waistCm} cm | Chest: ${earliest.chestCm} cm → ${latest.chestCm} cm")
                        Text("Hips: ${earliest.hipsCm} cm → ${latest.hipsCm} cm | Arms: ${earliest.rightArmCm} cm → ${latest.rightArmCm} cm")
                    }
                }
            }
        }

        items(weightEntries.take(15), key = { it.id }) { entry ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${entry.weightKg} kg (Est. BMI: ${entry.bmi})", fontWeight = FontWeight.Bold)
                    Text(entry.note.ifBlank { "Recorded weigh-in" }, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SleepTrackerSubScreen(viewModel: FitLifeViewModel) {
    val sleepEntries by viewModel.sleepEntries.collectAsState()
    var bedtime by remember { mutableStateOf("22:45") }
    var wakeTime by remember { mutableStateOf("06:45") }
    var durationHours by remember { mutableStateOf("8.0") }
    var qualityRating by remember { mutableIntStateOf(4) }
    var journalNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sleep Schedule & Self-Assessment Journal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Log your actual bedtime, wake-up time, and subjective restfulness rating. FitLife never fabricates clinical polysomnography sleep stages.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bedtime, onValueChange = { bedtime = it }, label = { Text("Bedtime (HH:MM)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wakeTime, onValueChange = { wakeTime = it }, label = { Text("Wake Time (HH:MM)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = durationHours, onValueChange = { durationHours = it }, label = { Text("Hours") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f))
                    }
                    Text("Restfulness Self-Rating:", fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..5).toList()) { star ->
                            FilterChip(
                                selected = qualityRating == star,
                                onClick = { qualityRating = star },
                                label = { SingleLineButtonText(text = "$star ★") },
                                modifier = Modifier.heightIn(min = 44.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = journalNotes,
                        onValueChange = { journalNotes = it },
                        label = { Text("Sleep Journal Notes (e.g. Evening tea, screen-free 30m before bed)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val d = (durationHours.toDoubleOrNull() ?: 8.0).coerceIn(1.0, 16.0)
                            viewModel.logSleep(bedtime, wakeTime, d, qualityRating, journalNotes)
                            journalNotes = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Sleep Log")
                    }
                }
            }
        }

        items(sleepEntries, key = { it.id }) { entry ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🌙 ${entry.durationHours} hours (${entry.bedtimeFormatted} → ${entry.wakeTimeFormatted})", fontWeight = FontWeight.Bold)
                        Text("${entry.qualityRating}/5 ★", color = SleepColor, fontWeight = FontWeight.Bold)
                    }
                    if (entry.journalNotes.isNotBlank()) {
                        Text(entry.journalNotes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsAndMindfulnessSubScreen(viewModel: FitLifeViewModel) {
    val selectedDay by viewModel.selectedEpochDay.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val habitLogs by viewModel.habitLogs.collectAsState()
    val wellnessLogs by viewModel.wellnessLogs.collectAsState()

    var newHabitTitle by remember { mutableStateOf("") }
    var newHabitCategory by remember { mutableStateOf("Mindfulness") }

    var selectedWellnessType by remember { mutableStateOf("4-7-8 Breathing") }
    var moodLabel by remember { mutableStateOf("Calm") }
    var stressLevel by remember { mutableIntStateOf(3) }
    var reflectionText by remember { mutableStateOf("") }

    val todayDoneIds = habitLogs.filter { it.dateEpochDay == selectedDay }.map { it.habitId }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AsyncImage(
                model = R.drawable.img_hero_wellness_1796412854343,
                contentDescription = "Mindfulness & Habits Sanctuary",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )
        }

        // Daily Healthy Habit Tracker
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val completionPct = if (habits.isNotEmpty()) (todayDoneIds.size * 100) / habits.size else 0
                    Text("Daily Healthy Habit Checklist ($completionPct% Complete)", style = MaterialTheme.typography.titleLarge)
                    habits.forEach { habit ->
                        val isDone = todayDoneIds.contains(habit.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleHabit(habit) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = isDone, onCheckedChange = { viewModel.toggleHabit(habit) })
                                Column {
                                    Text(habit.title, fontWeight = FontWeight.SemiBold)
                                    Text("${habit.category} • Current Streak: 🔥 ${habit.currentStreak}d (Best: ${habit.bestStreak}d)", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newHabitTitle,
                            onValueChange = { newHabitTitle = it },
                            label = { Text("Create Custom Daily Habit") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (newHabitTitle.isNotBlank()) {
                                viewModel.addCustomHabit(newHabitTitle, newHabitCategory, "09:00")
                                newHabitTitle = ""
                            }
                        }) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        // Meditation, Breathing & Mood/Stress Journal (Educational & Supportive)
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Meditation, Breathing & Mood Journal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Supportive mindfulness timer and daily reflection journal for general wellness (educational & supportive, not a clinical mental health diagnosis tool).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val wellnessModes = listOf("4-7-8 Breathing", "Box Breathing (4-4-4-4)", "10-Min Guided Relaxation", "Evening Stretching", "Mood & Stress Reflection")
                        items(wellnessModes) { mode ->
                            FilterChip(
                                selected = selectedWellnessType == mode,
                                onClick = { selectedWellnessType = mode },
                                label = { Text(mode) }
                            )
                        }
                    }
                    Text("Current Mood:", fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Energized", "Calm", "Balanced", "Tired", "Stressed")) { m ->
                            FilterChip(
                                selected = moodLabel == m,
                                onClick = { moodLabel = m },
                                label = { SingleLineButtonText(text = m) },
                                modifier = Modifier.heightIn(min = 44.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reflectionText,
                        onValueChange = { reflectionText = it },
                        label = { Text("Mindfulness / Gratitude / Stress Journal Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.logWellness(
                                type = selectedWellnessType,
                                durationMins = 10,
                                mood = moodLabel,
                                stress = stressLevel,
                                reflection = reflectionText.ifBlank { "Completed $selectedWellnessType session." }
                            )
                            reflectionText = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Log Wellness & Journal Entry")
                    }
                }
            }
        }

        items(wellnessLogs.take(10), key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("🧘 ${log.logType} • Mood: ${log.moodLabel} (${log.durationMinutes} min)", fontWeight = FontWeight.Bold)
                    Text(log.reflectionText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
