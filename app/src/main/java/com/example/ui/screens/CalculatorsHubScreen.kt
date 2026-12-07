package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CalculationOutput
import com.example.domain.HealthCalculatorEngine
import com.example.viewmodel.FitLifeViewModel

@Composable
fun CalculatorsHubScreen(viewModel: FitLifeViewModel) {
    val profile by viewModel.userProfile.collectAsState()
    val savedCalculations by viewModel.savedCalculations.collectAsState()

    var weightKg by remember(profile.currentWeightKg) { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWeightKg by remember(profile.targetWeightKg) { mutableStateOf(profile.targetWeightKg.toString()) }
    var heightCm by remember(profile.heightCm) { mutableStateOf(profile.heightCm.toString()) }
    var ageYears by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var sex by remember(profile.sex) { mutableStateOf(profile.sex) }
    var activityLevel by remember(profile.activityLevel) { mutableStateOf(profile.activityLevel) }
    var goal by remember(profile.mainGoal) { mutableStateOf(profile.mainGoal) }

    var waistCm by remember { mutableStateOf("82.0") }
    var neckCm by remember { mutableStateOf("38.0") }
    var hipsCm by remember { mutableStateOf("96.0") }
    var workoutMins by remember { mutableStateOf("45") }
    var distanceKm by remember { mutableStateOf("5.0") }
    var durationMins by remember { mutableStateOf("26.5") }
    var servingGrams by remember { mutableStateOf("150.0") }
    var targetBurnKcal by remember { mutableStateOf("350") }
    var metValue by remember { mutableStateOf("8.0") }

    val wVal = (weightKg.toDoubleOrNull() ?: 74.0).coerceIn(25.0, 350.0)
    val targetWVal = (targetWeightKg.toDoubleOrNull() ?: 68.0).coerceIn(25.0, 350.0)
    val hVal = (heightCm.toDoubleOrNull() ?: 175.0).coerceIn(100.0, 250.0)
    val ageVal = (ageYears.toIntOrNull() ?: 28).coerceIn(14, 110)
    val waistVal = (waistCm.toDoubleOrNull() ?: 82.0).coerceIn(40.0, 220.0)
    val neckVal = (neckCm.toDoubleOrNull() ?: 38.0).coerceIn(22.0, 80.0)
    val hipsVal = (hipsCm.toDoubleOrNull() ?: 96.0).coerceIn(50.0, 220.0)
    val workMinsVal = (workoutMins.toIntOrNull() ?: 45).coerceIn(0, 300)
    val distVal = (distanceKm.toDoubleOrNull() ?: 5.0).coerceAtLeast(0.1)
    val durVal = (durationMins.toDoubleOrNull() ?: 26.5).coerceAtLeast(1.0)
    val gramsVal = (servingGrams.toDoubleOrNull() ?: 150.0).coerceAtLeast(1.0)
    val burnTargetVal = (targetBurnKcal.toIntOrNull() ?: 350).coerceAtLeast(20)
    val metVal = (metValue.toDoubleOrNull() ?: 8.0).coerceIn(1.5, 18.0)

    val all20Outputs: List<CalculationOutput> = remember(
        wVal, targetWVal, hVal, ageVal, sex, activityLevel, goal,
        waistVal, neckVal, hipsVal, workMinsVal, distVal, durVal, gramsVal, burnTargetVal, metVal
    ) {
        val c1 = HealthCalculatorEngine.calculateBmi(wVal, hVal)
        val c2 = HealthCalculatorEngine.calculateBmr(wVal, hVal, ageVal, sex)
        val c3 = HealthCalculatorEngine.calculateTdee(wVal, hVal, ageVal, sex, activityLevel)
        val tdeeInt = c3.resultHeadline.substringBefore(" ").toIntOrNull() ?: 2150
        val c4 = HealthCalculatorEngine.calculateDailyCalorieNeeds(tdeeInt, goal)
        val dailyCalInt = c4.resultHeadline.substringBefore(" ").toIntOrNull() ?: 1950
        val c5 = HealthCalculatorEngine.calculateProteinIntake(wVal, goal)
        val c6 = HealthCalculatorEngine.calculateCarbohydrateIntake(dailyCalInt, 40)
        val c7 = HealthCalculatorEngine.calculateFatIntake(dailyCalInt, 30)
        val c8 = HealthCalculatorEngine.calculateMacroDistribution(dailyCalInt, 30, 40, 30)
        val c9 = HealthCalculatorEngine.calculateIdealWeight(hVal, sex)
        val c10 = HealthCalculatorEngine.calculateBodyFatNavy(sex, hVal, waistVal, neckVal, hipsVal)
        val c11 = HealthCalculatorEngine.calculateWaterIntake(wVal, workMinsVal)
        val c12 = HealthCalculatorEngine.calculateWaistToHeightRatio(waistVal, hVal)
        val c13 = HealthCalculatorEngine.calculateTargetWeightTimeline(wVal, targetWVal, 400)
        val c14 = HealthCalculatorEngine.calculateRunningPace(distVal, durVal)
        val c15 = HealthCalculatorEngine.calculateWalkingSpeed(distVal, durVal)
        val c16 = HealthCalculatorEngine.convertDistance(distVal)
        val c17 = HealthCalculatorEngine.convertWeight(wVal)
        val c18 = HealthCalculatorEngine.convertHeight(hVal)
        val c19 = HealthCalculatorEngine.convertFoodServing(gramsVal)
        val c20 = HealthCalculatorEngine.calculateExerciseDurationForBurn(burnTargetVal, wVal, metVal)
        listOf(c1, c2, c3, c4, c5, c6, c7, c8, c9, c10, c11, c12, c13, c14, c15, c16, c17, c18, c19, c20)
    }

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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Calculate, contentDescription = null)
                        Text("20 Interactive Health & Fitness Calculators", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Adjust any input parameter below to immediately recalculate all 20 validated formulas. Tap 'Save Result' on any card to archive it to your calculation log.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightKg,
                            onValueChange = { weightKg = it },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetWeightKg,
                            onValueChange = { targetWeightKg = it },
                            label = { Text("Target (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightCm,
                            onValueChange = { heightCm = it },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageYears,
                            onValueChange = { ageYears = it },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waistCm,
                            onValueChange = { waistCm = it },
                            label = { Text("Waist (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = neckCm,
                            onValueChange = { neckCm = it },
                            label = { Text("Neck (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distanceKm,
                            onValueChange = { distanceKm = it },
                            label = { Text("Run/Walk (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationMins,
                            onValueChange = { durationMins = it },
                            label = { Text("Time (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = servingGrams,
                            onValueChange = { servingGrams = it },
                            label = { Text("Food (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        items(all20Outputs, key = { it.calculatorName }) { output ->
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(output.calculatorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Inputs: ${output.inputSummary}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { viewModel.saveCalculationResult(output) }) {
                            Icon(Icons.Default.Save, contentDescription = "Save calculation result", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        output.resultHeadline,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(output.explanation, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (savedCalculations.isNotEmpty()) {
            item {
                Text("Saved Calculation History (${savedCalculations.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(savedCalculations.take(10), key = { it.id }) { saved ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${saved.calculatorName}: ${saved.resultHeadline}", fontWeight = FontWeight.Bold)
                        Text(saved.inputSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
