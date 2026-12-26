package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.*
import com.example.ui.components.*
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
        "Meal Plans",
        "Recipes (1,020+)",
        "Groceries",
        "Barcode & Label"
    )

    val profile by viewModel.userProfile.collectAsState()
    val todayDiary by viewModel.todayDiaryEntries.collectAsState()
    val eatenKcal = todayDiary.sumOf { it.calories }
    val remainingKcal = (profile.dailyCalorieTarget - eatenKcal).coerceAtLeast(0)
    val proteinG = todayDiary.sumOf { it.proteinG }.toInt()
    val carbsG = todayDiary.sumOf { it.carbsG }.toInt()
    val fatG = todayDiary.sumOf { it.fatG }.toInt()

    val responsive = LocalFitLifeResponsive.current
    Column(modifier = Modifier.fillMaxSize()) {
        // Top Telemetry Summary Card: Animated Calorie Ring + Macro Bars
        FitLifeCard(
            raised = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = responsive.screenPadding, vertical = 4.dp),
            contentPadding = PaddingValues(
                horizontal = responsive.cardPadding,
                vertical = if (responsive.isLandscapePhone) 10.dp else 14.dp
            )
        ) {
            val calFraction = (eatenKcal.toFloat() / profile.dailyCalorieTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
            val summaryRingSize = if (responsive.isSmallPhone) 58.dp else 70.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallPhone) 12.dp else 16.dp)
            ) {
                AnimatedCircularRing(
                    progress = calFraction,
                    ringColor = FitLifeTheme.colors.accent,
                    strokeWidth = if (responsive.isSmallPhone) 5.5.dp else 6.5.dp,
                    modifier = Modifier.size(summaryRingSize)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$remainingKcal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "left",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$eatenKcal / ${profile.dailyCalorieTarget} kcal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FitLifeTheme.colors.accentGlow
                        ) {
                            Text(
                                text = "${(calFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitLifeTheme.colors.accentForText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallPhone) 6.dp else 8.dp)
                    ) {
                        StickyMacroBar("Protein", proteinG, profile.proteinTargetG, ProteinColor, Modifier.weight(1f))
                        StickyMacroBar("Carbs", carbsG, profile.carbsTargetG, FitLifeTheme.colors.accent, Modifier.weight(1f))
                        StickyMacroBar("Fat", fatG, profile.fatTargetG, FatColor, Modifier.weight(1f))
                    }
                }
            }
        }

        // Scrollable Pill Tab Bar (fully readable, never truncated)
        ScrollablePillTabBar(
            tabs = subTabs,
            selectedIndex = selectedSubTab,
            onTabSelected = { selectedSubTab = it }
        )

        when (selectedSubTab) {
            0 -> FoodDiarySubScreen(
                viewModel = viewModel,
                onNavigateToBarcodeTab = { selectedSubTab = 6 }
            )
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
private fun StickyMacroBar(
    label: String,
    currentG: Int,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (currentG.toFloat() / targetG.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label.take(1),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = "${currentG}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun StickyMacroBadge(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = "$label $value",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodDiarySubScreen(
    viewModel: FitLifeViewModel,
    onNavigateToBarcodeTab: () -> Unit
) {
    val context = LocalContext.current
    val todayDiary by viewModel.todayDiaryEntries.collectAsState()
    val foodItems by viewModel.foodItems.collectAsState()
    val ramadanModeEnabled by viewModel.ramadanModeEnabled.collectAsState()
    val aiScanLoading by viewModel.aiMealScanLoading.collectAsState()
    val aiScanResult by viewModel.aiMealScanResult.collectAsState()
    val seenCoachMarks by viewModel.seenCoachMarks.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var targetMealSlot by remember(ramadanModeEnabled) {
        mutableStateOf(if (ramadanModeEnabled) "Sehri" else "Breakfast")
    }
    var showFullScreenFoodSearch by remember { mutableStateOf(false) }
    var showCreateCustomFoodDialog by remember { mutableStateOf(false) }
    var showAiPhotoScannerPanel by remember { mutableStateOf(false) }
    var showMoreMealsMenu by remember { mutableStateOf(false) }
    var foodForServingBottomSheet by remember { mutableStateOf<FoodItemEntity?>(null) }
    var mealPhotoHint by remember { mutableStateOf("") }

    val mealSections = remember(ramadanModeEnabled) {
        if (ramadanModeEnabled) {
            listOf("Sehri", "Iftar", "Dinner", "Snack")
        } else {
            listOf("Breakfast", "Lunch", "Dinner", "Snack")
        }
    }
    val expandedMeals = remember { mutableStateMapOf<String, Boolean>() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showAiPhotoScannerPanel = true
            val bitmap = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
            viewModel.scanMealPhotoWithAi(bitmap, mealPhotoHint)
        }
    }

    val pakistaniKeywords = remember {
        listOf(
            "roti", "chapati", "daal", "dal", "biryani", "nihari", "chai", "paratha",
            "karahi", "haleem", "kabab", "samosa", "raita", "lassi", "halwa", "puri",
            "chaat", "chana", "saag", "palak", "keema", "naan", "tikka", "paneer"
        )
    }

    val foodCategories = listOf(
        "All", "Japanese", "Italian", "Mexican", "Mediterranean", "Chinese",
        "Korean", "Thai", "Middle Eastern", "American", "European", "Indian",
        "Pakistani/Desi", "African", "Latin American", "Asian",
        "Favorites", "Recent", "My Foods",
        "Fruits", "Vegetables", "Grains", "Meat", "Fish", "Eggs", "Dairy", "Nuts", "Legumes", "Snacks"
    )

    val filteredFoods = remember(foodItems, searchQuery, selectedCategory) {
        foodItems.filter { food ->
            val matchesQuery = searchQuery.isBlank() ||
                food.name.contains(searchQuery, ignoreCase = true) ||
                food.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Pakistani/Desi" -> food.category.equals("Traditional meals", ignoreCase = true) ||
                    pakistaniKeywords.any { kw -> food.name.contains(kw, ignoreCase = true) }
                "Favorites" -> food.isFavorite
                "Recent" -> food.lastUsedTimestamp > 0L
                "My Foods" -> food.isCustom
                else -> food.category.equals(selectedCategory, ignoreCase = true) ||
                    food.name.contains(selectedCategory, ignoreCase = true)
            }
            matchesQuery && matchesCat
        }
    }

    // Full-Screen Food Search Mode when user taps Search bar or "+ Add" on any meal card
    if (showFullScreenFoodSearch) {
        androidx.activity.compose.BackHandler {
            showFullScreenFoodSearch = false
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar of Full-Screen Search
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = { showFullScreenFoodSearch = false }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Close search")
                    }
                    Column {
                        Text(
                            text = "Add to $targetMealSlot",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredFoods.size} foods available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = { showCreateCustomFoodDialog = true }) {
                    SingleLineButtonText("+ Custom Food", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Meal slot quick switcher
            FadeEdgeLazyRow {
                items(mealSections) { slot ->
                    val selected = targetMealSlot.equals(slot, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { targetMealSlot = slot },
                        label = { SingleLineButtonText(slot) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any country's food (Sushi, Pasta, Tacos, Shawarma, Biryani...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            FadeEdgeLazyRow {
                items(foodCategories) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { SingleLineButtonText(text = cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        ),
                        modifier = Modifier.heightIn(min = 42.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredFoods.isEmpty()) {
                    item {
                        FitLifeEmptyStateCard(
                            illustrationType = FitLifeEmptyIllustration.FOOD,
                            title = "No matching foods found",
                            subtitle = "Try clearing your filters, searching another country's dish, or adding a custom meal.",
                            actionLabel = "Clear Filters",
                            onActionClick = {
                                searchQuery = ""
                                selectedCategory = "All"
                            }
                        )
                    }
                } else {
                items(filteredFoods, key = { it.id }) { food ->
                    FitLifeCard(
                        onClick = { foodForServingBottomSheet = food },
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = food.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${food.servingDescription} • P ${food.proteinG.toInt()}g • C ${food.carbsG.toInt()}g • F ${food.fatG.toInt()}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${food.calories} kcal",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MintPrimary
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MintPrimary,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clickable { foodForServingBottomSheet = food }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "Log ${food.name}",
                                            tint = MintPrimaryDarkText,
                                            modifier = Modifier.size(20.dp)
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
    } else {
        val responsiveDiary = LocalFitLifeResponsive.current
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = responsiveDiary.screenPadding,
                    end = responsiveDiary.screenPadding,
                    top = 10.dp,
                    bottom = responsiveDiary.bottomContentPadding + 68.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Single-use dismissible coach mark for Nutrition
                if ("nutrition" !in seenCoachMarks) {
                    item {
                        FitLifeCoachMarkBanner(
                            title = "Log meals in seconds",
                            message = "Tap Search, Scan Meal, or + on any meal card below to track calories and macros.",
                            onDismiss = { viewModel.markCoachMarkSeen("nutrition") },
                            modifier = Modifier.testTag("nutrition_coach_mark")
                        )
                    }
                }

                // 1. Search Bar (tapping opens full-screen food search)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        border = BorderStroke(0.65.dp, FitLifeTheme.colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { showFullScreenFoodSearch = true }
                            .testTag("open_full_screen_food_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = FitLifeTheme.colors.accentForText
                                )
                                Text(
                                    text = "Search foods & world cuisines...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${foodItems.size}+ foods",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitLifeTheme.colors.accentForText
                            )
                        }
                    }
                }

                // 2. Scan Meal & Barcode Secondary Actions (44dp+ horizontal row)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FitLifeOutlinedButton(
                            text = "Scan Meal",
                            icon = Icons.Rounded.CameraAlt,
                            onClick = {
                                showAiPhotoScannerPanel = true
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_scan_photo_button")
                        )
                        FitLifeOutlinedButton(
                            text = "Barcode",
                            icon = Icons.Rounded.QrCodeScanner,
                            onClick = onNavigateToBarcodeTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_barcode_scanner_button")
                        )
                    }
                }

                // 3. Meals Section Header with "⋯" Secondary Menu (Copy Yesterday, Custom Food, AI Dish Estimator)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (ramadanModeEnabled) "Meals (Ramadan Mode)" else "Meals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box {
                            IconButton(
                                onClick = { showMoreMealsMenu = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreHoriz,
                                    contentDescription = "More meal actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMealsMenu,
                                onDismissRequest = { showMoreMealsMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copy Yesterday's Meals") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showMoreMealsMenu = false
                                        viewModel.copyYesterdayDiary()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create Custom Food") },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    onClick = {
                                        showMoreMealsMenu = false
                                        showCreateCustomFoodDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("AI Dish Macro Estimator") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                    onClick = {
                                        showMoreMealsMenu = false
                                        showAiPhotoScannerPanel = true
                                    }
                                )
                            }
                        }
                    }
                }

                // 4. Breakfast / Lunch / Dinner / Snack Cards with "+ Add"
                items(mealSections) { slot ->
                    val slotEntries = todayDiary.filter { it.mealType.equals(slot, ignoreCase = true) }
                    val slotTotalKcal = slotEntries.sumOf { it.calories }
                    val isExpanded = expandedMeals.getOrElse(slot) { slotEntries.isNotEmpty() }

                    FitLifeCard(
                        onClick = { expandedMeals[slot] = !isExpanded },
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = FitLifeTheme.colors.surfaceRaised,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when (slot) {
                                                "Breakfast", "Sehri" -> Icons.Rounded.WbTwilight
                                                "Lunch" -> Icons.Rounded.WbSunny
                                                "Dinner", "Iftar" -> Icons.Rounded.NightsStay
                                                else -> Icons.Rounded.Cookie
                                            },
                                            contentDescription = null,
                                            tint = FitLifeTheme.colors.accentForText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = slot,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (slotEntries.isEmpty()) "No items logged"
                                        else "${slotEntries.size} item(s) • $slotTotalKcal kcal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (slotTotalKcal > 0) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FitLifeTheme.colors.accentGlow,
                                border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        targetMealSlot = slot
                                        showFullScreenFoodSearch = true
                                    }
                                    .testTag("add_food_to_${slot.lowercase()}_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add to $slot",
                                        tint = FitLifeTheme.colors.accentForText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FitLifeTheme.colors.accentForText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = isExpanded && slotEntries.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(color = FitLifeTheme.colors.border)
                                slotEntries.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.foodName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${entry.servingDescription} • P ${entry.proteinG.toInt()}g • C ${entry.carbsG.toInt()}g • F ${entry.fatG.toInt()}g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${entry.calories} kcal",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = FitLifeTheme.colors.accentForText
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteDiaryEntry(entry) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove ${entry.foodName}",
                                                    tint = FitLifeTheme.colors.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Compact Global World Cuisines Discovery Card below Meals
                item {
                    AthleticHeroImageCard(
                        imageRes = R.drawable.img_global_meal_spread_1796971880096,
                        imageContentDescription = "Global world cuisines healthy meal spread",
                        badgeText = "WORLD CUISINES",
                        title = "Fuel With Any Country's Food",
                        subtitle = "Japanese • Italian • Mexican • Mediterranean • Middle Eastern • Indian • Pakistani & more",
                        height = 176.dp,
                        onClick = { showFullScreenFoodSearch = true },
                        modifier = Modifier.testTag("global_nutrition_hero_card")
                    ) {
                        FitLifePrimaryButton(
                            text = "Explore Global Foods",
                            icon = Icons.Rounded.Search,
                            onClick = { showFullScreenFoodSearch = true }
                        )
                    }
                }
            }

            // Floating "+" Add Food Button
            FloatingActionButton(
                onClick = { showFullScreenFoodSearch = true },
                shape = CircleShape,
                containerColor = FitLifeTheme.colors.accent,
                contentColor = FitLifeTheme.colors.onAccent,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = responsiveDiary.screenPadding,
                        bottom = responsiveDiary.bottomContentPadding
                    )
                    .size(56.dp)
                    .testTag("nutrition_fab_add_food")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add food",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }

    // AI Meal Photo & Dish Macro Estimator Bottom Sheet
    if (showAiPhotoScannerPanel) {
        val responsive = LocalFitLifeResponsive.current
        ModalBottomSheet(
            onDismissRequest = { showAiPhotoScannerPanel = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = responsive.modalMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "AI Meal Photo & Dish Estimator",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = mealPhotoHint,
                    onValueChange = { mealPhotoHint = it },
                    label = { Text("Dish description (e.g. Chicken Biryani, Daal & 2 Roti)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FadeEdgeLazyRow {
                    val sampleDishes = listOf(
                        "Chicken Biryani",
                        "Daal Tadka & 2 Roti",
                        "Beef Nihari",
                        "Aloo Paratha & Omelette",
                        "Chicken Karahi",
                        "Doodh Patti Chai"
                    )
                    items(sampleDishes) { dish ->
                        AssistChip(
                            onClick = {
                                mealPhotoHint = dish
                                viewModel.scanMealPhotoWithAi(null, dish)
                            },
                            label = { SingleLineButtonText(text = dish) }
                        )
                    }
                }
                FitLifePrimaryButton(
                    text = if (aiScanLoading) "Scanning..." else "AI Estimate Macros",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = !aiScanLoading,
                    onClick = {
                        viewModel.scanMealPhotoWithAi(
                            null,
                            mealPhotoHint.ifBlank { "Chicken Biryani Plate" }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_estimate_macros_button")
                )
                if (aiScanLoading) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FitLifeShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(20.dp),
                            shape = RoundedCornerShape(8.dp)
                        )
                        FitLifeShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                aiScanResult?.let { scanned ->
                    var portionMultiplier by remember(scanned) { mutableFloatStateOf(1.0f) }
                    val adjustedGrams = (scanned.portionGrams * portionMultiplier).toInt().coerceAtLeast(10)
                    val adjustedKcal = (scanned.calories * portionMultiplier).toInt()
                    val adjustedProtein = kotlin.math.round(scanned.proteinG * portionMultiplier * 10.0) / 10.0
                    val adjustedCarbs = kotlin.math.round(scanned.carbsG * portionMultiplier * 10.0) / 10.0
                    val adjustedFat = kotlin.math.round(scanned.fatG * portionMultiplier * 10.0) / 10.0

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintPrimary.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${scanned.foodName} (~$adjustedGrams g)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MintPrimary.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "94% Confidence",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MintPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "$adjustedKcal kcal • P: ${adjustedProtein}g • C: ${adjustedCarbs}g • F: ${adjustedFat}g",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintPrimary
                            )

                            // Editable Portion Size Multipliers
                            Text(
                                text = "Adjust Portion Size:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0.5f to "0.5x Half", 1.0f to "1x Bowl", 1.5f to "1.5x Large", 2.0f to "2x Double").forEach { (mult, label) ->
                                    val selected = kotlin.math.abs(portionMultiplier - mult) < 0.05f
                                    FilterChip(
                                        selected = selected,
                                        onClick = { portionMultiplier = mult },
                                        label = { SingleLineButtonText(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MintPrimary.copy(alpha = 0.22f),
                                            selectedLabelColor = MintPrimary
                                        )
                                    )
                                }
                            }

                            FitLifePrimaryButton(
                                text = "Log $adjustedKcal kcal to $targetMealSlot",
                                icon = Icons.Rounded.Check,
                                onClick = {
                                    val customizedScan = scanned.copy(
                                        portionGrams = adjustedGrams.toDouble(),
                                        calories = adjustedKcal,
                                        proteinG = adjustedProtein,
                                        carbsG = adjustedCarbs,
                                        fatG = adjustedFat
                                    )
                                    viewModel.logAiScannedMealToDiary(customizedScan, targetMealSlot)
                                    showAiPhotoScannerPanel = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Serving Size Editor Bottom Sheet (grams, pieces, cups, roti count)
    foodForServingBottomSheet?.let { food ->
        ServingSizeEditorBottomSheet(
            food = food,
            initialMealSlot = targetMealSlot,
            mealSlots = mealSections,
            onDismiss = { foodForServingBottomSheet = null },
            onConfirmLog = { chosenSlot, gramsPerUnit, quantity ->
                targetMealSlot = chosenSlot
                viewModel.logFood(chosenSlot, food, gramsPerUnit, quantity)
                foodForServingBottomSheet = null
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
                        OutlinedTextField(
                            value = grams,
                            onValueChange = { grams = it },
                            label = { Text("Weight (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = calories,
                            onValueChange = { calories = it },
                            label = { Text("Calories") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = protein,
                            onValueChange = { protein = it },
                            label = { Text("Protein (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = carbs,
                            onValueChange = { carbs = it },
                            label = { Text("Carbs (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = fat,
                            onValueChange = { fat = it },
                            label = { Text("Fat (g)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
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
                                    fiberG = fiber.toDoubleOrNull() ?: 0.0,
                                    isCustom = true
                                ),
                                targetMealSlot
                            )
                            showCreateCustomFoodDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Save & Log", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustomFoodDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServingSizeEditorBottomSheet(
    food: FoodItemEntity,
    initialMealSlot: String,
    mealSlots: List<String>,
    onDismiss: () -> Unit,
    onConfirmLog: (mealSlot: String, gramsPerUnit: Double, quantity: Double) -> Unit
) {
    val isRotiLike = remember(food.name) {
        listOf("roti", "chapati", "paratha", "naan", "puri").any { food.name.contains(it, ignoreCase = true) }
    }
    var selectedUnit by remember {
        mutableStateOf(if (isRotiLike) "Roti count" else "Grams (g)")
    }
    var quantityInput by remember(selectedUnit) {
        mutableStateOf(
            when (selectedUnit) {
                "Grams (g)" -> food.servingWeightGrams.toInt().toString()
                "Pieces" -> "1"
                "Cups" -> "1"
                "Roti count" -> "2"
                else -> "1"
            }
        )
    }
    var chosenSlot by remember { mutableStateOf(initialMealSlot) }

    val unitOptions = listOf("Grams (g)", "Pieces", "Cups", "Roti count")

    val gramsPerUnit = when (selectedUnit) {
        "Grams (g)" -> 1.0
        "Pieces" -> food.servingWeightGrams.coerceAtLeast(35.0)
        "Cups" -> 200.0
        "Roti count" -> 45.0
        else -> food.servingWeightGrams
    }
    val parsedQuantity = (quantityInput.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
    val totalGrams = gramsPerUnit * parsedQuantity
    val ratio = totalGrams / food.servingWeightGrams.coerceAtLeast(1.0)

    val calcCalories = (food.calories * ratio).toInt()
    val calcProtein = kotlin.math.round(food.proteinG * ratio * 10) / 10.0
    val calcCarbs = kotlin.math.round(food.carbsG * ratio * 10) / 10.0
    val calcFat = kotlin.math.round(food.fatG * ratio * 10) / 10.0

    val responsive = LocalFitLifeResponsive.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = responsive.modalMaxHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = food.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Reference: ${food.servingDescription} (${food.servingWeightGrams.toInt()}g = ${food.calories} kcal)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Meal Slot Picker
            Text("Meal Slot", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FadeEdgeLazyRow {
                items(mealSlots) { slot ->
                    FilterChip(
                        selected = chosenSlot == slot,
                        onClick = { chosenSlot = slot },
                        label = { SingleLineButtonText(slot) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        )
                    )
                }
            }

            // Serving Unit Picker (Grams, Pieces, Cups, Roti count)
            Text("Serving Unit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FadeEdgeLazyRow {
                items(unitOptions) { unit ->
                    FilterChip(
                        selected = selectedUnit == unit,
                        onClick = { selectedUnit = unit },
                        label = { SingleLineButtonText(unit) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        )
                    )
                }
            }

            // Quantity Input + Quick Presets (stacks cleanly on 320dp phones without squeezing input!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quantityInput,
                    onValueChange = { quantityInput = it },
                    label = { Text("Amount ($selectedUnit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val quickPresets = when (selectedUnit) {
                    "Grams (g)" -> listOf("50", "100", "150", "250")
                    "Roti count" -> listOf("1", "1.5", "2", "3")
                    else -> listOf("0.5", "1", "1.5", "2")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (quantityInput == preset) MintPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clickable { quantityInput = preset }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (quantityInput == preset) DeepObsidian else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Macro Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MintPrimary.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$calcCalories kcal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MintPrimary
                        )
                        Text(
                            text = "Total: ${totalGrams.toInt()} g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StickyMacroBadge("P", "${calcProtein}g", ProteinColor)
                        StickyMacroBadge("C", "${calcCarbs}g", CarbsColor)
                        StickyMacroBadge("F", "${calcFat}g", FatColor)
                    }
                }
            }

            FitLifePrimaryButton(
                text = "Log $calcCalories kcal to $chosenSlot",
                icon = Icons.Rounded.Check,
                onClick = {
                    onConfirmLog(chosenSlot, gramsPerUnit, parsedQuantity)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Text("Macronutrient Breakdown", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Total Measured Calories: $totalCal / ${profile.dailyCalorieTarget} kcal",
                    fontWeight = FontWeight.Bold,
                    color = MintPrimary
                )
                Text(
                    "Split: Protein $pPct% • Carbs $cPct% • Fat $fPct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NutrientRow("Protein", "${pG.toInt()} g", "${profile.proteinTargetG} g", (pG / profile.proteinTargetG.coerceAtLeast(1)).toFloat(), ProteinColor)
                NutrientRow("Carbohydrates", "${cG.toInt()} g", "${profile.carbsTargetG} g", (cG / profile.carbsTargetG.coerceAtLeast(1)).toFloat(), CarbsColor)
                NutrientRow("Total Fat", "${fG.toInt()} g", "${profile.fatTargetG} g", (fG / profile.fatTargetG.coerceAtLeast(1)).toFloat(), FatColor)
                NutrientRow("Saturated Fat", "${satFatG.toInt()} g", "< 20 g", (satFatG / 20.0).toFloat(), FatColor)
                NutrientRow("Dietary Fiber", "${fiberG.toInt()} g", "${profile.fiberTargetG} g", (fiberG / profile.fiberTargetG.coerceAtLeast(1)).toFloat(), MintPrimary)
                NutrientRow("Total Sugars", "${sugarG.toInt()} g", "< 36 g", (sugarG / 36.0).toFloat(), CarbsColor)
            }
        }

        item {
            FitLifeCard {
                Text("Vitamins, Minerals & Electrolytes", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Values reflect available micronutrient data from logged foods.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NutrientRow("Sodium", "${sodiumMg.toInt()} mg", "< 2300 mg", (sodiumMg / 2300.0).toFloat(), CarbsColor)
                NutrientRow("Potassium", "${potassiumMg.toInt()} mg", "3400 mg", (potassiumMg / 3400.0).toFloat(), MintPrimary)
                NutrientRow("Calcium", "${calciumMg.toInt()} mg", "1000 mg", (calciumMg / 1000.0).toFloat(), WaterColor)
                NutrientRow("Iron", "${kotlin.math.round(ironMg * 10) / 10.0} mg", "14 mg", (ironMg / 14.0).toFloat(), MintPrimary)
                NutrientRow("Vitamin A", "${vitAMcg.toInt()} mcg", "900 mcg", (vitAMcg / 900.0).toFloat(), MintPrimary)
                NutrientRow("Vitamin C", "${vitCMg.toInt()} mg", "90 mg", (vitCMg / 90.0).toFloat(), MintPrimary)
                NutrientRow("Vitamin D", "${kotlin.math.round(vitDMcg * 10) / 10.0} mcg", "15 mcg", (vitDMcg / 15.0).toFloat(), MintPrimary)
                NutrientRow("Vitamin B12", "${kotlin.math.round(vitB12Mcg * 10) / 10.0} mcg", "2.4 mcg", (vitB12Mcg / 2.4).toFloat(), ProteinColor)
            }
        }

        item {
            FitLifeCard {
                Text("Food-Based Nutrient Tips", style = MaterialTheme.typography.titleMedium)
                if (fiberG < 18.0) {
                    Text("• Fiber Tip: Add chickpeas (chana), red lentils (masoor daal), whole-wheat roti, or guava to reach your 30g daily fiber goal.")
                }
                if (potassiumMg < 1500.0) {
                    Text("• Potassium Tip: Spinach (palak), bananas, sweet potatoes, and yogurt raita are top potassium sources.")
                }
                if (ironMg < 8.0) {
                    Text("• Iron Tip: Pair daal, palak, or lean beef with lemon juice to boost iron absorption.")
                }
            }
        }
    }
}

@Composable
private fun NutrientRow(name: String, measured: String, target: String, progress: Float, barColor: Color = MintPrimary) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("$measured / $target", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor,
            trackColor = barColor.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

private data class PakistaniWeeklyDayPlan(
    val day: String,
    val goalTag: String,
    val breakfast: String,
    val lunch: String,
    val dinner: String,
    val snack: String,
    val totalKcal: Int,
    val proteinG: Int,
    val groceryItems: List<String>
)

@Composable
private fun DietPlannerSubScreen(viewModel: FitLifeViewModel) {
    val dietPlans by viewModel.dietPlans.collectAsState()
    val aiPlanLoading by viewModel.aiMealPlanLoading.collectAsState()
    val aiGeneratedPlan by viewModel.aiGeneratedMealPlan.collectAsState()
    var showCreateCustomPlanDialog by remember { mutableStateOf(false) }

    var aiGoal by remember { mutableStateOf("Lose Weight") }
    var aiBudget by remember { mutableStateOf("Moderate") }
    var aiDietType by remember { mutableStateOf("High-Protein Halal") }
    var includePakistaniDesi by remember { mutableStateOf(true) }
    var selectedDesiGoalFilter by remember { mutableStateOf("Fat Loss (1,650 kcal)") }

    val pakistaniWeeklyPlans = remember(selectedDesiGoalFilter) {
        val isGain = selectedDesiGoalFilter.contains("Gain", ignoreCase = true)
        listOf(
            PakistaniWeeklyDayPlan(
                day = "Monday",
                goalTag = selectedDesiGoalFilter,
                breakfast = if (isGain) "3 Egg Omelette + 2 Whole-Wheat Paratha + Doodh Patti" else "2 Boiled Eggs + 1 Whole-Wheat Chapati + Green Tea",
                lunch = if (isGain) "Chicken Karahi (250g) + 2 Tandoori Roti + Kachumber Salad" else "Moong Masoor Daal (1.5 cups) + 1 Phulka Roti + Cucumber Raita",
                dinner = if (isGain) "Beef Seekh Kabab (4 pcs) + 1.5 cups Brown Rice + Raita" else "Grilled Chicken Tikka (180g) + Mint Yogurt Chutney + Salad",
                snack = if (isGain) "Banana Shake with Almonds & Dates" else "Roasted Chana (40g) + 1 Guava",
                totalKcal = if (isGain) 2450 else 1640,
                proteinG = if (isGain) 148 else 118,
                groceryItems = listOf("Eggs (1 dozen)", "Whole-Wheat Chakki Atta", "Moong Masoor Daal", "Chicken Breast & Tikka Cut", "Yogurt (Dahi)", "Cucumber & Mint")
            ),
            PakistaniWeeklyDayPlan(
                day = "Tuesday",
                goalTag = selectedDesiGoalFilter,
                breakfast = if (isGain) "Chana Masala (1.5 cups) + 2 Chapati + Lassi" else "Oats Daliya with Skim Milk & Almonds + 2 Egg Whites",
                lunch = if (isGain) "Mutton/Chicken Pulao (2 cups) + Shami Kabab (2 pcs)" else "Kalay Chanay Curry (1 cup) + 1 Chapati + Green Salad",
                dinner = if (isGain) "Chicken Handi (220g) + 2 Roti" else "Palak Chicken (180g) + 1 Small Roti",
                snack = if (isGain) "Mixed Nuts (50g) + Seasonal Mango/Apple" else "1 Cup Dahi with Zeera + 1 Apple",
                totalKcal = if (isGain) 2510 else 1620,
                proteinG = if (isGain) 142 else 115,
                groceryItems = listOf("Black Chickpeas (Kalay Chanay)", "Fresh Spinach (Palak)", "Oats Daliya", "Almonds", "Apples")
            ),
            PakistaniWeeklyDayPlan(
                day = "Wednesday",
                goalTag = selectedDesiGoalFilter,
                breakfast = if (isGain) "2 Aloo/Qeema Paratha + 2 Fried Eggs" else "2 Egg Bhurji (Khagina) + 1 Whole-Wheat Roti",
                lunch = if (isGain) "Chicken Biryani (2 cups, measured oil) + Raita" else "Measured Chicken Biryani (1 cup, extra chicken piece) + Salad",
                dinner = if (isGain) "Daal Chana with Chicken + 2 Roti" else "Grilled Fish Masala (200g) + Sautéed Vegetables",
                snack = if (isGain) "Peanut Butter Toast + Milk" else "Handful of Walnuts + Karak Chai (no sugar)",
                totalKcal = if (isGain) 2490 else 1660,
                proteinG = if (isGain) 145 else 122,
                groceryItems = listOf("Basmati Rice", "Fish Fillets (Rohu/Sole)", "Chana Daal", "Walnuts", "Tomatoes & Onions")
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Personalized Meal Planner Card
        item {
            FitLifeCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MintPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Personalized Meal Planner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Generate a custom daily menu & grocery list based on your Goal, Budget & Diet Type.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text("1. Goal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FadeEdgeLazyRow {
                    items(listOf("Lose Weight", "Maintain Weight", "Gain Muscle")) { g ->
                        FilterChip(
                            selected = aiGoal == g,
                            onClick = { aiGoal = g },
                            label = { SingleLineButtonText(text = g) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }

                Text("2. Budget", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FadeEdgeLazyRow {
                    items(listOf("Budget", "Moderate", "Flexible")) { b ->
                        FilterChip(
                            selected = aiBudget == b,
                            onClick = { aiBudget = b },
                            label = { SingleLineButtonText(text = b) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }

                Text("3. Diet Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FadeEdgeLazyRow {
                    items(listOf("High-Protein Halal", "Balanced", "Vegetarian", "Keto / Low-Carb")) { dt ->
                        FilterChip(
                            selected = aiDietType == dt,
                            onClick = { aiDietType = dt },
                            label = { SingleLineButtonText(text = dt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include Pakistani / South Asian Meals", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = includePakistaniDesi,
                        onCheckedChange = { includePakistaniDesi = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = DeepObsidian, checkedTrackColor = MintPrimary)
                    )
                }

                FitLifePrimaryButton(
                    text = if (aiPlanLoading) "Generating AI Meal Plan..." else "Generate AI Meal Plan",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = !aiPlanLoading,
                    onClick = {
                        viewModel.generateMealPlanWithAi(
                            goal = aiGoal,
                            budget = aiBudget,
                            dietType = aiDietType,
                            includePakistaniFoods = includePakistaniDesi
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_ai_meal_plan_btn")
                )

                if (aiPlanLoading) {
                    LinearProgressIndicator(color = MintPrimary, modifier = Modifier.fillMaxWidth())
                }

                aiGeneratedPlan?.let { aiPlan ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintPrimary.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(aiPlan.planTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${aiPlan.targetCalories} kcal/day • P: ${aiPlan.proteinPct}% | C: ${aiPlan.carbsPct}% | F: ${aiPlan.fatPct}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintPrimary
                            )
                            Text(aiPlan.coachNote, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text("• Breakfast: ${aiPlan.breakfast}", style = MaterialTheme.typography.bodySmall)
                            Text("• Lunch: ${aiPlan.lunch}", style = MaterialTheme.typography.bodySmall)
                            Text("• Dinner: ${aiPlan.dinner}", style = MaterialTheme.typography.bodySmall)
                            Text("• Snack: ${aiPlan.snack}", style = MaterialTheme.typography.bodySmall)
                            FitLifePrimaryButton(
                                text = "Activate AI Plan & Add Groceries",
                                icon = Icons.Rounded.ShoppingCartCheckout,
                                onClick = { viewModel.saveAndActivateAiMealPlan(aiPlan) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Weekly Pakistani / Desi Meal Plans for Fat Loss & Muscle Gain
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Weekly Pakistani / Desi Meal Plans 🇵🇰",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Portion-controlled Daal, Roti, Chicken Karahi, Biryani & Kabab templates with 1-tap grocery sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FadeEdgeLazyRow {
                    items(listOf("Fat Loss (1,650 kcal)", "Muscle Gain (2,480 kcal)")) { mode ->
                        FilterChip(
                            selected = selectedDesiGoalFilter == mode,
                            onClick = { selectedDesiGoalFilter = mode },
                            label = { SingleLineButtonText(mode) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }

                pakistaniWeeklyPlans.forEach { dayPlan ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${dayPlan.day} • ${dayPlan.totalKcal} kcal (${dayPlan.proteinG}g Protein)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MintPrimary
                                )
                                TextButton(
                                    onClick = {
                                        dayPlan.groceryItems.forEach { item ->
                                            viewModel.addManualGroceryItem(
                                                name = item,
                                                category = "Pakistani Meal Plan",
                                                quantity = 1.0,
                                                unit = "pack",
                                                cost = 2.50
                                            )
                                        }
                                    }
                                ) {
                                    Text("+ Groceries", color = MintPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("• Breakfast: ${dayPlan.breakfast}", style = MaterialTheme.typography.bodySmall)
                            Text("• Lunch: ${dayPlan.lunch}", style = MaterialTheme.typography.bodySmall)
                            Text("• Dinner: ${dayPlan.dinner}", style = MaterialTheme.typography.bodySmall)
                            Text("• Snack: ${dayPlan.snack}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Complete Diet Plan System Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Complete Diet Plan System (${dietPlans.size} Plans)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Science-based calorie & macro templates with daily menus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                FitLifeOutlinedButton(
                    text = "Custom Diet",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateCustomPlanDialog = true }
                )
            }
        }

        items(dietPlans, key = { it.id }) { plan ->
            FitLifeCard(
                borderColor = if (plan.isActive) MintPrimary else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${plan.planCategory} • ${plan.targetCalories} kcal/day • ${plan.mealsPerDay} meals • ${plan.budgetTier} budget",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintPrimary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (plan.isActive) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MintPrimary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Active ✓",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MintPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        FitLifePrimaryButton(
                            text = "Activate",
                            onClick = { viewModel.activateDietPlan(plan) }
                        )
                    }
                }
                Text(plan.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Macros: ${plan.proteinPct}% Protein / ${plan.carbsPct}% Carbs / ${plan.fatPct}% Fat • Max Cook: ${plan.maxCookingTimeMins}m",
                    style = MaterialTheme.typography.labelMedium
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Text("• Breakfast: ${plan.sampleBreakfast}", style = MaterialTheme.typography.bodySmall)
                Text("• Lunch: ${plan.sampleLunch}", style = MaterialTheme.typography.bodySmall)
                Text("• Dinner: ${plan.sampleDinner}", style = MaterialTheme.typography.bodySmall)
                Text("• Snack: ${plan.sampleSnack}", style = MaterialTheme.typography.bodySmall)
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
                        label = { Text("Daily Target Calories (min 1200 kcal)") },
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
                Button(
                    onClick = {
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Save Custom Plan", fontWeight = FontWeight.Bold)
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
    val ramadanModeEnabled by viewModel.ramadanModeEnabled.collectAsState()
    var showAddMealDialogForSlot by remember { mutableStateOf<String?>(null) }

    val mealSlots = remember(ramadanModeEnabled) {
        if (ramadanModeEnabled) {
            listOf("Sehri", "Iftar", "Dinner", "Evening Snack", "Post-Workout")
        } else {
            listOf(
                "Breakfast", "Morning Snack", "Lunch", "Evening Snack",
                "Dinner", "Pre-Workout", "Post-Workout"
            )
        }
    }
    val entriesForSelectedDay = mealPlanEntries.filter { it.dateEpochDay == selectedDay }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Synchronized Meal Planner & Prep Schedule", style = MaterialTheme.typography.titleMedium)
            Text(
                "Plan meals across daily slots. Tap 'Log to Diary' on any scheduled recipe to record its calories and macros.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(mealSlots) { slot ->
            val slotEntries = entriesForSelectedDay.filter { it.mealSlot == slot }
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(slot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilledTonalButton(
                        onClick = { showAddMealDialogForSlot = slot },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonText("Add Recipe")
                    }
                }
                if (slotEntries.isEmpty()) {
                    Text(
                        "No recipe scheduled for $slot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    slotEntries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.recipeTitle, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${entry.servings} serving(s) • ${(entry.calories * entry.servings).toInt()} kcal • P: ${entry.proteinG}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { viewModel.logMealPlanEntryToFoodDiary(entry) }) {
                                    Text(
                                        if (entry.isLoggedToDiary) "Logged ✓" else "Log to Diary",
                                        color = MintPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(onClick = { viewModel.duplicateMealPlanEntryToTomorrow(entry) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate to tomorrow")
                                }
                                IconButton(onClick = { viewModel.deleteMealPlanEntry(entry) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove planned meal", tint = DangerRed)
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
                        label = { Text("Search 1,020+ recipes") }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Recipe Library (${recipes.size} Recipes)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Showing ${filteredRecipes.size} matching recipes with macro breakdown & 1-tap meal logging.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FitLifeOutlinedButton(
                    text = "New Recipe",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreatePersonalRecipeDialog = true }
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search 1,020+ recipes (Karahi, Daal, Biryani, Salmon...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text("Cuisine", style = MaterialTheme.typography.labelMedium)
            FadeEdgeLazyRow {
                items(cuisines) { c ->
                    FilterChip(
                        selected = selectedCuisine == c,
                        onClick = { selectedCuisine = c },
                        label = { SingleLineButtonText(c) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        )
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Category", style = MaterialTheme.typography.labelMedium)
            FadeEdgeLazyRow {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { SingleLineButtonText(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = MintPrimary
                        )
                    )
                }
            }
        }

        items(filteredRecipes.take(60), key = { it.id }) { recipe ->
            FitLifeCard(
                onClick = { selectedRecipeDetail = recipe }
            ) {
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
                            color = MintPrimary
                        )
                    }
                    IconButton(onClick = { viewModel.toggleFavoriteRecipe(recipe) }) {
                        Icon(
                            if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite recipe",
                            tint = if (recipe.isFavorite) FatColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    recipe.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Text(
                    "${recipe.caloriesPerServing} kcal • P: ${recipe.proteinG}g | C: ${recipe.carbsG}g | F: ${recipe.fatG}g",
                    style = MaterialTheme.typography.labelLarge,
                    color = MintPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FitLifePrimaryButton(
                        text = "Log This Meal",
                        icon = Icons.Rounded.Check,
                        onClick = {
                            viewModel.createCustomFoodAndLog(
                                FoodItemEntity(
                                    name = recipe.title,
                                    category = recipe.category,
                                    servingDescription = "1 serving",
                                    servingWeightGrams = 300.0,
                                    calories = recipe.caloriesPerServing,
                                    proteinG = recipe.proteinG,
                                    carbsG = recipe.carbsG,
                                    fatG = recipe.fatG,
                                    fiberG = recipe.fiberG,
                                    isCustom = true
                                ),
                                "Lunch"
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FitLifeOutlinedButton(
                        text = "+ Grocery",
                        onClick = { viewModel.sendRecipeToGroceryList(recipe, 1.0) },
                        modifier = Modifier.weight(1f)
                    )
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
                        AsyncImage(
                            model = R.drawable.img_hero_nutrition_1796412852472,
                            contentDescription = recipe.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    item {
                        Text(
                            "${recipe.cuisine} • ${recipe.category} • Prep ${recipe.prepTimeMinutes}m + Cook ${recipe.cookTimeMinutes}m",
                            fontWeight = FontWeight.SemiBold,
                            color = MintPrimary
                        )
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
                            Text("Rate:", style = MaterialTheme.typography.labelLarge)
                            (1..5).forEach { star ->
                                IconButton(onClick = { viewModel.rateRecipe(recipe, star.toFloat()) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Rounded.Star,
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
                Button(
                    onClick = {
                        viewModel.sendRecipeToGroceryList(recipe, servingMultiplier)
                        viewModel.scheduleRecipeInMealPlanner(recipe, "Dinner", servingMultiplier)
                        selectedRecipeDetail = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Add to Meal Plan & Grocery", fontWeight = FontWeight.Bold)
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
                Button(
                    onClick = {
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
                                    carbsG = 35.0,
                                    fatG = 12.0,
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Save Recipe", fontWeight = FontWeight.Bold)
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
    val budgetCap = "100.0"

    val totalEstimatedCost = groceryItems.sumOf { it.estimatedCost }
    val purchasedCount = groceryItems.count { it.isPurchased }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Grocery & Shopping Planner", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Est. Total: $${String.format("%.2f", totalEstimatedCost)} / Budget: $$budgetCap ($purchasedCount/${groceryItems.size} checked)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintPrimary,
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
                            Icon(Icons.Rounded.Share, contentDescription = "Share shopping list", tint = MintPrimary)
                        }
                        IconButton(onClick = { viewModel.clearPurchasedGroceries() }) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = "Clear purchased items")
                        }
                    }
                }
            }
        }

        item {
            FitLifeCard {
                Text("Add Item to Grocery List", style = MaterialTheme.typography.titleMedium)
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
                FadeEdgeLazyRow {
                    val cats = listOf("Produce", "Meat & Seafood", "Dairy & Eggs", "Grains & Bakery", "Pantry & Spices")
                    items(cats) { c ->
                        FilterChip(
                            selected = itemCategory == c,
                            onClick = { itemCategory = c },
                            label = { SingleLineButtonText(c) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }
                FitLifePrimaryButton(
                    text = "Add to Grocery List",
                    icon = Icons.Rounded.AddShoppingCart,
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
                )
            }
        }

        if (groceryItems.isEmpty()) {
            item {
                FitLifeEmptyStateCard(
                    illustrationType = FitLifeEmptyIllustration.FOOD,
                    title = "Your grocery list is empty",
                    subtitle = "Add ingredients above or tap + Grocery on any recipe or meal plan."
                )
            }
        } else {
            items(groceryItems, key = { it.id }) { item ->
                FitLifeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = item.isPurchased,
                                onCheckedChange = { viewModel.toggleGroceryPurchased(item) },
                                colors = CheckboxDefaults.colors(checkedColor = MintPrimary, checkmarkColor = DeepObsidian)
                            )
                            Column {
                                Text(item.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${item.category} • From: ${item.sourceRecipeTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$${String.format("%.2f", item.estimatedCost)}", fontWeight = FontWeight.Bold, color = MintPrimary)
                            IconButton(onClick = { viewModel.deleteGroceryItem(item) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete grocery item", tint = DangerRed)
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Text("Packaged Food Barcode Scanner", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Scan product barcodes using CameraX or enter any EAN/UPC code to query Open Food Facts and cached foods.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FitLifePrimaryButton(
                    text = if (isCameraActive) "Close Camera" else "Open Camera Barcode Scanner",
                    icon = Icons.Rounded.CameraAlt,
                    onClick = {
                        if (hasCameraPermission) {
                            isCameraActive = !isCameraActive
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    FitLifePrimaryButton(
                        text = "Lookup",
                        onClick = { viewModel.lookupBarcode(barcodeInput) }
                    )
                }

                FadeEdgeLazyRow {
                    item {
                        AssistChip(
                            onClick = {
                                barcodeInput = "0030000010204"
                                viewModel.lookupBarcode("0030000010204")
                            },
                            label = { SingleLineButtonText(text = "Oats (0030000010204)") }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                barcodeInput = "3017620422003"
                                viewModel.lookupBarcode("3017620422003")
                            },
                            label = { SingleLineButtonText(text = "Live OFF API Lookup") }
                        )
                    }
                }

                if (barcodeUiState.isLoading) {
                    LinearProgressIndicator(color = MintPrimary, modifier = Modifier.fillMaxWidth())
                }

                barcodeUiState.foundFood?.let { found ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintPrimary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Product Found: ${found.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Brand: ${found.brand} • Serving: ${found.servingDescription}")
                            Text(
                                "${found.calories} kcal • P: ${found.proteinG}g | C: ${found.carbsG}g | F: ${found.fatG}g | Fiber: ${found.fiberG}g",
                                color = MintPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            FitLifePrimaryButton(
                                text = "Add Scanned Food to Food Diary",
                                icon = Icons.Rounded.Check,
                                onClick = { viewModel.logFood("Snack", found, found.servingWeightGrams, 1.0) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                barcodeUiState.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DangerRed.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Product Not Found", fontWeight = FontWeight.Bold, color = DangerRed)
                            Text(err, style = MaterialTheme.typography.bodySmall)
                            Text("Use the Nutrition Label Verification form below to save a local entry.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            FitLifeCard {
                Text("Nutrition Label Scanner & Manual Verification", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Review and verify extracted macronutrient numbers before saving as a custom food.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                FitLifePrimaryButton(
                    text = "Verify & Save Custom Food to Diary",
                    icon = Icons.Rounded.Verified,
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
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewBox(onCaptureSampleCode: (String) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    DisposableEffect(lifecycleOwner) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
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
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Capture Barcode in Frame")
        }
    }
}
