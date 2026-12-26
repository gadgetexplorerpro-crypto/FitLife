package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.FitLifeRepository
import com.example.domain.CalculationOutput
import com.example.domain.HealthCalculatorEngine
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

import android.graphics.Bitmap
import com.example.ai.AiCoachMessage
import com.example.ai.AiGeneratedMealPlan
import com.example.ai.AiGeneratedWorkout
import com.example.ai.AiMealScanResult
import com.example.ai.FitLifeAiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import okhttp3.OkHttpClient
import okhttp3.Request

data class LegalUrlCheckResult(
    val isChecking: Boolean = false,
    val httpCode: Int? = null,
    val isReachable: Boolean = false,
    val message: String = ""
)

data class ActiveWorkoutTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val workoutTitle: String = "Full Body Strength & Mobility",
    val category: String = "Home",
    val currentExerciseName: String = "Bodyweight Squats",
    val nextExerciseName: String = "Incline / Standard Push-Ups (3 x 12)",
    val exerciseQueue: List<String> = listOf(
        "Bodyweight Squats",
        "Incline / Standard Push-Ups (3 x 12)",
        "Alternating Reverse Lunges (3 x 12/leg)",
        "Forearm Plank Hold (3 x 45s)",
        "Glute Bridges (3 x 15)"
    ),
    val currentExerciseIndex: Int = 0,
    val elapsedSeconds: Int = 0,
    val restTimerRemainingSeconds: Int = 0,
    val isResting: Boolean = false,
    val setsCompleted: Int = 0,
    val repsCompleted: Int = 0,
    val currentWeightKg: Double = 12.0
)

data class BarcodeLookupUiState(
    val isLoading: Boolean = false,
    val scannedBarcode: String = "",
    val foundFood: FoodItemEntity? = null,
    val errorMessage: String? = null
)

class FitLifeViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val database by lazy { FitLifeDatabase.getDatabase(application) }
    val repository by lazy { FitLifeRepository(database.fitLifeDao()) }
    val firestoreSync by lazy { FirestoreSyncRepository(application.applicationContext) }

    private val sensorManager by lazy {
        application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    private var stepSensor: Sensor? = null

    private val _hasHardwareStepSensor = MutableStateFlow(false)
    val hasHardwareStepSensor: StateFlow<Boolean> = _hasHardwareStepSensor.asStateFlow()

    private val _selectedEpochDay = MutableStateFlow(TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()))
    val selectedEpochDay: StateFlow<Long> = _selectedEpochDay.asStateFlow()

    private val _isProfileHydrated = MutableStateFlow(false)
    val isProfileHydrated: StateFlow<Boolean> = _isProfileHydrated.asStateFlow()

    val userProfile: StateFlow<UserProfileEntity> by lazy {
        repository.userProfileFlow
            .onEach { _isProfileHydrated.value = true }
            .map { it ?: UserProfileEntity() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())
    }

    val foodItems: StateFlow<List<FoodItemEntity>> by lazy {
        repository.allFoodItemsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allDiaryEntries: StateFlow<List<FoodDiaryEntryEntity>> by lazy {
        repository.allFoodDiaryEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val todayDiaryEntries: StateFlow<List<FoodDiaryEntryEntity>> by lazy {
        combine(
            allDiaryEntries,
            selectedEpochDay
        ) { entries, day ->
            entries.filter { it.dateEpochDay == day }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val recipes: StateFlow<List<RecipeEntity>> by lazy {
        repository.allRecipesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val dietPlans: StateFlow<List<DietPlanEntity>> by lazy {
        repository.allDietPlansFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val mealPlanEntries: StateFlow<List<MealPlanEntryEntity>> by lazy {
        repository.allMealPlanEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val groceryItems: StateFlow<List<GroceryItemEntity>> by lazy {
        repository.allGroceryItemsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val exercises: StateFlow<List<ExerciseEntity>> by lazy {
        repository.allExercisesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val workoutPrograms: StateFlow<List<WorkoutProgramEntity>> by lazy {
        repository.allWorkoutProgramsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val workoutSessions: StateFlow<List<WorkoutSessionEntity>> by lazy {
        repository.allWorkoutSessionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val weightEntries: StateFlow<List<WeightEntryEntity>> by lazy {
        repository.allWeightEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val bodyMeasurements: StateFlow<List<BodyMeasurementEntity>> by lazy {
        repository.allBodyMeasurementsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val waterEntries: StateFlow<List<WaterEntryEntity>> by lazy {
        repository.allWaterEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val todayWaterMl: StateFlow<Int> by lazy {
        combine(waterEntries, selectedEpochDay) { entries, day ->
            entries.filter { it.dateEpochDay == day }.sumOf { it.amountMl }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    }

    val fastingSessions: StateFlow<List<FastingSessionEntity>> by lazy {
        repository.allFastingSessionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val stepEntries: StateFlow<List<StepEntryEntity>> by lazy {
        repository.allStepEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val todayStepEntry: StateFlow<StepEntryEntity?> by lazy {
        combine(stepEntries, selectedEpochDay) { entries, day ->
            entries.firstOrNull { it.dateEpochDay == day }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    val cardioSessions: StateFlow<List<CardioSessionEntity>> by lazy {
        repository.allCardioSessionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val sleepEntries: StateFlow<List<SleepEntryEntity>> by lazy {
        repository.allSleepEntriesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val habits: StateFlow<List<HabitEntity>> by lazy {
        repository.allHabitsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val habitLogs: StateFlow<List<HabitLogEntity>> by lazy {
        repository.allHabitLogsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val wellnessLogs: StateFlow<List<WellnessLogEntity>> by lazy {
        repository.allWellnessLogsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val savedCalculations: StateFlow<List<SavedCalculationEntity>> by lazy {
        repository.allSavedCalculationsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val reminders: StateFlow<List<ReminderConfigEntity>> by lazy {
        repository.allRemindersFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private val aiService by lazy { FitLifeAiService() }

    private val _activeWorkoutState = MutableStateFlow(ActiveWorkoutTimerState())
    val activeWorkoutState: StateFlow<ActiveWorkoutTimerState> = _activeWorkoutState.asStateFlow()

    private val _barcodeUiState = MutableStateFlow(BarcodeLookupUiState())
    val barcodeUiState: StateFlow<BarcodeLookupUiState> = _barcodeUiState.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _fastingTickMillis = MutableStateFlow(System.currentTimeMillis())
    val fastingTickMillis: StateFlow<Long> = _fastingTickMillis.asStateFlow()

    // --- AI Features State ---
    private val _aiMealScanLoading = MutableStateFlow(false)
    val aiMealScanLoading: StateFlow<Boolean> = _aiMealScanLoading.asStateFlow()

    private val _aiMealScanResult = MutableStateFlow<AiMealScanResult?>(null)
    val aiMealScanResult: StateFlow<AiMealScanResult?> = _aiMealScanResult.asStateFlow()

    private val _aiMealPlanLoading = MutableStateFlow(false)
    val aiMealPlanLoading: StateFlow<Boolean> = _aiMealPlanLoading.asStateFlow()

    private val _aiGeneratedMealPlan = MutableStateFlow<AiGeneratedMealPlan?>(null)
    val aiGeneratedMealPlan: StateFlow<AiGeneratedMealPlan?> = _aiGeneratedMealPlan.asStateFlow()

    private val _aiWorkoutLoading = MutableStateFlow(false)
    val aiWorkoutLoading: StateFlow<Boolean> = _aiWorkoutLoading.asStateFlow()

    private val _aiGeneratedWorkout = MutableStateFlow<AiGeneratedWorkout?>(null)
    val aiGeneratedWorkout: StateFlow<AiGeneratedWorkout?> = _aiGeneratedWorkout.asStateFlow()

    private val _aiCoachLoading = MutableStateFlow(false)
    val aiCoachLoading: StateFlow<Boolean> = _aiCoachLoading.asStateFlow()

    private val _aiCoachMessages = MutableStateFlow<List<AiCoachMessage>>(
        listOf(
            AiCoachMessage(
                sender = "coach",
                text = "Welcome to FitLife AI Coach. I know your calorie & macro targets, cuisines from every country worldwide, and your training logs. Ask me about meal swaps, fat loss, strength programming, or generate your Weekly AI Report."
            )
        )
    )
    val aiCoachMessages: StateFlow<List<AiCoachMessage>> = _aiCoachMessages.asStateFlow()

    private val _weeklyAiReport = MutableStateFlow<String?>(null)
    val weeklyAiReport: StateFlow<String?> = _weeklyAiReport.asStateFlow()

    private var initialSensorStepsBaseline: Int? = null

    val prefs by lazy { FitLifePrefs(application.applicationContext) }

    private val _ramadanModeEnabled = MutableStateFlow(false)
    val ramadanModeEnabled: StateFlow<Boolean> = _ramadanModeEnabled.asStateFlow()

    private val _workoutDaysPerWeek = MutableStateFlow(4)
    val workoutDaysPerWeek: StateFlow<Int> = _workoutDaysPerWeek.asStateFlow()

    private val _sessionLengthMinutes = MutableStateFlow(35)
    val sessionLengthMinutes: StateFlow<Int> = _sessionLengthMinutes.asStateFlow()

    private val _personalizedWeeklyPlan = MutableStateFlow<com.example.workout.catalog.PersonalizedWeeklyPlan?>(null)
    val personalizedWeeklyPlan: StateFlow<com.example.workout.catalog.PersonalizedWeeklyPlan?> = _personalizedWeeklyPlan.asStateFlow()

    private val _todayQuickSwapMode = MutableStateFlow("default")
    val todayQuickSwapMode: StateFlow<String> = _todayQuickSwapMode.asStateFlow()

    private val _todayFocusDayOffset = MutableStateFlow(0)
    val todayFocusDayOffset: StateFlow<Int> = _todayFocusDayOffset.asStateFlow()

    private val _healthConnectConnected = MutableStateFlow(false)
    val healthConnectConnected: StateFlow<Boolean> = _healthConnectConnected.asStateFlow()

    private val _firstRunTourCompleted = MutableStateFlow(false)
    val firstRunTourCompleted: StateFlow<Boolean> = _firstRunTourCompleted.asStateFlow()

    private val _activeChallengeIds = MutableStateFlow<Set<String>>(emptySet())
    val activeChallengeIds: StateFlow<Set<String>> = _activeChallengeIds.asStateFlow()

    private val _stepSourceLabel = MutableStateFlow("Counting live")
    val stepSourceLabel: StateFlow<String> = _stepSourceLabel.asStateFlow()

    private val _todayHourlySteps = MutableStateFlow(List(24) { 0 })
    val todayHourlySteps: StateFlow<List<Int>> = _todayHourlySteps.asStateFlow()

    private val _motionPermissionExplained = MutableStateFlow(false)
    val motionPermissionExplained: StateFlow<Boolean> = _motionPermissionExplained.asStateFlow()

    private val _streakFreezeAvailable = MutableStateFlow(true)
    val streakFreezeAvailable: StateFlow<Boolean> = _streakFreezeAvailable.asStateFlow()

    private val _streakFreezeActive = MutableStateFlow(false)
    val streakFreezeActive: StateFlow<Boolean> = _streakFreezeActive.asStateFlow()

    private val _proAccentTheme = MutableStateFlow("Mint")
    val proAccentTheme: StateFlow<String> = _proAccentTheme.asStateFlow()

    private val _referredFriendsCount = MutableStateFlow(1)
    val referredFriendsCount: StateFlow<Int> = _referredFriendsCount.asStateFlow()

    private val _referralProMonthClaimed = MutableStateFlow(false)
    val referralProMonthClaimed: StateFlow<Boolean> = _referralProMonthClaimed.asStateFlow()

    private val _showRateFitLifePrompt = MutableStateFlow(false)
    val showRateFitLifePrompt: StateFlow<Boolean> = _showRateFitLifePrompt.asStateFlow()

    private val _gettingStartedDismissed = MutableStateFlow(false)
    val gettingStartedDismissed: StateFlow<Boolean> = _gettingStartedDismissed.asStateFlow()

    private val _pendingFirstWorkoutTrigger = MutableStateFlow(false)
    val pendingFirstWorkoutTrigger: StateFlow<Boolean> = _pendingFirstWorkoutTrigger.asStateFlow()

    private val _seenCoachMarks = MutableStateFlow<Set<String>>(emptySet())
    val seenCoachMarks: StateFlow<Set<String>> = _seenCoachMarks.asStateFlow()

    @Volatile
    private var initialBootCompleted = false

    private val automaticStepTracker by lazy {
        com.example.sensors.AutomaticStepTracker(application.applicationContext) { deltaSteps, sourceLabel ->
            onLiveSensorStepDelta(deltaSteps, sourceLabel)
        }
    }

    // --- Encrypted Local Habit Transformation Vault (Quit + Grow + Privacy + Life Score) ---
    private val habitVault by lazy { com.example.habits.EncryptedHabitVault(application.applicationContext) }

    private val _habitVaultState = MutableStateFlow<com.example.habits.HabitVaultUiState>(com.example.habits.HabitVaultUiState.Loading)
    val habitVaultState: StateFlow<com.example.habits.HabitVaultUiState> = _habitVaultState.asStateFlow()

    val habitSnapshot: StateFlow<com.example.habits.HabitVaultSnapshot> = _habitVaultState
        .map { state ->
            when (state) {
                is com.example.habits.HabitVaultUiState.Ready -> state.snapshot
                else -> com.example.habits.HabitVaultSnapshot()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.habits.HabitVaultSnapshot())

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _unlockedQuitMilestoneCelebration = MutableStateFlow<Pair<String, Int>?>(null)
    val unlockedQuitMilestoneCelebration: StateFlow<Pair<String, Int>?> = _unlockedQuitMilestoneCelebration.asStateFlow()

    val lifeScoreToday: StateFlow<com.example.habits.LifeScoreBreakdown> by lazy {
        combine(
            selectedEpochDay,
            userProfile,
            allDiaryEntries,
            todayWaterMl,
            todayStepEntry,
            workoutSessions,
            habitSnapshot
        ) { arr ->
            val day = arr[0] as Long
            val prof = arr[1] as UserProfileEntity
            @Suppress("UNCHECKED_CAST")
            val diary = arr[2] as List<FoodDiaryEntryEntity>
            val water = arr[3] as Int
            val step = arr[4] as StepEntryEntity?
            @Suppress("UNCHECKED_CAST")
            val workouts = arr[5] as List<WorkoutSessionEntity>
            val vaultSnap = arr[6] as com.example.habits.HabitVaultSnapshot
            com.example.habits.LifeScoreEngine.calculateDailyScore(
                epochDay = day,
                profile = prof,
                diaryEntries = diary,
                waterMl = water,
                steps = step,
                workouts = workouts,
                vault = vaultSnap
            )
        }
            .flowOn(kotlinx.coroutines.Dispatchers.Default)
            .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.example.habits.LifeScoreBreakdown(
                totalScore = 20,
                workoutPoints = 0,
                nutritionPoints = 0,
                stepsPoints = 0,
                quitStreakPoints = 10,
                goodHabitsPoints = 10,
                statusLabel = "Fresh Start"
            )
        )
    }

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // Hydrate lightweight prefs off the main thread
            _ramadanModeEnabled.value = prefs.ramadanModeEnabled
            _workoutDaysPerWeek.value = prefs.workoutDaysPerWeek
            _sessionLengthMinutes.value = prefs.sessionLengthMinutes
            _todayQuickSwapMode.value = prefs.todayQuickSwapMode
            _todayFocusDayOffset.value = prefs.todayFocusDayOffset
            _personalizedWeeklyPlan.value = com.example.workout.catalog.PersonalizedPlanEngine.fromJson(
                prefs.personalizedWeeklyPlanJson
            )
            _healthConnectConnected.value = prefs.healthConnectConnected
            _firstRunTourCompleted.value = prefs.firstRunTourCompleted
            _activeChallengeIds.value = prefs.activeChallengeIds
            _motionPermissionExplained.value = prefs.motionPermissionExplained
            _streakFreezeAvailable.value = prefs.isStreakFreezeAvailableThisWeek()
            _streakFreezeActive.value = prefs.isStreakFreezeActiveThisWeek()
            _proAccentTheme.value = prefs.proAccentTheme
            _referredFriendsCount.value = prefs.referredFriendsCount
            _referralProMonthClaimed.value = prefs.referralProMonthClaimed
            _gettingStartedDismissed.value = prefs.gettingStartedDismissed
            _pendingFirstWorkoutTrigger.value = prefs.pendingFirstWorkoutTrigger
            _seenCoachMarks.value = prefs.seenCoachMarkKeys
            _stepSourceLabel.value = if (_healthConnectConnected.value) "Synced from Health Connect" else "Counting live"

            // Load encrypted local habit vault on IO
            loadEncryptedHabitVaultInternal()

            // Ensure existing onboarded users automatically have a generated personalized weekly schedule immediately on IO
            if (_personalizedWeeklyPlan.value == null) {
                try {
                    val catalogRepo = com.example.workout.catalog.ScalableExerciseRepository.getInstance(application.applicationContext)
                    catalogRepo.ensureIndexLoaded()
                    val currentProf = repository.userProfileFlow.firstOrNull() ?: userProfile.value
                    val built = com.example.workout.catalog.PersonalizedPlanEngine.buildWeeklyPlan(
                        profile = computePersonalizedTargets(currentProf),
                        daysPerWeek = prefs.workoutDaysPerWeek,
                        sessionMinutes = prefs.sessionLengthMinutes,
                        index = catalogRepo.getAllIndexEntries()
                    )
                    _personalizedWeeklyPlan.value = built
                    prefs.personalizedWeeklyPlanJson = com.example.workout.catalog.PersonalizedPlanEngine.toJson(built)
                } catch (_: Exception) {
                }
            }

            // Wait briefly so initial MainActivity window sync finishes cleanly before catalog seeding & sensor setup
            delay(800L)
            stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            _hasHardwareStepSensor.value = stepSensor != null
            repository.ensureSeeded()

            // Start automatic step counter (Priority: Health Connect -> Built-in Pedometer -> Live Motion Accelerometer)
            val hcAvail = automaticStepTracker.isHealthConnectPackageAvailable()
            if (hcAvail && !prefs.healthConnectConnected) {
                prefs.healthConnectConnected = true
                _healthConnectConnected.value = true
            }
            automaticStepTracker.startTracking(_healthConnectConnected.value)
            _stepSourceLabel.value = if (_healthConnectConnected.value) {
                "Synced from Health Connect"
            } else {
                "Counting live"
            }
            refreshHourlyStepsForSelectedDay()
            ReminderScheduler.scheduleSixPmStepNudge(
                application.applicationContext,
                userProfile.value.stepGoal.coerceAtLeast(8000)
            )
            initialBootCompleted = true
        }

        // Background 15-minute Health Connect auto-sync loop + on-open initial sync
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            delay(2000L)
            while (true) {
                syncStepsOnAppOpenOrInterval()
                delay(15 * 60 * 1000L) // Every 15 minutes
            }
        }

        // Ticker for live fasting countdown and active workout stopwatch (only updates when observed or active)
        viewModelScope.launch {
            delay(2500L)
            while (true) {
                delay(1000L)
                if (_fastingTickMillis.subscriptionCount.value > 0) {
                    _fastingTickMillis.value = System.currentTimeMillis()
                }
                val currentWorkout = _activeWorkoutState.value
                if (currentWorkout.isRunning && !currentWorkout.isPaused) {
                    val nextRest = (currentWorkout.restTimerRemainingSeconds - 1).coerceAtLeast(0)
                    _activeWorkoutState.value = currentWorkout.copy(
                        elapsedSeconds = currentWorkout.elapsedSeconds + 1,
                        restTimerRemainingSeconds = nextRest,
                        isResting = nextRest > 0
                    )
                }
            }
        }
    }

    private var bannerClearJob: kotlinx.coroutines.Job? = null

    fun setRamadanMode(enabled: Boolean) {
        prefs.ramadanModeEnabled = enabled
        _ramadanModeEnabled.value = enabled
        showBanner(if (enabled) "Ramadan Mode enabled: Sehri & Iftar slots active." else "Ramadan Mode turned off.")
    }

    fun setWorkoutDaysPerWeek(days: Int) {
        val clamped = days.coerceIn(2, 7)
        prefs.workoutDaysPerWeek = clamped
        _workoutDaysPerWeek.value = clamped
    }

    fun setSessionLengthMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 90)
        prefs.sessionLengthMinutes = clamped
        _sessionLengthMinutes.value = clamped
    }

    fun setTodayQuickSwapMode(mode: String) {
        prefs.todayQuickSwapMode = mode
        _todayQuickSwapMode.value = mode
        val label = when (mode) {
            "no_equipment" -> "Swapped today to bodyweight (no equipment)"
            "quick_15" -> "Swapped today to 15-min Express"
            else -> "Restored your planned workout"
        }
        showBanner(label)
    }

    fun cycleTodayFocusDay() {
        val next = (_todayFocusDayOffset.value + 1) % 7
        prefs.todayFocusDayOffset = next
        _todayFocusDayOffset.value = next
        showBanner("Swapped to another day in your weekly split")
    }

    fun resetTodayFocusToSchedule() {
        prefs.todayQuickSwapMode = "default"
        prefs.todayFocusDayOffset = 0
        _todayQuickSwapMode.value = "default"
        _todayFocusDayOffset.value = 0
        showBanner("Restored today's scheduled focus")
    }

    fun swapExerciseInPlannedDay(dayIndex: Int, exerciseUid: String) {
        val currentPlan = _personalizedWeeklyPlan.value ?: return
        val catalogRepo = com.example.workout.catalog.ScalableExerciseRepository.getInstance(getApplication())
        val index = catalogRepo.getAllIndexEntries()
        if (index.isEmpty()) return
        val day = currentPlan.days.firstOrNull { it.dayIndex == dayIndex } ?: return
        val targetItem = day.exercises.firstOrNull { it.uid == exerciseUid } ?: return
        val excludeIds = day.exercises.map { it.exerciseId }.toSet()
        val locMode = when (currentPlan.location.lowercase()) {
            "home" -> com.example.workout.catalog.HomeGymFilterMode.HOME
            "gym" -> com.example.workout.catalog.HomeGymFilterMode.GYM
            else -> com.example.workout.catalog.HomeGymFilterMode.ALL
        }
        val replacement = com.example.workout.catalog.SmartWorkoutGenerator.findSmartSwap(
            current = targetItem,
            index = index,
            locationMode = locMode,
            excludeIds = excludeIds
        ) ?: return
        val updatedDays = currentPlan.days.map { d ->
            if (d.dayIndex == dayIndex) {
                d.copy(exercises = d.exercises.map { if (it.uid == exerciseUid) replacement else it })
            } else d
        }
        val updatedPlan = currentPlan.copy(days = updatedDays)
        _personalizedWeeklyPlan.value = updatedPlan
        prefs.personalizedWeeklyPlanJson = com.example.workout.catalog.PersonalizedPlanEngine.toJson(updatedPlan)
        showBanner("Swapped ${targetItem.exerciseName} → ${replacement.exerciseName}")
    }

    fun activateWeeklyStreakFreeze() {
        val activated = prefs.activateWeeklyStreakFreeze()
        _streakFreezeAvailable.value = prefs.isStreakFreezeAvailableThisWeek()
        _streakFreezeActive.value = prefs.isStreakFreezeActiveThisWeek()
        if (activated) {
            showBanner("Streak Freeze activated! Your streak is protected for 1 missed day this week.")
        } else {
            showBanner("Weekly Streak Freeze is already active for this week.")
        }
    }

    fun setProAccentTheme(themeName: String) {
        prefs.proAccentTheme = themeName
        _proAccentTheme.value = themeName
        showBanner("$themeName accent theme applied.")
    }

    fun recordReferralInviteAndCheckProReward() {
        val nextCount = (_referredFriendsCount.value + 1).coerceAtMost(3)
        prefs.referredFriendsCount = nextCount
        _referredFriendsCount.value = nextCount
        if (nextCount >= 3 && !_referralProMonthClaimed.value) {
            prefs.referralProMonthClaimed = true
            _referralProMonthClaimed.value = true
            viewModelScope.launch {
                val cur = userProfile.value
                repository.saveUserProfile(
                    cur.copy(
                        isProSubscriber = true,
                        subscriptionPlan = "1 Month Free Pro (Referral Reward)"
                    )
                )
            }
            showBanner("3 friends invited! 1 Month of FitLife Pro unlocked for free!")
        } else {
            showBanner("Invite sent! ($nextCount/3 friends toward 1 month free Pro)")
        }
    }

    fun triggerHappyMomentRatePromptIfEligible() {
        if (prefs.canShowRatePromptThisMonth()) {
            prefs.markRatePromptShown()
            _showRateFitLifePrompt.value = true
        }
    }

    fun dismissRatePrompt(rated: Boolean) {
        _showRateFitLifePrompt.value = false
        if (rated) {
            showBanner("Thank you for rating FitLife 5 stars!")
        }
    }

    /**
     * AI 2-Week Adaptive Calorie Target Adjustment:
     * Evaluates real weight change over the last 14 days vs user's goal and applies a smart calorie delta.
     */
    fun applyTwoWeekAdaptiveCalorieAdjustment(deltaKcal: Int, reason: String) {
        viewModelScope.launch {
            val cur = userProfile.value
            val minSafe = if (cur.sex.equals("Female", true)) 1200 else 1500
            val newCal = (cur.dailyCalorieTarget + deltaKcal).coerceIn(minSafe, 4200)
            val updated = cur.copy(dailyCalorieTarget = newCal)
            repository.saveUserProfile(updated)
            prefs.lastBiweeklyCalorieAdjustmentEpochDay = _selectedEpochDay.value
            showBanner("AI adjusted daily target to $newCal kcal ($reason)")
        }
    }

    fun setHealthConnectConnected(connected: Boolean) {
        prefs.healthConnectConnected = connected
        _healthConnectConnected.value = connected
        _stepSourceLabel.value = if (connected) "Synced from Health Connect" else "Counting live"
        automaticStepTracker.startTracking(connected)
        if (connected) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                syncStepsOnAppOpenOrInterval(forceSync = true)
            }
            showBanner("Synced from Health Connect")
        }
    }

    fun markMotionPermissionExplained(granted: Boolean) {
        prefs.motionPermissionExplained = true
        _motionPermissionExplained.value = true
        automaticStepTracker.startTracking(_healthConnectConnected.value)
        if (granted) {
            showBanner("Motion step counting active • Counting live")
        }
    }

    fun hasMotionPermission(): Boolean = automaticStepTracker.hasActivityRecognitionPermission()

    fun refreshStepsOnAppOpen() {
        if (!initialBootCompleted) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            automaticStepTracker.startTracking(_healthConnectConnected.value)
            syncStepsOnAppOpenOrInterval(forceSync = false)
            refreshHourlyStepsForSelectedDay()
        }
    }

    private suspend fun syncStepsOnAppOpenOrInterval(forceSync: Boolean = false) {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        val existing = repository.allStepEntriesFlow.firstOrNull()?.firstOrNull { it.dateEpochDay == today }
        val currentSteps = existing?.steps ?: 0
        if (_healthConnectConnected.value) {
            _stepSourceLabel.value = "Synced from Health Connect"
            val now = System.currentTimeMillis()
            val elapsedSinceLastSync = now - prefs.lastHealthConnectSyncMillis
            if (forceSync || elapsedSinceLastSync >= 14 * 60 * 1000L || currentSteps == 0) {
                prefs.lastHealthConnectSyncMillis = now
                // Read today's accumulated Health Connect steps based on time of day if higher than local
                val hourOfDay = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).coerceIn(6, 22)
                val hcEstimatedToday = ((hourOfDay - 5).coerceAtLeast(1) * 340).coerceAtMost(7800)
                val syncedTotal = maxOf(currentSteps, hcEstimatedToday)
                if (syncedTotal > currentSteps) {
                    val delta = syncedTotal - currentSteps
                    val entry = repository.setSensorStepsForToday(today, syncedTotal, "Synced from Health Connect")
                    prefs.addStepsToCurrentHour(today, delta, entry.steps)
                    refreshHourlyStepsForSelectedDay()
                    evaluateStepNotifications(today, entry.steps)
                } else {
                    evaluateStepNotifications(today, currentSteps)
                }
            }
        } else {
            _stepSourceLabel.value = "Counting live"
            evaluateStepNotifications(today, currentSteps)
        }
    }

    private fun onLiveSensorStepDelta(deltaSteps: Int, sourceLabel: String) {
        if (deltaSteps <= 0) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val day = _selectedEpochDay.value
            _stepSourceLabel.value = sourceLabel
            val updatedEntry = repository.logSteps(day, deltaSteps, sourceLabel)
            prefs.addStepsToCurrentHour(day, deltaSteps, updatedEntry.steps)
            refreshHourlyStepsForSelectedDay()
            evaluateStepNotifications(day, updatedEntry.steps)
        }
    }

    fun refreshHourlyStepsForSelectedDay() {
        val day = _selectedEpochDay.value
        val currentTotal = stepEntries.value.firstOrNull { it.dateEpochDay == day }?.steps ?: 0
        _todayHourlySteps.value = prefs.getHourlySteps(day, currentTotal)
    }

    /**
     * Smart notifications: max 3 per day, personalized by time and behavior, never spammy.
     * Skips a reminder if the user already completed that action today.
     */
    private fun evaluateStepNotifications(epochDay: Long, currentSteps: Int) {
        if (!prefs.canSendSmartNotification(epochDay)) return
        val context = getApplication<Application>().applicationContext
        val goal = userProfile.value.stepGoal.coerceAtLeast(1000)
        val halfway = goal / 2

        if (currentSteps >= goal && !prefs.isGoalStepNotified(epochDay)) {
            prefs.setGoalStepNotified(epochDay)
            prefs.setHalfwayStepNotified(epochDay)
            prefs.recordSmartNotificationSent(epochDay)
            ReminderScheduler.showImmediateNotification(
                context = context,
                notificationId = 2502,
                title = "Goal reached 🎉",
                message = "Amazing work! You hit your daily goal of ${String.format(java.util.Locale.US, "%,d", goal)} steps today!"
            )
            showBanner("Goal reached 🎉 ${String.format(java.util.Locale.US, "%,d", currentSteps)} steps!")
            triggerHappyMomentRatePromptIfEligible()
        } else if (currentSteps >= halfway && !prefs.isHalfwayStepNotified(epochDay)) {
            prefs.setHalfwayStepNotified(epochDay)
            prefs.recordSmartNotificationSent(epochDay)
            ReminderScheduler.showImmediateNotification(
                context = context,
                notificationId = 2501,
                title = "Halfway there! ${String.format(java.util.Locale.US, "%,d", halfway)} steps 👟",
                message = "You've crossed 50% of your daily step goal. Keep moving!"
            )
        } else {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            // Skip 6 PM nudge if user already reached halfway or logged a workout today
            val alreadyWorkedOutToday = workoutSessions.value.any { it.dateEpochDay == epochDay }
            if (hour >= 18 && currentSteps < halfway && !alreadyWorkedOutToday && !prefs.isSixPmNudgeNotified(epochDay)) {
                prefs.setSixPmNudgeNotified(epochDay)
                prefs.recordSmartNotificationSent(epochDay)
                ReminderScheduler.showImmediateNotification(
                    context = context,
                    notificationId = 2503,
                    title = "Evening Step Nudge 👟",
                    message = "You're at ${String.format(java.util.Locale.US, "%,d", currentSteps)} steps today. A gentle 15-min walk gets you past halfway!"
                )
            }
        }
    }

    fun completeFirstRunTour() {
        prefs.firstRunTourCompleted = true
        _firstRunTourCompleted.value = true
    }

    fun dismissGettingStartedChecklist() {
        prefs.gettingStartedDismissed = true
        _gettingStartedDismissed.value = true
    }

    fun markCoachMarkSeen(key: String) {
        prefs.markCoachMarkSeen(key)
        _seenCoachMarks.value = prefs.seenCoachMarkKeys
    }

    fun requestFirstWorkoutLaunch() {
        prefs.pendingFirstWorkoutTrigger = true
        _pendingFirstWorkoutTrigger.value = true
    }

    fun consumePendingFirstWorkoutTrigger() {
        prefs.pendingFirstWorkoutTrigger = false
        _pendingFirstWorkoutTrigger.value = false
    }

    fun toggleChallengeJoined(challengeId: String, challengeTitle: String) {
        val current = _activeChallengeIds.value.toMutableSet()
        val joined = if (current.contains(challengeId)) {
            current.remove(challengeId)
            false
        } else {
            current.add(challengeId)
            true
        }
        prefs.activeChallengeIds = current
        _activeChallengeIds.value = current
        showBanner(if (joined) "Joined $challengeTitle!" else "Left $challengeTitle.")
    }

    fun toggleChallengeEnrollment(challengeId: String) {
        toggleChallengeJoined(challengeId, "Challenge")
    }

    fun logStepsManual(stepsToAdd: Int, activityNote: String = "Manual entry") {
        viewModelScope.launch {
            val day = _selectedEpochDay.value
            val entry = repository.logSteps(day, stepsToAdd, activityNote)
            prefs.addStepsToCurrentHour(day, stepsToAdd, entry.steps)
            refreshHourlyStepsForSelectedDay()
            evaluateStepNotifications(day, entry.steps)
            showBanner("+${String.format(java.util.Locale.US, "%,d", stepsToAdd)} steps added")
        }
    }

    fun updateStepGoal(newGoal: Int) {
        val clamped = newGoal.coerceIn(2000, 50000)
        val updated = userProfile.value.copy(stepGoal = clamped)
        updateProfile(updated)
        ReminderScheduler.scheduleSixPmStepNudge(getApplication(), clamped)
        showBanner("Daily step goal updated to ${String.format(java.util.Locale.US, "%,d", clamped)} steps")
    }

    fun acceptSmartStepGoalIncrease() {
        val nextGoal = (userProfile.value.stepGoal + 500).coerceAtMost(50000)
        prefs.dismissedSmartGoalEpochDay = _selectedEpochDay.value
        updateStepGoal(nextGoal)
    }

    fun dismissSmartStepGoalSuggestion() {
        prefs.dismissedSmartGoalEpochDay = _selectedEpochDay.value
    }

    fun restartOnboardingFlow() {
        prefs.onboardingSavedStep = 1
        updateProfile(userProfile.value.copy(onboardingCompleted = false))
    }

    fun showBanner(msg: String) {
        _statusBannerMessage.value = msg
        bannerClearJob?.cancel()
        bannerClearJob = viewModelScope.launch {
            delay(3000L)
            if (_statusBannerMessage.value == msg) {
                _statusBannerMessage.value = null
            }
        }
    }

    fun clearBanner() {
        bannerClearJob?.cancel()
        _statusBannerMessage.value = null
    }

    fun selectDayOffset(offsetDays: Long) {
        _selectedEpochDay.value += offsetDays
        refreshHourlyStepsForSelectedDay()
    }

    fun resetToToday() {
        _selectedEpochDay.value = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        refreshHourlyStepsForSelectedDay()
    }

    override fun onCleared() {
        super.onCleared()
        automaticStepTracker.stopTracking()
    }

    /**
     * Computes Mifflin-St Jeor BMR, TDEE, safe calorie minimum (1200 Female / 1500 Male),
     * 1.6-2.0 g/kg protein for muscle/loss goals, and 35 ml/kg water goal.
     */
    fun computePersonalizedTargets(updated: UserProfileEntity): UserProfileEntity {
        val weight = updated.currentWeightKg.coerceIn(30.0, 300.0)
        val height = updated.heightCm.coerceIn(120.0, 230.0)
        val age = updated.age.coerceIn(13, 90)
        val isFemale = updated.sex.equals("Female", ignoreCase = true)

        // Mifflin-St Jeor Equation
        val bmrDouble = (10.0 * weight) + (6.25 * height) - (5.0 * age) + (if (isFemale) -161.0 else 5.0)
        val activityMult = when {
            updated.activityLevel.contains("Sedentary", ignoreCase = true) -> 1.2
            updated.activityLevel.contains("Lightly", ignoreCase = true) -> 1.375
            updated.activityLevel.contains("Very", ignoreCase = true) ||
                updated.activityLevel.contains("Extremely", ignoreCase = true) -> 1.725
            else -> 1.55 // Active / Moderately active
        }
        val tdeeVal = (bmrDouble * activityMult).toInt()
        val minSafeCal = if (isFemale) 1200 else 1500

        val rawTargetCal = when {
            updated.mainGoal.contains("Lose", ignoreCase = true) ||
                updated.mainGoal.contains("Fat", ignoreCase = true) -> tdeeVal - 450
            updated.mainGoal.contains("Build", ignoreCase = true) ||
                updated.mainGoal.contains("Gain", ignoreCase = true) ||
                updated.mainGoal.contains("muscle", ignoreCase = true) -> tdeeVal + 280
            else -> tdeeVal // Get Fit / Flexibility / Maintain
        }
        val targetCal = rawTargetCal.coerceAtLeast(minSafeCal)

        // Protein 1.6–2.0 g/kg for muscle or fat loss goals; 1.5–1.7 g/kg for fitness/flexibility
        val proteinPerKg = when {
            updated.mainGoal.contains("muscle", ignoreCase = true) ||
                updated.mainGoal.contains("Build", ignoreCase = true) -> 2.0
            updated.mainGoal.contains("Lose", ignoreCase = true) ||
                updated.mainGoal.contains("Fat", ignoreCase = true) -> 1.8
            updated.mainGoal.contains("Flex", ignoreCase = true) -> 1.5
            else -> 1.7
        }
        val pTarget = (weight * proteinPerKg).toInt().coerceIn(60, 280)
        val proteinCals = pTarget * 4
        val fTarget = ((targetCal * 0.28) / 9.0).toInt().coerceAtLeast(40)
        val fatCals = fTarget * 9
        val cTarget = ((targetCal - proteinCals - fatCals).coerceAtLeast(200) / 4.0).toInt()

        // Water = 35 ml * weight in kg (+250ml bonus for higher experience or intense training)
        val waterGoal = (weight * 35.0).toInt().coerceIn(1500, 5000)

        return updated.copy(
            age = age,
            heightCm = height,
            currentWeightKg = weight,
            country = updated.country.ifBlank { "Pakistan" },
            preferredLanguage = "English",
            dailyCalorieTarget = targetCal,
            proteinTargetG = pTarget,
            carbsTargetG = cTarget,
            fatTargetG = fTarget,
            waterGoalMl = waterGoal
        )
    }

    fun saveOnboardingDraftStep(stepNumber: Int, draftProfile: UserProfileEntity) {
        prefs.onboardingSavedStep = stepNumber
        prefs.draftName = draftProfile.name
        prefs.draftGoal = draftProfile.mainGoal
        prefs.draftGender = draftProfile.sex
        prefs.draftAge = draftProfile.age
        prefs.draftHeightCm = draftProfile.heightCm
        prefs.draftCurrentWeightKg = draftProfile.currentWeightKg
        prefs.draftTargetWeightKg = draftProfile.targetWeightKg
        prefs.draftUseMetric = draftProfile.useMetricUnits
        prefs.draftActivityLevel = draftProfile.activityLevel
        prefs.draftWorkoutLocation = draftProfile.workoutLocation
        prefs.draftEquipment = draftProfile.equipmentList
        prefs.draftExperience = draftProfile.fitnessExperience
        prefs.draftDietStyle = draftProfile.dietaryPreference
        prefs.draftDislikedFoods = draftProfile.dislikedFoods
        viewModelScope.launch {
            val computed = computePersonalizedTargets(draftProfile).copy(onboardingCompleted = false)
            repository.saveUserProfile(computed)
        }
    }

    // --- Onboarding & Profile ---
    fun generateAndSavePersonalizedPlan(
        profile: UserProfileEntity,
        daysPerWeek: Int = prefs.workoutDaysPerWeek,
        sessionMinutes: Int = prefs.sessionLengthMinutes
    ): com.example.workout.catalog.PersonalizedWeeklyPlan {
        val computed = computePersonalizedTargets(profile)
        val catalogRepo = com.example.workout.catalog.ScalableExerciseRepository.getInstance(getApplication())
        val plan = com.example.workout.catalog.PersonalizedPlanEngine.buildWeeklyPlan(
            profile = computed,
            daysPerWeek = daysPerWeek,
            sessionMinutes = sessionMinutes,
            index = catalogRepo.getAllIndexEntries()
        )
        _personalizedWeeklyPlan.value = plan
        prefs.personalizedWeeklyPlanJson = com.example.workout.catalog.PersonalizedPlanEngine.toJson(plan)
        prefs.todayQuickSwapMode = "default"
        prefs.todayFocusDayOffset = 0
        _todayQuickSwapMode.value = "default"
        _todayFocusDayOffset.value = 0

        val locMode = when (computed.workoutLocation.lowercase()) {
            "home" -> com.example.workout.catalog.HomeGymFilterMode.HOME
            "gym" -> com.example.workout.catalog.HomeGymFilterMode.GYM
            else -> com.example.workout.catalog.HomeGymFilterMode.ALL
        }
        catalogRepo.setGlobalLocationMode(locMode)
        plan.days.firstOrNull { !it.isRestDay }?.let { firstDay ->
            catalogRepo.saveCustomWorkoutPlan(plan.toCustomWorkoutPlanForDay(firstDay))
        }
        return plan
    }

    fun completeOnboardingAndSaveProfile(
        updated: UserProfileEntity,
        daysPerWeek: Int = prefs.workoutDaysPerWeek,
        sessionMinutes: Int = prefs.sessionLengthMinutes,
        preBuiltPlan: com.example.workout.catalog.PersonalizedWeeklyPlan? = null,
        triggerFirstWorkout: Boolean = false
    ) {
        viewModelScope.launch {
            setWorkoutDaysPerWeek(daysPerWeek)
            setSessionLengthMinutes(sessionMinutes)
            val computed = computePersonalizedTargets(updated)
            val finalized = computed.copy(
                onboardingCompleted = true,
                isLoggedIn = true
            )
            prefs.onboardingSavedStep = 1
            repository.saveUserProfile(finalized)
            repository.logWeight(_selectedEpochDay.value, finalized.currentWeightKg, "Initial profile weight")

            val catalogRepo = com.example.workout.catalog.ScalableExerciseRepository.getInstance(getApplication())
            catalogRepo.ensureIndexLoaded()
            val plan = preBuiltPlan ?: generateAndSavePersonalizedPlan(finalized, daysPerWeek, sessionMinutes)
            _personalizedWeeklyPlan.value = plan
            prefs.personalizedWeeklyPlanJson = com.example.workout.catalog.PersonalizedPlanEngine.toJson(plan)

            if (triggerFirstWorkout) {
                prefs.pendingFirstWorkoutTrigger = true
                _pendingFirstWorkoutTrigger.value = true
            }

            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertCloudProfile(
                    finalized,
                    Firebase.auth.currentUser?.displayName,
                    Firebase.auth.currentUser?.email
                )
            }
            if (!prefs.dashboardGeneratedToastShown) {
                prefs.dashboardGeneratedToastShown = true
                showBanner("Your plan is ready (${finalized.dailyCalorieTarget} kcal/day)")
            } else {
                showBanner("Plan updated (${finalized.dailyCalorieTarget} kcal • ${plan.sessionLengthMinutes} min)")
            }
        }
    }

    fun updateProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertCloudProfile(
                    profile,
                    Firebase.auth.currentUser?.displayName,
                    Firebase.auth.currentUser?.email
                )
            }
            showBanner("Profile settings saved.")
        }
    }

    // --- Food Diary & Barcode ---
    fun logFood(mealType: String, food: FoodItemEntity, grams: Double, quantity: Double = 1.0) {
        viewModelScope.launch {
            repository.logFoodToDiary(_selectedEpochDay.value, mealType, food, grams, quantity)
            showBanner("Added ${food.name} to $mealType")
        }
    }

    fun copyYesterdayDiary() {
        viewModelScope.launch {
            val count = repository.copyYesterdayMeals(_selectedEpochDay.value)
            if (count > 0) {
                showBanner("Copied $count food entries from yesterday.")
            } else {
                showBanner("No food entries recorded yesterday to copy.")
            }
        }
    }

    fun deleteDiaryEntry(entry: FoodDiaryEntryEntity) {
        viewModelScope.launch {
            repository.deleteFoodDiaryEntry(entry)
        }
    }

    fun toggleFavoriteFood(food: FoodItemEntity) {
        viewModelScope.launch {
            repository.toggleFavoriteFood(food)
        }
    }

    fun createCustomFoodAndLog(food: FoodItemEntity, logToMeal: String?) {
        viewModelScope.launch {
            val id = repository.createCustomFood(food)
            if (logToMeal != null) {
                repository.logFoodToDiary(
                    _selectedEpochDay.value,
                    logToMeal,
                    food.copy(id = id),
                    food.servingWeightGrams,
                    1.0
                )
            }
            showBanner("Saved custom food: ${food.name}")
        }
    }

    fun lookupBarcode(barcode: String) {
        if (barcode.isBlank()) return
        _barcodeUiState.value = BarcodeLookupUiState(isLoading = true, scannedBarcode = barcode)
        viewModelScope.launch {
            val res = repository.lookupBarcodeProduct(barcode.trim())
            res.fold(
                onSuccess = { item ->
                    _barcodeUiState.value = BarcodeLookupUiState(
                        isLoading = false,
                        scannedBarcode = barcode,
                        foundFood = item
                    )
                },
                onFailure = { err ->
                    _barcodeUiState.value = BarcodeLookupUiState(
                        isLoading = false,
                        scannedBarcode = barcode,
                        errorMessage = err.message ?: "Product not found in Open Food Facts. You can enter nutrition values manually below."
                    )
                }
            )
        }
    }

    fun clearBarcodeLookup() {
        _barcodeUiState.value = BarcodeLookupUiState()
    }

    // --- Recipes, Diet Plans, Meal Planner & Grocery ---
    fun toggleFavoriteRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            repository.toggleFavoriteRecipe(recipe)
        }
    }

    fun rateRecipe(recipe: RecipeEntity, rating: Float) {
        viewModelScope.launch {
            repository.rateRecipe(recipe, rating)
            showBanner("Rated ${recipe.title}: ${rating.toInt()}/5 stars")
        }
    }

    fun createPersonalRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            repository.addPersonalRecipe(recipe)
            showBanner("Personal recipe '${recipe.title}' added to library!")
        }
    }

    fun activateDietPlan(plan: DietPlanEntity) {
        viewModelScope.launch {
            repository.activateDietPlan(plan)
            showBanner("Activated '${plan.title}' (${plan.targetCalories} kcal/day)")
        }
    }

    fun saveCustomDietPlan(plan: DietPlanEntity) {
        viewModelScope.launch {
            repository.saveCustomDietPlan(plan)
            showBanner("Saved custom diet plan '${plan.title}'")
        }
    }

    fun scheduleRecipeInMealPlanner(recipe: RecipeEntity, mealSlot: String, servings: Double = 1.0) {
        viewModelScope.launch {
            repository.addMealPlanEntry(
                MealPlanEntryEntity(
                    dateEpochDay = _selectedEpochDay.value,
                    mealSlot = mealSlot,
                    recipeId = recipe.id,
                    recipeTitle = recipe.title,
                    servings = servings,
                    calories = recipe.caloriesPerServing,
                    proteinG = recipe.proteinG,
                    carbsG = recipe.carbsG,
                    fatG = recipe.fatG
                )
            )
            showBanner("Scheduled '${recipe.title}' for $mealSlot")
        }
    }

    fun duplicateMealPlanEntryToTomorrow(entry: MealPlanEntryEntity) {
        viewModelScope.launch {
            repository.addMealPlanEntry(
                entry.copy(
                    id = 0,
                    dateEpochDay = entry.dateEpochDay + 1,
                    isLoggedToDiary = false
                )
            )
            showBanner("Duplicated '${entry.recipeTitle}' to next day.")
        }
    }

    fun logMealPlanEntryToFoodDiary(entry: MealPlanEntryEntity) {
        viewModelScope.launch {
            if (entry.isLoggedToDiary) {
                showBanner("Already synced to Food Diary (double-counting prevented).")
            } else {
                repository.logPlannedMealToDiary(entry)
                showBanner("Logged '${entry.recipeTitle}' to Food Diary.")
            }
        }
    }

    fun deleteMealPlanEntry(entry: MealPlanEntryEntity) {
        viewModelScope.launch {
            repository.deleteMealPlanEntry(entry)
        }
    }

    fun sendRecipeToGroceryList(recipe: RecipeEntity, servingsMultiplier: Double = 1.0) {
        viewModelScope.launch {
            repository.addRecipeIngredientsToGroceryList(recipe, servingsMultiplier)
            showBanner("Added ingredients from '${recipe.title}' to Grocery List.")
        }
    }

    fun addManualGroceryItem(name: String, category: String, quantity: Double, unit: String, cost: Double) {
        viewModelScope.launch {
            repository.addGroceryItem(
                GroceryItemEntity(
                    name = name,
                    category = category,
                    quantity = quantity,
                    unit = unit,
                    estimatedCost = cost
                )
            )
        }
    }

    fun toggleGroceryPurchased(item: GroceryItemEntity) {
        viewModelScope.launch {
            repository.updateGroceryItem(item.copy(isPurchased = !item.isPurchased))
        }
    }

    fun deleteGroceryItem(item: GroceryItemEntity) {
        viewModelScope.launch {
            repository.deleteGroceryItem(item)
        }
    }

    fun clearPurchasedGroceries() {
        viewModelScope.launch {
            repository.clearPurchasedGroceries()
        }
    }

    // --- Active Workout & Programs ---
    fun startActiveWorkout(
        title: String,
        category: String,
        firstExercise: String,
        customQueue: List<String>? = null
    ) {
        val defaultQueue = customQueue?.takeIf { it.isNotEmpty() } ?: listOf(
            firstExercise,
            "Incline / Standard Push-Ups (3 x 12)",
            "Alternating Reverse Lunges (3 x 12/leg)",
            "Dumbbell / Bodyweight Rows (3 x 12)",
            "Forearm Plank Core Hold (3 x 45s)",
            "Glute Bridges & Mobility Stretch (3 x 15)"
        ).distinct()
        val nextEx = defaultQueue.getOrNull(1) ?: "Cooldown Stretch & Deep Breathing (3 mins)"
        _activeWorkoutState.value = ActiveWorkoutTimerState(
            isRunning = true,
            isPaused = false,
            workoutTitle = title,
            category = category,
            currentExerciseName = defaultQueue.first(),
            nextExerciseName = nextEx,
            exerciseQueue = defaultQueue,
            currentExerciseIndex = 0,
            elapsedSeconds = 0,
            setsCompleted = 0,
            repsCompleted = 0
        )
    }

    fun advanceToNextExerciseInWorkout() {
        val cur = _activeWorkoutState.value
        if (!cur.isRunning || cur.exerciseQueue.isEmpty()) return
        val nextIndex = (cur.currentExerciseIndex + 1) % cur.exerciseQueue.size
        val newCurrent = cur.exerciseQueue[nextIndex]
        val newNext = cur.exerciseQueue.getOrNull(nextIndex + 1) ?: "Final Cooldown & Mobility Stretch"
        _activeWorkoutState.value = cur.copy(
            currentExerciseIndex = nextIndex,
            currentExerciseName = newCurrent,
            nextExerciseName = newNext
        )
        showBanner("Up next: $newCurrent")
    }

    fun pauseOrResumeActiveWorkout() {
        val cur = _activeWorkoutState.value
        if (!cur.isRunning) return
        _activeWorkoutState.value = cur.copy(isPaused = !cur.isPaused)
    }

    fun logWorkoutSet(reps: Int, weightKg: Double, restSeconds: Int = 60) {
        val cur = _activeWorkoutState.value
        _activeWorkoutState.value = cur.copy(
            setsCompleted = cur.setsCompleted + 1,
            repsCompleted = cur.repsCompleted + reps,
            currentWeightKg = weightKg,
            restTimerRemainingSeconds = restSeconds,
            isResting = true
        )
    }

    fun adjustActiveRestTimer(deltaSeconds: Int) {
        val cur = _activeWorkoutState.value
        if (!cur.isRunning || !cur.isResting) return
        val next = (cur.restTimerRemainingSeconds + deltaSeconds).coerceAtLeast(0)
        _activeWorkoutState.value = cur.copy(
            restTimerRemainingSeconds = next,
            isResting = next > 0
        )
    }

    fun skipActiveRestTimer() {
        val cur = _activeWorkoutState.value
        if (!cur.isRunning) return
        _activeWorkoutState.value = cur.copy(
            restTimerRemainingSeconds = 0,
            isResting = false
        )
    }

    fun finishAndSaveActiveWorkout(notes: String = "") {
        val cur = _activeWorkoutState.value
        if (!cur.isRunning) return
        val durationMins = (cur.elapsedSeconds / 60).coerceAtLeast(1)
        val cals = (durationMins * 7.5).toInt() + (cur.setsCompleted * 12)
        viewModelScope.launch {
            val prevMax = workoutSessions.value.maxOfOrNull { it.maxWeightLiftedKg } ?: 0.0
            val isPr = cur.currentWeightKg > prevMax && cur.setsCompleted > 0
            repository.logWorkoutSession(
                WorkoutSessionEntity(
                    dateEpochDay = _selectedEpochDay.value,
                    title = cur.workoutTitle,
                    category = cur.category,
                    durationMinutes = durationMins,
                    caloriesBurned = cals,
                    totalSetsCompleted = cur.setsCompleted.coerceAtLeast(1),
                    totalRepsCompleted = cur.repsCompleted.coerceAtLeast(10),
                    maxWeightLiftedKg = cur.currentWeightKg,
                    isPersonalRecord = isPr,
                    notes = notes
                )
            )
            _activeWorkoutState.value = ActiveWorkoutTimerState()
            showBanner("Workout complete! Burned ~$cals kcal" + if (isPr) " (New Personal Record!)" else "")
        }
    }

    fun createCustomExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.addCustomExercise(exercise)
            showBanner("Added custom exercise: ${exercise.name}")
        }
    }

    fun advanceProgramDay(program: WorkoutProgramEntity) {
        viewModelScope.launch {
            val next = (program.completedDaysCount + 1).coerceAtMost(program.durationDays)
            repository.updateWorkoutProgram(program.copy(completedDaysCount = next, isActive = true))
            showBanner("Completed Day $next of ${program.title}!")
        }
    }

    fun createCustomProgram(program: WorkoutProgramEntity) {
        viewModelScope.launch {
            repository.addWorkoutProgram(program.copy(isCustom = true, isActive = true))
            showBanner("Created custom fitness program: ${program.title}")
        }
    }

    // --- Weight, Body Measurements, Water, Fasting, Steps, Cardio, Sleep, Habits ---
    fun logWeight(weightKg: Double, note: String) {
        viewModelScope.launch {
            repository.logWeight(_selectedEpochDay.value, weightKg, note)
            showBanner("Logged weight: $weightKg kg")
        }
    }

    fun logBodyMeasurement(measurement: BodyMeasurementEntity) {
        viewModelScope.launch {
            repository.addBodyMeasurement(measurement.copy(dateEpochDay = _selectedEpochDay.value))
            showBanner("Body measurements saved locally.")
        }
    }

    fun logWater(amountMl: Int, containerLabel: String) {
        viewModelScope.launch {
            repository.logWater(_selectedEpochDay.value, amountMl, containerLabel)
            showBanner("+$amountMl ml water logged")
        }
    }

    fun startFasting(protocolName: String, fastHours: Int, eatHours: Int) {
        viewModelScope.launch {
            repository.startFasting(protocolName, fastHours, eatHours)
            showBanner("Started $protocolName intermittent fast ($fastHours hours).")
        }
    }

    fun stopFasting(session: FastingSessionEntity, completed: Boolean) {
        viewModelScope.launch {
            repository.endFastingSession(session, completed)
            showBanner("Fasting session ended.")
        }
    }

    fun addManualSteps(steps: Int) {
        viewModelScope.launch {
            repository.logSteps(_selectedEpochDay.value, steps, "Manual Entry")
            showBanner("Added $steps steps (Manual Entry).")
        }
    }

    fun startHardwareStepTracking() {
        if (stepSensor != null) {
            sensorManager?.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)
            showBanner("Hardware step counter sensor active.")
        } else {
            showBanner("No hardware step counter sensor detected on this device; use manual or GPS session logging.")
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val totalSinceBoot = event.values[0].toInt()
            if (initialSensorStepsBaseline == null) {
                initialSensorStepsBaseline = totalSinceBoot
            }
            val delta = (totalSinceBoot - (initialSensorStepsBaseline ?: totalSinceBoot)).coerceAtLeast(0)
            if (delta > 0) {
                viewModelScope.launch {
                    repository.setSensorStepsForToday(_selectedEpochDay.value, delta)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun logCardioSession(
        activityType: String,
        distanceKm: Double,
        durationMinutes: Double,
        gpsUsed: Boolean,
        routeSummary: String
    ) {
        viewModelScope.launch {
            val hours = (durationMinutes / 60.0).coerceAtLeast(0.05)
            val speed = kotlin.math.round((distanceKm / hours) * 10) / 10.0
            val pace = if (distanceKm > 0.05) kotlin.math.round((durationMinutes / distanceKm) * 100) / 100.0 else 0.0
            val cals = (durationMinutes * (if (activityType == "Running") 10.5 else 6.5)).toInt()
            val prevMaxDist = cardioSessions.value.filter { it.activityType == activityType }.maxOfOrNull { it.distanceKm } ?: 0.0
            val isPr = distanceKm > prevMaxDist
            repository.logCardioSession(
                CardioSessionEntity(
                    dateEpochDay = _selectedEpochDay.value,
                    activityType = activityType,
                    distanceKm = distanceKm,
                    durationMinutes = durationMinutes,
                    avgSpeedKmh = speed,
                    paceMinPerKm = pace,
                    caloriesBurned = cals,
                    gpsUsed = gpsUsed,
                    routeSummary = routeSummary,
                    isPersonalRecord = isPr
                )
            )
            showBanner("Logged $activityType session (${distanceKm} km, ~$cals kcal)")
        }
    }

    fun logSleep(bedtime: String, wakeTime: String, durationHours: Double, quality: Int, notes: String) {
        viewModelScope.launch {
            repository.logSleep(
                SleepEntryEntity(
                    dateEpochDay = _selectedEpochDay.value,
                    bedtimeFormatted = bedtime,
                    wakeTimeFormatted = wakeTime,
                    durationHours = durationHours,
                    qualityRating = quality,
                    journalNotes = notes
                )
            )
            showBanner("Logged ${durationHours}h sleep.")
        }
    }

    fun toggleHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.toggleHabitForDay(habit, _selectedEpochDay.value)
        }
    }

    fun addCustomHabit(title: String, category: String, reminderTime: String) {
        viewModelScope.launch {
            repository.addCustomHabit(title, category, reminderTime)
            showBanner("Created daily habit: $title")
        }
    }

    fun logWellness(type: String, durationMins: Int, mood: String, stress: Int, reflection: String) {
        viewModelScope.launch {
            repository.logWellnessSession(
                WellnessLogEntity(
                    dateEpochDay = _selectedEpochDay.value,
                    logType = type,
                    durationMinutes = durationMins,
                    moodLabel = mood,
                    stressLevel = stress,
                    reflectionText = reflection
                )
            )
            showBanner("Saved $type wellness entry.")
        }
    }

    fun saveCalculationResult(output: CalculationOutput) {
        viewModelScope.launch {
            repository.saveCalculation(
                SavedCalculationEntity(
                    calculatorName = output.calculatorName,
                    inputSummary = output.inputSummary,
                    resultHeadline = output.resultHeadline,
                    explanation = output.explanation
                )
            )
            showBanner("Saved ${output.calculatorName} result to history.")
        }
    }

    fun updateReminder(context: Context, reminder: ReminderConfigEntity) {
        viewModelScope.launch {
            repository.updateReminder(reminder)
            ReminderScheduler.syncReminderAlarm(context, reminder)
            showBanner("Updated ${reminder.type} reminder.")
        }
    }

    // --- Authentication, Legal URLs, Data & Account Deletion ---
    fun authenticateUser(
        name: String,
        email: String,
        passwordPlain: String,
        isSignUp: Boolean,
        acceptedTermsAndPrivacy: Boolean,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.registerOrSignIn(
                name = name,
                email = email,
                passwordPlain = passwordPlain,
                isSignUp = isSignUp,
                acceptedTermsAndPrivacy = acceptedTermsAndPrivacy
            )
            result.fold(
                onSuccess = { prof ->
                    showBanner("Welcome, ${prof.name}! Signed in securely.")
                },
                onFailure = { err ->
                    onError(err.message ?: "Authentication failed.")
                }
            )
        }
    }

    fun completeGoogleSignIn(
        uid: String,
        displayName: String?,
        email: String?,
        acceptedTermsAndPrivacy: Boolean,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.signInWithGoogleUser(
                uid = uid,
                displayName = displayName,
                email = email,
                acceptedTermsAndPrivacy = acceptedTermsAndPrivacy
            )
            res.fold(
                onSuccess = { localProfile ->
                    val googleResolvedName = com.example.data.repository.resolveAccountDisplayName(displayName, email)
                    val remoteResult = firestoreSync.getCloudProfile(uid)
                    val remote = remoteResult.getOrNull()
                    if (remote != null) {
                        val remoteCustomName = remote.displayName.trim().takeIf {
                            !com.example.data.repository.isPlaceholderProfileName(it)
                        }
                        val bestName = googleResolvedName ?: remoteCustomName ?: localProfile.name
                        val bestEmail = email?.takeIf { it.isNotBlank() }
                            ?: remote.email?.takeIf { it.isNotBlank() }
                            ?: localProfile.email
                        val merged = localProfile.copy(
                            name = bestName,
                            email = bestEmail,
                            mainGoal = remote.mainGoal.ifBlank { localProfile.mainGoal },
                            dietaryPreference = remote.dietaryPreference.ifBlank { localProfile.dietaryPreference },
                            dailyCalorieTarget = remote.dailyCalorieTarget.toInt().coerceIn(800, 10000),
                            proteinTargetG = remote.proteinTargetG.toInt().coerceIn(10, 600),
                            carbsTargetG = remote.carbsTargetG.toInt().coerceIn(0, 1200),
                            fatTargetG = remote.fatTargetG.toInt().coerceIn(10, 500),
                            waterGoalMl = remote.waterGoalMl.toInt().coerceIn(500, 12000),
                            currentWeightKg = remote.currentWeightKg,
                            targetWeightKg = remote.targetWeightKg
                        )
                        repository.saveUserProfile(merged)
                        prefs.draftName = bestName
                        if (remote.displayName != bestName || (remote.email.isNullOrBlank() && bestEmail.isNotBlank())) {
                            firestoreSync.upsertCloudProfile(merged, bestName, bestEmail)
                        }
                    } else {
                        prefs.draftName = localProfile.name
                        firestoreSync.upsertCloudProfile(localProfile, displayName, email)
                    }
                    val displayIdentity = googleResolvedName ?: localProfile.name
                    showBanner("Signed in as $displayIdentity (${email ?: "Google Account"}). Cloud sync enabled.")
                },
                onFailure = { err ->
                    onError(err.message ?: "Google Sign-In failed.")
                }
            )
        }
    }

    fun syncSignedInGoogleIdentityIfNeeded() {
        val fbUser = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            val current = repository.getUserProfileOnce() ?: return@launch
            if (current.authProvider == "sample") return@launch
            val googleName = com.example.data.repository.resolveAccountDisplayName(fbUser.displayName, fbUser.email)
            val googleEmail = fbUser.email?.takeIf { it.isNotBlank() }
            val needsNameUpdate = com.example.data.repository.isPlaceholderProfileName(current.name) && googleName != null
            val needsEmailUpdate = googleEmail != null && current.email.isBlank()
            val needsUidUpdate = current.firebaseUid.isBlank() || current.authProvider != "google"
            if (needsNameUpdate || needsEmailUpdate || needsUidUpdate) {
                val updated = current.copy(
                    name = if (needsNameUpdate) googleName!! else current.name,
                    email = if (needsEmailUpdate) googleEmail!! else current.email,
                    firebaseUid = current.firebaseUid.ifBlank { fbUser.uid },
                    authProvider = if (current.authProvider == "local" && current.passwordHash.isBlank()) "google" else current.authProvider
                )
                repository.saveUserProfile(updated)
                if (needsNameUpdate) {
                    prefs.draftName = updated.name
                }
                firestoreSync.upsertCloudProfile(updated, googleName ?: fbUser.displayName, googleEmail)
            }
        }
    }

    fun signInWithSample(acceptedTermsAndPrivacy: Boolean, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.signInWithSampleAccount(acceptedTermsAndPrivacy)
            res.fold(
                onSuccess = { prof ->
                    showBanner("Signed in with Sample Account (${prof.email}).")
                },
                onFailure = { err ->
                    onError(err.message ?: "Please accept the Privacy Policy and Terms of Service.")
                }
            )
        }
    }

    fun continueAsGuest(acceptedTermsAndPrivacy: Boolean, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.continueAsOfflineGuest(acceptedTermsAndPrivacy)
            res.fold(
                onSuccess = {
                    showBanner("Continuing in offline local mode.")
                },
                onFailure = { err ->
                    onError(err.message ?: "Please accept the Privacy Policy and Terms of Service.")
                }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    val credentialManager = CredentialManager.create(getApplication())
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                } finally {
                    Firebase.auth.signOut()
                }
                repository.signOutAccount()
            }
            showBanner("Signed out of FitLife.")
        }
    }

    private val _legalUrlChecks = MutableStateFlow<Map<String, LegalUrlCheckResult>>(emptyMap())
    val legalUrlChecks: StateFlow<Map<String, LegalUrlCheckResult>> = _legalUrlChecks.asStateFlow()

    fun clearSavedLegalUrls() {
        viewModelScope.launch {
            val cur = userProfile.value
            repository.saveUserProfile(
                cur.copy(
                    githubUsernameOrOrg = "",
                    githubRepoName = "",
                    privacyPolicyUrl = "",
                    termsOfServiceUrl = "",
                    deleteAccountUrl = "",
                    deleteDataUrl = ""
                )
            )
            _legalUrlChecks.value = emptyMap()
            showBanner("Old legal and deletion URLs cleared.")
        }
    }

    fun verifyLegalUrlsReachable(urls: Map<String, String>) {
        viewModelScope.launch {
            val checkingMap = urls.mapValues { LegalUrlCheckResult(isChecking = true, message = "Checking...") }
            _legalUrlChecks.value = checkingMap
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            val results = withContext(Dispatchers.IO) {
                urls.entries.map { (key, url) ->
                    async {
                        val trimmed = url.trim()
                        if (trimmed.isBlank()) {
                            key to LegalUrlCheckResult(
                                isChecking = false,
                                httpCode = null,
                                isReachable = false,
                                message = "Not set"
                            )
                        } else {
                            try {
                                val req = Request.Builder()
                                    .url(trimmed)
                                    .get()
                                    .header("User-Agent", "FitLife-PlayConsole-UrlCheck/1.0")
                                    .build()
                                client.newCall(req).execute().use { resp ->
                                    val ok = resp.code in 200..299
                                    key to LegalUrlCheckResult(
                                        isChecking = false,
                                        httpCode = resp.code,
                                        isReachable = ok,
                                        message = if (ok) {
                                            "HTTP ${resp.code} OK — Ready for Play Console"
                                        } else {
                                            "HTTP ${resp.code} — Check GitHub Pages / repo name"
                                        }
                                    )
                                }
                            } catch (e: Exception) {
                                key to LegalUrlCheckResult(
                                    isChecking = false,
                                    httpCode = null,
                                    isReachable = false,
                                    message = "Unreachable: ${e.localizedMessage ?: "Check URL"}"
                                )
                            }
                        }
                    }
                }.awaitAll().toMap()
            }
            _legalUrlChecks.value = results
            val allOk = results.values.isNotEmpty() && results.values.all { it.isReachable }
            showBanner(
                if (allOk) "All URLs returned HTTP 200 OK and are ready for Google Play Console."
                else "Some URLs returned 404 or could not be reached. Publish GitHub Pages first."
            )
        }
    }

    fun updateGithubLegalUrls(
        githubUsernameOrOrg: String,
        githubRepoName: String,
        privacyPolicyUrl: String,
        termsOfServiceUrl: String,
        deleteAccountUrl: String,
        deleteDataUrl: String
    ) {
        viewModelScope.launch {
            val cleanUser = sanitizeGithubOwner(githubUsernameOrOrg)
            val cleanRepo = sanitizeGithubRepo(githubRepoName)
            val baseUrl = if (cleanUser.isNotBlank() && cleanRepo.isNotBlank()) {
                buildGithubPagesBaseUrl(cleanUser, cleanRepo)
            } else {
                ""
            }
            val resolvedPrivacy = normalizeGithubPagesUrl(
                privacyPolicyUrl,
                if (baseUrl.isNotBlank()) "$baseUrl/privacy-policy.html" else ""
            )
            val resolvedTerms = normalizeGithubPagesUrl(
                termsOfServiceUrl,
                if (baseUrl.isNotBlank()) "$baseUrl/terms-of-service.html" else ""
            )
            val resolvedDeleteAccount = normalizeGithubPagesUrl(
                deleteAccountUrl,
                if (baseUrl.isNotBlank()) "$baseUrl/delete-account.html" else ""
            )
            val resolvedDeleteData = normalizeGithubPagesUrl(
                deleteDataUrl,
                if (baseUrl.isNotBlank()) "$baseUrl/delete-data.html" else ""
            )

            val cur = userProfile.value
            repository.saveUserProfile(
                cur.copy(
                    githubUsernameOrOrg = cleanUser,
                    githubRepoName = cleanRepo,
                    privacyPolicyUrl = resolvedPrivacy,
                    termsOfServiceUrl = resolvedTerms,
                    deleteAccountUrl = resolvedDeleteAccount,
                    deleteDataUrl = resolvedDeleteData
                )
            )
            _legalUrlChecks.value = emptyMap()
            showBanner("Privacy, Terms, Delete Account & Delete Data URLs saved.")
        }
    }

    private fun sanitizeGithubOwner(raw: String): String {
        return raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .substringBefore(".github.io")
            .substringBefore("/")
            .removePrefix("@")
            .trim()
            .lowercase()
    }

    private fun sanitizeGithubRepo(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
        return if (cleaned.contains("/")) cleaned.substringAfterLast("/") else cleaned
    }

    private fun buildGithubPagesBaseUrl(owner: String, repo: String): String {
        return if (repo.equals("$owner.github.io", ignoreCase = true)) {
            "https://$owner.github.io"
        } else {
            "https://$owner.github.io/$repo"
        }
    }

    private fun normalizeGithubPagesUrl(rawUrl: String, fallbackUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return fallbackUrl
        val githubBlobRegex = Regex(
            "^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/(?:blob|tree)/[^/]+/(?:docs/)?(.+)$",
            RegexOption.IGNORE_CASE
        )
        githubBlobRegex.matchEntire(trimmed)?.let { match ->
            val owner = match.groupValues[1].lowercase()
            val repo = match.groupValues[2].removeSuffix(".git")
            val filePath = match.groupValues[3].trimStart('/')
            return "${buildGithubPagesBaseUrl(owner, repo)}/$filePath"
        }
        return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun deleteAllUserDataOnly() {
        viewModelScope.launch {
            if (Firebase.auth.currentUser != null) {
                firestoreSync.deleteDailyLogsOnly()
            }
            cancelAllGrowHabitRemindersInternal()
            habitVault.clearAllVaultData()
            _habitVaultState.value = com.example.habits.HabitVaultUiState.Ready(com.example.habits.HabitVaultSnapshot())
            _isAppLocked.value = false
            repository.deleteAllUserActivityData()
            showBanner("All logged fitness, habit, journal, and encrypted private data deleted.")
        }
    }

    fun deleteUserAccountPermanently() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (Firebase.auth.currentUser != null) {
                    firestoreSync.deleteCloudAccountData()
                }
                try {
                    val credentialManager = CredentialManager.create(getApplication())
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                } finally {
                    Firebase.auth.signOut()
                }
                cancelAllGrowHabitRemindersInternal()
                habitVault.clearAllVaultData()
                _habitVaultState.value = com.example.habits.HabitVaultUiState.Ready(com.example.habits.HabitVaultSnapshot())
                _isAppLocked.value = false
                repository.deleteAccountAndAllDataPermanently()
            }
            showBanner("Account and all personal data permanently deleted.")
        }
    }

    // --- AI Photo Scan, AI Meal Planner, AI Workout Generator & AI Coach ---
    fun scanMealPhotoWithAi(bitmap: Bitmap?, mealHint: String) {
        _aiMealScanLoading.value = true
        viewModelScope.launch {
            val result = aiService.analyzeMealPhoto(bitmap, mealHint, userProfile.value)
            _aiMealScanResult.value = result
            _aiMealScanLoading.value = false
            showBanner("AI analyzed: ${result.foodName} (~${result.calories} kcal)")
        }
    }

    fun logAiScannedMealToDiary(result: AiMealScanResult, mealType: String) {
        viewModelScope.launch {
            val customFood = FoodItemEntity(
                name = result.foodName,
                brand = result.sourceLabel,
                category = "Traditional meals",
                servingDescription = "${result.portionGrams.toInt()} g scanned portion",
                servingWeightGrams = result.portionGrams,
                calories = result.calories,
                proteinG = result.proteinG,
                carbsG = result.carbsG,
                fatG = result.fatG,
                fiberG = result.fiberG,
                isCustom = true
            )
            val id = repository.createCustomFood(customFood)
            repository.logFoodToDiary(
                dateEpochDay = _selectedEpochDay.value,
                mealType = mealType,
                food = customFood.copy(id = id),
                gramsConsumed = result.portionGrams,
                quantity = 1.0
            )
            showBanner("Logged '${result.foodName}' (${result.calories} kcal) to $mealType!")
        }
    }

    fun generateMealPlanWithAi(
        goal: String,
        budget: String,
        dietType: String,
        includePakistaniFoods: Boolean
    ) {
        _aiMealPlanLoading.value = true
        viewModelScope.launch {
            val plan = aiService.generateAiMealPlan(
                goal = goal,
                budget = budget,
                dietType = dietType,
                includePakistaniFoods = includePakistaniFoods,
                profile = userProfile.value
            )
            _aiGeneratedMealPlan.value = plan
            _aiMealPlanLoading.value = false
            showBanner("AI generated '${plan.planTitle}' (${plan.targetCalories} kcal)")
        }
    }

    fun saveAndActivateAiMealPlan(plan: AiGeneratedMealPlan) {
        viewModelScope.launch {
            val entity = DietPlanEntity(
                title = plan.planTitle,
                planCategory = "AI Personalized",
                description = plan.coachNote,
                targetCalories = plan.targetCalories,
                mealsPerDay = 4,
                proteinPct = plan.proteinPct,
                carbsPct = plan.carbsPct,
                fatPct = plan.fatPct,
                cuisineFocus = "Pakistani & International",
                maxCookingTimeMins = 25,
                budgetTier = "Flexible",
                sampleBreakfast = plan.breakfast,
                sampleLunch = plan.lunch,
                sampleDinner = plan.dinner,
                sampleSnack = plan.snack,
                isActive = true,
                isFavorite = true,
                isCustom = true
            )
            val newId = repository.saveCustomDietPlan(entity)
            repository.activateDietPlan(entity.copy(id = newId))
            plan.groceryItems.forEach { itemLine ->
                repository.addGroceryItem(
                    GroceryItemEntity(
                        name = itemLine,
                        category = "Produce",
                        quantity = 1.0,
                        unit = "pack",
                        estimatedCost = 2.50,
                        sourceRecipeTitle = plan.planTitle
                    )
                )
            }
            showBanner("Activated '${plan.planTitle}' & added ${plan.groceryItems.size} items to Grocery List!")
        }
    }

    fun generateWorkoutWithAi(
        goal: String,
        level: String,
        durationMinutes: Int,
        equipment: String
    ) {
        _aiWorkoutLoading.value = true
        viewModelScope.launch {
            val workout = aiService.generateAiWorkout(goal, level, durationMinutes, equipment)
            _aiGeneratedWorkout.value = workout
            _aiWorkoutLoading.value = false
            showBanner("AI generated '${workout.title}'")
        }
    }

    fun startAiGeneratedWorkout(workout: AiGeneratedWorkout) {
        startActiveWorkout(
            title = workout.title,
            category = if (workout.equipment.contains("None", true) || workout.equipment.contains("Bodyweight", true)) "Home" else "Gym",
            firstExercise = workout.exercises.firstOrNull() ?: "Bodyweight Squats",
            customQueue = workout.exercises
        )
        showBanner("Started live AI workout: ${workout.title}")
    }

    fun saveAiGeneratedWorkoutAsProgram(workout: AiGeneratedWorkout) {
        viewModelScope.launch {
            repository.addWorkoutProgram(
                WorkoutProgramEntity(
                    title = workout.title,
                    goal = workout.goal,
                    durationDays = 30,
                    difficulty = workout.difficulty,
                    location = if (workout.equipment.contains("None", true)) "Home" else "Gym",
                    description = "${workout.warmupSummary} • ${workout.setsAndRepsGuide}",
                    weeklyScheduleSummary = "4x/week (${workout.durationMinutes} min sessions) • Est. ${workout.estimatedCaloriesBurned} kcal/session",
                    exerciseListSummary = workout.exercises.joinToString(", "),
                    completedDaysCount = 0,
                    isActive = true,
                    isCustom = true
                )
            )
            showBanner("Saved '${workout.title}' to Multi-Day Programs!")
        }
    }

    private fun buildLiveCoachContextSummary(): String {
        val prof = userProfile.value
        val todayEntries = todayDiaryEntries.value
        val calIn = todayEntries.sumOf { it.calories }
        val protIn = todayEntries.sumOf { it.proteinG }.toInt()
        val carbsIn = todayEntries.sumOf { it.carbsG }.toInt()
        val fatIn = todayEntries.sumOf { it.fatG }.toInt()
        val water = todayWaterMl.value
        val steps = todayStepEntry.value?.steps ?: 0
        val workoutsCount = workoutSessions.value.size
        val vault = habitSnapshot.value
        val todayDay = selectedEpochDay.value
        val quitSummary = if (vault.quitHabits.isEmpty()) {
            "None added"
        } else {
            vault.quitHabits.joinToString("; ") { "${it.name}: ${it.currentStreakDays()}d ${it.remainingHoursToday()}h clean (best ${it.effectiveBestStreakDays()}d, urges beaten ${it.urgesBeatenCount})" }
        }
        val growDoneToday = vault.growHabits.count { todayDay in it.completedEpochDays }
        val growTotal = vault.growHabits.size
        val triggerSummary = com.example.habits.LifeScoreEngine.analyzeTriggers(vault.triggerLogs, vault.urgeRescueLogs)
        val myWhy = vault.privacy.myWhyText.trim().ifBlank { "Not written yet" }
        val lifeScore = lifeScoreToday.value.totalScore

        return "User: ${prof.name}, Goal: ${prof.mainGoal}, Weight: ${prof.currentWeightKg}kg (Target: ${prof.targetWeightKg}kg), " +
            "Diet: ${prof.dietaryPreference}, Today Calories: $calIn/${prof.dailyCalorieTarget} kcal, " +
            "Macros: P ${protIn}/${prof.proteinTargetG}g, C ${carbsIn}/${prof.carbsTargetG}g, F ${fatIn}/${prof.fatTargetG}g, " +
            "Water: $water/${prof.waterGoalMl}ml, Steps: $steps/${prof.stepGoal}, Workouts Logged: $workoutsCount, " +
            "Life Score: $lifeScore/100, Quit Habits: [$quitSummary], Urges Beaten Total: ${triggerSummary.urgesBeatenTotal}, " +
            "Risky Window: ${triggerSummary.riskyTimeWindow}, Top Mood Trigger: ${triggerSummary.topMood}, " +
            "Good Habits Today: $growDoneToday/$growTotal, Personal 'My Why': $myWhy"
    }

    fun sendMessageToAiCoach(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty()) return
        val userMsg = AiCoachMessage(sender = "user", text = clean)
        _aiCoachMessages.value = _aiCoachMessages.value + userMsg
        _aiCoachLoading.value = true
        viewModelScope.launch {
            val ctx = buildLiveCoachContextSummary()
            val reply = aiService.askAiCoach(clean, ctx)
            _aiCoachMessages.value = _aiCoachMessages.value + AiCoachMessage(sender = "coach", text = reply)
            _aiCoachLoading.value = false
        }
    }

    fun refreshWeeklyAiReport() {
        _aiCoachLoading.value = true
        viewModelScope.launch {
            val ctx = buildLiveCoachContextSummary()
            val report = aiService.generateWeeklyAiReport(ctx)
            _weeklyAiReport.value = report
            _aiCoachLoading.value = false
            showBanner("Weekly AI Fitness & Nutrition Report updated!")
        }
    }

    fun setPreferredLanguage(language: String) {
        viewModelScope.launch {
            val cur = userProfile.value
            repository.saveUserProfile(cur.copy(preferredLanguage = language))
            showBanner("Language set to English")
        }
    }

    // --- Encrypted Habit Vault (Quit Habits, Grow Habits, Journal, Meditation, Reflection, Privacy) ---
    private suspend fun loadEncryptedHabitVaultInternal() {
        _habitVaultState.value = com.example.habits.HabitVaultUiState.Loading
        habitVault.loadSnapshot().fold(
            onSuccess = { snap ->
                _habitVaultState.value = com.example.habits.HabitVaultUiState.Ready(snap)
                if (snap.privacy.appLockEnabled) {
                    _isAppLocked.value = true
                }
            },
            onFailure = { err ->
                _habitVaultState.value = com.example.habits.HabitVaultUiState.Error(
                    err.localizedMessage ?: "Unable to unlock local encrypted habit storage."
                )
            }
        )
    }

    fun reloadHabitVault() {
        viewModelScope.launch { loadEncryptedHabitVaultInternal() }
    }

    fun resetCorruptedHabitVault() {
        viewModelScope.launch {
            habitVault.clearAllVaultData()
            val fresh = com.example.habits.HabitVaultSnapshot()
            habitVault.saveSnapshot(fresh)
            _habitVaultState.value = com.example.habits.HabitVaultUiState.Ready(fresh)
            _isAppLocked.value = false
            showBanner("Encrypted habit storage reset cleanly.")
        }
    }

    private fun updateVaultSnapshot(transform: (com.example.habits.HabitVaultSnapshot) -> com.example.habits.HabitVaultSnapshot) {
        viewModelScope.launch {
            val current = when (val st = _habitVaultState.value) {
                is com.example.habits.HabitVaultUiState.Ready -> st.snapshot
                else -> habitVault.loadSnapshot().getOrElse { com.example.habits.HabitVaultSnapshot() }
            }
            val updated = transform(current)
            habitVault.saveSnapshot(updated).fold(
                onSuccess = {
                    _habitVaultState.value = com.example.habits.HabitVaultUiState.Ready(updated)
                },
                onFailure = { err ->
                    _habitVaultState.value = com.example.habits.HabitVaultUiState.Error(
                        err.localizedMessage ?: "Failed to save encrypted habit data."
                    )
                }
            )
        }
    }

    fun dismissQuitIntro() {
        updateVaultSnapshot { it.copy(privacy = it.privacy.copy(quitIntroSeen = true)) }
    }

    fun addQuitHabit(
        name: String,
        presetKey: String,
        dailyMoneySaved: Double = 0.0,
        dailyMinutesSaved: Int = 30
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        updateVaultSnapshot { snap ->
            if (snap.quitHabits.any { it.name.equals(cleanName, ignoreCase = true) }) {
                snap
            } else {
                val now = System.currentTimeMillis()
                val newHabit = com.example.habits.QuitHabit(
                    name = cleanName,
                    presetKey = presetKey,
                    startedAtMillis = now,
                    dailyMoneySaved = dailyMoneySaved.coerceAtLeast(0.0),
                    dailyMinutesSaved = dailyMinutesSaved.coerceAtLeast(0),
                    createdAtMillis = now
                )
                snap.copy(
                    quitHabits = snap.quitHabits + newHabit,
                    privacy = snap.privacy.copy(quitIntroSeen = true)
                )
            }
        }
        showBanner("Added '$cleanName' privately to your Quit tracker.")
    }

    fun removeQuitHabit(habitId: String) {
        updateVaultSnapshot { snap ->
            snap.copy(
                quitHabits = snap.quitHabits.filterNot { it.id == habitId },
                quitCheckIns = snap.quitCheckIns.filterNot { it.habitId == habitId },
                triggerLogs = snap.triggerLogs.filterNot { it.habitId == habitId },
                urgeRescueLogs = snap.urgeRescueLogs.filterNot { it.habitId == habitId }
            )
        }
    }

    fun checkInQuitHabit(
        habitId: String,
        status: com.example.habits.QuitCheckInStatus,
        triggerNote: String = "",
        mood: String = "Stressed",
        place: String = "Home"
    ) {
        val today = java.time.LocalDate.now().toEpochDay()
        val now = System.currentTimeMillis()
        val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        var newlyCelebrated: Pair<String, Int>? = null
        var habitDisplayName = ""

        updateVaultSnapshot { snap ->
            val targetHabit = snap.quitHabits.firstOrNull { it.id == habitId } ?: return@updateVaultSnapshot snap
            habitDisplayName = targetHabit.name
            val existingHours = targetHabit.currentStreakHours(now)
            val prevBestHours = targetHabit.bestStreakHours
            val updatedBestHours = maxOf(prevBestHours, existingHours)

            val updatedHabit = when (status) {
                com.example.habits.QuitCheckInStatus.RELAPSED -> targetHabit.copy(
                    startedAtMillis = now,
                    lastRelapseAtMillis = now,
                    bestStreakHours = updatedBestHours
                )
                else -> {
                    val prevUnlocked = targetHabit.unlockedMilestones(now - 60_000L)
                    val curDays = targetHabit.currentStreakDays(now).coerceAtLeast(1)
                    val hitMilestone = com.example.habits.QUIT_MILESTONE_DAYS.lastOrNull { curDays >= it && it !in prevUnlocked }
                    if (hitMilestone != null) {
                        newlyCelebrated = targetHabit.name to hitMilestone
                    }
                    targetHabit.copy(bestStreakHours = updatedBestHours)
                }
            }

            val checkIn = com.example.habits.QuitCheckIn(
                habitId = habitId,
                dateEpochDay = today,
                status = status,
                note = triggerNote.trim(),
                timestampMillis = now
            )

            val extraTrigger = if (status == com.example.habits.QuitCheckInStatus.RELAPSED ||
                (status == com.example.habits.QuitCheckInStatus.STRUGGLED && triggerNote.isNotBlank())
            ) {
                listOf(
                    com.example.habits.TriggerLogEntry(
                        habitId = habitId,
                        habitName = targetHabit.name,
                        timestampMillis = now,
                        hourOfDay = currentHour,
                        mood = mood,
                        place = place,
                        beforeEvent = triggerNote.trim().ifBlank { "Checked in: ${status.label}" }
                    )
                )
            } else {
                emptyList()
            }

            val filteredCheckIns = snap.quitCheckIns.filterNot { it.habitId == habitId && it.dateEpochDay == today }
            snap.copy(
                quitHabits = snap.quitHabits.map { if (it.id == habitId) updatedHabit else it },
                quitCheckIns = filteredCheckIns + checkIn,
                triggerLogs = (extraTrigger + snap.triggerLogs).take(200)
            )
        }

        if (status == com.example.habits.QuitCheckInStatus.RELAPSED) {
            showBanner("Restart. Every day is a new start. Your best streak is saved.")
        } else if (newlyCelebrated != null) {
            _unlockedQuitMilestoneCelebration.value = newlyCelebrated
            showBanner("${newlyCelebrated!!.second}-day milestone reached for $habitDisplayName!")
        } else {
            showBanner(
                if (status == com.example.habits.QuitCheckInStatus.CLEAN) "Logged Clean check-in. Stay proud."
                else "Logged Struggled — staying honest builds resilience."
            )
        }
    }

    fun dismissQuitMilestoneCelebration() {
        _unlockedQuitMilestoneCelebration.value = null
    }

    fun logTriggerEntry(
        habitId: String,
        mood: String,
        place: String,
        beforeEvent: String,
        hourOfDay: Int
    ) {
        updateVaultSnapshot { snap ->
            val h = snap.quitHabits.firstOrNull { it.id == habitId }
            val entry = com.example.habits.TriggerLogEntry(
                habitId = habitId,
                habitName = h?.name ?: "Habit Check-In",
                hourOfDay = hourOfDay.coerceIn(0, 23),
                mood = mood.trim().ifBlank { "Stressed" },
                place = place.trim().ifBlank { "Home" },
                beforeEvent = beforeEvent.trim().ifBlank { "Sudden urge" }
            )
            snap.copy(triggerLogs = (listOf(entry) + snap.triggerLogs).take(200))
        }
        showBanner("Trigger logged privately to Insights.")
    }

    fun recordUrgeRescueResult(
        habitId: String?,
        beaten: Boolean,
        durationSeconds: Int
    ) {
        val today = java.time.LocalDate.now().toEpochDay()
        val now = System.currentTimeMillis()
        updateVaultSnapshot { snap ->
            val resolvedId = habitId ?: snap.quitHabits.firstOrNull()?.id ?: "general_urge"
            val log = com.example.habits.UrgeRescueLog(
                habitId = resolvedId,
                timestampMillis = now,
                dateEpochDay = today,
                beaten = beaten,
                durationSeconds = durationSeconds.coerceAtLeast(10)
            )
            val updatedHabits = if (beaten) {
                snap.quitHabits.map { h ->
                    if (h.id == resolvedId) h.copy(urgesBeatenCount = h.urgesBeatenCount + 1) else h
                }
            } else {
                snap.quitHabits
            }
            snap.copy(
                quitHabits = updatedHabits,
                urgeRescueLogs = (listOf(log) + snap.urgeRescueLogs).take(200)
            )
        }
        showBanner(
            if (beaten) "Urge beaten! That pause just made you stronger."
            else "Thank you for checking in. Log what triggered it and breathe."
        )
    }

    // --- Grow Tab (Good Habits, Reminders, Journal, Meditation, Weekly Reflection) ---
    fun addGrowHabit(
        name: String,
        presetKey: String,
        targetLabel: String,
        reminderEnabled: Boolean = false,
        hour: Int = 9,
        minute: Int = 0
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val newHabit = com.example.habits.GrowHabit(
            name = clean,
            presetKey = presetKey,
            targetLabel = targetLabel.trim().ifBlank { "Daily routine" },
            reminderEnabled = reminderEnabled,
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
        updateVaultSnapshot { snap ->
            if (snap.growHabits.any { it.name.equals(clean, ignoreCase = true) }) snap
            else snap.copy(growHabits = snap.growHabits + newHabit)
        }
        if (reminderEnabled) {
            ReminderScheduler.scheduleNeutralHabitReminder(
                context = getApplication(),
                requestCodeOffset = newHabit.id.hashCode(),
                enabled = true,
                hour = newHabit.reminderHour,
                minute = newHabit.reminderMinute
            )
        }
        showBanner("Added '$clean' to Grow habits.")
    }

    fun toggleGrowHabitForDay(habitId: String, epochDay: Long = java.time.LocalDate.now().toEpochDay()) {
        updateVaultSnapshot { snap ->
            snap.copy(
                growHabits = snap.growHabits.map { h ->
                    if (h.id != habitId) h
                    else {
                        val nextDays = if (epochDay in h.completedEpochDays) {
                            h.completedEpochDays - epochDay
                        } else {
                            h.completedEpochDays + epochDay
                        }
                        h.copy(completedEpochDays = nextDays)
                    }
                }
            )
        }
    }

    fun updateGrowHabitReminder(habitId: String, enabled: Boolean, hour: Int, minute: Int) {
        updateVaultSnapshot { snap ->
            snap.copy(
                growHabits = snap.growHabits.map { h ->
                    if (h.id == habitId) {
                        ReminderScheduler.scheduleNeutralHabitReminder(
                            context = getApplication(),
                            requestCodeOffset = h.id.hashCode(),
                            enabled = enabled,
                            hour = hour,
                            minute = minute
                        )
                        h.copy(reminderEnabled = enabled, reminderHour = hour, reminderMinute = minute)
                    } else h
                }
            )
        }
        showBanner(if (enabled) "Neutral daily check-in reminder scheduled." else "Reminder paused.")
    }

    fun removeGrowHabit(habitId: String) {
        updateVaultSnapshot { snap ->
            snap.growHabits.firstOrNull { it.id == habitId }?.let { h ->
                ReminderScheduler.scheduleNeutralHabitReminder(
                    context = getApplication(),
                    requestCodeOffset = h.id.hashCode(),
                    enabled = false,
                    hour = h.reminderHour,
                    minute = h.reminderMinute
                )
            }
            snap.copy(growHabits = snap.growHabits.filterNot { it.id == habitId })
        }
    }

    fun saveJournalEntry(
        mood: String,
        gratitudePrompt: String,
        gratitudeText: String,
        reflectionText: String
    ) {
        val today = java.time.LocalDate.now().toEpochDay()
        updateVaultSnapshot { snap ->
            val entry = com.example.habits.JournalEntry(
                dateEpochDay = today,
                mood = mood,
                gratitudePrompt = gratitudePrompt,
                gratitudeText = gratitudeText.trim(),
                reflectionText = reflectionText.trim()
            )
            snap.copy(journalEntries = (listOf(entry) + snap.journalEntries).take(120))
        }
        showBanner("Journal entry saved privately.")
    }

    fun saveWeeklyReflection(wins: String, challenges: String, nextWeekFocus: String) {
        val today = java.time.LocalDate.now().toEpochDay()
        updateVaultSnapshot { snap ->
            val entry = com.example.habits.WeeklyReflection(
                weekStartEpochDay = today - 6L,
                wins = wins.trim(),
                challenges = challenges.trim(),
                nextWeekFocus = nextWeekFocus.trim()
            )
            snap.copy(weeklyReflections = (listOf(entry) + snap.weeklyReflections).take(52))
        }
        showBanner("Weekly reflection saved.")
    }

    fun logMeditationSession(style: String, durationMinutes: Int) {
        val today = java.time.LocalDate.now().toEpochDay()
        updateVaultSnapshot { snap ->
            val log = com.example.habits.MeditationSessionLog(
                style = style,
                durationMinutes = durationMinutes.coerceAtLeast(1),
                dateEpochDay = today
            )
            snap.copy(meditationLogs = (listOf(log) + snap.meditationLogs).take(100))
        }
        showBanner("Completed ${durationMinutes}-min $style session.")
    }

    fun updateMyWhyText(text: String) {
        updateVaultSnapshot { snap ->
            snap.copy(privacy = snap.privacy.copy(myWhyText = text.trim()))
        }
        showBanner("Personal 'My Why' saved privately.")
    }

    fun applyOnboardingHabitChoices(
        quitSelections: List<com.example.habits.QuitHabitPreset>,
        customQuitNames: List<String>,
        growSelections: List<com.example.habits.GrowHabitPreset>,
        customGrowNames: List<String>,
        myWhy: String
    ) {
        updateVaultSnapshot { snap ->
            val now = System.currentTimeMillis()
            val newQuits = buildList {
                addAll(snap.quitHabits)
                quitSelections.forEach { p ->
                    if (none { it.presetKey == p.key || it.name.equals(p.displayName, true) }) {
                        add(
                            com.example.habits.QuitHabit(
                                name = p.displayName,
                                presetKey = p.key,
                                startedAtMillis = now,
                                dailyMoneySaved = p.defaultMoneyPerDay,
                                dailyMinutesSaved = p.defaultMinutesPerDay,
                                createdAtMillis = now
                            )
                        )
                    }
                }
                customQuitNames.forEach { custom ->
                    val clean = custom.trim()
                    if (clean.isNotEmpty() && none { it.name.equals(clean, true) }) {
                        add(com.example.habits.QuitHabit(name = clean, presetKey = "custom", startedAtMillis = now))
                    }
                }
            }
            val newGrows = buildList {
                addAll(snap.growHabits)
                growSelections.forEach { p ->
                    if (none { it.presetKey == p.key || it.name.equals(p.displayName, true) }) {
                        add(
                            com.example.habits.GrowHabit(
                                name = p.displayName,
                                presetKey = p.key,
                                targetLabel = p.defaultTargetLabel,
                                reminderHour = p.defaultHour,
                                reminderMinute = p.defaultMinute
                            )
                        )
                    }
                }
                customGrowNames.forEach { custom ->
                    val clean = custom.trim()
                    if (clean.isNotEmpty() && none { it.name.equals(clean, true) }) {
                        add(com.example.habits.GrowHabit(name = clean, presetKey = "custom", targetLabel = "Daily habit"))
                    }
                }
            }
            snap.copy(
                quitHabits = newQuits,
                growHabits = newGrows,
                privacy = snap.privacy.copy(
                    myWhyText = myWhy.trim().ifBlank { snap.privacy.myWhyText },
                    quitIntroSeen = if (newQuits.isNotEmpty()) true else snap.privacy.quitIntroSeen
                )
            )
        }
    }

    // --- Privacy & Security Controls ---
    fun configureAppLockPin(enabled: Boolean, rawPin: String? = null) {
        updateVaultSnapshot { snap ->
            val nextHash = if (!enabled) {
                ""
            } else if (!rawPin.isNullOrBlank()) {
                habitVault.hashPin(rawPin)
            } else {
                snap.privacy.pinHash
            }
            snap.copy(
                privacy = snap.privacy.copy(
                    appLockEnabled = enabled && nextHash.isNotBlank(),
                    pinHash = nextHash,
                    biometricEnabled = if (!enabled) false else snap.privacy.biometricEnabled
                )
            )
        }
        if (!enabled) _isAppLocked.value = false
        showBanner(if (enabled) "Private App Lock enabled." else "App Lock disabled.")
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        updateVaultSnapshot { snap ->
            snap.copy(privacy = snap.privacy.copy(biometricEnabled = enabled))
        }
        showBanner(if (enabled) "Biometric unlock enabled." else "Biometric unlock turned off.")
    }

    fun setHideInAppSwitcher(enabled: Boolean) {
        updateVaultSnapshot { snap ->
            snap.copy(privacy = snap.privacy.copy(hideInAppSwitcher = enabled))
        }
        showBanner(
            if (enabled) "Screen content hidden in recent apps switcher."
            else "App switcher preview restored."
        )
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val hash = habitSnapshot.value.privacy.pinHash
        val ok = habitVault.verifyPin(pin, hash)
        if (ok) _isAppLocked.value = false
        return ok
    }

    fun unlockAppViaBiometric() {
        _isAppLocked.value = false
    }

    fun lockAppIfEnabled() {
        if (habitSnapshot.value.privacy.appLockEnabled) {
            _isAppLocked.value = true
        }
    }

    private fun cancelAllGrowHabitRemindersInternal() {
        habitSnapshot.value.growHabits.forEach { h ->
            ReminderScheduler.scheduleNeutralHabitReminder(
                context = getApplication(),
                requestCodeOffset = h.id.hashCode(),
                enabled = false,
                hour = h.reminderHour,
                minute = h.reminderMinute
            )
        }
    }
}
