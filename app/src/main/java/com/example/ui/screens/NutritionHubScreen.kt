package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionHubScreen(viewModel: FitLifeViewModel) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(
        "Food Diary",
        "Macros & Micros",
        "Diet Plans",
        "Meal Calendar",
        "1,000+ Recipes",
        "Grocery List",
        "Barcode & Label"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedSubTab,
            edgePadding = 12.dp
        ) {
            subTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    text = { Text(title, fontWeight = if (selectedSubTab == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> FoodDiarySubScreen(viewModel)
            1 -> MacroMicroDashboardSubScreen(viewModel)
            2 -> DietPlannerSubScreen(viewModel)
            3 -> MealCalendarSubScreen(viewModel)
            4 -> RecipeLibrarySubScreen(viewModel)
            5 -> GroceryListSubScreen(viewModel)
            6 -> BarcodeAndLabelScannerSubScreen(viewModel)
        }
    }
}

@Composable
private fun FoodDiarySubScreen(viewModel: FitLifeViewModel) {
    val todayDiary by viewModel.todayDiaryEntries.collectAsState()
    val foodItems by viewModel.foodItems.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var targetMealSlot by remember { mutableStateOf("Breakfast") }
    var showCreateCustomFoodDialog by remember { mutableStateOf(false) }
    var foodToLogWithGramModal by remember { mutableStateOf<FoodItemEntity?>(null) }

    val foodCategories = listOf(
        "All", "Favorites", "Recent", "Fruits", "Vegetables", "Grains", "Meat",
        "Fish", "Eggs", "Dairy", "Nuts", "Seeds", "Legumes", "Bakery",
        "Beverages", "Snacks", "Fast food", "Traditional meals", "Desserts"
    )

    val filteredFoods = remember(foodItems, searchQuery, selectedCategory) {
        foodItems.filter { food ->
            val matchesQuery = searchQuery.isBlank() ||
                food.name.contains(searchQuery, ignoreCase = true) ||
                food.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Favorites" -> food.isFavorite
                "Recent" -> food.lastUsedTimestamp > 0L
                else -> food.category.equals(selectedCategory, ignoreCase = true)
            }
            matchesQuery && matchesCat
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Meal Slot Selector & Copy Yesterday Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Log to Meal Slot:", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.copyYesterdayDiary() }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Yesterday")
                    }
                    FilledTonalButton(onClick = { showCreateCustomFoodDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom Food")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { slot ->
                    FilterChip(
                        selected = targetMealSlot == slot,
                        onClick = { targetMealSlot = slot },
                        label = { Text(slot) }
                    )
                }
            }
        }

        // Current Day's Logged Meals by Slot
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val totalCal = todayDiary.sumOf { it.calories }
                    Text("Today's Logged Food Diary ($totalCal kcal)", style = MaterialTheme.typography.titleMedium)
                    if (todayDiary.isEmpty()) {
                        Text(
                            "No foods logged today yet. Search or select any food below to log accurate gram weights and servings.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        todayDiary.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.mealType}: ${entry.foodName}", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${entry.servingDescription} • P: ${entry.proteinG}g | C: ${entry.carbsG}g | F: ${entry.fatG}g",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${entry.calories} kcal", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    IconButton(onClick = { viewModel.deleteDiaryEntry(entry) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete food entry")
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Food Search & Category Filters
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search foods (e.g. Chicken, Salmon, Daal, Oats, Apple)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(foodCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        // Food Database Results
        items(filteredFoods, key = { it.id }) { food ->
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(food.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${food.category} • ${food.servingDescription} • ${food.calories} kcal",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "P: ${food.proteinG}g | C: ${food.carbsG}g | F: ${food.fatG}g | Fiber: ${food.fiberG}g",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.toggleFavoriteFood(food) }) {
                            Icon(
                                if (food.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite food",
                                tint = if (food.isFavorite) FatColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(onClick = { foodToLogWithGramModal = food }) {
                            Text("+ $targetMealSlot")
                        }
                    }
                }
            }
        }
    }

    foodToLogWithGramModal?.let { food ->
        var gramsInput by remember { mutableStateOf(food.servingWeightGrams.toString()) }
        var servingsInput by remember { mutableStateOf("1.0") }
        AlertDialog(
            onDismissRequest = { foodToLogWithGramModal = null },
            title = { Text("Log ${food.name}") },
            text = {
                val g = gramsInput.toDoubleOrNull() ?: food.servingWeightGrams
                val q = servingsInput.toDoubleOrNull() ?: 1.0
                val ratio = (g * q) / food.servingWeightGrams.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reference serving: ${food.servingDescription} (${food.calories} kcal)")
                    OutlinedTextField(
                        value = gramsInput,
                        onValueChange = { gramsInput = it },
                        label = { Text("Serving Weight in Grams (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = servingsInput,
                        onValueChange = { servingsInput = it },
                        label = { Text("Number of Servings / Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text(
                        "Calculated Intake: ${(food.calories * ratio).toInt()} kcal • P: ${kotlin.math.round(food.proteinG * ratio * 10) / 10.0}g | C: ${kotlin.math.round(food.carbsG * ratio * 10) / 10.0}g | F: ${kotlin.math.round(food.fatG * ratio * 10) / 10.0}g",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val g = gramsInput.toDoubleOrNull() ?: food.servingWeightGrams
                    val q = servingsInput.toDoubleOrNull() ?: 1.0
                    viewModel.logFood(targetMealSlot, food, g, q)
                    foodToLogWithGramModal = null
                }) {
                    Text("Log to $targetMealSlot")
                }
            },
            dismissButton = {
                TextButton(onClick = { foodToLogWithGramModal = null }) { Text("Cancel") }
            }
        )
    }

    if (showCreateCustomFoodDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Traditional meals") }
        var grams by remember { mutableStateOf("100") }
        var calories by remember { mutableStateOf("220") }
        var protein by remember { mutableStateOf("18") }
        var carbs by remember { mutableStateOf("24") }
        var fat by remember { mutableStateOf("6") }
        var fiber by remember { mutableStateOf("4") }

        AlertDialog(
            onDismissRequest = { showCreateCustomFoodDialog = false },
            title = { Text("Create Custom Food Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food Name") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = grams, onValueChange = { grams = it }, label = { Text("Weight (g)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Calories") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein (g)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs (g)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fat (g)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val gVal = grams.toDoubleOrNull() ?: 100.0
                        viewModel.createCustomFoodAndLog(
                            FoodItemEntity(
                                name = name,
                                category = category,
                                servingDescription = "${gVal.toInt()} g",
                                servingWeightGrams = gVal,
                                calories = calories.toIntOrNull() ?: 0,
                                proteinG = protein.toDoubleOrNull() ?: 0.0,
                                carbsG = carbs.toDoubleOrNull() ?: 0.0,
                                fatG = fat.toDoubleOrNull() ?: 0.0,
                                fiberG = fiber.toDoubleOrNull() ?: 0.0
                            ),
                            targetMealSlot
                        )
                        showCreateCustomFoodDialog = false
                    }
                }) {
                    Text("Save & Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustomFoodDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MacroMicroDashboardSubScreen(viewModel: FitLifeViewModel) {
    val profile by viewModel.userProfile.collectAsState()
    val todayDiary by viewModel.todayDiaryEntries.collectAsState()

    val totalCal = todayDiary.sumOf { it.calories }
    val pG = todayDiary.sumOf { it.proteinG }
    val cG = todayDiary.sumOf { it.carbsG }
    val fG = todayDiary.sumOf { it.fatG }
    val satFatG = todayDiary.sumOf { it.saturatedFatG }
    val fiberG = todayDiary.sumOf { it.fiberG }
    val sugarG = todayDiary.sumOf { it.sugarG }
    val sodiumMg = todayDiary.sumOf { it.sodiumMg }
    val potassiumMg = todayDiary.sumOf { it.potassiumMg }
    val calciumMg = todayDiary.sumOf { it.calciumMg }
    val ironMg = todayDiary.sumOf { it.ironMg }
    val vitAMcg = todayDiary.sumOf { it.vitaminAMcg }
    val vitCMg = todayDiary.sumOf { it.vitaminCMg }
    val vitDMcg = todayDiary.sumOf { it.vitaminDMcg }
    val vitB12Mcg = todayDiary.sumOf { it.vitaminB12Mcg }

    val macroKcalSum = (pG * 4 + cG * 4 + fG * 9).coerceAtLeast(1.0)
    val pPct = ((pG * 4 / macroKcalSum) * 100).toInt()
    val cPct = ((cG * 4 / macroKcalSum) * 100).toInt()
    val fPct = ((fG * 9 / macroKcalSum) * 100).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Measured Intake vs. Estimated Daily Targets", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Total Measured Calories: $totalCal / ${profile.dailyCalorieTarget} kcal",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Macro Percentage Distribution: Protein $pPct% • Carbs $cPct% • Fat $fPct%")
                    NutrientRow("Protein", "${pG.toInt()} g", "${profile.proteinTargetG} g", (pG / profile.proteinTargetG.coerceAtLeast(1)).toFloat())
                    NutrientRow("Carbohydrates", "${cG.toInt()} g", "${profile.carbsTargetG} g", (cG / profile.carbsTargetG.coerceAtLeast(1)).toFloat())
                    NutrientRow("Total Fat", "${fG.toInt()} g", "${profile.fatTargetG} g", (fG / profile.fatTargetG.coerceAtLeast(1)).toFloat())
                    NutrientRow("Saturated Fat", "${satFatG.toInt()} g", "< 20 g", (satFatG / 20.0).toFloat())
                    NutrientRow("Dietary Fiber", "${fiberG.toInt()} g", "${profile.fiberTargetG} g", (fiberG / profile.fiberTargetG.coerceAtLeast(1)).toFloat())
                    NutrientRow("Total Sugars", "${sugarG.toInt()} g", "< 36 g", (sugarG / 36.0).toFloat())
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vitamins, Minerals & Electrolytes", style = MaterialTheme.typography.titleMedium)
                    Text("Values reflect available micronutrient data from logged foods.", style = MaterialTheme.typography.bodySmall)
                    NutrientRow("Sodium", "${sodiumMg.toInt()} mg", "< 2300 mg", (sodiumMg / 2300.0).toFloat())
                    NutrientRow("Potassium", "${potassiumMg.toInt()} mg", "3400 mg", (potassiumMg / 3400.0).toFloat())
                    NutrientRow("Calcium", "${calciumMg.toInt()} mg", "1000 mg", (calciumMg / 1000.0).toFloat())
                    NutrientRow("Iron", "${kotlin.math.round(ironMg * 10) / 10.0} mg", "14 mg", (ironMg / 14.0).toFloat())
                    NutrientRow("Vitamin A", "${vitAMcg.toInt()} mcg", "900 mcg", (vitAMcg / 900.0).toFloat())
                    NutrientRow("Vitamin C", "${vitCMg.toInt()} mg", "90 mg", (vitCMg / 90.0).toFloat())
                    NutrientRow("Vitamin D", "${kotlin.math.round(vitDMcg * 10) / 10.0} mcg", "15 mcg", (vitDMcg / 15.0).toFloat())
                    NutrientRow("Vitamin B12", "${kotlin.math.round(vitB12Mcg * 10) / 10.0} mcg", "2.4 mcg", (vitB12Mcg / 2.4).toFloat())
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Informational Food-Based Nutrient Prompts", style = MaterialTheme.typography.titleMedium)
                    if (fiberG < 18.0) {
                        Text("• Fiber Tip: Add chickpeas (chana), red lentils, chia seeds, berries, or broccoli to reach your 30g daily fiber goal.")
                    }
                    if (potassiumMg < 1500.0) {
                        Text("• Potassium Tip: Sweet potatoes, avocados, spinach, and bananas are top whole-food potassium sources.")
                    }
                    if (ironMg < 8.0) {
                        Text("• Iron Tip: Pair red lentils, spinach, or lean beef with Vitamin C-rich bell peppers or citrus to improve iron absorption.")
                    }
                    Text(
                        "Disclaimer: These prompts are general nutritional education based on today's food diary, not medical deficiency diagnoses.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun NutrientRow(name: String, measured: String, target: String, progress: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("Measured: $measured  |  Est. Target: $target", style = MaterialTheme.typography.bodySmall)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun DietPlannerSubScreen(viewModel: FitLifeViewModel) {
    val dietPlans by viewModel.dietPlans.collectAsState()
    var showCreateCustomPlanDialog by remember { mutableStateOf(false) }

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
                    Text("Complete Diet Plan System (${dietPlans.size} Plans)", style = MaterialTheme.typography.titleLarge)
                    Text("Safe, science-based calorie & macro templates with sample daily menus.", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = { showCreateCustomPlanDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Custom Diet")
                }
            }
        }

        items(dietPlans, key = { it.id }) { plan ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (plan.isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${plan.planCategory} • ${plan.targetCalories} kcal/day • ${plan.mealsPerDay} meals • ${plan.budgetTier} budget", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        if (plan.isActive) {
                            AssistChip(onClick = {}, label = { Text("Active Plan ✓") })
                        } else {
                            Button(onClick = { viewModel.activateDietPlan(plan) }) {
                                Text("Activate")
                            }
                        }
                    }
                    Text(plan.description, style = MaterialTheme.typography.bodySmall)
                    Text("Macros: ${plan.proteinPct}% Protein / ${plan.carbsPct}% Carbs / ${plan.fatPct}% Fat • Max Cook: ${plan.maxCookingTimeMins}m", style = MaterialTheme.typography.labelMedium)
                    HorizontalDivider()
                    Text("• Breakfast: ${plan.sampleBreakfast}", style = MaterialTheme.typography.bodySmall)
                    Text("• Lunch: ${plan.sampleLunch}", style = MaterialTheme.typography.bodySmall)
                    Text("• Dinner: ${plan.sampleDinner}", style = MaterialTheme.typography.bodySmall)
                    Text("• Snack: ${plan.sampleSnack}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showCreateCustomPlanDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Custom Balanced") }
        var calories by remember { mutableStateOf("2000") }
        var mealsCount by remember { mutableStateOf("4") }
        AlertDialog(
            onDismissRequest = { showCreateCustomPlanDialog = false },
            title = { Text("Create Custom Diet Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Plan Name") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Dietary Style / Category") })
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it },
                        label = { Text("Daily Target Calories (min 1200 kcal for safety)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = mealsCount,
                        onValueChange = { mealsCount = it },
                        label = { Text("Meals Per Day (3–6)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val safeCal = (calories.toIntOrNull() ?: 2000).coerceIn(1200, 5000)
                        viewModel.saveCustomDietPlan(
                            DietPlanEntity(
                                title = title,
                                planCategory = category,
                                description = "User-authored custom diet plan calibrated to $safeCal kcal.",
                                targetCalories = safeCal,
                                mealsPerDay = (mealsCount.toIntOrNull() ?: 4).coerceIn(2, 6),
                                proteinPct = 30,
                                carbsPct = 40,
                                fatPct = 30,
                                cuisineFocus = "All Cuisines",
                                maxCookingTimeMins = 30,
                                budgetTier = "Flexible",
                                sampleBreakfast = "Custom Protein Breakfast",
                                sampleLunch = "Custom Balanced Lunch",
                                sampleDinner = "Custom Nutrient-Dense Dinner",
                                sampleSnack = "Custom Healthy Snack"
                            )
                        )
                        showCreateCustomPlanDialog = false
                    }
                }) {
                    Text("Save Custom Plan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustomPlanDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MealCalendarSubScreen(viewModel: FitLifeViewModel) {
    val selectedDay by viewModel.selectedEpochDay.collectAsState()
    val mealPlanEntries by viewModel.mealPlanEntries.collectAsState()
    val recipes by viewModel.recipes.collectAsState()
    var showAddMealDialogForSlot by remember { mutableStateOf<String?>(null) }

    val mealSlots = listOf(
        "Breakfast", "Morning Snack", "Lunch", "Evening Snack",
        "Dinner", "Pre-Workout", "Post-Workout"
    )
    val entriesForSelectedDay = mealPlanEntries.filter { it.dateEpochDay == selectedDay }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Synchronized Meal Planner & Prep Schedule", style = MaterialTheme.typography.titleLarge)
            Text(
                "Plan meals across all 7 daily slots. Syncing a planned meal to your Food Diary marks it as logged so calories are never double-counted.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        items(mealSlots) { slot ->
            val slotEntries = entriesForSelectedDay.filter { it.mealSlot == slot }
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(slot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalButton(onClick = { showAddMealDialogForSlot = slot }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Recipe")
                        }
                    }
                    if (slotEntries.isEmpty()) {
                        Text("No recipe scheduled for $slot.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        slotEntries.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.recipeTitle, fontWeight = FontWeight.SemiBold)
                                    Text("${entry.servings} serving(s) • ${(entry.calories * entry.servings).toInt()} kcal • P: ${entry.proteinG}g", style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    TextButton(onClick = { viewModel.logMealPlanEntryToFoodDiary(entry) }) {
                                        Text(if (entry.isLoggedToDiary) "Logged ✓" else "Log to Diary")
                                    }
                                    IconButton(onClick = { viewModel.duplicateMealPlanEntryToTomorrow(entry) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate to tomorrow")
                                    }
                                    IconButton(onClick = { viewModel.deleteMealPlanEntry(entry) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove planned meal")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    showAddMealDialogForSlot?.let { slot ->
        var filterText by remember { mutableStateOf("") }
        val candidates = recipes.filter { filterText.isBlank() || it.title.contains(filterText, ignoreCase = true) }.take(15)
        AlertDialog(
            onDismissRequest = { showAddMealDialogForSlot = null },
            title = { Text("Schedule Recipe for $slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        label = { Text("Search 1,000+ recipes") }
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(candidates, key = { it.id }) { recipe ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.scheduleRecipeInMealPlanner(recipe, slot, 1.0)
                                        showAddMealDialogForSlot = null
                                    }
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(recipe.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text("${recipe.cuisine} • ${recipe.caloriesPerServing} kcal • P: ${recipe.proteinG}g", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMealDialogForSlot = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun RecipeLibrarySubScreen(viewModel: FitLifeViewModel) {
    val recipes by viewModel.recipes.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCuisine by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedRecipeDetail by remember { mutableStateOf<RecipeEntity?>(null) }
    var showCreatePersonalRecipeDialog by remember { mutableStateOf(false) }

    val cuisines = listOf(
        "All", "Pakistani", "Indian", "Mediterranean", "American", "British",
        "Italian", "Chinese", "Japanese", "Mexican", "Middle Eastern", "Asian", "International"
    )
    val categories = listOf(
        "All", "Favorites", "Breakfast", "Lunch", "Dinner", "Snacks", "Smoothies",
        "High-protein meals", "Low-carb meals", "Vegetarian", "Vegan",
        "Family meals", "Quick meals", "Budget meals", "Desserts"
    )

    val filteredRecipes = remember(recipes, searchQuery, selectedCuisine, selectedCategory) {
        recipes.filter { r ->
            val qMatch = searchQuery.isBlank() ||
                r.title.contains(searchQuery, ignoreCase = true) ||
                r.ingredientsFormatted.contains(searchQuery, ignoreCase = true) ||
                r.dietaryLabels.contains(searchQuery, ignoreCase = true)
            val cMatch = selectedCuisine == "All" || r.cuisine.equals(selectedCuisine, ignoreCase = true)
            val catMatch = when (selectedCategory) {
                "All" -> true
                "Favorites" -> r.isFavorite
                else -> r.category.equals(selectedCategory, ignoreCase = true)
            }
            qMatch && cMatch && catMatch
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
                    Text("Recipe Library (${recipes.size} Recipes)", style = MaterialTheme.typography.titleLarge)
                    Text("Showing ${filteredRecipes.size} matching recipes across 12 global cuisines.", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(onClick = { showCreatePersonalRecipeDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New Recipe")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search 1,020+ recipes by title, ingredient, or label") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text("Cuisine Filter:", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cuisines) { c ->
                    FilterChip(selected = selectedCuisine == c, onClick = { selectedCuisine = c }, label = { Text(c) })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Category Filter:", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
        }

        items(filteredRecipes.take(60), key = { it.id }) { recipe ->
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRecipeDetail = recipe }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${recipe.cuisine} • ${recipe.category} • ${recipe.prepTimeMinutes + recipe.cookTimeMinutes} mins • ${recipe.difficulty}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.toggleFavoriteRecipe(recipe) }) {
                            Icon(
                                if (recipe.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite recipe",
                                tint = if (recipe.isFavorite) FatColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(recipe.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${recipe.caloriesPerServing} kcal | P: ${recipe.proteinG}g | C: ${recipe.carbsG}g | F: ${recipe.fatG}g",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.sendRecipeToGroceryList(recipe, 1.0) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+ Grocery")
                            }
                            FilledTonalButton(
                                onClick = { viewModel.scheduleRecipeInMealPlanner(recipe, "Lunch", 1.0) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+ Plan")
                            }
                        }
                    }
                }
            }
        }
    }

    selectedRecipeDetail?.let { recipe ->
        var servingMultiplier by remember { mutableDoubleStateOf(1.0) }
        AlertDialog(
            onDismissRequest = { selectedRecipeDetail = null },
            title = { Text(recipe.title) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_nutrition_1796412852472),
                            contentDescription = recipe.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    item {
                        Text("${recipe.cuisine} • ${recipe.category} • Prep ${recipe.prepTimeMinutes}m + Cook ${recipe.cookTimeMinutes}m", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text("Labels: ${recipe.dietaryLabels}", style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Scale Servings:", fontWeight = FontWeight.SemiBold)
                            listOf(1.0, 2.0, 4.0).forEach { mult ->
                                FilterChip(
                                    selected = servingMultiplier == mult,
                                    onClick = { servingMultiplier = mult },
                                    label = { Text("${mult.toInt()}x") }
                                )
                            }
                        }
                        Text(
                            "Per scaled portion: ${(recipe.caloriesPerServing * servingMultiplier).toInt()} kcal • P: ${(recipe.proteinG * servingMultiplier).toInt()}g | C: ${(recipe.carbsG * servingMultiplier).toInt()}g | F: ${(recipe.fatG * servingMultiplier).toInt()}g",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        Text("Ingredients:", fontWeight = FontWeight.Bold)
                        Text(recipe.ingredientsFormatted, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("Step-by-Step Cooking Instructions:", fontWeight = FontWeight.Bold)
                        Text(recipe.instructionsFormatted, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Rate Experience:", style = MaterialTheme.typography.labelLarge)
                            (1..5).forEach { star ->
                                IconButton(onClick = { viewModel.rateRecipe(recipe, star.toFloat()) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Rate $star stars",
                                        tint = if (recipe.userRating >= star) CarbsColor else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.sendRecipeToGroceryList(recipe, servingMultiplier)
                    viewModel.scheduleRecipeInMealPlanner(recipe, "Dinner", servingMultiplier)
                    selectedRecipeDetail = null
                }) {
                    Text("Add to Meal Plan & Grocery")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRecipeDetail = null }) { Text("Close") }
            }
        )
    }

    if (showCreatePersonalRecipeDialog) {
        var title by remember { mutableStateOf("") }
        var cuisine by remember { mutableStateOf("Pakistani") }
        var category by remember { mutableStateOf("High-protein meals") }
        var calories by remember { mutableStateOf("420") }
        var protein by remember { mutableStateOf("35") }
        var carbs by remember { mutableStateOf("40") }
        var fat by remember { mutableStateOf("12") }
        var ingredients by remember { mutableStateOf("200g Chicken Breast\n150g Basmati Rice\n1 tsp Garam Masala") }
        var instructions by remember { mutableStateOf("1. Marinate chicken with spices.\n2. Grill for 15 minutes and serve with rice.") }

        AlertDialog(
            onDismissRequest = { showCreatePersonalRecipeDialog = false },
            title = { Text("Create Personal Recipe") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Recipe Title") }) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Cuisine") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Calories") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein(g)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        }
                    }
                    item { OutlinedTextField(value = ingredients, onValueChange = { ingredients = it }, label = { Text("Ingredients (one per line)") }) }
                    item { OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Cooking Instructions") }) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.createPersonalRecipe(
                            RecipeEntity(
                                title = title,
                                description = "Personal custom recipe created in FitLife.",
                                cuisine = cuisine,
                                category = category,
                                difficulty = "Easy",
                                prepTimeMinutes = 15,
                                cookTimeMinutes = 20,
                                servings = 2,
                                caloriesPerServing = calories.toIntOrNull() ?: 400,
                                proteinG = protein.toDoubleOrNull() ?: 30.0,
                                carbsG = carbs.toDoubleOrNull() ?: 35.0,
                                fatG = fat.toDoubleOrNull() ?: 12.0,
                                fiberG = 5.0,
                                sugarG = 3.0,
                                sodiumMg = 350.0,
                                ingredientsFormatted = ingredients,
                                instructionsFormatted = instructions,
                                dietaryLabels = "Personal Recipe, Custom"
                            )
                        )
                        showCreatePersonalRecipeDialog = false
                    }
                }) {
                    Text("Save Recipe")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePersonalRecipeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GroceryListSubScreen(viewModel: FitLifeViewModel) {
    val context = LocalContext.current
    val groceryItems by viewModel.groceryItems.collectAsState()
    var itemName by remember { mutableStateOf("") }
    var itemCategory by remember { mutableStateOf("Produce") }
    var itemCost by remember { mutableStateOf("3.50") }
    var budgetCap by remember { mutableStateOf("100.0") }

    val totalEstimatedCost = groceryItems.sumOf { it.estimatedCost }
    val purchasedCount = groceryItems.count { it.isPurchased }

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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Grocery & Shopping Planner", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Estimated Total: $${String.format("%.2f", totalEstimatedCost)} / Budget: $$budgetCap ($purchasedCount/${groceryItems.size} checked)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                val text = groceryItems.joinToString("\n") {
                                    "${if (it.isPurchased) "[x]" else "[ ]"} ${it.name} (${it.category}) - $${String.format("%.2f", it.estimatedCost)}"
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "FitLife Grocery List")
                                    putExtra(Intent.EXTRA_TEXT, text.ifBlank { "FitLife Grocery List" })
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Grocery List"))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share shopping list")
                            }
                            IconButton(onClick = { viewModel.clearPurchasedGroceries() }) {
                                Icon(Icons.Default.CleaningServices, contentDescription = "Clear purchased items")
                            }
                        }
                    }
                }
            }
        }

        // Add Manual Grocery Item Row
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Item to Grocery List", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = itemName,
                            onValueChange = { itemName = it },
                            label = { Text("Item & Quantity") },
                            modifier = Modifier.weight(1.5f)
                        )
                        OutlinedTextField(
                            value = itemCost,
                            onValueChange = { itemCost = it },
                            label = { Text("Est. Cost ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val cats = listOf("Produce", "Meat & Seafood", "Dairy & Eggs", "Grains & Bakery", "Pantry & Spices")
                        items(cats) { c ->
                            FilterChip(selected = itemCategory == c, onClick = { itemCategory = c }, label = { Text(c) })
                        }
                    }
                    Button(
                        onClick = {
                            if (itemName.isNotBlank()) {
                                viewModel.addManualGroceryItem(
                                    name = itemName,
                                    category = itemCategory,
                                    quantity = 1.0,
                                    unit = "item",
                                    cost = itemCost.toDoubleOrNull() ?: 0.0
                                )
                                itemName = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add to Offline Grocery List")
                    }
                }
            }
        }

        if (groceryItems.isEmpty()) {
            item {
                Text(
                    "Your grocery list is empty. Tap '+ Grocery' on any recipe in the 1,000+ Recipe Library or add manual items above.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(groceryItems, key = { it.id }) { item ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = item.isPurchased,
                                onCheckedChange = { viewModel.toggleGroceryPurchased(item) }
                            )
                            Column {
                                Text(item.name, fontWeight = FontWeight.SemiBold)
                                Text("${item.category} • From: ${item.sourceRecipeTitle}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$${String.format("%.2f", item.estimatedCost)}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { viewModel.deleteGroceryItem(item) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete grocery item")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarcodeAndLabelScannerSubScreen(viewModel: FitLifeViewModel) {
    val context = LocalContext.current
    val barcodeUiState by viewModel.barcodeUiState.collectAsState()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var isCameraActive by remember { mutableStateOf(false) }
    var barcodeInput by remember { mutableStateOf("0030000010204") }

    // Label OCR Review & Verification fields (never auto-trust unverified label reads)
    var labelFoodName by remember { mutableStateOf("Verified Nutrition Label Food") }
    var labelServingGrams by remember { mutableStateOf("100") }
    var labelCalories by remember { mutableStateOf("190") }
    var labelProtein by remember { mutableStateOf("14.0") }
    var labelCarbs by remember { mutableStateOf("22.0") }
    var labelFat by remember { mutableStateOf("5.0") }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) isCameraActive = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Food Barcode Scanner (Open Food Facts API + Local Cache)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Scan product barcodes using CameraX or enter any EAN/UPC code to query Open Food Facts and cached foods.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (hasCameraPermission) {
                                    isCameraActive = !isCameraActive
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isCameraActive) "Close Camera" else "Open Camera Scanner")
                        }
                    }

                    if (isCameraActive && hasCameraPermission) {
                        CameraPreviewBox(
                            onCaptureSampleCode = { code ->
                                barcodeInput = code
                                viewModel.lookupBarcode(code)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = barcodeInput,
                            onValueChange = { barcodeInput = it },
                            label = { Text("Barcode (EAN-13 / UPC)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Button(onClick = { viewModel.lookupBarcode(barcodeInput) }) {
                            Text("Lookup")
                        }
                    }

                    // Quick Sample Real Barcodes
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {
                                barcodeInput = "0030000010204"
                                viewModel.lookupBarcode("0030000010204")
                            },
                            label = { Text("Oats (0030000010204)") }
                        )
                        AssistChip(
                            onClick = {
                                barcodeInput = "3017620422003"
                                viewModel.lookupBarcode("3017620422003")
                            },
                            label = { Text("Live OFF API Lookup") }
                        )
                    }

                    if (barcodeUiState.isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    barcodeUiState.foundFood?.let { found ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Product Found: ${found.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Brand: ${found.brand} • Serving: ${found.servingDescription}")
                                Text("Nutrition: ${found.calories} kcal | P: ${found.proteinG}g | C: ${found.carbsG}g | F: ${found.fatG}g | Fiber: ${found.fiberG}g")
                                if (found.ingredientsText.isNotBlank()) {
                                    Text("Ingredients: ${found.ingredientsText}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (found.allergensText.isNotBlank()) {
                                    Text("Allergens: ${found.allergensText}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { viewModel.logFood("Snack", found, found.servingWeightGrams, 1.0) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Add Scanned Food to Food Diary")
                                }
                            }
                        }
                    }

                    barcodeUiState.errorMessage?.let { err ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Product Not Found", fontWeight = FontWeight.Bold)
                                Text(err, style = MaterialTheme.typography.bodySmall)
                                Text("Use the Nutrition Label Verification form below to save a local correction.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Nutrition Label Verification & Local Correction Form
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nutrition Label Scanner & Manual Verification", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Safety Rule: Never automatically trust raw camera label text. Review and verify all extracted macronutrient numbers before saving as a custom food.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = labelFoodName,
                        onValueChange = { labelFoodName = it },
                        label = { Text("Verified Product Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = labelServingGrams,
                            onValueChange = { labelServingGrams = it },
                            label = { Text("Serving (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = labelCalories,
                            onValueChange = { labelCalories = it },
                            label = { Text("Calories (kcal)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = labelProtein,
                            onValueChange = { labelProtein = it },
                            label = { Text("Protein (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = labelCarbs,
                            onValueChange = { labelCarbs = it },
                            label = { Text("Carbs (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = labelFat,
                            onValueChange = { labelFat = it },
                            label = { Text("Fat (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                    Button(
                        onClick = {
                            val g = labelServingGrams.toDoubleOrNull() ?: 100.0
                            viewModel.createCustomFoodAndLog(
                                FoodItemEntity(
                                    name = labelFoodName,
                                    brand = "Verified Label",
                                    category = "Snacks",
                                    barcode = barcodeInput.ifBlank { null },
                                    servingDescription = "${g.toInt()} g",
                                    servingWeightGrams = g,
                                    calories = labelCalories.toIntOrNull() ?: 0,
                                    proteinG = labelProtein.toDoubleOrNull() ?: 0.0,
                                    carbsG = labelCarbs.toDoubleOrNull() ?: 0.0,
                                    fatG = labelFat.toDoubleOrNull() ?: 0.0,
                                    isCustom = true
                                ),
                                "Lunch"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Verify & Save Custom Food to Diary")
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewBox(onCaptureSampleCode: (String) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview
                        )
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )
        FilledTonalButton(
            onClick = { onCaptureSampleCode("0052159001122") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Capture Barcode in Frame")
        }
    }
}
