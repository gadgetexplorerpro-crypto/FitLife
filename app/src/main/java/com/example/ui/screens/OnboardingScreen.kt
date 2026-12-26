package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FitLifePrefs
import com.example.data.local.UserProfileEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import com.example.workout.catalog.PersonalizedPlanEngine
import com.example.workout.catalog.PersonalizedWeeklyPlan
import com.example.workout.catalog.PlannedDayWorkout
import com.example.workout.catalog.ScalableExerciseRepository
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Phase 2: 6-Step Personalization & Plan Generation Onboarding.
 * Steps 1..6 collect Goal, Gender & Age, Height & Weight, Experience, Equipment & Location,
 * and Days/Week & Session Length. Step 7 animates plan generation; Step 8 presents the
 * personalized calorie, macro, water, and 7-day exercise-library schedule.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    initialProfile: UserProfileEntity,
    onFinishOnboarding: (UserProfileEntity) -> Unit,
    viewModel: FitLifeViewModel? = null,
    onAlreadyHaveAccount: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val prefs = remember(context) { viewModel?.prefs ?: FitLifePrefs(context) }
    val catalogRepo = remember(context) { ScalableExerciseRepository.getInstance(context) }
    val searchIndex by catalogRepo.searchIndex.collectAsStateWithLifecycle()

    LaunchedEffect(catalogRepo) {
        catalogRepo.ensureIndexLoaded()
    }

    val totalCoreSteps = 5
    // Step 0 = 3-screen Welcome Intro; Steps 1..4 = quick setup; 7 = "Building your plan"; 8 = Plan Summary; 9..11 = Optional Habits & My Why
    var step by remember {
        mutableIntStateOf(
            if (prefs.onboardingSavedStep > 1) prefs.onboardingSavedStep.coerceIn(1, 4) else 0
        )
    }
    var welcomePage by remember { mutableIntStateOf(0) }

    val fbUser = try {
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }
    var name by remember {
        mutableStateOf(
            initialProfile.name.takeIf { it.isNotBlank() && !it.equals("Alex", ignoreCase = true) }
                ?: prefs.draftName.takeIf { it.isNotBlank() && !it.equals("Alex", ignoreCase = true) }
                ?: com.example.data.repository.resolveAccountDisplayName(fbUser?.displayName, fbUser?.email)
                ?: ""
        )
    }
    var mainGoal by remember {
        mutableStateOf(
            PersonalizedPlanEngine.normalizeGoal(prefs.draftGoal.ifBlank { initialProfile.mainGoal })
        )
    }
    var sex by remember { mutableStateOf(prefs.draftGender.ifBlank { initialProfile.sex }.ifBlank { "Male" }) }
    var age by remember { mutableIntStateOf(prefs.draftAge.coerceIn(13, 90)) }
    var useMetric by remember { mutableStateOf(prefs.draftUseMetric) }
    var heightCm by remember { mutableDoubleStateOf(prefs.draftHeightCm.coerceIn(120.0, 225.0)) }
    var currentWeightKg by remember { mutableDoubleStateOf(prefs.draftCurrentWeightKg.coerceIn(35.0, 220.0)) }
    var targetWeightKg by remember { mutableDoubleStateOf(prefs.draftTargetWeightKg.coerceIn(35.0, 220.0)) }
    var fitnessExperience by remember { mutableStateOf(prefs.draftExperience.ifBlank { "Intermediate" }) }
    var activityLevel by remember { mutableStateOf(prefs.draftActivityLevel.ifBlank { "Active" }) }
    var workoutLocation by remember { mutableStateOf(prefs.draftWorkoutLocation.ifBlank { "Both" }) }
    var selectedEquipment by remember {
        mutableStateOf(
            prefs.draftEquipment.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                .ifEmpty { setOf("Dumbbells", "Bands") }
        )
    }
    var workoutDaysPerWeek by remember { mutableIntStateOf(prefs.workoutDaysPerWeek.coerceIn(2, 7)) }
    var sessionLengthMinutes by remember { mutableIntStateOf(prefs.sessionLengthMinutes.coerceIn(15, 60)) }

    var generatedPlan by remember { mutableStateOf<PersonalizedWeeklyPlan?>(null) }
    var buildingStepCount by remember { mutableIntStateOf(0) }
    var selectedScheduleDayIdx by remember { mutableIntStateOf(0) }
    var activeLegalPage by remember { mutableStateOf(LegalDocumentPage.NONE) }

    // Steps 9..11: Habits to Quit, Good Habits to Build, and "My Why"
    var selectedQuitPresetKeys by remember { mutableStateOf(setOf<String>()) }
    var customQuitHabitInput by remember { mutableStateOf("") }
    var selectedGrowPresetKeys by remember { mutableStateOf(setOf("water", "sleep")) }
    var customGrowHabitInput by remember { mutableStateOf("") }
    var myWhyInput by remember { mutableStateOf("") }

    fun buildCurrentDraftProfile(): UserProfileEntity {
        val base = initialProfile.copy(
            name = name.trim().ifBlank {
                com.example.data.repository.resolveAccountDisplayName(fbUser?.displayName, fbUser?.email) ?: ""
            },
            age = age.coerceIn(13, 90),
            sex = sex,
            heightCm = heightCm,
            currentWeightKg = currentWeightKg,
            startingWeightKg = currentWeightKg,
            targetWeightKg = targetWeightKg,
            mainGoal = mainGoal,
            activityLevel = activityLevel,
            fitnessExperience = fitnessExperience,
            workoutLocation = workoutLocation,
            equipmentList = selectedEquipment.joinToString(", ").ifBlank { "None" },
            useMetricUnits = useMetric,
            preferredLanguage = "English",
            country = initialProfile.country.ifBlank { "Global" }
        )
        return viewModel?.computePersonalizedTargets(base) ?: base
    }

    fun persistDraftAndGo(nextStep: Int) {
        val clamped = nextStep.coerceIn(1, 11)
        step = clamped
        val draft = buildCurrentDraftProfile()
        prefs.sessionLengthMinutes = sessionLengthMinutes
        prefs.saveOnboardingDraftBatch(
            stepNumber = clamped.coerceIn(1, 4),
            profile = draft,
            workoutDays = workoutDaysPerWeek.coerceIn(2, 6),
            habits = prefs.selectedOnboardingHabits,
            ramadan = prefs.ramadanModeEnabled,
            healthConnect = prefs.healthConnectConnected
        )
        prefs.workoutDaysPerWeek = workoutDaysPerWeek.coerceIn(2, 7)
        viewModel?.setWorkoutDaysPerWeek(workoutDaysPerWeek)
        viewModel?.setSessionLengthMinutes(sessionLengthMinutes)
    }

    fun finishFullOnboarding(launchFirstWorkout: Boolean = true) {
        val finalized = buildCurrentDraftProfile()
        val chosenQuits = com.example.habits.QUIT_HABIT_PRESETS.filter { it.key in selectedQuitPresetKeys }
        val customQuits = customQuitHabitInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val chosenGrows = com.example.habits.GROW_HABIT_PRESETS.filter { it.key in selectedGrowPresetKeys }
        val customGrows = customGrowHabitInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModel?.applyOnboardingHabitChoices(
            quitSelections = chosenQuits,
            customQuitNames = customQuits,
            growSelections = chosenGrows,
            customGrowNames = customGrows,
            myWhy = myWhyInput
        )
        if (viewModel != null) {
            viewModel.completeOnboardingAndSaveProfile(
                updated = finalized,
                daysPerWeek = workoutDaysPerWeek,
                sessionMinutes = sessionLengthMinutes,
                preBuiltPlan = generatedPlan,
                triggerFirstWorkout = launchFirstWorkout
            )
        }
        onFinishOnboarding(finalized)
    }

    if (activeLegalPage != LegalDocumentPage.NONE && viewModel != null) {
        BackHandler { activeLegalPage = LegalDocumentPage.NONE }
        LegalAndDeletionDocumentScreen(
            page = activeLegalPage,
            profile = initialProfile,
            viewModel = viewModel,
            showDeletionTabs = false,
            onNavigatePage = { activeLegalPage = it },
            onBack = { activeLegalPage = LegalDocumentPage.NONE }
        )
        return
    }

    if (step == 0 && welcomePage > 0) {
        BackHandler { welcomePage = (welcomePage - 1).coerceAtLeast(0) }
    } else if (step > 0) {
        BackHandler {
            if (step == 1) {
                step = 0
                welcomePage = 2
            } else {
                val prev = if (step == 8) 4 else step - 1
                persistDraftAndGo(prev)
            }
        }
    }

    val responsive = LocalFitLifeResponsive.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (step == 0 || step in 1..4 || step in 8..11) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = responsive.screenPadding, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 1 || (step == 0 && welcomePage > 0) || step == 1) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when {
                                        step == 0 && welcomePage > 0 -> welcomePage -= 1
                                        step == 1 -> {
                                            step = 0
                                            welcomePage = 2
                                        }
                                        else -> {
                                            val prev = if (step == 8) 4 else step - 1
                                            persistDraftAndGo(prev)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FitSurfaceLight,
                                border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                                modifier = Modifier.size(36.dp)
                            ) {
                                coil.compose.AsyncImage(
                                    model = com.example.R.drawable.img_fitlife_brand_logo,
                                    contentDescription = "FitLife",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                )
                            }
                        }

                        if (step == 0) {
                            Text(
                                text = "Welcome to FitLife",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = FitLifeTheme.colors.accentGlow,
                                border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = when (step) {
                                        in 1..4 -> "Step $step of $totalCoreSteps"
                                        8 -> "Your Plan"
                                        9 -> "Habits • 1 of 3"
                                        10 -> "Habits • 2 of 3"
                                        else -> "Habits • 3 of 3"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FitLifeTheme.colors.accentForText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (step == 0 && onAlreadyHaveAccount != null) {
                            TextButton(
                                onClick = onAlreadyHaveAccount,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                SingleLineButtonText(
                                    text = "Sign In",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else if (step == 0) {
                            TextButton(
                                onClick = { persistDraftAndGo(1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                SingleLineButtonText(
                                    text = "Skip",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else if (onAlreadyHaveAccount != null && step == 1) {
                            TextButton(
                                onClick = onAlreadyHaveAccount,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                SingleLineButtonText(
                                    text = "Sign In",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Spacer(Modifier.width(48.dp))
                        }
                    }

                    if (step in 1..4 || step == 8) {
                        val currentProgressStep = if (step == 8) totalCoreSteps else step
                        val animatedProgress by animateFloatAsState(
                            targetValue = currentProgressStep.toFloat() / totalCoreSteps.toFloat(),
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                            label = "onboarding_5_step_progress"
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = FitLifeTheme.colors.accent,
                            trackColor = FitLifeTheme.colors.surfaceRaised,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (step == 0 || step in 1..4 || step in 8..11) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = responsive.screenPadding, vertical = 12.dp)
                    ) {
                        when (step) {
                            0 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (welcomePage < 2) {
                                        TextButton(
                                            onClick = { persistDraftAndGo(1) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            SingleLineButtonText("Skip intro")
                                        }
                                    }
                                    FitLifePrimaryButton(
                                        text = if (welcomePage < 2) "Next" else "Get Started",
                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (welcomePage < 2) {
                                                welcomePage += 1
                                            } else {
                                                persistDraftAndGo(1)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_next_button")
                                    )
                                }
                            }
                            in 1..3 -> {
                                FitLifePrimaryButton(
                                    text = "Continue",
                                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        persistDraftAndGo(step + 1)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_button")
                                )
                            }
                            4 -> {
                                FitLifePrimaryButton(
                                    text = "Build My Plan",
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        persistDraftAndGo(7)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_button")
                                )
                            }
                            8 -> {
                                FitLifePrimaryButton(
                                    text = "Start First Workout",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        finishFullOnboarding(launchFirstWorkout = true)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_button")
                                )
                            }
                            9, 10 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FitLifeOutlinedButton(
                                        text = "Skip",
                                        onClick = { persistDraftAndGo(step + 1) },
                                        modifier = Modifier.weight(0.45f)
                                    )
                                    FitLifePrimaryButton(
                                        text = "Continue",
                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            persistDraftAndGo(step + 1)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_next_button")
                                    )
                                }
                            }
                            11 -> {
                                FitLifePrimaryButton(
                                    text = "Start First Workout",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        finishFullOnboarding(launchFirstWorkout = true)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { width -> width / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally { width -> -width / 3 } + fadeOut(tween(170)))
                } else {
                    (slideInHorizontally { width -> -width / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally { width -> width / 3 } + fadeOut(tween(170)))
                }
            },
            label = "phase2_onboarding_step",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentStep) {
                    // STEP 0: 3-SCREEN WELCOME INTRO FOR FIRST-TIME USERS
                    0 -> {
                        val slides = listOf(
                            Triple(
                                "Train anywhere, your way",
                                "Follow simple guided workouts built for your home, gym, and weekly schedule.",
                                Icons.Rounded.FitnessCenter
                            ),
                            Triple(
                                "Eat well without guesswork",
                                "Get clear daily calorie and meal targets matched to your body and goal.",
                                Icons.Rounded.Restaurant
                            ),
                            Triple(
                                "Stay consistent every day",
                                "Track workouts, steps, water, and healthy habits in one calm daily view.",
                                Icons.Rounded.AutoGraph
                            )
                        )
                        val slide = slides[welcomePage.coerceIn(0, 2)]

                        Spacer(Modifier.height(12.dp))
                        FitLifeCard(
                            raised = true,
                            contentPadding = PaddingValues(28.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(FitLifeTheme.colors.accentGlow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = slide.third,
                                        contentDescription = null,
                                        tint = FitLifeTheme.colors.accentForText,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Text(
                                    text = slide.first,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = slide.second,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { idx ->
                                val isCurr = welcomePage == idx
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .height(8.dp)
                                        .width(if (isCurr) 28.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurr) FitLifeTheme.colors.accent
                                            else FitLifeTheme.colors.surfaceRaised
                                        )
                                        .clickable { welcomePage = idx }
                                )
                            }
                        }

                        if (viewModel != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { activeLegalPage = LegalDocumentPage.PRIVACY_POLICY },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Privacy Policy", color = FitLifeTheme.colors.accentForText)
                                }
                                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(
                                    onClick = { activeLegalPage = LegalDocumentPage.TERMS_OF_SERVICE },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Terms", color = FitLifeTheme.colors.accentForText)
                                }
                            }
                        }
                    }

                    // STEP 1: MAIN GOAL
                    1 -> {
                        Text(
                            "What is your main goal?",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "We use this to build your workouts and daily calorie target.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val goalOptions = listOf(
                            Triple(
                                "Lose Weight",
                                "Burn fat steadily with balanced meals and guided workouts",
                                Icons.Rounded.LocalFireDepartment
                            ) to "Lose Fat",
                            Triple(
                                "Build Muscle",
                                "Get stronger and build lean muscle step by step",
                                Icons.Rounded.FitnessCenter
                            ) to "Build Muscle",
                            Triple(
                                "Stay Fit",
                                "Boost daily energy, strength, and overall health",
                                Icons.Rounded.DirectionsRun
                            ) to "Get Fit",
                            Triple(
                                "Flexibility",
                                "Move better, improve posture, and reduce stiffness",
                                Icons.Rounded.SelfImprovement
                            ) to "Flexibility"
                        )

                        goalOptions.forEach { (displayTriple, internalGoal) ->
                            val (title, subtitle, icon) = displayTriple
                            val isSelected = mainGoal.equals(internalGoal, ignoreCase = true)
                            OnboardingOptionCard(
                                title = title,
                                subtitle = subtitle,
                                icon = icon,
                                selected = isSelected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mainGoal = internalGoal
                                }
                            )
                        }
                    }

                    // STEP 2: FITNESS LEVEL, DAYS PER WEEK & SESSION LENGTH
                    2 -> {
                        Text(
                            "Your fitness level & schedule",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Pick a pace that feels realistic for your week.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val levelCards = listOf(
                            Triple("Beginner", "New to workouts or getting back into a routine", Icons.Rounded.DirectionsWalk) to "Lightly active",
                            Triple("Intermediate", "Comfortable training 2 to 4 times a week", Icons.Rounded.DirectionsRun) to "Active",
                            Triple("Advanced", "Experienced and training 4+ days a week", Icons.Rounded.Bolt) to "Very active"
                        )
                        levelCards.forEach { (cardInfo, mappedAct) ->
                            val (lvl, desc, icon) = cardInfo
                            val selected = fitnessExperience.equals(lvl, ignoreCase = true)
                            OnboardingOptionCard(
                                title = lvl,
                                subtitle = desc,
                                icon = icon,
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    fitnessExperience = lvl
                                    activityLevel = mappedAct
                                }
                            )
                        }

                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Workout days per week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "$workoutDaysPerWeek days",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    (2..7).forEach { days ->
                                        val selected = workoutDaysPerWeek == days
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    workoutDaysPerWeek = days
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "$days",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = FitLifeTheme.colors.border)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Time per workout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "$sessionLengthMinutes min",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(15, 25, 35, 45, 60).forEach { mins ->
                                        val selected = sessionLengthMinutes == mins
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    sessionLengthMinutes = mins
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "${mins}m",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STEP 3: WHERE YOU TRAIN & AVAILABLE EQUIPMENT
                    3 -> {
                        Text(
                            "Where do you work out?",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "We only include exercises that match your space and equipment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple("Home", Icons.Rounded.Home, "At home"),
                                Triple("Gym", Icons.Rounded.FitnessCenter, "Full gym"),
                                Triple("Both", Icons.Rounded.SyncAlt, "Mix of both")
                            ).forEach { (loc, icon, sub) ->
                                val selected = workoutLocation.equals(loc, ignoreCase = true)
                                FitLifeCard(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        workoutLocation = loc
                                        if (loc == "Gym" && selectedEquipment == setOf("None")) {
                                            selectedEquipment = setOf("Full Gym")
                                        }
                                    },
                                    containerColor = if (selected) FitLifeTheme.colors.accentGlow else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = loc,
                                            tint = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(loc, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Text("Equipment you have", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "No Equipment" to "None",
                                "Dumbbells" to "Dumbbells",
                                "Bands" to "Bands",
                                "Kettlebell" to "Kettlebell",
                                "Pull-up Bar" to "Pull-up Bar",
                                "Barbell" to "Barbell",
                                "Bench" to "Bench",
                                "Full Gym" to "Full Gym"
                            ).forEach { (displayLabel, eqKey) ->
                                val selected = selectedEquipment.contains(eqKey)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedEquipment = when (eqKey) {
                                            "None" -> setOf("None")
                                            "Full Gym" -> setOf("Full Gym", "Dumbbells", "Barbell", "Bench")
                                            else -> {
                                                val next = (selectedEquipment - "None").toMutableSet()
                                                if (selected) next.remove(eqKey) else next.add(eqKey)
                                                next.ifEmpty { setOf("None") }
                                            }
                                        }
                                    },
                                    label = { SingleLineButtonText(displayLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    // STEP 4: QUICK PROFILE BASICS (Name, Gender, Age, Height, Weight)
                    4 -> {
                        Text(
                            "A few quick details",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Used to calculate your daily calorie, protein, and water goals.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("First Name") },
                            placeholder = { Text("e.g. Alex, Maya") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf("Male" to Icons.Rounded.Male, "Female" to Icons.Rounded.Female).forEach { (gTitle, icon) ->
                                val selected = sex.equals(gTitle, ignoreCase = true)
                                FitLifeCard(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sex = gTitle
                                    },
                                    containerColor = if (selected) FitLifeTheme.colors.accentGlow else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = gTitle,
                                            tint = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(gTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Age", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "$age yrs",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                HorizontalWheelPicker(
                                    values = (14..85).toList(),
                                    selectedValue = age.coerceIn(14, 85),
                                    onValueSelected = { age = it },
                                    unitSuffix = "y"
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = useMetric,
                                onClick = { useMetric = true },
                                label = { SingleLineButtonText("Metric (cm / kg)") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = !useMetric,
                                onClick = { useMetric = false },
                                label = { SingleLineButtonText("Imperial (ft / lb)") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        val totalInches = (heightCm / 2.54).roundToInt()
                        val feet = totalInches / 12
                        val inches = totalInches % 12
                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Height", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (useMetric) "${heightCm.roundToInt()} cm" else "${feet}' ${inches}\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                HorizontalWheelPicker(
                                    values = (135..215).toList(),
                                    selectedValue = heightCm.roundToInt().coerceIn(135, 215),
                                    onValueSelected = { heightCm = it.toDouble() },
                                    unitSuffix = "cm"
                                )
                            }
                        }

                        val displayWeight = if (useMetric) {
                            String.format(Locale.US, "%.1f kg", currentWeightKg)
                        } else {
                            String.format(Locale.US, "%.1f lb", currentWeightKg * 2.20462)
                        }
                        val displayTargetWeight = if (useMetric) {
                            String.format(Locale.US, "%.1f kg", targetWeightKg)
                        } else {
                            String.format(Locale.US, "%.1f lb", targetWeightKg * 2.20462)
                        }
                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Current weight", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        displayWeight,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                RulerSlider(
                                    value = currentWeightKg.toFloat(),
                                    onValueChange = { currentWeightKg = (it * 2f).roundToInt() / 2.0 },
                                    valueRange = 40f..180f
                                )
                                HorizontalDivider(color = FitLifeTheme.colors.border)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Goal weight", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        displayTargetWeight,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                                RulerSlider(
                                    value = targetWeightKg.toFloat(),
                                    onValueChange = { targetWeightKg = (it * 2f).roundToInt() / 2.0 },
                                    valueRange = 40f..180f
                                )
                            }
                        }
                    }

                    // STEP 7: "BUILDING YOUR PLAN" ANIMATION
                    7 -> {
                        LaunchedEffect(Unit) {
                            buildingStepCount = 0
                            catalogRepo.ensureIndexLoaded()
                            val draft = buildCurrentDraftProfile()
                            val built = PersonalizedPlanEngine.buildWeeklyPlan(
                                profile = draft,
                                daysPerWeek = workoutDaysPerWeek,
                                sessionMinutes = sessionLengthMinutes,
                                index = catalogRepo.getAllIndexEntries().ifEmpty { searchIndex }
                            )
                            generatedPlan = built
                            selectedScheduleDayIdx = PersonalizedPlanEngine.todayMondayIndex()
                            for (i in 1..4) {
                                delay(620L)
                                buildingStepCount = i
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            delay(350L)
                            if (step == 7) {
                                step = 8
                            }
                        }

                        val pct by animateIntAsState(
                            targetValue = (buildingStepCount * 25).coerceIn(10, 100),
                            animationSpec = tween(550, easing = FastOutSlowInEasing),
                            label = "plan_pct"
                        )
                        val checklistItems = listOf(
                            "Setting your daily calorie goal...",
                            "Balancing protein, carbs, and fats...",
                            "Calculating daily water and step targets...",
                            "Building your $workoutDaysPerWeek-day workout schedule..."
                        )

                        Spacer(Modifier.height(24.dp))
                        FitLifeCard(selected = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(118.dp)) {
                                    AnimatedCircularRing(
                                        progress = (buildingStepCount / 4f).coerceIn(0.12f, 1f),
                                        ringColor = FitLifeTheme.colors.accent,
                                        modifier = Modifier.size(118.dp),
                                        strokeWidth = 10.dp
                                    ) {
                                        Text(
                                            "$pct%",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FitLifeTheme.colors.accentForText
                                        )
                                    }
                                }
                                Text(
                                    "Building your plan...",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    checklistItems.forEachIndexed { idx, label ->
                                        val done = buildingStepCount > idx
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (done) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STEP 8: GENERATED PERSONALIZED PLAN SUMMARY
                    8 -> {
                        val previewProfile = remember(
                            name, age, sex, heightCm, currentWeightKg, targetWeightKg,
                            mainGoal, activityLevel, workoutLocation, selectedEquipment, fitnessExperience
                        ) {
                            buildCurrentDraftProfile()
                        }
                        val plan = generatedPlan ?: remember(previewProfile, workoutDaysPerWeek, sessionLengthMinutes, searchIndex) {
                            PersonalizedPlanEngine.buildWeeklyPlan(
                                profile = previewProfile,
                                daysPerWeek = workoutDaysPerWeek,
                                sessionMinutes = sessionLengthMinutes,
                                index = catalogRepo.getAllIndexEntries().ifEmpty { searchIndex }
                            ).also { generatedPlan = it }
                        }

                        Text(
                            text = if (previewProfile.name.isBlank()) "Your plan is ready!" else "Ready, ${previewProfile.name}!",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Your personalized ${plan.goal} blueprint • ${plan.daysPerWeek} days/week • ${plan.sessionLengthMinutes} min/session",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Calories & Macros Card
                        FitLifeCard(selected = true, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Daily Nutrition & Hydration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${plan.goal} target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(
                                    onClick = { persistDraftAndGo(1) },
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    SingleLineButtonText("Edit Goal")
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                AnimatedCircularRing(
                                    progress = 1f,
                                    ringColor = FitLifeTheme.colors.accent,
                                    modifier = Modifier.size(116.dp),
                                    strokeWidth = 11.dp
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "${plan.dailyCalories}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FitLifeTheme.colors.accentForText
                                        )
                                        Text(
                                            "kcal / day",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MacroResultPill("Protein", "${plan.proteinG}g", ProteinColor, Modifier.weight(1f))
                                        MacroResultPill("Carbs", "${plan.carbsG}g", CarbsColor, Modifier.weight(1f))
                                        MacroResultPill("Fat", "${plan.fatG}g", FatColor, Modifier.weight(1f))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Water: ${plan.waterMl} ml/day",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = WaterColor
                                        )
                                        Text(
                                            "Steps: ${plan.stepGoal}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FitLifeTheme.colors.accentForText
                                        )
                                    }
                                }
                            }
                        }

                        // Weekly Schedule Built From Exercise Library
                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Weekly Workout Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${plan.location} • ${plan.experience} • ${plan.equipmentList}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { persistDraftAndGo(4) },
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    SingleLineButtonText("Edit")
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                plan.days.forEachIndexed { idx, day ->
                                    val selected = idx == selectedScheduleDayIdx
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedScheduleDayIdx = idx }
                                            .padding(2.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = when {
                                                selected -> FitLifeTheme.colors.accent
                                                !day.isRestDay -> FitLifeTheme.colors.accentGlow
                                                else -> FitLifeTheme.colors.surfaceRaised
                                            },
                                            border = if (selected) BorderStroke(1.5.dp, FitLifeTheme.colors.accent) else null,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    day.dayShort.take(1),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        selected -> FitLifeTheme.colors.onAccent
                                                        !day.isRestDay -> FitLifeTheme.colors.accentForText
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                        Text(
                                            day.dayShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            val focusedDay: PlannedDayWorkout = plan.days.getOrElse(selectedScheduleDayIdx) { plan.days.first() }
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = FitLifeTheme.colors.surfaceRaised,
                                border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${focusedDay.dayShort}: ${focusedDay.focusTitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${focusedDay.durationMinutes} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = FitLifeTheme.colors.accentForText
                                        )
                                    }
                                    focusedDay.exercises.forEachIndexed { idx, item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${idx + 1}. ${item.exerciseName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                if (item.isTimed) "${item.sets}×${item.repsOrSeconds}s" else "${item.sets}×${item.repsOrSeconds}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FitLifeOutlinedButton(
                            text = "Personalize Habits & 'My Why' (Optional)",
                            icon = Icons.Rounded.Tune,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                persistDraftAndGo(9)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // STEP 9 (Extra 1/3): CHOOSE HABITS TO QUIT (PRIVATE)
                    9 -> {
                        Text(
                            "Habits to let go of",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Optional and 100% private. Everything is encrypted locally on your device—no judgment, no social sharing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.habits.QUIT_HABIT_PRESETS.forEach { preset ->
                                val selected = preset.key in selectedQuitPresetKeys
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedQuitPresetKeys = if (selected) {
                                            selectedQuitPresetKeys - preset.key
                                        } else {
                                            selectedQuitPresetKeys + preset.key
                                        }
                                    },
                                    label = { Text(preset.displayName, maxLines = 1) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Add custom habit (optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = customQuitHabitInput,
                                onValueChange = { customQuitHabitInput = it },
                                label = { Text("e.g. Late-night snacking, Nail biting") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // STEP 10 (Extra 2/3): CHOOSE GOOD HABITS TO BUILD
                    10 -> {
                        Text(
                            "Good habits to build",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Pick daily habits that anchor your energy, mind, and consistency.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.habits.GROW_HABIT_PRESETS.forEach { preset ->
                                val selected = preset.key in selectedGrowPresetKeys
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedGrowPresetKeys = if (selected) {
                                            selectedGrowPresetKeys - preset.key
                                        } else {
                                            selectedGrowPresetKeys + preset.key
                                        }
                                    },
                                    label = { Text(preset.displayName, maxLines = 1) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        FitLifeCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Custom good habit (optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = customGrowHabitInput,
                                onValueChange = { customGrowHabitInput = it },
                                label = { Text("e.g. Call family, Stretch 10m") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // STEP 11 (Extra 3/3): WRITE YOUR "MY WHY"
                    11 -> {
                        Text(
                            "Write your \"My Why\"",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "When motivation dips or an urge hits, reading your own reason in your own words helps you stay grounded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FitLifeCard(selected = true, modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = myWhyInput,
                                onValueChange = { myWhyInput = it },
                                label = { Text("Why am I making this change?") },
                                placeholder = { Text("I want more energy, mental clarity, self-respect, and strength for the people I love.") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "This note appears on your Home screen and inside the 5-minute Urge SOS rescue flow.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    FitLifeCard(
        selected = selected,
        onClick = onClick,
        containerColor = if (selected) FitLifeTheme.colors.accentGlow else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) FitLifeTheme.colors.onAccent else FitLifeTheme.colors.accentForText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun HorizontalWheelPicker(
    values: List<Int>,
    selectedValue: Int,
    onValueSelected: (Int) -> Unit,
    unitSuffix: String
) {
    val haptics = LocalHapticFeedback.current
    val initialIdx = values.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (initialIdx - 2).coerceAtLeast(0))

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(values, key = { it }) { v ->
            val isSel = v == selectedValue
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSel) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised,
                border = BorderStroke(1.dp, if (isSel) FitLifeTheme.colors.accent else FitLifeTheme.colors.border),
                modifier = Modifier
                    .widthIn(min = 64.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueSelected(v)
                    }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = "$v $unitSuffix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RulerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = FitLifeTheme.colors.accent,
                activeTrackColor = FitLifeTheme.colors.accent,
                inactiveTrackColor = FitLifeTheme.colors.surfaceRaised
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .padding(horizontal = 8.dp)
        ) {
            val tickCount = 24
            val stepX = size.width / tickCount
            for (i in 0..tickCount) {
                val isMajor = i % 4 == 0
                val h = if (isMajor) size.height else size.height * 0.5f
                drawLine(
                    color = if (isMajor) FitBrandGreen else Color.Gray.copy(alpha = 0.4f),
                    start = Offset(i * stepX, 0f),
                    end = Offset(i * stepX, h),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun MacroResultPill(
    label: String,
    grams: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(grams, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
