package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.OpenFoodFactsApi
import com.example.data.seed.FitLifeSeedCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

private val PlaceholderProfileNames = setOf("alex", "fitlife athlete", "fitlife member", "athlete")

internal fun isPlaceholderProfileName(name: String?): Boolean {
    val clean = name?.trim()?.lowercase(Locale.US).orEmpty()
    return clean.isBlank() || clean in PlaceholderProfileNames
}

fun formatNameFromEmail(email: String?): String? {
    val localPart = email?.substringBefore('@')?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val words = localPart
        .split('.', '_', '-', '+')
        .map { it.trim() }
        .filter { it.isNotBlank() }
    if (words.isEmpty()) return null
    return words.joinToString(" ") { word ->
        word.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }
}

fun resolveAccountDisplayName(displayName: String?, email: String?): String? {
    val explicit = displayName?.trim()?.takeIf { it.isNotBlank() && !isPlaceholderProfileName(it) }
    if (explicit != null) return explicit
    return formatNameFromEmail(email)
}

fun effectiveProfileDisplayName(
    profileName: String,
    profileEmail: String,
    firebaseDisplayName: String? = try {
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName
    } catch (_: Exception) {
        null
    },
    firebaseEmail: String? = try {
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
    } catch (_: Exception) {
        null
    }
): String {
    val resolvedGoogle = resolveAccountDisplayName(firebaseDisplayName, firebaseEmail ?: profileEmail)
    if (!isPlaceholderProfileName(profileName)) {
        return profileName.trim()
    }
    if (resolvedGoogle != null) {
        return resolvedGoogle
    }
    return profileName.trim().ifBlank { "FitLife Athlete" }
}

