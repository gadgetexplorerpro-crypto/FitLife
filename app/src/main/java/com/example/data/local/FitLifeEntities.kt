package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Alex",
    val age: Int = 28,
    val sex: String = "Male", // Male, Female, Unspecified
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 74.0,
    val startingWeightKg: Double = 76.0,
    val targetWeightKg: Double = 68.0,
    val activityLevel: String = "Moderately active",
    val fitnessExperience: String = "Intermediate",
    val mainGoal: String = "Lose weight",
    val workoutLocation: String = "Home & Gym",
    val equipmentList: String = "Dumbbells, Resistance Bands, Bodyweight",
    val dietaryPreference: String = "Balanced",
    val allergies: String = "None",
    val dislikedFoods: String = "None",
    val dailySchedule: String = "Morning Workouts, 3 Meals + 1 Snack",
    val useMetricUnits: Boolean = true,
    val preferredLanguage: String = "English",
    val country: String = "United States",
    val dailyCalorieTarget: Int = 2150,
    val proteinTargetG: Int = 150,
    val carbsTargetG: Int = 220,
    val fatTargetG: Int = 65,
    val fiberTargetG: Int = 30,
    val waterGoalMl: Int = 2500,
    val stepGoal: Int = 10000,
    val sleepGoalHours: Double = 8.0,
    val themeMode: String = "System", // System, Light, Dark
    val dashboardModulesOrder: String = "Macros,Water,Steps,Fasting,Workouts,Weight,Sleep,Habits",
    val isProSubscriber: Boolean = false,
    val subscriptionPlan: String = "Free",
    val onboardingCompleted: Boolean = false,
    val email: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val isLoggedIn: Boolean = false,
    val acceptedTermsAndPrivacy: Boolean = false,
    val authProvider: String = "local", // local, sample, guest, google
    val firebaseUid: String = "",
    val githubUsernameOrOrg: String = "fitlife-official",
    val githubRepoName: String = "fitlife-legal",
    val privacyPolicyUrl: String = "https://fitlife-official.github.io/fitlife-legal/privacy-policy.html",
    val termsOfServiceUrl: String = "https://fitlife-official.github.io/fitlife-legal/terms-of-service.html",
    val deleteAccountUrl: String = "https://fitlife-official.github.io/fitlife-legal/delete-account.html",
    val deleteDataUrl: String = "https://fitlife-official.github.io/fitlife-legal/delete-data.html"
)

@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "Generic",
    val category: String, // Fruits, Vegetables, Grains, Meat, Fish, Eggs, Dairy, Nuts, Seeds, Legumes, Bakery, Beverages, Snacks, Fast food, Traditional meals, Desserts
    val barcode: String? = null,
    val servingDescription: String = "100 g",
    val servingWeightGrams: Double = 100.0,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val saturatedFatG: Double = 0.0,
    val unsaturatedFatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminAMcg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0,
    val ingredientsText: String = "",
    val allergensText: String = "",
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val lastUsedTimestamp: Long = 0L
)

@Entity(tableName = "food_diary_entries")
data class FoodDiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long, // LocalDate.toEpochDay()
    val mealType: String, // Breakfast, Lunch, Dinner, Snack
    val foodItemId: Long,
    val foodName: String,
    val servingDescription: String,
    val gramsConsumed: Double,
    val quantity: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val saturatedFatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminAMcg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val cuisine: String, // Pakistani, Indian, American, British, Mediterranean, Italian, Chinese, Japanese, Mexican, Middle Eastern, Asian, International
    val category: String, // Breakfast, Lunch, Dinner, Snacks, Desserts, Smoothies, High-protein meals, Low-carb meals, Vegetarian, Vegan, Family meals, Quick meals, Budget meals
    val difficulty: String, // Easy, Medium, Hard
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val caloriesPerServing: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Double,
    val ingredientsFormatted: String, // Newline separated "Quantity Unit Ingredient"
    val instructionsFormatted: String, // Newline separated numbered steps
    val dietaryLabels: String, // Comma separated: High-Protein, Gluten-Free, Halal, Vegetarian, Vegan, Low-Carb, Dairy-Free, Budget
    val isFavorite: Boolean = false,
    val userRating: Float = 0f,
    val isPersonalRecipe: Boolean = false
)

@Entity(tableName = "diet_plans")
data class DietPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val planCategory: String, // Weight-loss, Weight-gain, Muscle-building, Maintenance, Balanced, High-protein, Low-carb, Vegetarian, Vegan, Pescatarian, Mediterranean, Keto, Gluten-free, Dairy-free, Budget-friendly, Family
    val description: String,
    val targetCalories: Int,
    val mealsPerDay: Int,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
    val cuisineFocus: String,
    val maxCookingTimeMins: Int,
    val budgetTier: String, // Budget, Moderate, Flexible
    val sampleBreakfast: String,
    val sampleLunch: String,
    val sampleDinner: String,
    val sampleSnack: String,
    val isActive: Boolean = false,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false
)

