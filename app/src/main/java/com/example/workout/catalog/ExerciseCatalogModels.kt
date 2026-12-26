package com.example.workout.catalog

/**
 * Global training environment toggle shown at the top of FitLife.
 */
enum class HomeGymFilterMode(val label: String) {
    ALL("All"),
    HOME("Home"),
    GYM("Gym")
}

enum class CatalogSortOption(val label: String) {
    RELEVANCE("Best Match"),
    NAME_ASC("A–Z"),
    DIFFICULTY_ASC("Easiest First"),
    CALORIES_DESC("Highest Burn"),
    FAVORITES_FIRST("Favorites First")
}

data class CatalogCategoryMeta(
    val id: String,
    val title: String,
    val file: String,
    val count: Int,
    val homeCount: Int,
    val gymCount: Int
)

/**
 * Compact search-index record loaded once at startup from index.json (~120KB for 1,135 exercises).
 * Full exercise details are loaded lazily per category and cached in an LRU store.
 */
data class CatalogIndexEntry(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val category: String,
    val primaryMuscles: List<String>,
    val equipment: List<String>,
    val location: String,
    val difficulty: String,
    val type: String,
    val caloriesPerMinute: Float,
    val template: String,
    val equipmentProp: String,
    val tags: List<String>,
    val isCustom: Boolean = false,
    val customImageUri: String = ""
)

data class CatalogAnimationConfig(
    val engine: String = "skeleton",
    val template: String = "push",
    val stanceWidth: String = "standard",
    val grip: String = "standard",
    val rangeScale: Float = 1.0f,
    val tempo: String = "2-1-2",
    val defaultView: String = "side",
    val equipmentProp: String = "none",
    val imageUrl: String = "",
    val lottieUrl: String = "",
    val videoUrl: String = ""
)

data class CatalogExercise(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val category: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val location: String,
    val equipment: List<String>,
    val difficulty: String,
    val type: String,
    val defaultSets: Int,
    val defaultRepsOrSeconds: Int,
    val restSeconds: Int,
    val caloriesPerMinute: Float,
    val mechanics: String,
    val force: String,
    val formCues: List<String>,
    val commonMistakes: List<String>,
    val easierVariationId: String? = null,
    val harderVariationId: String? = null,
    val animation: CatalogAnimationConfig,
    val tags: List<String>,
    val notes: String = "",
    val isCustom: Boolean = false
)

data class CustomWorkoutExerciseItem(
    val uid: String,
    val exerciseId: String,
    val exerciseName: String,
    val category: String,
    val sets: Int,
    val repsOrSeconds: Int,
    val restSeconds: Int,
    val isTimed: Boolean,
    val template: String = "push",
    val equipmentProp: String = "none",
    val supersetGroup: String = ""
)

data class CustomWorkoutPlan(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    val estimatedMinutes: Int,
    val createdAtMillis: Long,
    val exercises: List<CustomWorkoutExerciseItem>
)

data class ExerciseHistoryRecord(
    val id: String,
    val exerciseId: String,
    val exerciseName: String,
    val timestampMillis: Long,
    val weightKg: Float,
    val reps: Int,
    val sets: Int,
    val notes: String = ""
) {
    val estimated1RmKg: Float
        get() = if (weightKg <= 0f) reps.toFloat() else weightKg * (1f + reps / 30f)
    val volumeKg: Float
        get() = if (weightKg <= 0f) (reps * sets).toFloat() else weightKg * reps * sets
}

data class ProgramDayPlan(
    val dayLabel: String,
    val focusTitle: String,
    val exerciseIds: List<String>
)

data class ReadyMadeProgram(
    val id: String,
    val title: String,
    val subtitle: String,
    val weeks: Int,
    val daysPerWeek: Int,
    val goal: String,
    val location: String, // "home", "gym", "all"
    val difficulty: String,
    val description: String,
    val days: List<ProgramDayPlan>
)