class FitLifeRepository(
    private val dao: FitLifeDao,
    openFoodFactsApiInitializer: () -> OpenFoodFactsApi = { OpenFoodFactsApi.create() }
) {
    private val openFoodFactsApi: OpenFoodFactsApi by lazy(openFoodFactsApiInitializer)
    val userProfileFlow: Flow<UserProfileEntity?> by lazy { dao.getUserProfileFlow() }
    val allFoodItemsFlow: Flow<List<FoodItemEntity>> by lazy { dao.getAllFoodItemsFlow() }
    val allFoodDiaryEntriesFlow: Flow<List<FoodDiaryEntryEntity>> by lazy { dao.getAllFoodDiaryEntriesFlow() }
    val allRecipesFlow: Flow<List<RecipeEntity>> by lazy { dao.getAllRecipesFlow() }
    val allDietPlansFlow: Flow<List<DietPlanEntity>> by lazy { dao.getAllDietPlansFlow() }
    val allMealPlanEntriesFlow: Flow<List<MealPlanEntryEntity>> by lazy { dao.getAllMealPlanEntriesFlow() }
    val allGroceryItemsFlow: Flow<List<GroceryItemEntity>> by lazy { dao.getAllGroceryItemsFlow() }
    val allExercisesFlow: Flow<List<ExerciseEntity>> by lazy { dao.getAllExercisesFlow() }
    val allWorkoutProgramsFlow: Flow<List<WorkoutProgramEntity>> by lazy { dao.getAllWorkoutProgramsFlow() }
    val allWorkoutSessionsFlow: Flow<List<WorkoutSessionEntity>> by lazy { dao.getAllWorkoutSessionsFlow() }
    val allWeightEntriesFlow: Flow<List<WeightEntryEntity>> by lazy { dao.getAllWeightEntriesFlow() }
    val allBodyMeasurementsFlow: Flow<List<BodyMeasurementEntity>> by lazy { dao.getAllBodyMeasurementsFlow() }
    val allWaterEntriesFlow: Flow<List<WaterEntryEntity>> by lazy { dao.getAllWaterEntriesFlow() }
    val allFastingSessionsFlow: Flow<List<FastingSessionEntity>> by lazy { dao.getAllFastingSessionsFlow() }
    val allStepEntriesFlow: Flow<List<StepEntryEntity>> by lazy { dao.getAllStepEntriesFlow() }
    val allCardioSessionsFlow: Flow<List<CardioSessionEntity>> by lazy { dao.getAllCardioSessionsFlow() }
    val allSleepEntriesFlow: Flow<List<SleepEntryEntity>> by lazy { dao.getAllSleepEntriesFlow() }
    val allHabitsFlow: Flow<List<HabitEntity>> by lazy { dao.getAllHabitsFlow() }
    val allHabitLogsFlow: Flow<List<HabitLogEntity>> by lazy { dao.getAllHabitLogsFlow() }
    val allWellnessLogsFlow: Flow<List<WellnessLogEntity>> by lazy { dao.getAllWellnessLogsFlow() }
    val allSavedCalculationsFlow: Flow<List<SavedCalculationEntity>> by lazy { dao.getAllSavedCalculationsFlow() }
    val allRemindersFlow: Flow<List<ReminderConfigEntity>> by lazy { dao.getAllRemindersFlow() }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getUserProfileOnce() == null) {
            dao.upsertUserProfile(UserProfileEntity())
        }
        kotlinx.coroutines.yield()
        val foodCount = dao.getFoodItemCount()
        if (foodCount == 0) {
            dao.insertFoodItems(FitLifeSeedCatalog.generateFoodDatabase())
        } else if (foodCount < 180) {
            val seedFoods = FitLifeSeedCatalog.generateFoodDatabase()
            val existingNames = dao.getAllFoodItemNames().toSet()
            val missingFoods = seedFoods.filter { it.name !in existingNames }
            if (missingFoods.isNotEmpty()) {
                dao.insertFoodItems(missingFoods)
            }
        }
        kotlinx.coroutines.yield()
        if (dao.getRecipeCount() == 0) {
            dao.insertRecipes(FitLifeSeedCatalog.generateRecipeCatalog())
        }
        kotlinx.coroutines.yield()
        if (dao.getDietPlanCount() == 0) {
            dao.insertDietPlans(FitLifeSeedCatalog.generateDietPlans())
        }
        kotlinx.coroutines.yield()
        if (dao.getExerciseCount() == 0) {
            dao.insertExercises(FitLifeSeedCatalog.generateExercises())
        }
        kotlinx.coroutines.yield()
        if (dao.getWorkoutProgramCount() == 0) {
            dao.insertWorkoutPrograms(FitLifeSeedCatalog.generateWorkoutPrograms())
        }
        kotlinx.coroutines.yield()
        if (dao.getHabitCount() == 0) {
            dao.insertHabits(FitLifeSeedCatalog.generateDefaultHabits())
        }
        kotlinx.coroutines.yield()
        if (dao.getReminderCount() == 0) {
            dao.insertReminders(FitLifeSeedCatalog.generateDefaultReminders())
        }
    }

    suspend fun getUserProfileOnce(): UserProfileEntity? = dao.getUserProfileOnce()

    suspend fun saveUserProfile(profile: UserProfileEntity) = dao.upsertUserProfile(profile)

    suspend fun logFoodToDiary(
        dateEpochDay: Long,
        mealType: String,
        food: FoodItemEntity,
        gramsConsumed: Double,
        quantity: Double
    ) {
        val ratio = (gramsConsumed * quantity) / food.servingWeightGrams.coerceAtLeast(1.0)
        val entry = FoodDiaryEntryEntity(
            dateEpochDay = dateEpochDay,
            mealType = mealType,
            foodItemId = food.id,
            foodName = food.name,
            servingDescription = "${(gramsConsumed * quantity).toInt()} g (${quantity}x ${food.servingDescription})",
            gramsConsumed = gramsConsumed * quantity,
            quantity = quantity,
            calories = (food.calories * ratio).toInt(),
            proteinG = kotlin.math.round(food.proteinG * ratio * 10) / 10.0,
            carbsG = kotlin.math.round(food.carbsG * ratio * 10) / 10.0,
            fatG = kotlin.math.round(food.fatG * ratio * 10) / 10.0,
            saturatedFatG = kotlin.math.round(food.saturatedFatG * ratio * 10) / 10.0,
            fiberG = kotlin.math.round(food.fiberG * ratio * 10) / 10.0,
            sugarG = kotlin.math.round(food.sugarG * ratio * 10) / 10.0,
            sodiumMg = kotlin.math.round(food.sodiumMg * ratio * 10) / 10.0,
            potassiumMg = kotlin.math.round(food.potassiumMg * ratio * 10) / 10.0,
            calciumMg = kotlin.math.round(food.calciumMg * ratio * 10) / 10.0,
            ironMg = kotlin.math.round(food.ironMg * ratio * 10) / 10.0,
            vitaminAMcg = kotlin.math.round(food.vitaminAMcg * ratio * 10) / 10.0,
            vitaminCMg = kotlin.math.round(food.vitaminCMg * ratio * 10) / 10.0,
            vitaminDMcg = kotlin.math.round(food.vitaminDMcg * ratio * 10) / 10.0,
            vitaminB12Mcg = kotlin.math.round(food.vitaminB12Mcg * ratio * 10) / 10.0
        )
        dao.insertFoodDiaryEntry(entry)
        dao.updateFoodItem(food.copy(lastUsedTimestamp = System.currentTimeMillis()))
    }

    suspend fun copyYesterdayMeals(todayEpochDay: Long): Int {
        val yesterdayEntries = dao.getFoodDiaryForDayOnce(todayEpochDay - 1)
        yesterdayEntries.forEach { entry ->
            dao.insertFoodDiaryEntry(
                entry.copy(
                    id = 0,
                    dateEpochDay = todayEpochDay,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        return yesterdayEntries.size
    }

    suspend fun deleteFoodDiaryEntry(entry: FoodDiaryEntryEntity) = dao.deleteFoodDiaryEntry(entry)
    suspend fun updateFoodDiaryEntry(entry: FoodDiaryEntryEntity) = dao.updateFoodDiaryEntry(entry)

    suspend fun toggleFavoriteFood(food: FoodItemEntity) {
        dao.updateFoodItem(food.copy(isFavorite = !food.isFavorite))
    }

    suspend fun createCustomFood(food: FoodItemEntity): Long = dao.insertFoodItem(food.copy(isCustom = true))

    suspend fun lookupBarcodeProduct(barcode: String): Result<FoodItemEntity> = withContext(Dispatchers.IO) {
        val localMatch = dao.getFoodByBarcode(barcode)
        if (localMatch != null) {
            return@withContext Result.success(localMatch)
        }
        try {
            val response = openFoodFactsApi.getProductByBarcode(barcode)
            val product = response.product
            if (response.status == 1 && product != null && !product.productName.isNullOrBlank()) {
                val nutr = product.nutriments
                val entity = FoodItemEntity(
                    name = product.productName,
                    brand = product.brands ?: "Scanned Brand",
                    category = "Snacks",
                    barcode = barcode,
                    servingDescription = product.servingSize ?: "100 g",
                    servingWeightGrams = 100.0,
                    calories = (nutr?.energyKcal100g ?: 0.0).toInt(),
                    proteinG = nutr?.proteins100g ?: 0.0,
                    carbsG = nutr?.carbohydrates100g ?: 0.0,
                    fatG = nutr?.fat100g ?: 0.0,
                    saturatedFatG = nutr?.saturatedFat100g ?: 0.0,
                    fiberG = nutr?.fiber100g ?: 0.0,
                    sugarG = nutr?.sugars100g ?: 0.0,
                    sodiumMg = (nutr?.sodium100g ?: 0.0) * 1000.0,
                    ingredientsText = product.ingredientsText ?: "Not provided by Open Food Facts",
                    allergensText = product.allergens ?: "None listed",
                    isCustom = true
                )
                val insertedId = dao.insertFoodItem(entity)
                Result.success(entity.copy(id = insertedId))
            } else {
                Result.failure(NoSuchElementException("Product barcode $barcode not found in Open Food Facts."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Recipes, Diet & Meal Planner ---
    suspend fun toggleFavoriteRecipe(recipe: RecipeEntity) {
        dao.updateRecipe(recipe.copy(isFavorite = !recipe.isFavorite))
    }

    suspend fun rateRecipe(recipe: RecipeEntity, rating: Float) {
        dao.updateRecipe(recipe.copy(userRating = rating))
    }

    suspend fun addPersonalRecipe(recipe: RecipeEntity): Long = dao.insertRecipe(recipe.copy(isPersonalRecipe = true))

    suspend fun activateDietPlan(plan: DietPlanEntity) {
        dao.setActiveDietPlan(plan.id)
        val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
        val pG = ((plan.targetCalories * (plan.proteinPct / 100.0)) / 4.0).toInt()
        val cG = ((plan.targetCalories * (plan.carbsPct / 100.0)) / 4.0).toInt()
        val fG = ((plan.targetCalories * (plan.fatPct / 100.0)) / 9.0).toInt()
        dao.upsertUserProfile(
            profile.copy(
                dailyCalorieTarget = plan.targetCalories,
                proteinTargetG = pG,
                carbsTargetG = cG,
                fatTargetG = fG
            )
        )
    }

    suspend fun saveCustomDietPlan(plan: DietPlanEntity) = dao.insertDietPlan(plan.copy(isCustom = true))

    suspend fun addMealPlanEntry(entry: MealPlanEntryEntity): Long = dao.insertMealPlanEntry(entry)
    suspend fun updateMealPlanEntry(entry: MealPlanEntryEntity) = dao.updateMealPlanEntry(entry)
    suspend fun deleteMealPlanEntry(entry: MealPlanEntryEntity) = dao.deleteMealPlanEntry(entry)

    suspend fun logPlannedMealToDiary(entry: MealPlanEntryEntity) {
        if (entry.isLoggedToDiary) return // Prevent double-counting calories
        val mappedSlot = when {
            entry.mealSlot.contains("Breakfast", ignoreCase = true) -> "Breakfast"
            entry.mealSlot.contains("Lunch", ignoreCase = true) -> "Lunch"
            entry.mealSlot.contains("Dinner", ignoreCase = true) -> "Dinner"
            else -> "Snack"
        }
        dao.insertFoodDiaryEntry(
            FoodDiaryEntryEntity(
                dateEpochDay = entry.dateEpochDay,
                mealType = mappedSlot,
                foodItemId = entry.recipeId,
                foodName = "${entry.recipeTitle} (Planned Meal)",
                servingDescription = "${entry.servings} serving(s)",
                gramsConsumed = entry.servings * 250.0,
                quantity = entry.servings,
                calories = (entry.calories * entry.servings).toInt(),
                proteinG = kotlin.math.round(entry.proteinG * entry.servings * 10) / 10.0,
                carbsG = kotlin.math.round(entry.carbsG * entry.servings * 10) / 10.0,
                fatG = kotlin.math.round(entry.fatG * entry.servings * 10) / 10.0
            )
        )
        dao.updateMealPlanEntry(entry.copy(isLoggedToDiary = true))
    }

    suspend fun addRecipeIngredientsToGroceryList(recipe: RecipeEntity, servingsMultiplier: Double = 1.0) {
        val lines = recipe.ingredientsFormatted.lines().filter { it.isNotBlank() }
        val items = lines.map { line ->
            val category = when {
                line.contains("Chicken", true) || line.contains("Salmon", true) || line.contains("Beef", true) || line.contains("Turkey", true) || line.contains("Cod", true) -> "Meat & Seafood"
                line.contains("Yogurt", true) || line.contains("Paneer", true) || line.contains("Cheese", true) || line.contains("Egg", true) || line.contains("Milk", true) -> "Dairy & Eggs"
                line.contains("Rice", true) || line.contains("Quinoa", true) || line.contains("Oats", true) || line.contains("Sourdough", true) || line.contains("Roti", true) -> "Grains & Bakery"
                line.contains("Spice", true) || line.contains("Oil", true) || line.contains("Masala", true) || line.contains("Tahini", true) || line.contains("Chickpea", true) -> "Pantry & Spices"
                else -> "Produce"
            }
            GroceryItemEntity(
                name = line.trim(),
                category = category,
                quantity = servingsMultiplier,
                unit = "batch",
                estimatedCost = 2.75 * servingsMultiplier,
                sourceRecipeTitle = recipe.title
            )
        }
        dao.insertGroceryItems(items)
    }

    suspend fun addGroceryItem(item: GroceryItemEntity) = dao.insertGroceryItem(item)
    suspend fun updateGroceryItem(item: GroceryItemEntity) = dao.updateGroceryItem(item)
    suspend fun deleteGroceryItem(item: GroceryItemEntity) = dao.deleteGroceryItem(item)
    suspend fun clearPurchasedGroceries() = dao.clearPurchasedGroceryItems()

    // --- Workouts, Weight, Water, Fasting, Steps, Sleep, Habits ---
    suspend fun addCustomExercise(exercise: ExerciseEntity) = dao.insertExercise(exercise)
    suspend fun addWorkoutProgram(program: WorkoutProgramEntity) = dao.insertWorkoutProgram(program)
    suspend fun updateWorkoutProgram(program: WorkoutProgramEntity) = dao.updateWorkoutProgram(program)
    suspend fun logWorkoutSession(session: WorkoutSessionEntity) = dao.insertWorkoutSession(session)

    suspend fun logWeight(dateEpochDay: Long, weightKg: Double, note: String) {
        val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
        val heightM = (profile.heightCm / 100.0).coerceAtLeast(1.0)
        val bmi = kotlin.math.round((weightKg / (heightM * heightM)) * 10) / 10.0
        dao.insertWeightEntry(WeightEntryEntity(dateEpochDay = dateEpochDay, weightKg = weightKg, bmi = bmi, note = note))
        dao.upsertUserProfile(profile.copy(currentWeightKg = weightKg))
    }

    suspend fun deleteWeightEntry(entry: WeightEntryEntity) = dao.deleteWeightEntry(entry)

    suspend fun addBodyMeasurement(measurement: BodyMeasurementEntity) = dao.insertBodyMeasurement(measurement)
    suspend fun deleteBodyMeasurement(measurement: BodyMeasurementEntity) = dao.deleteBodyMeasurement(measurement)

    suspend fun logWater(dateEpochDay: Long, amountMl: Int, containerLabel: String) {
        dao.insertWaterEntry(WaterEntryEntity(dateEpochDay = dateEpochDay, amountMl = amountMl, containerLabel = containerLabel))
    }

    suspend fun deleteWaterEntry(entry: WaterEntryEntity) = dao.deleteWaterEntry(entry)

    suspend fun startFasting(protocolName: String, fastingHours: Int, eatingHours: Int) {
        val now = System.currentTimeMillis()
        val target = now + fastingHours * 3600_000L
        dao.insertFastingSession(
            FastingSessionEntity(
                protocolName = protocolName,
                fastingHours = fastingHours,
                eatingHours = eatingHours,
                startTimeMillis = now,
                targetEndTimeMillis = target,
                isActive = true,
                isCompleted = false
            )
        )
    }

    suspend fun endFastingSession(session: FastingSessionEntity, completed: Boolean) {
        dao.updateFastingSession(
            session.copy(
                actualEndTimeMillis = System.currentTimeMillis(),
                isActive = false,
                isCompleted = completed
            )
        )
    }

    suspend fun logSteps(dateEpochDay: Long, stepsToAdd: Int, source: String): StepEntryEntity {
        val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
        val existing = dao.getStepEntryForDayOnce(dateEpochDay)
        val totalSteps = ((existing?.steps ?: 0) + stepsToAdd).coerceAtLeast(0)
        val metrics = com.example.sensors.AutomaticStepTracker.calculateMetrics(
            steps = totalSteps,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg
        )
        return if (existing == null) {
            val created = StepEntryEntity(
                dateEpochDay = dateEpochDay,
                steps = metrics.steps,
                distanceKm = metrics.distanceKm,
                activeMinutes = metrics.activeMinutes,
                caloriesBurned = metrics.caloriesBurned,
                source = source
            )
            dao.insertStepEntry(created)
            created
        } else {
            val updated = existing.copy(
                steps = metrics.steps,
                distanceKm = metrics.distanceKm,
                activeMinutes = metrics.activeMinutes,
                caloriesBurned = metrics.caloriesBurned,
                source = source
            )
            dao.updateStepEntry(updated)
            updated
        }
    }

    suspend fun setSensorStepsForToday(dateEpochDay: Long, sensorSteps: Int, sourceLabel: String = "Counting live"): StepEntryEntity {
        val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
        val existing = dao.getStepEntryForDayOnce(dateEpochDay)
        val mergedSteps = maxOf(existing?.steps ?: 0, sensorSteps).coerceAtLeast(0)
        val metrics = com.example.sensors.AutomaticStepTracker.calculateMetrics(
            steps = mergedSteps,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg
        )
        return if (existing == null) {
            val created = StepEntryEntity(
                dateEpochDay = dateEpochDay,
                steps = metrics.steps,
                distanceKm = metrics.distanceKm,
                activeMinutes = metrics.activeMinutes,
                caloriesBurned = metrics.caloriesBurned,
                source = sourceLabel
            )
            dao.insertStepEntry(created)
            created
        } else {
            val updated = existing.copy(
                steps = metrics.steps,
                distanceKm = metrics.distanceKm,
                activeMinutes = metrics.activeMinutes,
                caloriesBurned = metrics.caloriesBurned,
                source = sourceLabel
            )
            dao.updateStepEntry(updated)
            updated
        }
    }

    suspend fun logCardioSession(session: CardioSessionEntity) = dao.insertCardioSession(session)

    suspend fun logSleep(entry: SleepEntryEntity) = dao.insertSleepEntry(entry)

    suspend fun toggleHabitForDay(habit: HabitEntity, dateEpochDay: Long) {
        val existingLog = dao.getHabitLogOnce(habit.id, dateEpochDay)
        if (existingLog == null) {
            dao.insertHabitLog(HabitLogEntity(habitId = habit.id, dateEpochDay = dateEpochDay, completedCount = 1))
            val newStreak = habit.currentStreak + 1
            dao.updateHabit(habit.copy(currentStreak = newStreak, bestStreak = maxOf(habit.bestStreak, newStreak)))
        } else {
            dao.deleteHabitLog(existingLog)
            dao.updateHabit(habit.copy(currentStreak = (habit.currentStreak - 1).coerceAtLeast(0)))
        }
    }

    suspend fun addCustomHabit(title: String, category: String, reminderTime: String) {
        dao.insertHabit(HabitEntity(title = title, category = category, reminderTime = reminderTime))
    }

    suspend fun logWellnessSession(log: WellnessLogEntity) = dao.insertWellnessLog(log)

    suspend fun saveCalculation(calc: SavedCalculationEntity) = dao.insertSavedCalculation(calc)

    suspend fun updateReminder(reminder: ReminderConfigEntity) = dao.updateReminder(reminder)

    // --- AUTHENTICATION, PRIVACY, DATA & ACCOUNT DELETION ---
    fun hashPasswordPbkdf2(password: String, saltHex: String): String {
        val saltBytes = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), saltBytes, 65536, 256)
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hashBytes = factory.generateSecret(spec).encoded
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun registerOrSignIn(
        name: String,
        email: String,
        passwordPlain: String,
        isSignUp: Boolean,
        acceptedTermsAndPrivacy: Boolean
    ): Result<UserProfileEntity> = withContext(Dispatchers.IO) {
        val current = dao.getUserProfileOnce() ?: UserProfileEntity()
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (passwordPlain.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (!acceptedTermsAndPrivacy) {
            return@withContext Result.failure(IllegalArgumentException("You must accept the Privacy Policy and Terms of Service to continue."))
        }

        if (isSignUp || current.passwordHash.isBlank()) {
            val salt = generateSaltHex()
            val hash = hashPasswordPbkdf2(passwordPlain, salt)
            val resolvedName = resolveAccountDisplayName(name, cleanEmail)
                ?: current.name.takeIf { !isPlaceholderProfileName(it) }
                ?: "FitLife Athlete"
            val updated = current.copy(
                name = resolvedName,
                email = cleanEmail,
                passwordSalt = salt,
                passwordHash = hash,
                isLoggedIn = true,
                acceptedTermsAndPrivacy = true,
                authProvider = "local"
            )
            dao.upsertUserProfile(updated)
            Result.success(updated)
        } else {
            val expectedHash = hashPasswordPbkdf2(passwordPlain, current.passwordSalt)
            val emailMatches = current.email.isBlank() || current.email.equals(cleanEmail, ignoreCase = true)
            val hashMatches = java.security.MessageDigest.isEqual(
                expectedHash.toByteArray(),
                current.passwordHash.toByteArray()
            )
            if (emailMatches && hashMatches) {
                val resolvedName = current.name.takeIf { !isPlaceholderProfileName(it) }
                    ?: resolveAccountDisplayName(name, cleanEmail)
                    ?: current.name
                val updated = current.copy(
                    name = resolvedName,
                    email = current.email.ifBlank { cleanEmail },
                    isLoggedIn = true,
                    acceptedTermsAndPrivacy = true,
                    authProvider = "local"
                )
                dao.upsertUserProfile(updated)
                Result.success(updated)
            } else {
                Result.failure(IllegalArgumentException("Invalid email or password. If creating a new account, switch to Sign Up."))
            }
        }
    }

    suspend fun signInWithSampleAccount(acceptedTermsAndPrivacy: Boolean): Result<UserProfileEntity> = withContext(Dispatchers.IO) {
        if (!acceptedTermsAndPrivacy) {
            return@withContext Result.failure(IllegalArgumentException("Please accept the Privacy Policy and Terms of Service to continue."))
        }
        val current = dao.getUserProfileOnce() ?: UserProfileEntity()
        val updated = current.copy(
            name = if (current.name.isBlank()) "Alex (Sample)" else current.name,
            email = current.email.ifBlank { "sample@fitlife.app" },
            isLoggedIn = true,
            acceptedTermsAndPrivacy = true,
            authProvider = "sample"
        )
        dao.upsertUserProfile(updated)
        Result.success(updated)
    }

    suspend fun signInWithGoogleUser(
        uid: String,
        displayName: String?,
        email: String?,
        acceptedTermsAndPrivacy: Boolean
    ): Result<UserProfileEntity> = withContext(Dispatchers.IO) {
        if (!acceptedTermsAndPrivacy) {
            return@withContext Result.failure(IllegalArgumentException("Please accept the Privacy Policy and Terms of Service to continue."))
        }
        val current = dao.getUserProfileOnce() ?: UserProfileEntity()
        val googleResolvedName = resolveAccountDisplayName(displayName, email)
        val existingCustomName = current.name.trim().takeIf { !isPlaceholderProfileName(it) }
        val finalName = googleResolvedName ?: existingCustomName ?: "FitLife Athlete"
        val updated = current.copy(
            name = finalName,
            email = email?.takeIf { it.isNotBlank() } ?: current.email,
            isLoggedIn = true,
            acceptedTermsAndPrivacy = true,
            authProvider = "google",
            firebaseUid = uid
        )
        dao.upsertUserProfile(updated)
        Result.success(updated)
    }

    suspend fun continueAsOfflineGuest(acceptedTermsAndPrivacy: Boolean): Result<UserProfileEntity> = withContext(Dispatchers.IO) {
        if (!acceptedTermsAndPrivacy) {
            return@withContext Result.failure(IllegalArgumentException("Please accept the Privacy Policy and Terms of Service to continue."))
        }
        val current = dao.getUserProfileOnce() ?: UserProfileEntity()
        val updated = current.copy(
            isLoggedIn = true,
            acceptedTermsAndPrivacy = true,
            authProvider = "guest"
        )
        dao.upsertUserProfile(updated)
        Result.success(updated)
    }

    suspend fun signOutAccount() = withContext(Dispatchers.IO) {
        val current = dao.getUserProfileOnce() ?: return@withContext
        dao.upsertUserProfile(current.copy(isLoggedIn = false))
    }

    suspend fun deleteAllUserActivityData() = withContext(Dispatchers.IO) {
        dao.clearAllFoodDiaryEntries()
        dao.clearCustomFoodItems()
        dao.clearPersonalRecipes()
        dao.clearCustomDietPlans()
        dao.clearAllMealPlanEntries()
        dao.clearAllGroceryItems()
        dao.clearAllWorkoutSessions()
        dao.clearAllWeightEntries()
        dao.clearAllBodyMeasurements()
        dao.clearAllWaterEntries()
        dao.clearAllFastingSessions()
        dao.clearAllStepEntries()
        dao.clearAllCardioSessions()
        dao.clearAllSleepEntries()
        dao.clearAllHabitLogs()
        dao.clearAllWellnessLogs()
        dao.clearAllSavedCalculations()
    }

    suspend fun deleteAccountAndAllDataPermanently() = withContext(Dispatchers.IO) {
        deleteAllUserActivityData()
        dao.deleteUserProfileRecord()
        dao.upsertUserProfile(
            UserProfileEntity(
                id = 1,
                isLoggedIn = false,
                onboardingCompleted = false,
                acceptedTermsAndPrivacy = false,
                authProvider = "local",
                firebaseUid = ""
            )
        )
    }
}