@Entity(tableName = "meal_plan_entries")
data class MealPlanEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val mealSlot: String, // Breakfast, Morning Snack, Lunch, Evening Snack, Dinner, Pre-Workout, Post-Workout
    val recipeId: Long,
    val recipeTitle: String,
    val servings: Double = 1.0,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val prepNotes: String = "",
    val isLoggedToDiary: Boolean = false
)

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Produce, Meat & Seafood, Dairy & Eggs, Grains & Bakery, Pantry & Spices, Frozen, Beverages
    val quantity: Double,
    val unit: String,
    val estimatedCost: Double = 0.0,
    val isPurchased: Boolean = false,
    val sourceRecipeTitle: String = "Manual"
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val workoutType: String, // Home, Gym, Body-part, Cardio, Flexibility & Wellness
    val subCategory: String, // e.g., Beginner Home, No-equipment, Push, Pull, Chest, Back, HIIT, Yoga
    val targetMuscle: String, // Chest, Back, Shoulders, Biceps, Triceps, Forearms, Abs, Core, Glutes, Quadriceps, Hamstrings, Calves, Full Body, Cardiovascular
    val equipment: String, // None, Dumbbells, Barbell, Resistance Band, Kettlebell, Cable Machine, Yoga Mat
    val difficulty: String, // Beginner, Intermediate, Advanced
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultDurationSeconds: Int,
    val restSeconds: Int,
    val instructions: String,
    val safetyGuidance: String,
    val caloriesPerMinute: Int = 7
)

@Entity(tableName = "workout_programs")
data class WorkoutProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val goal: String,
    val durationDays: Int, // 7, 14, 30, 60, 90
    val difficulty: String,
    val location: String, // Home, Gym, Outdoor
    val description: String,
    val weeklyScheduleSummary: String,
    val exerciseListSummary: String,
    val completedDaysCount: Int = 0,
    val isActive: Boolean = false,
    val isCustom: Boolean = false
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val totalSetsCompleted: Int,
    val totalRepsCompleted: Int,
    val maxWeightLiftedKg: Double = 0.0,
    val isPersonalRecord: Boolean = false,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "weight_entries")
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val weightKg: Double,
    val bmi: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val neckCm: Double = 0.0,
    val shouldersCm: Double = 0.0,
    val chestCm: Double = 0.0,
    val waistCm: Double = 0.0,
    val hipsCm: Double = 0.0,
    val leftArmCm: Double = 0.0,
    val rightArmCm: Double = 0.0,
    val leftThighCm: Double = 0.0,
    val rightThighCm: Double = 0.0,
    val calvesCm: Double = 0.0,
    val localPhotoUri: String = "",
    val notes: String = ""
)

@Entity(tableName = "water_entries")
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val amountMl: Int,
    val containerLabel: String = "Glass (250 ml)",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "fasting_sessions")
data class FastingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val protocolName: String, // 12:12, 14:10, 16:8, 18:6, 20:4, Custom
    val fastingHours: Int,
    val eatingHours: Int,
    val startTimeMillis: Long,
    val targetEndTimeMillis: Long,
    val actualEndTimeMillis: Long? = null,
    val isActive: Boolean = true,
    val isCompleted: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "step_entries")
data class StepEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val steps: Int,
    val distanceKm: Double,
    val activeMinutes: Int,
    val caloriesBurned: Int,
    val source: String = "Manual" // Sensor, Manual, Health Connect
)

@Entity(tableName = "cardio_sessions")
data class CardioSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val activityType: String, // Running, Walking, Cycling
    val distanceKm: Double,
    val durationMinutes: Double,
    val avgSpeedKmh: Double,
    val paceMinPerKm: Double,
    val caloriesBurned: Int,
    val gpsUsed: Boolean = false,
    val routeSummary: String = "",
    val isPersonalRecord: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sleep_entries")
data class SleepEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val bedtimeFormatted: String, // e.g. "22:45"
    val wakeTimeFormatted: String, // e.g. "06:45"
    val durationHours: Double,
    val qualityRating: Int, // 1 to 5 stars
    val journalNotes: String = "",
    val source: String = "Manual"
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // Hydration, Movement, Nutrition, Sleep, Mindfulness
    val targetFrequencyPerDay: Int = 1,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val reminderTime: String = "09:00"
)

@Entity(tableName = "habit_logs")
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateEpochDay: Long,
    val completedCount: Int = 1
)

@Entity(tableName = "wellness_logs")
data class WellnessLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val logType: String, // Breathing, Meditation, Stretching, Mood & Stress Journal
    val durationMinutes: Int,
    val moodLabel: String, // Energized, Calm, Balanced, Tired, Stressed
    val stressLevel: Int, // 1 to 10
    val reflectionText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_calculations")
data class SavedCalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val calculatorName: String,
    val inputSummary: String,
    val resultHeadline: String,
    val explanation: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminder_configs")
data class ReminderConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // Breakfast, Lunch, Dinner, Snacks, Drinking water, Workout time, Walking, Sleep, Weight logging, Fasting schedule, Healthy habits, Daily goals
    val isEnabled: Boolean,
    val timeHour: Int,
    val timeMinute: Int,
    val frequencyLabel: String, // Daily, Every 2 Hours, Weekdays
    val quietHoursStart: String = "22:30",
    val quietHoursEnd: String = "07:00",
    val customMessage: String
)
