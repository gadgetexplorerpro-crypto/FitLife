package com.example.workout.catalog

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ExerciseListSkeletonPlaceholder
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeEmptyIllustration
import com.example.ui.components.FitLifeEmptyStateCard
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.components.SingleLineButtonText
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.workout.animation.AnimatedExercise
import com.example.workout.animation.ExerciseAnimationView
import com.example.workout.video.FitLifeVideoBadgeIcon
import com.example.workout.video.YouTubeWorkoutVideo
import kotlinx.coroutines.launch

/**
 * Compact segmented All / Home / Gym toggle placed at the top of the app to filter workouts & library globally.
 */
@Composable
fun HomeGymGlobalToggle(
    mode: HomeGymFilterMode,
    onModeChanged: (HomeGymFilterMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeGymFilterMode.entries.forEach { item ->
                val selected = mode == item
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) ElectricLime else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onModeChanged(item) }
                        .testTag("global_toggle_${item.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val icon = when (item) {
                            HomeGymFilterMode.ALL -> Icons.Rounded.Public
                            HomeGymFilterMode.HOME -> Icons.Rounded.Home
                            HomeGymFilterMode.GYM -> Icons.Rounded.FitnessCenter
                        }
                        Icon(
                            icon,
                            contentDescription = item.label,
                            tint = if (selected) ElectricLimeOnPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ElectricLimeOnPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private enum class SimpleLibraryCategory(val label: String) {
    ALL("All"),
    HOME("Home"),
    GYM("Gym"),
    CARDIO("Cardio"),
    STRENGTH("Strength"),
    STRETCHING("Stretching")
}

/**
 * Virtualized Exercise Library with fuzzy search, clean category chips, progressive disclosure,
 * and expandable multi-facet filtering.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ScalableLibraryScreen(
    repository: ScalableExerciseRepository,
    reducedMotion: Boolean = false,
    onStartExercisePlayer: (AnimatedExercise) -> Unit,
    onAddToActiveWorkout: (CatalogExercise) -> Unit,
    onAddToCustomBuilder: ((CatalogIndexEntry) -> Unit)? = null,
    onWatchVideo: ((String, String) -> Unit)? = null,
    onPopOutMiniPlayer: ((String, YouTubeWorkoutVideo, List<YouTubeWorkoutVideo>) -> Unit)? = null,
    onOpenGuidesMode: (() -> Unit)? = null,
    onOpenBodyMapMode: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val isLoaded by repository.isIndexLoaded.collectAsStateWithLifecycle()
    val categories by repository.categories.collectAsStateWithLifecycle()
    val searchIndex by repository.searchIndex.collectAsStateWithLifecycle()
    val customExercises by repository.customExercises.collectAsStateWithLifecycle()
    val globalMode by repository.globalLocationMode.collectAsStateWithLifecycle()
    val favorites by repository.favoriteIds.collectAsStateWithLifecycle()
    val recents by repository.recentIds.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        repository.ensureIndexLoaded()
    }

    var searchQuery by remember { mutableStateOf("") }
    var simpleCategory by remember { mutableStateOf(SimpleLibraryCategory.ALL) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedQuickFilter by remember { mutableStateOf<String?>(null) }
    var selectedEquipment by remember { mutableStateOf<String?>(null) }
    var selectedDifficulty by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(CatalogSortOption.RELEVANCE) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showCustomCreator by remember { mutableStateOf(false) }
    var activeDetailId by remember { mutableStateOf<String?>(null) }

    val responsive = LocalFitLifeResponsive.current

    if (!responsive.useTwoPaneLayout) {
        BackHandler(enabled = activeDetailId != null) { activeDetailId = null }
    }

    val results by remember(
        searchQuery, globalMode, simpleCategory, selectedCategory, selectedEquipment,
        selectedDifficulty, selectedType, selectedQuickFilter, sortOption,
        searchIndex, customExercises, favorites, recents
    ) {
        derivedStateOf {
            val base = repository.searchAndFilter(
                query = searchQuery,
                locationMode = globalMode,
                categoryId = selectedCategory,
                equipmentFilter = selectedEquipment,
                difficultyFilter = selectedDifficulty,
                typeFilter = selectedType,
                quickFilter = selectedQuickFilter,
                sortOption = sortOption
            )
            when (simpleCategory) {
                SimpleLibraryCategory.ALL -> base
                SimpleLibraryCategory.HOME -> base.filter { it.location != "gym" }
                SimpleLibraryCategory.GYM -> base.filter { it.location == "gym" || it.isCustom }
                SimpleLibraryCategory.CARDIO -> base.filter {
                    it.category in setOf("cardio", "hiit", "plyometrics", "sports-conditioning") ||
                        "cardio" in it.tags
                }
                SimpleLibraryCategory.STRENGTH -> base.filter {
                    it.category in setOf(
                        "chest", "back", "shoulders", "biceps", "triceps", "forearms",
                        "abs-core", "glutes", "quads", "hamstrings", "calves",
                        "full-body", "calisthenics", "kettlebell", "resistance-band"
                    )
                }
                SimpleLibraryCategory.STRETCHING -> base.filter {
                    it.category in setOf(
                        "stretching", "mobility", "yoga", "pilates",
                        "warmups", "cooldowns", "rehab-prehab"
                    )
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val visibleKeys by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
        }
    }

    val quickFilters = remember {
        listOf(
            "no-equipment" to "No Equipment",
            "10-minute" to "10-Min",
            "low-impact" to "Low Impact",
            "apartment-friendly" to "Apartment",
            "favorites" to "Favorites",
            "recent" to "Recent"
        )
    }
    val equipmentOptions = remember {
        listOf("none", "dumbbell", "barbell", "kettlebell", "cable", "machine", "band", "bench", "pull-up bar", "trx", "medicine ball", "stability ball", "mat")
    }
    val hasActiveExtraFilters = selectedCategory != null ||
        selectedQuickFilter != null ||
        selectedEquipment != null ||
        selectedDifficulty != null ||
        selectedType != null ||
        globalMode != HomeGymFilterMode.ALL

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val sharedScope = this
        AnimatedContent(
            targetState = if (!responsive.useTwoPaneLayout) activeDetailId else null,
            transitionSpec = {
                fadeIn(tween(240)) togetherWith fadeOut(tween(200))
            },
            label = "library_detail_shared_transition"
        ) { targetDetailId ->
            if (targetDetailId != null && !responsive.useTwoPaneLayout) {
                CatalogExerciseDetailScreen(
                    exerciseId = targetDetailId,
                    repository = repository,
                    reducedMotion = reducedMotion,
                    onBack = { activeDetailId = null },
                    onSelectVariationId = { nextId -> activeDetailId = nextId },
                    onStartPlayer = onStartExercisePlayer,
                    onAddToActiveWorkout = onAddToActiveWorkout,
                    onPopOutMiniPlayer = onPopOutMiniPlayer,
                    sharedTransitionScope = sharedScope,
                    animatedVisibilityScope = this@AnimatedContent
                )
            } else {
    Row(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .weight(if (responsive.useTwoPaneLayout) 0.46f else 1f)
            .fillMaxHeight(),
        contentPadding = PaddingValues(
            top = 10.dp,
            bottom = responsive.bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean Header + Add Custom Exercise
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.screenPadding),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Exercises",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${results.size} available",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showCustomCreator = true },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = FitLifeTheme.colors.accentGlow,
                        contentColor = FitLifeTheme.colors.accentForText
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_custom_exercise_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineButtonText("Custom", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Clean Search bar + Filter & Sort button
        item(key = "search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search exercises, muscles, or gear...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("catalog_search_input")
                )
                FilledTonalIconButton(
                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                    shape = RoundedCornerShape(16.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (showAdvancedFilters || hasActiveExtraFilters)
                            FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                        contentColor = if (showAdvancedFilters || hasActiveExtraFilters)
                            FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("catalog_toggle_filters_btn")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Filters & Views")
                }
            }
        }

        // Single Calm Category Pill Row (All, Home, Gym, Cardio, Strength, Stretching)
        item(key = "category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = responsive.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(SimpleLibraryCategory.entries) { cat ->
                    val selected = simpleCategory == cat
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { simpleCategory = cat }
                            .testTag("simple_cat_${cat.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Expandable Filters, Muscle Groups, Equipment & Extra Views
        item(key = "advanced_filters") {
            AnimatedVisibility(visible = showAdvancedFilters) {
                FitLifeCard(
                    modifier = Modifier.padding(horizontal = responsive.screenPadding)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filters & Views", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = {
                                simpleCategory = SimpleLibraryCategory.ALL
                                selectedCategory = null
                                selectedEquipment = null
                                selectedDifficulty = null
                                selectedType = null
                                selectedQuickFilter = null
                                repository.setGlobalLocationMode(HomeGymFilterMode.ALL)
                                sortOption = CatalogSortOption.RELEVANCE
                            }) {
                                Text("Reset All", color = FitLifeTheme.colors.accentForText)
                            }
                        }

                        if (onOpenGuidesMode != null || onOpenBodyMapMode != null) {
                            Text("Browse By", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (onOpenGuidesMode != null) {
                                    AssistChip(
                                        onClick = {
                                            showAdvancedFilters = false
                                            onOpenGuidesMode()
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { SingleLineButtonText("Animated Guides") }
                                    )
                                }
                                if (onOpenBodyMapMode != null) {
                                    AssistChip(
                                        onClick = {
                                            showAdvancedFilters = false
                                            onOpenBodyMapMode()
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { SingleLineButtonText("Body Map") }
                                    )
                                }
                            }
                        }

                        Text("Quick Filters", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickFilters) { (key, label) ->
                                val active = selectedQuickFilter == key
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedQuickFilter = if (active) null else key },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Muscle Group", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(categories, key = { it.id }) { cat ->
                                val selected = selectedCategory == cat.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategory = if (selected) null else cat.id
                                        if (!selected) {
                                            scope.launch { repository.loadCategory(cat.id) }
                                        }
                                    },
                                    label = { Text(cat.title, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Equipment", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(equipmentOptions) { eq ->
                                FilterChip(
                                    selected = selectedEquipment == eq,
                                    onClick = { selectedEquipment = if (selectedEquipment == eq) null else eq },
                                    label = { Text(if (eq == "none") "Bodyweight" else eq.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("beginner", "intermediate", "advanced").forEach { diff ->
                                FilterChip(
                                    selected = selectedDifficulty == diff,
                                    onClick = { selectedDifficulty = if (selectedDifficulty == diff) null else diff },
                                    label = { Text(diff.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("reps" to "Reps", "timed" to "Timed").forEach { (k, label) ->
                                FilterChip(
                                    selected = selectedType == k,
                                    onClick = { selectedType = if (selectedType == k) null else k },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Sort By", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CatalogSortOption.entries) { opt ->
                                FilterChip(
                                    selected = sortOption == opt,
                                    onClick = { sortOption = opt },
                                    label = { Text(opt.label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isLoaded) {
            item(key = "loading") {
                Box(modifier = Modifier.padding(horizontal = responsive.screenPadding)) {
                    ExerciseListSkeletonPlaceholder(count = 5)
                }
            }
        } else if (results.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.padding(horizontal = responsive.screenPadding)) {
                    FitLifeEmptyStateCard(
                        illustrationType = FitLifeEmptyIllustration.SEARCH,
                        title = "No matching exercises",
                        subtitle = "Try another keyword or clear your filters to see all exercises.",
                        actionLabel = "Clear Filters",
                        onActionClick = {
                            searchQuery = ""
                            simpleCategory = SimpleLibraryCategory.ALL
                            selectedCategory = null
                            selectedEquipment = null
                            selectedDifficulty = null
                            selectedType = null
                            selectedQuickFilter = null
                            repository.setGlobalLocationMode(HomeGymFilterMode.ALL)
                        }
                    )
                }
            }
        } else {
            items(results, key = { it.id }) { entry ->
                val isFav = entry.id in favorites
                val isVisible = entry.id in visibleKeys
                val muscleHint = entry.primaryMuscles.firstOrNull().orEmpty()
                Box(modifier = Modifier.padding(horizontal = responsive.screenPadding)) {
                    CatalogIndexRowCard(
                        entry = entry,
                        isFavorite = isFav,
                        isVisible = isVisible,
                        reducedMotion = reducedMotion,
                        sharedTransitionScope = if (!responsive.useTwoPaneLayout) sharedScope else null,
                        animatedVisibilityScope = if (!responsive.useTwoPaneLayout) this@AnimatedContent else null,
                        onClick = {
                            repository.recordRecentlyUsed(entry.id)
                            activeDetailId = entry.id
                        },
                        onToggleFavorite = { repository.toggleFavorite(entry.id) },
                        onWatchVideo = onWatchVideo?.let { watch ->
                            { watch(entry.name, muscleHint) }
                        },
                        onQuickPlay = {
                            scope.launch {
                                val full = repository.getExerciseById(entry.id)
                                if (full != null) {
                                    repository.recordRecentlyUsed(full.id)
                                    onStartExercisePlayer(MovementTemplateEngine.toAnimatedExercise(full))
                                }
                            }
                        },
                        onAddToBuilder = onAddToCustomBuilder?.let { cb -> { cb(entry) } }
                    )
                }
            }
        }
    }

    if (responsive.useTwoPaneLayout) {
        VerticalDivider(color = FitLifeTheme.colors.border)
        val detailIdToShow = activeDetailId ?: results.firstOrNull()?.id
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
        ) {
            if (detailIdToShow != null) {
                CatalogExerciseDetailScreen(
                    exerciseId = detailIdToShow,
                    repository = repository,
                    reducedMotion = reducedMotion,
                    onBack = { activeDetailId = null },
                    onSelectVariationId = { nextId -> activeDetailId = nextId },
                    onStartPlayer = onStartExercisePlayer,
                    onAddToActiveWorkout = onAddToActiveWorkout,
                    onPopOutMiniPlayer = onPopOutMiniPlayer
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Select an exercise to inspect its animation and form cues",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    }
            }
        }
    }

    if (showCustomCreator) {
        CreateCustomExerciseSheet(
            onDismiss = { showCustomCreator = false },
            onSave = { name, muscle, equipment, location, diff, isTimed, notes, template, mediaUri ->
                val created = repository.addCustomExercise(name, muscle, equipment, location, diff, isTimed, notes, template, mediaUri)
                showCustomCreator = false
                activeDetailId = created.id
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CatalogIndexRowCard(
    entry: CatalogIndexEntry,
    isFavorite: Boolean,
    isVisible: Boolean,
    reducedMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onWatchVideo: (() -> Unit)? = null,
    onQuickPlay: () -> Unit,
    onAddToBuilder: (() -> Unit)?
) {
    val previewExercise = remember(entry.id, entry.customImageUri) {
        MovementTemplateEngine.previewFromIndex(entry)
    }
    val thumbSharedMod = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "exercise_thumb_${entry.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else Modifier
    val titleSharedMod = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "exercise_title_${entry.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else Modifier

    val equipmentText = remember(entry.equipment) {
        val formatted = entry.equipment.filter { !it.equals("none", ignoreCase = true) }
        if (formatted.isEmpty()) "Bodyweight"
        else formatted.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
    }
    val durationOrRepsLabel = remember(entry.type, entry.difficulty) {
        if (entry.type == "timed") "30s hold" else "3 × 12 reps"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FitLifeTheme.colors.surfaceRaised,
        border = BorderStroke(0.5.dp, FitLifeTheme.colors.border.copy(alpha = 0.55f)),
        shadowElevation = if (FitLifeTheme.colors.isDark) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .bounceClick(onClick = onClick)
            .testTag("catalog_item_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live visibility-aware thumbnail animation
            ExerciseAnimationView(
                exercise = previewExercise,
                isPlaying = isVisible && !reducedMotion,
                isVisible = isVisible,
                reducedMotion = reducedMotion,
                showPhaseOverlay = false,
                showBreathingCue = false,
                showControls = false,
                compactPreview = true,
                modifier = thumbSharedMod.size(72.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = titleSharedMod.weight(1f, fill = false)
                    )
                    if (entry.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = FitLifeTheme.colors.chartSecondary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                "Custom",
                                style = MaterialTheme.typography.labelSmall,
                                color = FitLifeTheme.colors.chartSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$durationOrRepsLabel • $equipmentText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (onWatchVideo != null) {
                    IconButton(
                        onClick = onWatchVideo,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("watch_video_${entry.id}")
                    ) {
                        FitLifeVideoBadgeIcon(size = 24.dp)
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniTagPill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateCustomExerciseSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("Chest") }
    var equipment by remember { mutableStateOf("None") }
    var location by remember { mutableStateOf("Home") }
    var difficulty by remember { mutableStateOf("Beginner") }
    var isTimed by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf("push") }
    var notes by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            mediaUri = uri.toString()
        }
    }

    val responsive = LocalFitLifeResponsive.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = responsive.modalMaxHeight)
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = responsive.screenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Create Custom Exercise", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Saved offline on your device alongside the exercise library.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    placeholder = { Text("e.g. Ring Assisted Archer Push-Up") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_ex_name_input")
                )
            }
            item {
                Text("Primary Muscle", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Chest", "Back", "Shoulders", "Biceps", "Triceps", "Core", "Glutes", "Quads", "Hamstrings", "Full Body")) { m ->
                        FilterChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m, fontSize = 12.sp) })
                    }
                }
            }
            item {
                Text("Equipment & Location", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("None", "Dumbbell", "Barbell", "Kettlebell", "Band", "Cable", "Machine", "Bench")) { eq ->
                        FilterChip(selected = equipment == eq, onClick = { equipment = eq }, label = { Text(eq, fontSize = 12.sp) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Gym", "Outdoor").forEach { loc ->
                        FilterChip(selected = location == loc, onClick = { location = loc }, label = { Text(loc, fontSize = 12.sp) })
                    }
                }
            }
            item {
                Text("Animation Template", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("push", "pull", "squat", "hinge", "lunge", "press", "curl", "extension", "raise", "crunch", "rotation", "plank-hold", "jump", "run", "stretch")) { tpl ->
                        FilterChip(selected = template == tpl, onClick = { template = tpl }, label = { Text(tpl, fontSize = 11.sp) })
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Timed exercise (seconds instead of reps)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isTimed, onCheckedChange = { isTimed = it })
                }
            }
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Coaching Notes / Form Cues") },
                    placeholder = { Text("Keep elbows tucked, pause 1s at bottom...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("custom_ex_pick_media_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (mediaUri.isBlank()) "Attach Optional Photo / Video" else "Media Attached ✓ (Tap to Change)")
                }
            }
            item {
                FitLifePrimaryButton(
                    text = "Save Custom Exercise",
                    enabled = name.trim().length >= 2,
                    onClick = {
                        onSave(name, muscle, equipment, location, difficulty, isTimed, notes, template, mediaUri)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_custom_exercise_btn")
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
