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

data class ActiveWorkoutTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val workoutTitle: String = "Full Body Strength & Mobility",
    val category: String = "Home",
    val currentExerciseName: String = "Bodyweight Squats",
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

    private val database = FitLifeDatabase.getDatabase(application)
    val repository = FitLifeRepository(database.fitLifeDao())
    val firestoreSync = FirestoreSyncRepository(application.applicationContext)

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val _hasHardwareStepSensor = MutableStateFlow(stepSensor != null)
    val hasHardwareStepSensor: StateFlow<Boolean> = _hasHardwareStepSensor.asStateFlow()

    private val _selectedEpochDay = MutableStateFlow(TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()))
    val selectedEpochDay: StateFlow<Long> = _selectedEpochDay.asStateFlow()

    val userProfile: StateFlow<UserProfileEntity> = repository.userProfileFlow
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val foodItems: StateFlow<List<FoodItemEntity>> = repository.allFoodItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDiaryEntries: StateFlow<List<FoodDiaryEntryEntity>> = repository.allFoodDiaryEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayDiaryEntries: StateFlow<List<FoodDiaryEntryEntity>> = combine(
        allDiaryEntries,
        selectedEpochDay
    ) { entries, day ->
        entries.filter { it.dateEpochDay == day }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recipes: StateFlow<List<RecipeEntity>> = repository.allRecipesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dietPlans: StateFlow<List<DietPlanEntity>> = repository.allDietPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mealPlanEntries: StateFlow<List<MealPlanEntryEntity>> = repository.allMealPlanEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groceryItems: StateFlow<List<GroceryItemEntity>> = repository.allGroceryItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<ExerciseEntity>> = repository.allExercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutPrograms: StateFlow<List<WorkoutProgramEntity>> = repository.allWorkoutProgramsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutSessions: StateFlow<List<WorkoutSessionEntity>> = repository.allWorkoutSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weightEntries: StateFlow<List<WeightEntryEntity>> = repository.allWeightEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bodyMeasurements: StateFlow<List<BodyMeasurementEntity>> = repository.allBodyMeasurementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterEntries: StateFlow<List<WaterEntryEntity>> = repository.allWaterEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWaterMl: StateFlow<Int> = combine(waterEntries, selectedEpochDay) { entries, day ->
        entries.filter { it.dateEpochDay == day }.sumOf { it.amountMl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val fastingSessions: StateFlow<List<FastingSessionEntity>> = repository.allFastingSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stepEntries: StateFlow<List<StepEntryEntity>> = repository.allStepEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayStepEntry: StateFlow<StepEntryEntity?> = combine(stepEntries, selectedEpochDay) { entries, day ->
        entries.firstOrNull { it.dateEpochDay == day }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cardioSessions: StateFlow<List<CardioSessionEntity>> = repository.allCardioSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepEntries: StateFlow<List<SleepEntryEntity>> = repository.allSleepEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repository.allHabitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habitLogs: StateFlow<List<HabitLogEntity>> = repository.allHabitLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wellnessLogs: StateFlow<List<WellnessLogEntity>> = repository.allWellnessLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCalculations: StateFlow<List<SavedCalculationEntity>> = repository.allSavedCalculationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderConfigEntity>> = repository.allRemindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeWorkoutState = MutableStateFlow(ActiveWorkoutTimerState())
    val activeWorkoutState: StateFlow<ActiveWorkoutTimerState> = _activeWorkoutState.asStateFlow()

    private val _barcodeUiState = MutableStateFlow(BarcodeLookupUiState())
    val barcodeUiState: StateFlow<BarcodeLookupUiState> = _barcodeUiState.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _fastingTickMillis = MutableStateFlow(System.currentTimeMillis())
    val fastingTickMillis: StateFlow<Long> = _fastingTickMillis.asStateFlow()

    private var initialSensorStepsBaseline: Int? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        // Ticker for live fasting countdown and active workout stopwatch
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _fastingTickMillis.value = System.currentTimeMillis()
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

    fun showBanner(msg: String) {
        _statusBannerMessage.value = msg
    }

    fun clearBanner() {
        _statusBannerMessage.value = null
    }

    fun selectDayOffset(offsetDays: Long) {
        _selectedEpochDay.value += offsetDays
    }

    fun resetToToday() {
        _selectedEpochDay.value = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
    }

    // --- Onboarding & Profile ---
    fun completeOnboardingAndSaveProfile(updated: UserProfileEntity) {
        viewModelScope.launch {
            val bmrOut = HealthCalculatorEngine.calculateBmr(
                updated.currentWeightKg,
                updated.heightCm,
                updated.age,
                updated.sex
            )
            val bmrVal = bmrOut.resultHeadline.substringBefore(" ").toIntOrNull() ?: 1650
            val tdeeVal = (bmrVal * HealthCalculatorEngine.activityMultiplier(updated.activityLevel)).toInt()
            val targetCal = when (updated.mainGoal) {
                "Lose weight" -> (tdeeVal - 400).coerceAtLeast(1300)
                "Gain weight", "Build muscle" -> tdeeVal + 300
                else -> tdeeVal
            }
            val pTarget = ((targetCal * 0.30) / 4.0).toInt()
            val cTarget = ((targetCal * 0.40) / 4.0).toInt()
            val fTarget = ((targetCal * 0.30) / 9.0).toInt()
            val waterGoal = (updated.currentWeightKg * 35.0).toInt().coerceIn(1800, 4000)

            val finalized = updated.copy(
                dailyCalorieTarget = targetCal,
                proteinTargetG = pTarget,
                carbsTargetG = cTarget,
                fatTargetG = fTarget,
                waterGoalMl = waterGoal,
                onboardingCompleted = true
            )
            repository.saveUserProfile(finalized)
            repository.logWeight(_selectedEpochDay.value, finalized.currentWeightKg, "Initial profile weight")
            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertCloudProfile(
                    finalized,
                    Firebase.auth.currentUser?.displayName,
                    Firebase.auth.currentUser?.email
                )
            }
            showBanner("Personalized FitLife dashboard generated (${targetCal} kcal target)!")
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
    fun startActiveWorkout(title: String, category: String, firstExercise: String) {
        _activeWorkoutState.value = ActiveWorkoutTimerState(
            isRunning = true,
            isPaused = false,
            workoutTitle = title,
            category = category,
            currentExerciseName = firstExercise,
            elapsedSeconds = 0,
            setsCompleted = 0,
            repsCompleted = 0
        )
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
                    val remoteResult = firestoreSync.getCloudProfile(uid)
                    val remote = remoteResult.getOrNull()
                    if (remote != null) {
                        val merged = localProfile.copy(
                            name = remote.displayName.ifBlank { localProfile.name },
                            email = remote.email ?: localProfile.email,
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
                    } else {
                        firestoreSync.upsertCloudProfile(localProfile, displayName, email)
                    }
                    showBanner("Signed in with Google (${email ?: displayName ?: "Account"}). Cloud sync enabled.")
                },
                onFailure = { err ->
                    onError(err.message ?: "Google Sign-In failed.")
                }
            )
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

    fun updateGithubLegalUrls(
        githubUsernameOrOrg: String,
        githubRepoName: String,
        privacyPolicyUrl: String,
        termsOfServiceUrl: String,
        deleteAccountUrl: String,
        deleteDataUrl: String
    ) {
        viewModelScope.launch {
            val cur = userProfile.value
            repository.saveUserProfile(
                cur.copy(
                    githubUsernameOrOrg = githubUsernameOrOrg.trim(),
                    githubRepoName = githubRepoName.trim(),
                    privacyPolicyUrl = privacyPolicyUrl.trim(),
                    termsOfServiceUrl = termsOfServiceUrl.trim(),
                    deleteAccountUrl = deleteAccountUrl.trim(),
                    deleteDataUrl = deleteDataUrl.trim()
                )
            )
            showBanner("GitHub Privacy, Terms, Delete Account & Delete Data URLs saved.")
        }
    }

    fun deleteAllUserDataOnly() {
        viewModelScope.launch {
            if (Firebase.auth.currentUser != null) {
                firestoreSync.deleteDailyLogsOnly()
            }
            repository.deleteAllUserActivityData()
            showBanner("All logged food diary, workout, weight, water, fasting, sleep, and body measurement data deleted.")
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
                repository.deleteAccountAndAllDataPermanently()
            }
            showBanner("Account and all personal data permanently deleted.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
    }
}
