package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import com.example.workout.animation.*
import com.example.workout.video.MiniVideoPlayerState
import com.example.workout.video.MiniYouTubePlayerDock
import com.example.workout.video.YouTubeSearchState
import com.example.workout.video.YouTubeWorkoutRepository
import com.example.workout.video.YouTubeWorkoutVideo
import kotlinx.coroutines.launch
import java.util.Locale

private data class WorkoutSetRowState(
    val setNumber: Int,
    val weightKg: String,
    val reps: String,
    val completed: Boolean
)

@Composable
fun WorkoutsHubScreen(viewModel: FitLifeViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val catalogRepo = remember(context) { com.example.workout.catalog.ScalableExerciseRepository.getInstance(context) }
    val videoScope = rememberCoroutineScope()

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var directPlayerExercise by remember { mutableStateOf<AnimatedExercise?>(null) }
    var directPlaylistTitle by remember { mutableStateOf<String?>(null) }
    var directPlaylist by remember { mutableStateOf<List<AnimatedExercise>?>(null) }
    var miniVideoState by remember { mutableStateOf(MiniVideoPlayerState()) }
    var lastVideoMuscleHint by remember { mutableStateOf("") }

    fun openRelatedYouTubeVideo(exerciseName: String, muscleHint: String, forceRefresh: Boolean = false) {
        lastVideoMuscleHint = muscleHint
        miniVideoState = MiniVideoPlayerState(
            isVisible = true,
            exerciseName = exerciseName,
            searchState = YouTubeSearchState.Loading,
            selectedVideo = null,
            isMinimized = false,
            isExpanded = false
        )
        videoScope.launch {
            val result = YouTubeWorkoutRepository.searchRelatedWorkoutVideos(
                exerciseName = exerciseName,
                muscleHint = muscleHint,
                forceRefresh = forceRefresh
            )
            miniVideoState = miniVideoState.copy(
                searchState = result,
                selectedVideo = (result as? YouTubeSearchState.Success)?.videos?.firstOrNull()
            )
        }
    }

    fun openSpecificVideoInMiniPlayer(
        exerciseName: String,
        selected: YouTubeWorkoutVideo,
        allVideos: List<YouTubeWorkoutVideo>
    ) {
        miniVideoState = MiniVideoPlayerState(
            isVisible = true,
            exerciseName = exerciseName,
            searchState = YouTubeSearchState.Success(allVideos),
            selectedVideo = selected,
            isMinimized = false,
            isExpanded = false
        )
    }

    BackHandler(enabled = miniVideoState.isVisible && !miniVideoState.isMinimized) {
        miniVideoState = miniVideoState.copy(isMinimized = true, isExpanded = false)
    }

    BackHandler(enabled = selectedSubTab != 0 && (!miniVideoState.isVisible || miniVideoState.isMinimized)) {
        selectedSubTab = 0
    }

    // Clean 3-tab top segment: Train, Exercises, Plans (keeps Builder, Programs & History tucked cleanly inside Plans)
    var plansSubSection by remember { mutableIntStateOf(0) } // 0 = Builder, 1 = Programs, 2 = History
    val responsive = LocalFitLifeResponsive.current

    val primaryTabs = listOf("Train", "Exercises", "Plans")

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek full-width 3-segment pill switcher — fits cleanly with zero horizontal overflow
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FitLifeTheme.colors.surfaceRaised,
                border = BorderStroke(0.75.dp, FitLifeTheme.colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.screenPadding, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    primaryTabs.forEachIndexed { idx, label ->
                        val selected = selectedSubTab == idx
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) FitLifeTheme.colors.accent else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedSubTab = idx }
                                .testTag("workout_top_tab_${label.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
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

            when (selectedSubTab) {
                0 -> ActiveWorkoutSubScreen(
                    viewModel = viewModel,
                    onOpenExerciseLibrary = { selectedSubTab = 1 },
                    onOpenBuilder = {
                        plansSubSection = 0
                        selectedSubTab = 2
                    },
                    onOpenPrograms = {
                        plansSubSection = 1
                        selectedSubTab = 2
                    },
                    onOpenWorkoutHistory = {
                        plansSubSection = 2
                        selectedSubTab = 2
                    }
                )
                1 -> UnifiedExercisesHubScreen(
                    viewModel = viewModel,
                    catalogRepo = catalogRepo,
                    onStartExercisePlayer = { animatedEx ->
                        directPlayerExercise = animatedEx
                    },
                    onAddCatalogExerciseToWorkout = { catalogEx ->
                        viewModel.startActiveWorkout(
                            title = "${catalogEx.category.replace("-", " ").replaceFirstChar { it.uppercase() }} Session",
                            category = catalogEx.category,
                            firstExercise = catalogEx.name
                        )
                        viewModel.showBanner("Added ${catalogEx.name} to active workout!")
                        selectedSubTab = 0
                    },
                    onAddAnimatedExerciseToWorkout = { animatedEx ->
                        viewModel.startActiveWorkout(
                            title = "${animatedEx.category.displayName} Session",
                            category = animatedEx.category.displayName,
                            firstExercise = animatedEx.name
                        )
                        viewModel.showBanner("Added ${animatedEx.name} to your active workout!")
                        selectedSubTab = 0
                    },
                    onWatchVideo = { exerciseName, muscleHint ->
                        openRelatedYouTubeVideo(exerciseName, muscleHint)
                    },
                    onPopOutMiniPlayer = { exerciseName, video, all ->
                        openSpecificVideoInMiniPlayer(exerciseName, video, all)
                    }
                )
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    // Calm inline text-pill selector inside Plans (Builder / Programs / History)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = responsive.screenPadding, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Builder", "Programs", "History").forEachIndexed { idx, title ->
                            val active = plansSubSection == idx
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) FitLifeTheme.colors.accentGlow else Color.Transparent,
                                border = BorderStroke(
                                    width = 0.75.dp,
                                    color = if (active) FitLifeTheme.colors.accent.copy(alpha = 0.55f) else FitLifeTheme.colors.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { plansSubSection = idx }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    when (plansSubSection) {
                        0 -> com.example.workout.catalog.WorkoutBuilderAndProgramsHub(
                            repository = catalogRepo,
                            onStartPlaylistInPlayer = { title, playlist ->
                                directPlaylistTitle = title
                                directPlaylist = playlist
                            },
                            onShowBanner = { msg -> viewModel.showBanner(msg) }
                        )
                        1 -> FitnessProgramsSubScreen(viewModel)
                        else -> WorkoutHistoryAndPrSubScreen(viewModel)
                    }
                }
            }
        }

        // Small Docked In-App YouTube Video Player
        MiniYouTubePlayerDock(
            state = miniVideoState,
            onSelectVideo = { video ->
                miniVideoState = miniVideoState.copy(selectedVideo = video, isMinimized = false)
            },
            onToggleMinimize = {
                miniVideoState = miniVideoState.copy(
                    isMinimized = !miniVideoState.isMinimized,
                    isExpanded = false
                )
            },
            onToggleExpanded = {
                miniVideoState = miniVideoState.copy(
                    isExpanded = !miniVideoState.isExpanded,
                    isMinimized = false
                )
            },
            onRetry = {
                openRelatedYouTubeVideo(
                    exerciseName = miniVideoState.exerciseName,
                    muscleHint = lastVideoMuscleHint,
                    forceRefresh = true
                )
            },
            onDismiss = {
                miniVideoState = MiniVideoPlayerState()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = LocalFitLifeResponsive.current.screenPadding, vertical = 8.dp)
                .widthIn(max = 540.dp)
        )
    }

    if (directPlaylist != null && directPlaylist!!.isNotEmpty()) {
        val list = directPlaylist!!
        val title = directPlaylistTitle ?: "Custom Guided Workout"
        WorkoutAnimationPlayerDialog(
            workoutTitle = title,
            playlist = list,
            voiceCoachingInitiallyEnabled = viewModel.prefs.voiceCoachingEnabled,
            reducedMotionInitiallyEnabled = viewModel.prefs.reducedMotionEnabled,
            onVoiceCoachingToggled = { enabled -> viewModel.prefs.voiceCoachingEnabled = enabled },
            onWorkoutFinished = { durationMin, kcal, setsDone, summary ->
                viewModel.startActiveWorkout(title, list.first().category.displayName, list.first().name)
                viewModel.finishAndSaveActiveWorkout("Guided Workout ($setsDone sets, ~$kcal kcal, ${durationMin}m) • $summary")
            },
            onDismiss = {
                directPlaylist = null
                directPlaylistTitle = null
            }
        )
    } else if (directPlayerExercise != null) {
        val chosen = directPlayerExercise!!
        val playlist = remember(chosen.id) {
            val related = ExerciseAnimationLibrary.allExercises
                .filter { it.category == chosen.category && it.id != chosen.id }
                .take(3)
            listOf(chosen) + related
        }
        WorkoutAnimationPlayerDialog(
            workoutTitle = "${chosen.name} Guided Session",
            playlist = playlist,
            voiceCoachingInitiallyEnabled = viewModel.prefs.voiceCoachingEnabled,
            reducedMotionInitiallyEnabled = viewModel.prefs.reducedMotionEnabled,
            onVoiceCoachingToggled = { enabled -> viewModel.prefs.voiceCoachingEnabled = enabled },
            onWorkoutFinished = { durationMin, kcal, setsDone, summary ->
                viewModel.startActiveWorkout("${chosen.name} Session", chosen.category.displayName, chosen.name)
                viewModel.finishAndSaveActiveWorkout("Guided Animation Workout ($setsDone sets, ~$kcal kcal, ${durationMin}m) • $summary")
            },
            onDismiss = { directPlayerExercise = null }
        )
    }
}

