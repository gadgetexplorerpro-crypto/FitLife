package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserProfileEntity
import com.example.domain.HealthCalculatorEngine

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingWizardScreen(
    initialProfile: UserProfileEntity,
    onFinishOnboarding: (UserProfileEntity) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    val totalSteps = 11

    var name by remember { mutableStateOf(initialProfile.name) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var sex by remember { mutableStateOf(initialProfile.sex) }
    var heightText by remember { mutableStateOf(initialProfile.heightCm.toString()) }
    var currentWeightText by remember { mutableStateOf(initialProfile.currentWeightKg.toString()) }
    var targetWeightText by remember { mutableStateOf(initialProfile.targetWeightKg.toString()) }
    var useMetric by remember { mutableStateOf(initialProfile.useMetricUnits) }
    var mainGoal by remember { mutableStateOf(initialProfile.mainGoal) }
    var activityLevel by remember { mutableStateOf(initialProfile.activityLevel) }
    var fitnessExperience by remember { mutableStateOf(initialProfile.fitnessExperience) }
    var dietaryPreference by remember { mutableStateOf(initialProfile.dietaryPreference) }
    var country by remember { mutableStateOf(initialProfile.country) }
    var preferredLanguage by remember { mutableStateOf(initialProfile.preferredLanguage) }
    var allergies by remember { mutableStateOf(initialProfile.allergies) }
    var dislikedFoods by remember { mutableStateOf(initialProfile.dislikedFoods) }
    var workoutLocation by remember { mutableStateOf(initialProfile.workoutLocation) }
    var equipmentList by remember { mutableStateOf(initialProfile.equipmentList) }
    var dailySchedule by remember { mutableStateOf(initialProfile.dailySchedule) }

    val goals = listOf(
        "Lose weight", "Gain weight", "Build muscle", "Maintain weight",
        "Improve fitness", "Improve endurance", "Improve flexibility",
        "Eat healthier", "Improve daily activity"
    )

    val activityLevels = listOf(
        "Sedentary" to "Little or no structured exercise, desk job",
        "Lightly active" to "Light exercise or walking 1–3 days/week",
        "Moderately active" to "Moderate training or sports 3–5 days/week",
        "Very active" to "Hard workouts or active physical job 6–7 days/week",
        "Extremely active" to "Intense daily athletic training & physical labor"
    )

    val dietPrefs = listOf(
        "Balanced", "High-Protein", "Low-Carb", "Mediterranean",
        "Keto-Style", "Vegetarian", "Vegan", "Pescatarian",
        "Gluten-Free", "Dairy-Free", "Halal Traditional"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("FitLife Onboarding", style = MaterialTheme.typography.titleMedium)
                        Text("Step $step of $totalSteps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onFinishOnboarding(
                                initialProfile.copy(
                                    name = name.ifBlank { "Alex" },
                                    age = ageText.toIntOrNull() ?: 28,
                                    sex = sex,
                                    heightCm = heightText.toDoubleOrNull() ?: 175.0,
                                    currentWeightKg = currentWeightText.toDoubleOrNull() ?: 74.0,
                                    startingWeightKg = currentWeightText.toDoubleOrNull() ?: 74.0,
                                    targetWeightKg = targetWeightText.toDoubleOrNull() ?: 68.0,
                                    mainGoal = mainGoal,
                                    activityLevel = activityLevel,
                                    fitnessExperience = fitnessExperience,
                                    dietaryPreference = dietaryPreference,
                                    allergies = allergies,
                                    dislikedFoods = dislikedFoods,
                                    workoutLocation = workoutLocation,
                                    equipmentList = equipmentList,
                                    dailySchedule = dailySchedule,
                                    useMetricUnits = useMetric,
                                    preferredLanguage = preferredLanguage,
                                    country = country
                                )
                            )
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Quick Start")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step-- },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step")
                            Spacer(Modifier.width(6.dp))
                            Text("Back")
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }

                    Button(
                        onClick = {
                            if (step < totalSteps) {
                                step++
                            } else {
                                onFinishOnboarding(
                                    initialProfile.copy(
                                        name = name.ifBlank { "Alex" },
                                        age = ageText.toIntOrNull() ?: 28,
                                        sex = sex,
                                        heightCm = heightText.toDoubleOrNull() ?: 175.0,
                                        currentWeightKg = currentWeightText.toDoubleOrNull() ?: 74.0,
                                        startingWeightKg = currentWeightText.toDoubleOrNull() ?: 74.0,
                                        targetWeightKg = targetWeightText.toDoubleOrNull() ?: 68.0,
                                        mainGoal = mainGoal,
                                        activityLevel = activityLevel,
                                        fitnessExperience = fitnessExperience,
                                        dietaryPreference = dietaryPreference,
                                        allergies = allergies,
                                        dislikedFoods = dislikedFoods,
                                        workoutLocation = workoutLocation,
                                        equipmentList = equipmentList,
                                        dailySchedule = dailySchedule,
                                        useMetricUnits = useMetric,
                                        preferredLanguage = preferredLanguage,
                                        country = country
                                    )
                                )
                            }
                        },
                        modifier = Modifier.testTag("onboarding_next_button")
                    ) {
                        Text(if (step < totalSteps) "Continue" else "Launch My Dashboard")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next step")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearProgressIndicator(
                progress = { step.toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (currentStep) {
                        1 -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_nutrition_1796412852472),
                                contentDescription = "FitLife Hero Banner",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(24.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text("Welcome to FitLife", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Eat Better. Move Better. Live Better.",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Your complete all-in-one diet planner, calorie & macro counter, 1,000+ global recipe library, gym & home workout engine, intermittent fasting timer, water & sleep tracker, and 20 clinical-grade health calculators—100% functional offline.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        2 -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_workout_1796412853516),
                                contentDescription = "FitLife Complete Ecosystem",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(24.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text("How FitLife Works for You", style = MaterialTheme.typography.headlineMedium)
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("• Personalized Calorie & Macro Engine (Mifflin-St Jeor TDEE)", fontWeight = FontWeight.SemiBold)
                                    Text("• 1,020+ Curated Recipes across 12 Cuisines (Pakistani, Indian, Mediterranean, Japanese, Mexican & more)", fontWeight = FontWeight.SemiBold)
                                    Text("• Synchronized Meal Calendar, Food Diary & Auto-Grocery Lists", fontWeight = FontWeight.SemiBold)
                                    Text("• Active Workout Timer, Rest Stopwatch & Personal Record Tracker", fontWeight = FontWeight.SemiBold)
                                    Text("• Local-First Privacy: Your body measurements and health logs remain on your device", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        3 -> {
                            Text("Select Your Primary Fitness Goal", style = MaterialTheme.typography.headlineMedium)
                            Text("We calibrate your daily calorie target, protein ratio, and training plan around your primary goal.")
                            goals.forEach { goalOption ->
                                val selected = mainGoal == goalOption
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { mainGoal = goalOption },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(goalOption, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        if (selected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        4 -> {
                            Text("Personal Information", style = MaterialTheme.typography.headlineMedium)
                            Text("Used only for physiological BMR and energy calculations. All fields are editable anytime.")
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("First Name or Nickname") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { ageText = it },
                                label = { Text("Age (Years)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Physiological Sex (for BMR equation)", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("Male", "Female", "Unspecified").forEach { option ->
                                    FilterChip(
                                        selected = sex == option,
                                        onClick = { sex = option },
                                        label = { Text(option) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = { country = it },
                                    label = { Text("Country / Region") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = preferredLanguage,
                                    onValueChange = { preferredLanguage = it },
                                    label = { Text("Language") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        5 -> {
                            Text("Body Measurements & Units", style = MaterialTheme.typography.headlineMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Preferred Measurement System:", style = MaterialTheme.typography.titleSmall)
                                FilterChip(selected = useMetric, onClick = { useMetric = true }, label = { Text("Metric (kg / cm)") })
                                FilterChip(selected = !useMetric, onClick = { useMetric = false }, label = { Text("Imperial (lbs / ft)") })
                            }
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it },
                                label = { Text("Height (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = currentWeightText,
                                onValueChange = { currentWeightText = it },
                                label = { Text("Current Weight (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it },
                                label = { Text("Target Weight (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        6 -> {
                            Text("Your Daily Activity Level", style = MaterialTheme.typography.headlineMedium)
                            activityLevels.forEach { (level, desc) ->
                                val selected = activityLevel == level
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activityLevel = level },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(level, style = MaterialTheme.typography.titleMedium)
                                        Text(desc, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        7 -> {
                            Text("Dietary & Cuisine Preferences", style = MaterialTheme.typography.headlineMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dietPrefs.forEach { pref ->
                                    FilterChip(
                                        selected = dietaryPreference == pref,
                                        onClick = { dietaryPreference = pref },
                                        label = { Text(pref) }
                                    )
                                }
                            }
                        }
                        8 -> {
                            Text("Food Restrictions & Allergies", style = MaterialTheme.typography.headlineMedium)
                            OutlinedTextField(
                                value = allergies,
                                onValueChange = { allergies = it },
                                label = { Text("Food Allergies (e.g., Peanuts, Shellfish, Dairy, Gluten, None)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = dislikedFoods,
                                onValueChange = { dislikedFoods = it },
                                label = { Text("Foods You Dislike (Optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        9 -> {
                            Text("Workout Experience & Equipment", style = MaterialTheme.typography.headlineMedium)
                            Text("Fitness Experience Level", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Beginner", "Intermediate", "Advanced").forEach { exp ->
                                    FilterChip(
                                        selected = fitnessExperience == exp,
                                        onClick = { fitnessExperience = exp },
                                        label = { Text(exp) }
                                    )
                                }
                            }
                            Text("Preferred Workout Location", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Home", "Gym", "Home & Gym", "Outdoor").forEach { loc ->
                                    FilterChip(
                                        selected = workoutLocation == loc,
                                        onClick = { workoutLocation = loc },
                                        label = { Text(loc) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = equipmentList,
                                onValueChange = { equipmentList = it },
                                label = { Text("Available Equipment") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        10 -> {
                            Text("Daily Schedule & Reminders", style = MaterialTheme.typography.headlineMedium)
                            OutlinedTextField(
                                value = dailySchedule,
                                onValueChange = { dailySchedule = it },
                                label = { Text("Preferred Daily Meal & Training Schedule") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Smart Reminders Configured:", fontWeight = FontWeight.SemiBold)
                                    Text("• Breakfast (08:00), Lunch (13:00), Dinner (19:30)")
                                    Text("• Hydration Check (Every 2 hours, quiet hours 22:30–07:00)")
                                    Text("• Workout Time (17:30) & Sleep Wind-Down (22:30)")
                                    Text("You can customize all 12 notification channels in Profile & Reminders.")
                                }
                            }
                        }
                        11 -> {
                            val w = currentWeightText.toDoubleOrNull() ?: 74.0
                            val h = heightText.toDoubleOrNull() ?: 175.0
                            val a = ageText.toIntOrNull() ?: 28
                            val tdee = HealthCalculatorEngine.calculateTdee(w, h, a, sex, activityLevel)
                            val bmi = HealthCalculatorEngine.calculateBmi(w, h)
                            val water = HealthCalculatorEngine.calculateWaterIntake(w, 35)

                            Text("Your Personalized FitLife Blueprint", style = MaterialTheme.typography.headlineMedium)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Welcome, $name!", style = MaterialTheme.typography.titleLarge)
                                    Text("Primary Goal: $mainGoal • Diet: $dietaryPreference")
                                    HorizontalDivider()
                                    Text("Estimated TDEE: ${tdee.resultHeadline}", fontWeight = FontWeight.Bold)
                                    Text("Starting BMI: ${bmi.resultHeadline} (Informational estimate)")
                                    Text("Recommended Daily Hydration: ${water.resultHeadline}")
                                    Text("Location: $workoutLocation ($fitnessExperience)")
                                }
                            }
                            Text(
                                "Note: All targets are informational wellness estimates and can be customized at any time.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
