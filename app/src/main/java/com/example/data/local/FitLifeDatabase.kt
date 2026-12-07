package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        FoodItemEntity::class,
        FoodDiaryEntryEntity::class,
        RecipeEntity::class,
        DietPlanEntity::class,
        MealPlanEntryEntity::class,
        GroceryItemEntity::class,
        ExerciseEntity::class,
        WorkoutProgramEntity::class,
        WorkoutSessionEntity::class,
        WeightEntryEntity::class,
        BodyMeasurementEntity::class,
        WaterEntryEntity::class,
        FastingSessionEntity::class,
        StepEntryEntity::class,
        CardioSessionEntity::class,
        SleepEntryEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        WellnessLogEntity::class,
        SavedCalculationEntity::class,
        ReminderConfigEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FitLifeDatabase : RoomDatabase() {
    abstract fun fitLifeDao(): FitLifeDao

    companion object {
        @Volatile
        private var INSTANCE: FitLifeDatabase? = null

        fun getDatabase(context: Context): FitLifeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FitLifeDatabase::class.java,
                    "fitlife_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