@Composable
private fun UnifiedExercisesHubScreen(
    viewModel: FitLifeViewModel,
    catalogRepo: com.example.workout.catalog.ScalableExerciseRepository,
    onStartExercisePlayer: (AnimatedExercise) -> Unit,
    onAddCatalogExerciseToWorkout: (com.example.workout.catalog.CatalogExercise) -> Unit,
    onAddAnimatedExerciseToWorkout: (AnimatedExercise) -> Unit,
    onWatchVideo: (String, String) -> Unit,
    onPopOutMiniPlayer: (String, YouTubeWorkoutVideo, List<YouTubeWorkoutVideo>) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    val responsive = LocalFitLifeResponsive.current

    BackHandler(enabled = mode != 0) { mode = 0 }

    Column(modifier = Modifier.fillMaxSize()) {
        if (mode != 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.screenPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { mode = 0 },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineButtonText("All Exercises")
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { SingleLineButtonText("Guides", style = MaterialTheme.typography.labelMedium) }
                )
                FilterChip(
                    selected = mode == 2,
                    onClick = { mode = 2 },
                    label = { SingleLineButtonText("Body Map", style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        when (mode) {
            0 -> com.example.workout.catalog.ScalableLibraryScreen(
                repository = catalogRepo,
                reducedMotion = viewModel.prefs.reducedMotionEnabled,
                onStartExercisePlayer = onStartExercisePlayer,
                onAddToActiveWorkout = onAddCatalogExerciseToWorkout,
                onWatchVideo = onWatchVideo,
                onPopOutMiniPlayer = onPopOutMiniPlayer,
                onOpenGuidesMode = { mode = 1 },
                onOpenBodyMapMode = { mode = 2 }
            )
            1 -> AnimatedExerciseLibraryScreen(
                reducedMotion = viewModel.prefs.reducedMotionEnabled,
                onAddToWorkout = onAddAnimatedExerciseToWorkout,
                onStartExercisePlayer = onStartExercisePlayer
            )
            else -> ExerciseLibrarySubScreen(viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActiveWorkoutSubScreen(
    viewModel: FitLifeViewModel,
    onOpenExerciseLibrary: () -> Unit = {},
    onOpenBuilder: () -> Unit = {},
    onOpenPrograms: () -> Unit = {},
    onOpenWorkoutHistory: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val catalogRepo = remember(context) { com.example.workout.catalog.ScalableExerciseRepository.getInstance(context) }
    val globalLocationMode by catalogRepo.globalLocationMode.collectAsStateWithLifecycle()
    val exerciseHistory by catalogRepo.exerciseHistory.collectAsStateWithLifecycle()
    val catalogIndex by catalogRepo.searchIndex.collectAsStateWithLifecycle()
    val sleepEntries by viewModel.sleepEntries.collectAsStateWithLifecycle()
    val personalizedPlan by viewModel.personalizedWeeklyPlan.collectAsStateWithLifecycle()

    val activeState by viewModel.activeWorkoutState.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val programs by viewModel.workoutPrograms.collectAsStateWithLifecycle()
    val workoutSessions by viewModel.workoutSessions.collectAsStateWithLifecycle()
    val aiGeneratedWorkout by viewModel.aiGeneratedWorkout.collectAsStateWithLifecycle()
    val seenCoachMarks by viewModel.seenCoachMarks.collectAsStateWithLifecycle()

    LaunchedEffect(catalogRepo) {
        catalogRepo.ensureIndexLoaded()
    }

    var restInput by remember { mutableStateOf("60") }
    var workoutNotes by remember { mutableStateOf("") }
    var showAiWorkoutBottomSheet by remember { mutableStateOf(false) }
    var showReadinessSheet by remember { mutableStateOf(false) }
    var showInlineSetTracker by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showFullScreenPlayer by remember { mutableStateOf(false) }
    var showPlateCalculator by remember { mutableStateOf(false) }
    var supersetPaired by remember { mutableStateOf(false) }
    var showWorkoutCompleteConfetti by remember { mutableStateOf(false) }
    var showCelebrationModal by remember { mutableStateOf(false) }
    var celebrationIsPr by remember { mutableStateOf(false) }
    var celebrationSummaryMetric by remember { mutableStateOf("") }
    var lastCompletedTitle by remember { mutableStateOf("") }

    val readinessReport = remember(workoutSessions, exerciseHistory, sleepEntries) {
        com.example.workout.catalog.WorkoutIntelligenceEngine.computeMuscleRecovery(
            sessions = workoutSessions,
            exerciseHistory = exerciseHistory,
            sleepEntries = sleepEntries
        )
    }

    val overloadAdvice = remember(activeState.currentExerciseName, exerciseHistory) {
        com.example.workout.catalog.WorkoutIntelligenceEngine.suggestProgressiveOverload(
            exerciseName = activeState.currentExerciseName,
            history = exerciseHistory,
            defaultWeightKg = 20f,
            defaultReps = 10
        )
    }

    val workoutCategories = remember {
        listOf("All", "Home", "Gym", "Strength", "Cardio", "Stretching")
    }

    data class FeaturedWorkoutCard(
        val title: String,
        val category: String,
        val durationMin: Int,
        val level: String,
        val calories: Int,
        val firstExercise: String,
        val imageRes: Int
    )

    val recommendedWorkouts = remember {
        listOf(
            FeaturedWorkoutCard(
                title = "Full Body Power & Strength",
                category = "Strength",
                durationMin = 35,
                level = "Intermediate",
                calories = 340,
                firstExercise = "Bodyweight Squats",
                imageRes = com.example.R.drawable.img_workout_hero_ntc_1796971837596
            ),
            FeaturedWorkoutCard(
                title = "Athletic HIIT Dumbbell Burn",
                category = "Cardio",
                durationMin = 25,
                level = "Advanced",
                calories = 310,
                firstExercise = "Dumbbell Reverse Lunges",
                imageRes = com.example.R.drawable.img_workout_hiit_card_1796971838687
            ),
            FeaturedWorkoutCard(
                title = "Core & Stretching Flow",
                category = "Stretching",
                durationMin = 20,
                level = "Beginner",
                calories = 165,
                firstExercise = "Forearm Plank Hold",
                imageRes = com.example.R.drawable.img_hero_workout_1796412853516
            ),
            FeaturedWorkoutCard(
                title = "Upper Body Strength",
                category = "Gym",
                durationMin = 45,
                level = "Intermediate",
                calories = 390,
                firstExercise = "Incline Push-Ups",
                imageRes = com.example.R.drawable.img_workout_hiit_card_1796971838687
            ),
            FeaturedWorkoutCard(
                title = "No-Equipment Home Workout",
                category = "Home",
                durationMin = 30,
                level = "All Levels",
                calories = 285,
                firstExercise = "Bodyweight Squats",
                imageRes = com.example.R.drawable.img_workout_hero_ntc_1796971837596
            )
        )
    }

    val filteredRecommended = remember(searchQuery, selectedCategory, globalLocationMode) {
        recommendedWorkouts.filter { item ->
            val matchSpace = when (globalLocationMode) {
                com.example.workout.catalog.HomeGymFilterMode.ALL -> true
                com.example.workout.catalog.HomeGymFilterMode.HOME ->
                    item.category.equals("Home", true) ||
                        item.category.equals("Stretching", true) ||
                        item.firstExercise.contains("Bodyweight", true) ||
                        item.firstExercise.contains("Plank", true)
                com.example.workout.catalog.HomeGymFilterMode.GYM ->
                    !item.category.equals("Home", true)
            }
            val matchCat = when (selectedCategory) {
                "All" -> true
                "Home" -> item.category.equals("Home", true) || item.category.equals("Stretching", true) || item.firstExercise.contains("Bodyweight", true)
                "Gym" -> item.category.equals("Gym", true) || item.category.equals("Strength", true)
                "Cardio" -> item.category.equals("Cardio", true) || item.title.contains("HIIT", true) || item.title.contains("Home", true)
                "Strength" -> item.category.equals("Strength", true) || item.category.equals("Gym", true)
                "Stretching" -> item.category.equals("Stretching", true)
                else -> item.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchQuery = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.level.contains(searchQuery, ignoreCase = true)
            matchSpace && matchCat && matchQuery
        }
    }

    // Interactive Set Tracker Table rows (Set, kg, Reps, Check)
    var setRows by remember(activeState.currentExerciseName) {
        mutableStateOf(
            listOf(
                WorkoutSetRowState(1, "20", "12", false),
                WorkoutSetRowState(2, "22.5", "10", false),
                WorkoutSetRowState(3, "25", "10", false),
                WorkoutSetRowState(4, "25", "8", false)
            )
        )
    }

    // Sound + Vibration trigger when rest timer finishes
    var previousResting by remember { mutableStateOf(false) }
    LaunchedEffect(activeState.isResting, activeState.restTimerRemainingSeconds) {
        if (previousResting && !activeState.isResting && activeState.isRunning) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 240)
            } catch (_: Exception) {
            }
        }
        previousResting = activeState.isResting
    }

    // AI Workout Generator Step-by-Step state
    var aiStep by remember { mutableIntStateOf(0) }
    var aiGoal by remember { mutableStateOf("Fat Loss") }
    var aiLevel by remember { mutableStateOf("Intermediate") }
    var aiDuration by remember { mutableIntStateOf(25) }
    var aiEquipment by remember { mutableStateOf("Bodyweight (No Equipment)") }

    val mins = activeState.elapsedSeconds / 60
    val secs = activeState.elapsedSeconds % 60
    val timerFormatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

    val todayScheduledDay = remember(personalizedPlan) {
        personalizedPlan?.let { plan ->
            val idx = com.example.workout.catalog.PersonalizedPlanEngine.todayMondayIndex()
            plan.days.getOrElse(idx) { plan.days.firstOrNull() }
        }
    }
    val todayFeaturedProgram = programs.firstOrNull { it.isActive } ?: programs.firstOrNull()
    val heroWorkoutTitle = when {
        activeState.isRunning -> activeState.workoutTitle
        todayScheduledDay != null -> todayScheduledDay.focusTitle
        else -> todayFeaturedProgram?.title ?: "Full Body Power & Strength"
    }
    val heroDurationText = when {
        activeState.isRunning -> "${(activeState.elapsedSeconds / 60).coerceAtLeast(1)} min"
        todayScheduledDay != null -> "${todayScheduledDay.durationMinutes} min"
        else -> "35 min"
    }
    val heroCaloriesText = when {
        activeState.isRunning -> "${(activeState.setsCompleted * 32).coerceAtLeast(45)} kcal"
        todayScheduledDay != null -> "~${todayScheduledDay.estimatedCalories} kcal"
        else -> "~340 kcal"
    }
    val heroSubtitle = when {
        todayScheduledDay != null -> "$heroDurationText • ${todayScheduledDay.exercises.size} exercises • $heroCaloriesText"
        else -> "$heroDurationText • ${todayFeaturedProgram?.difficulty ?: "Intermediate"} • $heroCaloriesText"
    }
    val heroImageRes = when (todayScheduledDay?.imageKey) {
        "hiit" -> com.example.R.drawable.img_workout_hiit_card_1796971838687
        "mobility" -> com.example.R.drawable.img_hero_workout_1796412853516
        else -> com.example.R.drawable.img_workout_hero_ntc_1796971837596
    }

    val isFilteringWorkouts = searchQuery.isNotBlank() ||
        selectedCategory != "All" ||
        globalLocationMode != com.example.workout.catalog.HomeGymFilterMode.ALL

    val responsiveWorkout = LocalFitLifeResponsive.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = responsiveWorkout.screenPadding,
            end = responsiveWorkout.screenPadding,
            top = 12.dp,
            bottom = responsiveWorkout.bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        if (showWorkoutCompleteConfetti) {
            item {
                ConfettiCelebrationBanner(
                    title = "Workout Complete!",
                    subtitle = "${lastCompletedTitle.ifBlank { "Training Session" }} saved to your history & XP added.",
                    onDismiss = { showWorkoutCompleteConfetti = false }
                )
            }
        }

        if ("workouts" !in seenCoachMarks) {
            item {
                FitLifeCoachMarkBanner(
                    title = "Focused training, zero clutter",
                    message = "Tap Start below for today's workout, or switch to Exercises and Plans at the top.",
                    onDismiss = { viewModel.markCoachMarkSeen("workouts") },
                    modifier = Modifier.testTag("workouts_coach_mark")
                )
            }
        }

        // 1. SINGLE EDITORIAL HERO CARD (Today's Workout or Live Session)
        item {
            if (!activeState.isRunning) {
                AthleticHeroImageCard(
                    imageRes = heroImageRes,
                    imageContentDescription = heroWorkoutTitle,
                    badgeText = if (todayScheduledDay?.isRestDay == true) "Today • Recovery" else "Today's Workout",
                    title = heroWorkoutTitle,
                    subtitle = heroSubtitle,
                    height = 248.dp,
                    onClick = {
                        val queue = todayScheduledDay?.exercises?.map { it.exerciseName }.orEmpty()
                        viewModel.startActiveWorkout(
                            title = heroWorkoutTitle,
                            category = todayScheduledDay?.categoryTag ?: "Strength",
                            firstExercise = queue.firstOrNull() ?: "Bodyweight Squats",
                            customQueue = queue.ifEmpty { null }
                        )
                        showFullScreenPlayer = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workout_today_hero_card")
                ) {
                    FitLifePrimaryButton(
                        text = "Start Workout",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            val queue = todayScheduledDay?.exercises?.map { it.exerciseName }.orEmpty()
                            viewModel.startActiveWorkout(
                                title = heroWorkoutTitle,
                                category = todayScheduledDay?.categoryTag ?: "Strength",
                                firstExercise = queue.firstOrNull() ?: "Bodyweight Squats",
                                customQueue = queue.ifEmpty { null }
                            )
                            showFullScreenPlayer = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workout_hero_start_btn")
                    )
                }
            } else {
                // Clean, calm Live Session Card with collapsible inline set tracker
                FitLifeCard(
                    raised = true,
                    borderColor = FitLifeTheme.colors.accent,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "ACTIVE SESSION",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FitLifeTheme.colors.accentForText,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = heroWorkoutTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeState.currentExerciseName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = timerFormatted,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = FitLifeTheme.colors.accentForText
                            )
                        }

                        FitLifePrimaryButton(
                            text = "Open Full-Screen Player",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { showFullScreenPlayer = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_fullscreen_player_btn")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FitLifeOutlinedButton(
                                text = if (activeState.isPaused) "Resume" else "Pause",
                                onClick = { viewModel.pauseOrResumeActiveWorkout() },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Finish",
                                icon = Icons.Rounded.Flag,
                                onClick = {
                                    lastCompletedTitle = activeState.workoutTitle
                                    val prevMax = workoutSessions.maxOfOrNull { it.maxWeightLiftedKg } ?: 0.0
                                    val isPr = activeState.currentWeightKg > prevMax && activeState.setsCompleted > 0
                                    val durMins = (activeState.elapsedSeconds / 60).coerceAtLeast(1)
                                    val estKcal = (durMins * 7.5).toInt() + (activeState.setsCompleted * 12)
                                    celebrationIsPr = isPr
                                    celebrationSummaryMetric = if (isPr) {
                                        "${activeState.currentWeightKg} kg PR"
                                    } else {
                                        "$estKcal kcal • ${durMins}m"
                                    }
                                    viewModel.finishAndSaveActiveWorkout(workoutNotes)
                                    workoutNotes = ""
                                    showWorkoutCompleteConfetti = true
                                    showCelebrationModal = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Progressive disclosure toggle for Set & Weight Logger
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showInlineSetTracker = !showInlineSetTracker }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showInlineSetTracker) "Hide Set & Rest Logger" else "Log Sets, Weight & Rest",
                                style = MaterialTheme.typography.labelLarge,
                                color = FitLifeTheme.colors.accentForText
                            )
                            Icon(
                                imageVector = if (showInlineSetTracker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = FitLifeTheme.colors.accentForText
                            )
                        }

                        AnimatedVisibility(visible = showInlineSetTracker) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (activeState.isResting) {
                                    Surface(
                                        color = FitLifeTheme.colors.accentGlow,
                                        border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Rest • ${activeState.restTimerRemainingSeconds}s",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FitLifeTheme.colors.accentForText
                                            )
                                            TextButton(
                                                onClick = { viewModel.skipActiveRestTimer() },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                SingleLineButtonText("Skip")
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AssistChip(
                                        onClick = {
                                            val wStr = if (overloadAdvice.suggestedWeightKg % 1f == 0f) {
                                                overloadAdvice.suggestedWeightKg.toInt().toString()
                                            } else {
                                                String.format(Locale.US, "%.1f", overloadAdvice.suggestedWeightKg)
                                            }
                                            setRows = setRows.map { r ->
                                                if (!r.completed) r.copy(weightKg = wStr, reps = overloadAdvice.suggestedReps.toString()) else r
                                            }
                                            viewModel.showBanner("Applied target to pending sets")
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { SingleLineButtonText("Target") }
                                    )
                                    AssistChip(
                                        onClick = { showPlateCalculator = true },
                                        leadingIcon = { Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { SingleLineButtonText("Plates") }
                                    )
                                    AssistChip(
                                        onClick = { viewModel.advanceToNextExerciseInWorkout() },
                                        label = { SingleLineButtonText("Next Move") },
                                        modifier = Modifier.testTag("next_exercise_btn")
                                    )
                                }

                                setRows.forEachIndexed { idx, row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (row.completed) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${row.setNumber}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (row.completed) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        OutlinedTextField(
                                            value = row.weightKg,
                                            onValueChange = { newW ->
                                                setRows = setRows.toMutableList().also { it[idx] = row.copy(weightKg = newW) }
                                            },
                                            label = { Text("kg") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = row.reps,
                                            onValueChange = { newR ->
                                                setRows = setRows.toMutableList().also { it[idx] = row.copy(reps = newR) }
                                            },
                                            label = { Text("reps") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val willComplete = !row.completed
                                                setRows = setRows.toMutableList().also { it[idx] = row.copy(completed = willComplete) }
                                                if (willComplete) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val repsVal = row.reps.toIntOrNull() ?: 10
                                                    val weightVal = row.weightKg.toDoubleOrNull() ?: 0.0
                                                    viewModel.logWorkoutSet(
                                                        reps = repsVal,
                                                        weightKg = weightVal,
                                                        restSeconds = if (supersetPaired) 15 else (restInput.toIntOrNull() ?: 60)
                                                    )
                                                    catalogRepo.logExerciseHistory(
                                                        exerciseId = activeState.currentExerciseName.lowercase().replace(" ", "_"),
                                                        exerciseName = activeState.currentExerciseName,
                                                        weightKg = weightVal.toFloat(),
                                                        reps = repsVal,
                                                        sets = 1
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (row.completed) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Complete set ${row.setNumber}",
                                                tint = if (row.completed) FitLifeTheme.colors.onAccent else FitLifeTheme.colors.accentForText
                                            )
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        val lastRow = setRows.lastOrNull()
                                        setRows = setRows + WorkoutSetRowState(
                                            setNumber = setRows.size + 1,
                                            weightKg = lastRow?.weightKg ?: "20",
                                            reps = lastRow?.reps ?: "10",
                                            completed = false
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    SingleLineButtonText("+ Add Set")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. CURATED SESSIONS (Calm Header + Single Category Row + Sleek Thumbnail List Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GUIDED SESSIONS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = FitLifeTheme.colors.accentForText
                        )
                        Text(
                            text = "Pick a workout",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("workout_toggle_search_btn")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search sessions",
                                tint = if (showSearchBar || searchQuery.isNotBlank()) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onOpenExerciseLibrary,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            SingleLineButtonText("See all", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search sessions...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
                            .fillMaxWidth()
                            .testTag("workout_search_input")
                    )
                }

                // Single clean horizontal row of category pills
                FadeEdgeLazyRow {
                    items(workoutCategories) { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedCategory = cat }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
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

                if (filteredRecommended.isEmpty()) {
                    FitLifeCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("No matching sessions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Try another category or clear search.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = "All"
                                    catalogRepo.setGlobalLocationMode(com.example.workout.catalog.HomeGymFilterMode.ALL)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                SingleLineButtonText("Reset")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredRecommended.forEach { card ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.6.dp, FitLifeTheme.colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        viewModel.startActiveWorkout(card.title, card.category, card.firstExercise)
                                        showFullScreenPlayer = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(FitLifeTheme.colors.surfaceRaised)
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(card.imageRes)
                                                .size(280, 280)
                                                .crossfade(false)
                                                .build(),
                                            contentDescription = card.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${card.durationMin} min • ${card.level} • ~${card.calories} kcal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = FitLifeTheme.colors.accentGlow,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Start ${card.title}",
                                                tint = FitLifeTheme.colors.accentForText,
                                                modifier = Modifier.size(22.dp)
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

        // 3. COMPACT SMART TOOLS (AI Workout Builder + Muscle Readiness)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "SMART TOOLS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = FitLifeTheme.colors.accentForText
                )

                // Slim AI Workout Builder Row
                FitLifeCard(
                    onClick = {
                        aiStep = 0
                        showAiWorkoutBottomSheet = true
                    },
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_ai_workout_sheet_btn")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FitLifeTheme.colors.accentGlow,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = FitLifeTheme.colors.accentForText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "AI Workout Builder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Custom routine tailored to your time & gear",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                aiGeneratedWorkout?.let { generated ->
                    FitLifeCard(selected = true, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = generated.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${generated.durationMinutes} min • ${generated.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FitLifeTheme.colors.accentForText
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            FitLifePrimaryButton(
                                text = "Start",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { viewModel.startAiGeneratedWorkout(generated) }
                            )
                        }
                    }
                }

                // Slim Muscle Readiness Summary Row -> taps open full MuscleRecoveryReadinessCard sheet
                val freshLabel = remember(readinessReport) {
                    readinessReport.freshestMuscles.take(2).joinToString(" & ") { it.muscleName }.ifBlank { "All muscles" }
                }
                FitLifeCard(
                    onClick = { showReadinessSheet = true },
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FitLifeTheme.colors.chartSecondary.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${readinessReport.overallReadinessPct}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FitLifeTheme.colors.chartSecondary
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Muscle Recovery & Readiness",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Freshest: $freshLabel • Tap to inspect",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. RECENT ACTIVITY (Clean, Flat, Never Double-Nested)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = FitLifeTheme.colors.accentForText
                    )
                    TextButton(
                        onClick = onOpenWorkoutHistory,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        SingleLineButtonText("History", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (workoutSessions.isEmpty()) {
                    FitLifeCard(
                        onClick = onOpenExerciseLibrary,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = FitLifeTheme.colors.accentForText,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No workouts logged yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Complete your first session or browse ${catalogIndex.size.coerceAtLeast(exercises.size)}+ exercises.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        workoutSessions.take(2).forEach { session ->
                            FitLifeCard(contentPadding = PaddingValues(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.durationMinutes} min • ${session.totalSetsCompleted} sets",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${session.caloriesBurned} kcal",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Muscle Recovery & Readiness Breakdown Bottom Sheet (Progressive Disclosure)
    if (showReadinessSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReadinessSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = responsiveWorkout.modalMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = responsiveWorkout.screenPadding, vertical = 12.dp)
            ) {
                com.example.workout.catalog.MuscleRecoveryReadinessCard(
                    report = readinessReport,
                    onBuildFreshWorkout = { freshCategories ->
                        showReadinessSheet = false
                        val plan = com.example.workout.catalog.SmartWorkoutGenerator.generateWorkout(
                            index = catalogIndex,
                            goal = "Strength",
                            location = catalogRepo.globalLocationMode.value.name.lowercase(),
                            selectedEquipment = emptySet(),
                            durationMinutes = viewModel.prefs.sessionLengthMinutes,
                            difficulty = "intermediate",
                            focusMuscles = freshCategories.toSet()
                        )
                        val queueNames = plan.exercises.map { it.exerciseName }
                        viewModel.startActiveWorkout(
                            title = "Fresh Muscle Focus (${readinessReport.freshestMuscles.take(2).joinToString(" & ") { it.muscleName }})",
                            category = "Strength",
                            firstExercise = queueNames.firstOrNull() ?: "Incline Push-Ups",
                            customQueue = queueNames
                        )
                        showFullScreenPlayer = true
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // FULL-SCREEN GUIDED WORKOUT PLAYER (60fps Animation Stage, Voice Coach, Haptics, Rest Preview, Wake Lock, Completion Screen)
    if (showFullScreenPlayer && activeState.isRunning) {
        val animatedPlaylist = remember(activeState.exerciseQueue, activeState.currentExerciseName, activeState.category) {
            val mapped = activeState.exerciseQueue
                .map { ExerciseAnimationLibrary.findBestMatch(it) }
                .distinctBy { it.id }
            if (mapped.size >= 3) {
                mapped
            } else {
                val lead = ExerciseAnimationLibrary.findBestMatch(activeState.currentExerciseName)
                val extras = ExerciseAnimationLibrary.allExercises
                    .filter {
                        it.id != lead.id && (
                            it.category == lead.category ||
                                activeState.category.contains(it.category.displayName, ignoreCase = true)
                            )
                    }
                    .take((4 - mapped.size).coerceAtLeast(0))
                (mapped.ifEmpty { listOf(lead) } + extras).distinctBy { it.id }
            }
        }
        WorkoutAnimationPlayerDialog(
            workoutTitle = activeState.workoutTitle.ifBlank { "FitLife Training" },
            playlist = animatedPlaylist,
            voiceCoachingInitiallyEnabled = viewModel.prefs.voiceCoachingEnabled,
            reducedMotionInitiallyEnabled = viewModel.prefs.reducedMotionEnabled,
            onVoiceCoachingToggled = { enabled -> viewModel.prefs.voiceCoachingEnabled = enabled },
            onWorkoutFinished = { durationMin, kcal, setsDone, summary ->
                lastCompletedTitle = activeState.workoutTitle
                val prevMax = workoutSessions.maxOfOrNull { it.maxWeightLiftedKg } ?: 0.0
                val isPr = activeState.currentWeightKg > prevMax && setsDone > 0
                celebrationIsPr = isPr
                celebrationSummaryMetric = "$kcal kcal • ${durationMin}m • $setsDone sets"
                showFullScreenPlayer = false
                viewModel.finishAndSaveActiveWorkout(
                    listOfNotNull(
                        workoutNotes.ifBlank { null },
                        "Guided Player: $setsDone sets, ~$kcal kcal, ${durationMin}m ($summary)"
                    ).joinToString(" • ")
                )
                workoutNotes = ""
                showWorkoutCompleteConfetti = true
                showCelebrationModal = true
            },
            onDismiss = { showFullScreenPlayer = false }
        )
    }

    if (showCelebrationModal) {
        FitLifeCelebrationModal(
            type = if (celebrationIsPr) CelebrationType.PERSONAL_RECORD else CelebrationType.WORKOUT_COMPLETE,
            title = if (celebrationIsPr) "New Personal Record!" else "Workout Complete!",
            subtitle = "${lastCompletedTitle.ifBlank { "Training Session" }} saved to your history & XP added.",
            highlightMetric = celebrationSummaryMetric.ifBlank { "Session Logged" },
            highlightLabel = if (celebrationIsPr) "PERSONAL RECORD" else "SESSION SUMMARY",
            onDismiss = { showCelebrationModal = false }
        )
    }

    // AI Workout Generator Step-by-Step Bottom Sheet (Goal → Level → Time → Equipment → Generate)
    if (showAiWorkoutBottomSheet) {
        val responsive = LocalFitLifeResponsive.current
        ModalBottomSheet(
            onDismissRequest = { showAiWorkoutBottomSheet = false },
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
                    .padding(horizontal = responsive.screenPadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Workout Builder • Step ${aiStep + 1} of 4",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${((aiStep + 1) * 25)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MintPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                LinearProgressIndicator(
                    progress = { (aiStep + 1) / 4f },
                    color = MintPrimary,
                    trackColor = MintPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )

                when (aiStep) {
                    0 -> {
                        Text("1. Choose Your Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        listOf("Fat Loss", "Muscle Gain", "Full Body Conditioning", "Yoga & Stretching").forEach { g ->
                            StepOptionRow(
                                label = g,
                                selected = aiGoal == g,
                                onClick = { aiGoal = g }
                            )
                        }
                    }
                    1 -> {
                        Text("2. Select Experience Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            StepOptionRow(
                                label = lvl,
                                selected = aiLevel == lvl,
                                onClick = { aiLevel = lvl }
                            )
                        }
                    }
                    2 -> {
                        Text("3. Session Duration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        listOf(15, 25, 40, 60).forEach { minsVal ->
                            StepOptionRow(
                                label = "$minsVal minutes",
                                selected = aiDuration == minsVal,
                                onClick = { aiDuration = minsVal }
                            )
                        }
                    }
                    else -> {
                        Text("4. Available Equipment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        listOf(
                            "Bodyweight (No Equipment)",
                            "Dumbbells & Bands",
                            "Full Gym (Barbell & Machines)"
                        ).forEach { eq ->
                            StepOptionRow(
                                label = eq,
                                selected = aiEquipment == eq,
                                onClick = { aiEquipment = eq }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (aiStep > 0) {
                        FitLifeOutlinedButton(
                            text = "Back",
                            onClick = { aiStep -= 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FitLifePrimaryButton(
                        text = if (aiStep < 3) "Next Step" else "Generate Workout",
                        icon = if (aiStep < 3) Icons.Rounded.ArrowForward else Icons.Rounded.AutoAwesome,
                        onClick = {
                            if (aiStep < 3) {
                                aiStep += 1
                            } else {
                                showAiWorkoutBottomSheet = false
                                viewModel.generateWorkoutWithAi(
                                    goal = aiGoal,
                                    level = aiLevel,
                                    durationMinutes = aiDuration,
                                    equipment = aiEquipment
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showPlateCalculator) {
        val currentTargetKg = setRows.firstOrNull { !it.completed }?.weightKg?.toFloatOrNull()
            ?: overloadAdvice.suggestedWeightKg.coerceAtLeast(20f)
        com.example.workout.catalog.BarbellPlateCalculatorSheet(
            initialWeightKg = currentTargetKg,
            onDismiss = { showPlateCalculator = false },
            onApplyWeightKg = { pickedKg ->
                val formatted = if (pickedKg % 1f == 0f) pickedKg.toInt().toString() else String.format(Locale.US, "%.1f", pickedKg)
                setRows = setRows.map { r -> if (!r.completed) r.copy(weightKg = formatted) else r }
                viewModel.showBanner("Set target weight to $formatted kg")
            }
        )
    }
}

@Composable
private fun HeroMetricPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = FitTextPrimaryDark
        )
    }
}

@Composable
private fun StepOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MintPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (selected) MintPrimary else Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintPrimary)
            }
        }
    }
}

@Composable
private fun AnimatedExerciseFormCanvas(
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "exerciseDemo")
    val armLift by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = if (isAnimating) 0.24f else 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "armLift"
    )
    Canvas(modifier = modifier.padding(10.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = MintPrimary,
            radius = h * 0.12f,
            center = Offset(w * 0.5f, h * 0.2f)
        )
        drawLine(
            color = MintPrimary,
            start = Offset(w * 0.5f, h * 0.32f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = 6f
        )
        drawLine(
            color = ProteinColor,
            start = Offset(w * 0.18f, h * armLift),
            end = Offset(w * 0.82f, h * armLift),
            strokeWidth = 7f
        )
        val legPath = Path().apply {
            moveTo(w * 0.3f, h * 0.9f)
            lineTo(w * 0.5f, h * 0.65f)
            lineTo(w * 0.7f, h * 0.9f)
        }
        drawPath(path = legPath, color = MintPrimary, style = Stroke(width = 6f))
    }
}

@Composable
private fun ExerciseLibrarySubScreen(viewModel: FitLifeViewModel) {
    val exercises by viewModel.exercises.collectAsState()
    var selectedType by remember { mutableStateOf("All") }
    var selectedMuscleGroup by remember { mutableStateOf("All Muscles") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedExerciseDetail by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showCreateExerciseDialog by remember { mutableStateOf(false) }

    val types = listOf("All", "Home", "Gym", "Body-part", "Cardio", "Flexibility & Wellness")
    val bodyMapMuscles = listOf(
        "All Muscles", "Chest", "Back", "Shoulders", "Arms", "Core", "Legs", "Full Body"
    )

    val filtered = remember(exercises, selectedType, selectedMuscleGroup, searchQuery) {
        exercises.filter { ex ->
            val typeMatch = selectedType == "All" || ex.workoutType.equals(selectedType, ignoreCase = true)
            val muscleMatch = selectedMuscleGroup == "All Muscles" ||
                ex.targetMuscle.contains(selectedMuscleGroup, ignoreCase = true) ||
                (selectedMuscleGroup == "Arms" && (ex.targetMuscle.contains("Biceps", true) || ex.targetMuscle.contains("Triceps", true))) ||
                (selectedMuscleGroup == "Legs" && (ex.targetMuscle.contains("Quad", true) || ex.targetMuscle.contains("Glute", true) || ex.targetMuscle.contains("Hamstring", true))) ||
                (selectedMuscleGroup == "Core" && (ex.targetMuscle.contains("Abs", true) || ex.targetMuscle.contains("Core", true)))
            val queryMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.targetMuscle.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true)
            typeMatch && muscleMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Interactive Body-Map Picker Card
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Interactive Body-Map Picker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap a muscle zone on the body map or chips below to filter ${exercises.size} exercises.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCreateExerciseDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = FitLifeTheme.colors.accentGlow,
                            contentColor = FitLifeTheme.colors.accentForText
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BodyMapSilhouetteCanvas(
                        selectedMuscle = selectedMuscleGroup,
                        modifier = Modifier
                            .size(125.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        bodyMapMuscles.chunked(2).forEach { rowMuscles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowMuscles.forEach { muscle ->
                                    val selected = selectedMuscleGroup == muscle
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MintPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedMuscleGroup = muscle }
                                    ) {
                                        Text(
                                            text = muscle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (selected) DeepObsidian else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by exercise, muscle group, or equipment") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                FadeEdgeLazyRow {
                    items(types) { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { SingleLineButtonText(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = MintPrimary
                            )
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { ex ->
            FitLifeCard(
                onClick = { selectedExerciseDetail = ex }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExerciseFormDiagramCanvas(
                        targetMuscle = ex.targetMuscle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MintPrimary.copy(alpha = 0.14f))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${ex.workoutType} (${ex.subCategory}) • ${ex.difficulty}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintPrimary
                        )
                        Text(
                            "Muscle: ${ex.targetMuscle} • Equipment: ${ex.equipment}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${ex.defaultSets} sets × ${ex.defaultReps} reps • Rest: ${ex.restSeconds}s",
                            style = MaterialTheme.typography.labelMedium
                        )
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
                        Icon(
                            Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Start exercise",
                            tint = MintPrimary,
                            modifier = Modifier.size(34.dp)
                        )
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
                            .background(MintPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        ExerciseFormDiagramCanvas(
                            targetMuscle = ex.targetMuscle,
                            modifier = Modifier.size(110.dp)
                        )
                    }
                    Text("Category: ${ex.workoutType} • ${ex.subCategory}", fontWeight = FontWeight.SemiBold, color = MintPrimary)
                    Text("Target Muscle: ${ex.targetMuscle} | Equipment: ${ex.equipment} | Difficulty: ${ex.difficulty}")
                    Text("Prescription: ${ex.defaultSets} sets × ${ex.defaultReps} reps (${ex.defaultDurationSeconds}s) | Rest: ${ex.restSeconds}s")
                    HorizontalDivider()
                    Text("Form Instructions:", fontWeight = FontWeight.Bold)
                    Text(ex.instructions, style = MaterialTheme.typography.bodySmall)
                    Text("Common Mistakes & Safety Guidance:", fontWeight = FontWeight.Bold, color = MintPrimary)
                    Text(ex.safetyGuidance, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startActiveWorkout(
                            title = "${ex.name} Focused Workout",
                            category = ex.workoutType,
                            firstExercise = ex.name
                        )
                        selectedExerciseDetail = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Train Now", fontWeight = FontWeight.Bold)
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
                Button(
                    onClick = {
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Save Exercise", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExerciseDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BodyMapSilhouetteCanvas(
    selectedMuscle: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(12.dp)) {
        val w = size.width
        val h = size.height
        val baseColor = Color.Gray.copy(alpha = 0.45f)
        val highlight = MintPrimary

        // Head
        drawCircle(
            color = if (selectedMuscle == "All Muscles" || selectedMuscle == "Full Body") highlight else baseColor,
            radius = h * 0.09f,
            center = Offset(w * 0.5f, h * 0.12f)
        )
        // Shoulders
        drawRoundRect(
            color = if (selectedMuscle in listOf("Shoulders", "All Muscles", "Full Body")) highlight else baseColor,
            topLeft = Offset(w * 0.24f, h * 0.23f),
            size = Size(w * 0.52f, h * 0.08f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Chest / Back Torso
        drawRoundRect(
            color = if (selectedMuscle in listOf("Chest", "Back", "All Muscles", "Full Body")) highlight else baseColor,
            topLeft = Offset(w * 0.32f, h * 0.31f),
            size = Size(w * 0.36f, h * 0.16f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Core / Abs
        drawRoundRect(
            color = if (selectedMuscle in listOf("Core", "All Muscles", "Full Body")) highlight else baseColor,
            topLeft = Offset(w * 0.35f, h * 0.48f),
            size = Size(w * 0.30f, h * 0.14f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Arms (Left & Right)
        val armColor = if (selectedMuscle in listOf("Arms", "All Muscles", "Full Body")) highlight else baseColor
        drawRoundRect(
            color = armColor,
            topLeft = Offset(w * 0.16f, h * 0.31f),
            size = Size(w * 0.12f, h * 0.28f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = armColor,
            topLeft = Offset(w * 0.72f, h * 0.31f),
            size = Size(w * 0.12f, h * 0.28f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Legs (Left & Right)
        val legColor = if (selectedMuscle in listOf("Legs", "All Muscles", "Full Body")) highlight else baseColor
        drawRoundRect(
            color = legColor,
            topLeft = Offset(w * 0.33f, h * 0.64f),
            size = Size(w * 0.14f, h * 0.30f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = legColor,
            topLeft = Offset(w * 0.53f, h * 0.64f),
            size = Size(w * 0.14f, h * 0.30f),
            cornerRadius = CornerRadius(10f, 10f)
        )
    }
}

@Composable
private fun ExerciseFormDiagramCanvas(targetMuscle: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.padding(10.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = MintPrimary,
            radius = h * 0.12f,
            center = Offset(w * 0.5f, h * 0.2f)
        )
        drawLine(
            color = MintPrimary,
            start = Offset(w * 0.5f, h * 0.32f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = 6f
        )
        drawLine(
            color = ProteinColor,
            start = Offset(w * 0.2f, h * 0.35f),
            end = Offset(w * 0.8f, h * 0.35f),
            strokeWidth = 7f
        )
        val legPath = Path().apply {
            moveTo(w * 0.3f, h * 0.9f)
            lineTo(w * 0.5f, h * 0.65f)
            lineTo(w * 0.7f, h * 0.9f)
        }
        drawPath(path = legPath, color = MintPrimary, style = Stroke(width = 6f))
    }
}

@Composable
private fun FitnessProgramsSubScreen(viewModel: FitLifeViewModel) {
    val programs by viewModel.workoutPrograms.collectAsState()
    var showCreateProgramDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fitness Programs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "7–90 day schedules & daily progression.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showCreateProgramDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = FitLifeTheme.colors.accentGlow,
                        contentColor = FitLifeTheme.colors.accentForText
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        items(programs, key = { it.id }) { program ->
            val progress = (program.completedDaysCount.toFloat() / program.durationDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(program.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${program.durationDays} Days • ${program.difficulty} • ${program.location} • ${program.goal}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintPrimary
                    )
                }
                Text(
                    program.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = MintPrimary,
                    trackColor = MintPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Progress: ${program.completedDaysCount} / ${program.durationDays} days",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintPrimary
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MintPrimary
                    )
                }
                Text("Schedule: ${program.weeklyScheduleSummary}", style = MaterialTheme.typography.bodySmall)
                Text("Key Exercises: ${program.exerciseListSummary}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                FitLifePrimaryButton(
                    text = "Log Day +1",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = { viewModel.advanceProgramDay(program) },
                    modifier = Modifier.fillMaxWidth()
                )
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
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Duration (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Weekly Schedule") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = DeepObsidian)
                ) {
                    Text("Create Program", fontWeight = FontWeight.Bold)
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Workouts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("${sessions.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MintPrimary, maxLines = 1)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("${totalMinutes}m", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Burned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("$totalCalories", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("PRs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("${prSessions.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = CarbsColor, maxLines = 1)
                    }
                }
            }
        }

        item {
            val volumeBars = if (sessions.isEmpty()) {
                listOf(180f, 240f, 310f, 260f, 340f)
            } else {
                sessions.take(7).reversed().map { s ->
                    val vol = (s.totalSetsCompleted * s.totalRepsCompleted * s.maxWeightLiftedKg.coerceAtLeast(1.0)).toFloat()
                    maxOf(vol, s.caloriesBurned.toFloat())
                }
            }
            FitLifeCard {
                Text("Workout Volume & Calorie Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (sessions.isEmpty()) "Sample progression bars (log a workout to plot your real session volume)"
                    else "Showing volume load (Sets × Reps × Weight) across your recent ${volumeBars.size} sessions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                var animateBars by remember(volumeBars) { mutableStateOf(false) }
                LaunchedEffect(volumeBars) { animateBars = true }
                val barScale by animateFloatAsState(
                    targetValue = if (animateBars) 1f else 0.05f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                    label = "volume_bars_fill"
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .padding(top = 6.dp)
                ) {
                    val maxV = (volumeBars.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    val barW = (size.width / (volumeBars.size * 2f)).coerceAtLeast(14f)
                    volumeBars.forEachIndexed { idx, v ->
                        val barH = ((v / maxV) * (size.height * 0.85f)) * barScale
                        val x = idx * (size.width / volumeBars.size) + barW * 0.4f
                        drawRoundRect(
                            color = MintPrimary,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                FitLifeEmptyStateCard(
                    illustrationType = FitLifeEmptyIllustration.HISTORY,
                    title = "No Workouts Logged Yet",
                    subtitle = "Start a guided Home or Gym session in the Workout tab and tap Finish Workout to build your PR timeline."
                )
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                FitLifeCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(session.title, fontWeight = FontWeight.Bold)
                        if (session.isPersonalRecord) {
                            Text("🏆 Personal Record", color = MintPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "${session.category} • ${session.durationMinutes} min • ${session.caloriesBurned} kcal • ${session.totalSetsCompleted} sets / ${session.totalRepsCompleted} reps • Max Load: ${session.maxWeightLiftedKg} kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (session.notes.isNotBlank()) {
                        Text("Notes: ${session.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
