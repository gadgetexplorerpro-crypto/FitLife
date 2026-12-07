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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale

@Composable
fun WorkoutsHubScreen(viewModel: FitLifeViewModel) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(
        "Active Workout & Timer",
        "Exercises (A–E)",
        "Fitness Programs",
        "History & PRs"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedSubTab, edgePadding = 12.dp) {
            subTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    text = { Text(title, fontWeight = if (selectedSubTab == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> ActiveWorkoutSubScreen(viewModel)
            1 -> ExerciseLibrarySubScreen(viewModel)
            2 -> FitnessProgramsSubScreen(viewModel)
            3 -> WorkoutHistoryAndPrSubScreen(viewModel)
        }
    }
}

@Composable
private fun ActiveWorkoutSubScreen(viewModel: FitLifeViewModel) {
    val activeState by viewModel.activeWorkoutState.collectAsState()
    val exercises by viewModel.exercises.collectAsState()

    var repsInput by remember { mutableStateOf("12") }
    var weightInput by remember { mutableStateOf("15.0") }
    var restInput by remember { mutableStateOf("60") }
    var workoutNotes by remember { mutableStateOf("") }

    val mins = activeState.elapsedSeconds / 60
    val secs = activeState.elapsedSeconds % 60
    val timerFormatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_hero_workout_1796412853516),
                contentDescription = "FitLife Workout Studio",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (activeState.isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (activeState.isRunning) activeState.workoutTitle else "Ready to Train",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (activeState.isRunning) "Current Exercise: ${activeState.currentExerciseName}" else "Start an active session below with live set, rep, weight & rest tracking.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            timerFormatted,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (activeState.isResting) {
                        Surface(
                            color = CoralTertiary.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("⏱ Rest Timer Active", fontWeight = FontWeight.Bold, color = CoralTertiary)
                                Text("${activeState.restTimerRemainingSeconds}s remaining", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Sets Done", style = MaterialTheme.typography.bodySmall)
                            Text("${activeState.setsCompleted}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Reps", style = MaterialTheme.typography.bodySmall)
                            Text("${activeState.repsCompleted}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Load (kg)", style = MaterialTheme.typography.bodySmall)
                            Text("${activeState.currentWeightKg}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!activeState.isRunning) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    viewModel.startActiveWorkout(
                                        "Home Full-Body Conditioning",
                                        "Home",
                                        "Bodyweight Squats"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Start Home Workout")
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.startActiveWorkout(
                                        "Gym Hypertrophy Strength Session",
                                        "Gym",
                                        "Barbell Bench Press"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FitnessCenter, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Start Gym Session")
                            }
                        }
                    } else {
                        HorizontalDivider()
                        Text("Log Set & Trigger Rest Timer:", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = repsInput,
                                onValueChange = { repsInput = it },
                                label = { Text("Reps") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weightInput,
                                onValueChange = { weightInput = it },
                                label = { Text("Weight (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = restInput,
                                onValueChange = { restInput = it },
                                label = { Text("Rest (s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.logWorkoutSet(
                                    reps = repsInput.toIntOrNull() ?: 10,
                                    weightKg = weightInput.toDoubleOrNull() ?: 0.0,
                                    restSeconds = restInput.toIntOrNull() ?: 60
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Complete Set & Start Rest Countdown")
                        }

                        OutlinedTextField(
                            value = workoutNotes,
                            onValueChange = { workoutNotes = it },
                            label = { Text("Session Notes (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.pauseOrResumeActiveWorkout() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (activeState.isPaused) "Resume Timer" else "Pause Timer")
                            }
                            Button(
                                onClick = {
                                    viewModel.finishAndSaveActiveWorkout(workoutNotes)
                                    workoutNotes = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Finish & Save Workout")
                            }
                        }
                    }
                }
            }
        }

        // Exercise Substitution / Quick Switcher during active workout
        item {
            Text("Quick Exercise Switcher & Substitution", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exercises.take(10), key = { it.id }) { ex ->
                    AssistChip(
                        onClick = {
                            viewModel.startActiveWorkout(
                                title = "${ex.workoutType}: ${ex.subCategory}",
                                category = ex.workoutType,
                                firstExercise = ex.name
                            )
                        },
                        label = { Text(ex.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseLibrarySubScreen(viewModel: FitLifeViewModel) {
    val exercises by viewModel.exercises.collectAsState()
    var selectedType by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedExerciseDetail by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showCreateExerciseDialog by remember { mutableStateOf(false) }

    val types = listOf("All", "Home", "Gym", "Body-part", "Cardio", "Flexibility & Wellness")

    val filtered = remember(exercises, selectedType, searchQuery) {
        exercises.filter { ex ->
            val typeMatch = selectedType == "All" || ex.workoutType.equals(selectedType, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.targetMuscle.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true)
            typeMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Exercise & Technique Library", style = MaterialTheme.typography.titleLarge)
                    Text("Home, Gym, Body-Part, Cardio, Yoga & Mobility with vector form diagrams.", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = { showCreateExerciseDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by exercise, muscle group, or equipment") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                }
            }
        }

        items(filtered, key = { it.id }) { ex ->
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedExerciseDetail = ex }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExerciseFormDiagramCanvas(
                        targetMuscle = ex.targetMuscle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${ex.workoutType} (${ex.subCategory}) • ${ex.difficulty}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Muscle: ${ex.targetMuscle} • Equipment: ${ex.equipment}", style = MaterialTheme.typography.bodySmall)
                        Text("${ex.defaultSets} sets × ${ex.defaultReps} reps • Rest: ${ex.restSeconds}s", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = {
                            viewModel.startActiveWorkout(
                                title = "${ex.workoutType} Session",
                                category = ex.workoutType,
                                firstExercise = ex.name
                            )
                        }
                    ) {
                        Icon(Icons.Default.PlayCircleFilled, contentDescription = "Start exercise", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    selectedExerciseDetail?.let { ex ->
        AlertDialog(
            onDismissRequest = { selectedExerciseDetail = null },
            title = { Text(ex.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        ExerciseFormDiagramCanvas(
                            targetMuscle = ex.targetMuscle,
                            modifier = Modifier.size(110.dp)
                        )
                    }
                    Text("Category: ${ex.workoutType} • ${ex.subCategory}", fontWeight = FontWeight.SemiBold)
                    Text("Target Muscle: ${ex.targetMuscle} | Equipment: ${ex.equipment} | Difficulty: ${ex.difficulty}")
                    Text("Prescription: ${ex.defaultSets} sets × ${ex.defaultReps} reps (${ex.defaultDurationSeconds}s) | Rest: ${ex.restSeconds}s")
                    HorizontalDivider()
                    Text("Form Instructions:", fontWeight = FontWeight.Bold)
                    Text(ex.instructions, style = MaterialTheme.typography.bodySmall)
                    Text("Safety Guidance:", fontWeight = FontWeight.Bold, color = CoralTertiary)
                    Text(ex.safetyGuidance, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.startActiveWorkout(
                        title = "${ex.name} Focused Workout",
                        category = ex.workoutType,
                        firstExercise = ex.name
                    )
                    selectedExerciseDetail = null
                }) {
                    Text("Train Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedExerciseDetail = null }) { Text("Close") }
            }
        )
    }

    if (showCreateExerciseDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Home") }
        var muscle by remember { mutableStateOf("Full Body") }
        var equipment by remember { mutableStateOf("Dumbbells") }
        var instructions by remember { mutableStateOf("Maintain controlled tempo and neutral spine.") }
        AlertDialog(
            onDismissRequest = { showCreateExerciseDialog = false },
            title = { Text("Create Custom Exercise") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") })
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Category (Home, Gym, Cardio, Yoga)") })
                    OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Target Muscle Group") })
                    OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") })
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions & Safety Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.createCustomExercise(
                            ExerciseEntity(
                                name = name,
                                workoutType = type,
                                subCategory = "Custom Routine",
                                targetMuscle = muscle,
                                equipment = equipment,
                                difficulty = "Intermediate",
                                defaultSets = 3,
                                defaultReps = 12,
                                defaultDurationSeconds = 45,
                                restSeconds = 60,
                                instructions = instructions,
                                safetyGuidance = "Warm up thoroughly and stop if sharp pain occurs."
                            )
                        )
                        showCreateExerciseDialog = false
                    }
                }) {
                    Text("Save Exercise")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExerciseDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ExerciseFormDiagramCanvas(targetMuscle: String, modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = CoralTertiary
    Canvas(modifier = modifier.padding(10.dp)) {
        val w = size.width
        val h = size.height
        // Head
        drawCircle(
            color = primaryColor,
            radius = h * 0.12f,
            center = Offset(w * 0.5f, h * 0.2f)
        )
        // Torso
        drawLine(
            color = primaryColor,
            start = Offset(w * 0.5f, h * 0.32f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = 6f
        )
        // Arms (raised with barbell/dumbbell silhouette)
        drawLine(
            color = accentColor,
            start = Offset(w * 0.2f, h * 0.35f),
            end = Offset(w * 0.8f, h * 0.35f),
            strokeWidth = 7f
        )
        // Legs in athletic stance
        val legPath = Path().apply {
            moveTo(w * 0.3f, h * 0.9f)
            lineTo(w * 0.5f, h * 0.65f)
            lineTo(w * 0.7f, h * 0.9f)
        }
        drawPath(path = legPath, color = primaryColor, style = Stroke(width = 6f))
    }
}

@Composable
private fun FitnessProgramsSubScreen(viewModel: FitLifeViewModel) {
    val programs by viewModel.workoutPrograms.collectAsState()
    var showCreateProgramDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Structured Fitness Programs (7 to 90 Days)", style = MaterialTheme.typography.titleLarge)
                    Text("Track daily schedule completion and progressive milestones.", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = { showCreateProgramDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("My Program")
                }
            }
        }

        items(programs, key = { it.id }) { program ->
            val progress = (program.completedDaysCount.toFloat() / program.durationDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(program.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${program.durationDays} Days • ${program.difficulty} • ${program.location} • Goal: ${program.goal}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        FilledTonalButton(onClick = { viewModel.advanceProgramDay(program) }) {
                            Text("Log Day +1")
                        }
                    }
                    Text(program.description, style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                    Text("Progress: ${program.completedDaysCount} / ${program.durationDays} days (${(progress * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Text("Schedule: ${program.weeklyScheduleSummary}", style = MaterialTheme.typography.bodySmall)
                    Text("Key Exercises: ${program.exerciseListSummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showCreateProgramDialog) {
        var title by remember { mutableStateOf("") }
        var goal by remember { mutableStateOf("Build muscle") }
        var duration by remember { mutableStateOf("30") }
        var schedule by remember { mutableStateOf("Mon/Wed/Fri: Strength | Tue/Thu: Cardio | Weekend: Mobility") }
        AlertDialog(
            onDismissRequest = { showCreateProgramDialog = false },
            title = { Text("Create Custom Fitness Program") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Program Title") })
                    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Goal") })
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration (Days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Weekly Schedule") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.createCustomProgram(
                            WorkoutProgramEntity(
                                title = title,
                                goal = goal,
                                durationDays = (duration.toIntOrNull() ?: 30).coerceIn(7, 365),
                                difficulty = "Custom",
                                location = "Home & Gym",
                                description = "User-created custom training schedule.",
                                weeklyScheduleSummary = schedule,
                                exerciseListSummary = "Custom selected exercises"
                            )
                        )
                        showCreateProgramDialog = false
                    }
                }) {
                    Text("Create Program")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProgramDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WorkoutHistoryAndPrSubScreen(viewModel: FitLifeViewModel) {
    val sessions by viewModel.workoutSessions.collectAsState()
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val totalCalories = sessions.sumOf { it.caloriesBurned }
    val prSessions = sessions.filter { it.isPersonalRecord }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Workouts", style = MaterialTheme.typography.bodySmall)
                        Text("${sessions.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Training Time", style = MaterialTheme.typography.bodySmall)
                        Text("${totalMinutes}m", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Burned", style = MaterialTheme.typography.bodySmall)
                        Text("$totalCalories kcal", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PRs", style = MaterialTheme.typography.bodySmall)
                        Text("${prSessions.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                Text(
                    "No completed workouts recorded yet. Start a Home or Gym workout in the Active Workout tab and tap 'Finish & Save Workout'.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(session.title, fontWeight = FontWeight.Bold)
                            if (session.isPersonalRecord) {
                                Text("🏆 Personal Record", color = CoralTertiary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("${session.category} • ${session.durationMinutes} min • ${session.caloriesBurned} kcal • ${session.totalSetsCompleted} sets / ${session.totalRepsCompleted} reps • Max Load: ${session.maxWeightLiftedKg} kg", style = MaterialTheme.typography.bodySmall)
                        if (session.notes.isNotBlank()) {
                            Text("Notes: ${session.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
