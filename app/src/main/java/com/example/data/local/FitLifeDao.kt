package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FitLifeDao {

    // --- USER PROFILE ---
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfileFlow(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    // --- FOOD ITEMS ---
    @Query("SELECT * FROM food_items ORDER BY isFavorite DESC, lastUsedTimestamp DESC, name ASC")
    fun getAllFoodItemsFlow(): Flow<List<FoodItemEntity>>

    @Query("SELECT COUNT(*) FROM food_items")
    suspend fun getFoodItemCount(): Int

    @Query("SELECT name FROM food_items")
    suspend fun getAllFoodItemNames(): List<String>

    @Query("SELECT * FROM food_items WHERE barcode = :barcode LIMIT 1")
    suspend fun getFoodByBarcode(barcode: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodItem(item: FoodItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodItems(items: List<FoodItemEntity>)

    @Update
    suspend fun updateFoodItem(item: FoodItemEntity)

    // --- FOOD DIARY ---
    @Query("SELECT * FROM food_diary_entries WHERE dateEpochDay = :dateEpochDay ORDER BY timestamp ASC")
    fun getFoodDiaryForDayFlow(dateEpochDay: Long): Flow<List<FoodDiaryEntryEntity>>

    @Query("SELECT * FROM food_diary_entries ORDER BY dateEpochDay DESC, timestamp DESC")
    fun getAllFoodDiaryEntriesFlow(): Flow<List<FoodDiaryEntryEntity>>

    @Query("SELECT * FROM food_diary_entries WHERE dateEpochDay = :dateEpochDay")
    suspend fun getFoodDiaryForDayOnce(dateEpochDay: Long): List<FoodDiaryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodDiaryEntry(entry: FoodDiaryEntryEntity): Long

    @Update
    suspend fun updateFoodDiaryEntry(entry: FoodDiaryEntryEntity)

    @Delete
    suspend fun deleteFoodDiaryEntry(entry: FoodDiaryEntryEntity)

    // --- RECIPES ---
    @Query("SELECT * FROM recipes ORDER BY isFavorite DESC, id ASC")
    fun getAllRecipesFlow(): Flow<List<RecipeEntity>>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun getRecipeCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    // --- DIET PLANS ---
    @Query("SELECT * FROM diet_plans ORDER BY isActive DESC, isFavorite DESC, id ASC")
    fun getAllDietPlansFlow(): Flow<List<DietPlanEntity>>

    @Query("SELECT COUNT(*) FROM diet_plans")
    suspend fun getDietPlanCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDietPlans(plans: List<DietPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDietPlan(plan: DietPlanEntity): Long

    @Update
    suspend fun updateDietPlan(plan: DietPlanEntity)

    @Query("UPDATE diet_plans SET isActive = CASE WHEN id = :planId THEN 1 ELSE 0 END")
    suspend fun setActiveDietPlan(planId: Long)

    // --- MEAL PLANNER ---
    @Query("SELECT * FROM meal_plan_entries ORDER BY dateEpochDay ASC, id ASC")
    fun getAllMealPlanEntriesFlow(): Flow<List<MealPlanEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealPlanEntry(entry: MealPlanEntryEntity): Long

    @Update
    suspend fun updateMealPlanEntry(entry: MealPlanEntryEntity)

    @Delete
    suspend fun deleteMealPlanEntry(entry: MealPlanEntryEntity)

    // --- GROCERY LIST ---
    @Query("SELECT * FROM grocery_items ORDER BY isPurchased ASC, category ASC, name ASC")
    fun getAllGroceryItemsFlow(): Flow<List<GroceryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroceryItem(item: GroceryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroceryItems(items: List<GroceryItemEntity>)

    @Update
    suspend fun updateGroceryItem(item: GroceryItemEntity)

    @Delete
    suspend fun deleteGroceryItem(item: GroceryItemEntity)

    @Query("DELETE FROM grocery_items WHERE isPurchased = 1")
    suspend fun clearPurchasedGroceryItems()

    // --- EXERCISES & WORKOUTS ---
    @Query("SELECT * FROM exercises ORDER BY workoutType ASC, name ASC")
    fun getAllExercisesFlow(): Flow<List<ExerciseEntity>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getExerciseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    // --- WORKOUT PROGRAMS ---
    @Query("SELECT * FROM workout_programs ORDER BY isActive DESC, durationDays ASC")
    fun getAllWorkoutProgramsFlow(): Flow<List<WorkoutProgramEntity>>

    @Query("SELECT COUNT(*) FROM workout_programs")
    suspend fun getWorkoutProgramCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPrograms(programs: List<WorkoutProgramEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutProgram(program: WorkoutProgramEntity): Long

    @Update
    suspend fun updateWorkoutProgram(program: WorkoutProgramEntity)

    // --- WORKOUT SESSIONS ---
    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, timestamp DESC")
    fun getAllWorkoutSessionsFlow(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    // --- WEIGHT & BODY MEASUREMENTS ---
    @Query("SELECT * FROM weight_entries ORDER BY dateEpochDay DESC, timestamp DESC")
    fun getAllWeightEntriesFlow(): Flow<List<WeightEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntry(entry: WeightEntryEntity): Long

    @Delete
    suspend fun deleteWeightEntry(entry: WeightEntryEntity)

    @Query("SELECT * FROM body_measurements ORDER BY dateEpochDay DESC, id DESC")
    fun getAllBodyMeasurementsFlow(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyMeasurement(measurement: BodyMeasurementEntity): Long

    @Update
    suspend fun updateBodyMeasurement(measurement: BodyMeasurementEntity)

    @Delete
    suspend fun deleteBodyMeasurement(measurement: BodyMeasurementEntity)

    // --- WATER TRACKER ---
    @Query("SELECT * FROM water_entries ORDER BY dateEpochDay DESC, timestamp DESC")
    fun getAllWaterEntriesFlow(): Flow<List<WaterEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterEntry(entry: WaterEntryEntity): Long

    @Delete
    suspend fun deleteWaterEntry(entry: WaterEntryEntity)

    // --- FASTING TRACKER ---
    @Query("SELECT * FROM fasting_sessions ORDER BY startTimeMillis DESC")
    fun getAllFastingSessionsFlow(): Flow<List<FastingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFastingSession(session: FastingSessionEntity): Long

    @Update
    suspend fun updateFastingSession(session: FastingSessionEntity)

    // --- STEPS & CARDIO ---
    @Query("SELECT * FROM step_entries ORDER BY dateEpochDay DESC")
    fun getAllStepEntriesFlow(): Flow<List<StepEntryEntity>>

    @Query("SELECT * FROM step_entries WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getStepEntryForDayOnce(dateEpochDay: Long): StepEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStepEntry(entry: StepEntryEntity): Long

    @Update
    suspend fun updateStepEntry(entry: StepEntryEntity)

    @Query("SELECT * FROM cardio_sessions ORDER BY dateEpochDay DESC, timestamp DESC")
    fun getAllCardioSessionsFlow(): Flow<List<CardioSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardioSession(session: CardioSessionEntity): Long

    // --- SLEEP TRACKER ---
    @Query("SELECT * FROM sleep_entries ORDER BY dateEpochDay DESC, id DESC")
    fun getAllSleepEntriesFlow(): Flow<List<SleepEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepEntry(entry: SleepEntryEntity): Long

    // --- HABITS & WELLNESS ---
    @Query("SELECT * FROM habits ORDER BY id ASC")
    fun getAllHabitsFlow(): Flow<List<HabitEntity>>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay DESC")
    fun getAllHabitLogsFlow(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getHabitLogOnce(habitId: Long, dateEpochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLog(log: HabitLogEntity): Long

    @Delete
    suspend fun deleteHabitLog(log: HabitLogEntity)

    @Query("SELECT * FROM wellness_logs ORDER BY timestamp DESC")
    fun getAllWellnessLogsFlow(): Flow<List<WellnessLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWellnessLog(log: WellnessLogEntity): Long

    // --- CALCULATORS & REMINDERS ---
    @Query("SELECT * FROM saved_calculations ORDER BY timestamp DESC")
    fun getAllSavedCalculationsFlow(): Flow<List<SavedCalculationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedCalculation(calc: SavedCalculationEntity): Long

    @Query("SELECT * FROM reminder_configs ORDER BY id ASC")
    fun getAllRemindersFlow(): Flow<List<ReminderConfigEntity>>

    @Query("SELECT COUNT(*) FROM reminder_configs")
    suspend fun getReminderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderConfigEntity>)

    @Update
    suspend fun updateReminder(reminder: ReminderConfigEntity)

    // --- DATA & ACCOUNT DELETION QUERIES ---
    @Query("DELETE FROM food_diary_entries")
    suspend fun clearAllFoodDiaryEntries()

    @Query("DELETE FROM food_items WHERE isCustom = 1")
    suspend fun clearCustomFoodItems()

    @Query("DELETE FROM recipes WHERE isPersonalRecipe = 1")
    suspend fun clearPersonalRecipes()

    @Query("DELETE FROM diet_plans WHERE isCustom = 1")
    suspend fun clearCustomDietPlans()

    @Query("DELETE FROM meal_plan_entries")
    suspend fun clearAllMealPlanEntries()

    @Query("DELETE FROM grocery_items")
    suspend fun clearAllGroceryItems()

    @Query("DELETE FROM workout_sessions")
    suspend fun clearAllWorkoutSessions()

    @Query("DELETE FROM weight_entries")
    suspend fun clearAllWeightEntries()

    @Query("DELETE FROM body_measurements")
    suspend fun clearAllBodyMeasurements()

    @Query("DELETE FROM water_entries")
    suspend fun clearAllWaterEntries()

    @Query("DELETE FROM fasting_sessions")
    suspend fun clearAllFastingSessions()

    @Query("DELETE FROM step_entries")
    suspend fun clearAllStepEntries()

    @Query("DELETE FROM cardio_sessions")
    suspend fun clearAllCardioSessions()

    @Query("DELETE FROM sleep_entries")
    suspend fun clearAllSleepEntries()

    @Query("DELETE FROM habit_logs")
    suspend fun clearAllHabitLogs()

    @Query("DELETE FROM wellness_logs")
    suspend fun clearAllWellnessLogs()

    @Query("DELETE FROM saved_calculations")
    suspend fun clearAllSavedCalculations()

    @Query("DELETE FROM user_profile")
    suspend fun deleteUserProfileRecord()
}
