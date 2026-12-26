package com.example.workout.catalog

import com.example.data.local.UserProfileEntity
import com.example.workout.animation.AnimatedExercise
import com.example.workout.animation.ExerciseAnimationLibrary
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * Phase 2 Personalized Weekly Plan data structures + deterministic builder
 * assembled from the 1,135+ exercise library and adaptable on the fly via Quick Swaps.
 */
data class PlannedDayWorkout(
    val dayIndex: Int, // 0 = Mon .. 6 = Sun
    val dayShort: String, // "Mon" .. "Sun"
    val isRestDay: Boolean,
    val focusTitle: String, // e.g., "Upper Body Push", "Lower Body & Glutes", "Active Recovery"
    val categoryTag: String, // e.g., "Strength", "Fat Loss", "Mobility", "Recovery"
    val durationMinutes: Int,
    val estimatedCalories: Int,
    val equipmentSummary: String,
    val imageKey: String, // "strength" | "hiit" | "mobility"
    val exercises: List<CustomWorkoutExerciseItem>
)

data class PersonalizedWeeklyPlan(
    val id: String,
    val goal: String,
    val experience: String,
    val location: String,
    val daysPerWeek: Int,
    val sessionLengthMinutes: Int,
    val equipmentList: String,
    val dailyCalories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int,
    val stepGoal: Int,
    val createdAtMillis: Long,
    val days: List<PlannedDayWorkout>
) {
    fun toCustomWorkoutPlanForDay(day: PlannedDayWorkout): CustomWorkoutPlan {
        return CustomWorkoutPlan(
            id = "plan_day_${day.dayShort.lowercase()}",
            title = day.focusTitle,
            description = "Personalized ${goal} session (${day.durationMinutes} min • ${day.equipmentSummary})",
            location = location.lowercase(),
            estimatedMinutes = day.durationMinutes,
            createdAtMillis = createdAtMillis,
            exercises = day.exercises
        )
    }

    fun toAnimatedPlaylistForDay(day: PlannedDayWorkout): List<AnimatedExercise> {
        if (day.exercises.isEmpty()) {
            return ExerciseAnimationLibrary.allExercises.filter {
                it.category.displayName.contains("Mobility", true) ||
                    it.category.displayName.contains("Yoga", true)
            }.take(4).ifEmpty { ExerciseAnimationLibrary.allExercises.take(4) }
        }
        return day.exercises.map { item ->
            val matched = ExerciseAnimationLibrary.findBestMatch(item.exerciseName)
            matched.copy(
                name = item.exerciseName,
                defaultSets = item.sets,
                defaultRepsOrSeconds = item.repsOrSeconds,
                restSeconds = item.restSeconds
            )
        }
    }
}

object PersonalizedPlanEngine {

    private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun todayMondayIndex(): Int {
        val calDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return if (calDow == Calendar.SUNDAY) 6 else calDow - 2
    }

    private data class SplitSlot(
        val focusTitle: String,
        val categoryTag: String,
        val focusMuscles: Set<String>,
        val generatorGoal: String,
        val imageKey: String
    )

    fun buildWeeklyPlan(
        profile: UserProfileEntity,
        daysPerWeek: Int,
        sessionMinutes: Int,
        index: List<CatalogIndexEntry>
    ): PersonalizedWeeklyPlan {
        val safeDays = daysPerWeek.coerceIn(2, 7)
        val safeMinutes = sessionMinutes.coerceIn(15, 90)
        val normalizedGoal = normalizeGoal(profile.mainGoal)
        val normalizedLoc = normalizeLocation(profile.workoutLocation)
        val normalizedDiff = normalizeDifficulty(profile.fitnessExperience)
        val eqSet = parseEquipmentTags(profile.equipmentList)

        val activeDayIndices = when (safeDays) {
            2 -> setOf(0, 3) // Mon, Thu
            3 -> setOf(0, 2, 4) // Mon, Wed, Fri
            4 -> setOf(0, 1, 3, 5) // Mon, Tue, Thu, Sat
            5 -> setOf(0, 1, 2, 4, 5) // Mon, Tue, Wed, Fri, Sat
            6 -> setOf(0, 1, 2, 3, 4, 5) // Mon..Sat
            else -> setOf(0, 1, 2, 3, 4, 5, 6)
        }

        val splitRotation = splitRotationForGoal(normalizedGoal, safeDays)
        var trainingSlotCounter = 0

        val days = dayNames.mapIndexed { idx, label ->
            if (idx !in activeDayIndices) {
                val recoveryPool = pickExercisesForSlot(
                    index = index,
                    goal = "Mobility & Core",
                    location = "home",
                    equipment = setOf("none", "mat"),
                    difficulty = "beginner",
                    focusMuscles = setOf("mobility", "stretching", "yoga", "cooldowns"),
                    targetCount = 4,
                    setsOverride = 2,
                    repsOverride = 35,
                    restOverride = 20,
                    seedOffset = idx + 100
                )
                PlannedDayWorkout(
                    dayIndex = idx,
                    dayShort = label,
                    isRestDay = true,
                    focusTitle = "Active Recovery & Mobility",
                    categoryTag = "Recovery",
                    durationMinutes = 15,
                    estimatedCalories = 95,
                    equipmentSummary = "Bodyweight",
                    imageKey = "mobility",
                    exercises = recoveryPool
                )
            } else {
                val slot = splitRotation[trainingSlotCounter % splitRotation.size]
                trainingSlotCounter++

                val targetCount = when {
                    safeMinutes <= 18 -> 4
                    safeMinutes <= 28 -> 5
                    safeMinutes <= 38 -> 6
                    safeMinutes <= 50 -> 7
                    else -> 8
                }
                val (sets, reps, rest) = setsRepsRestForGoal(normalizedGoal, safeMinutes)

                val exercises = pickExercisesForSlot(
                    index = index,
                    goal = slot.generatorGoal,
                    location = normalizedLoc,
                    equipment = eqSet,
                    difficulty = normalizedDiff,
                    focusMuscles = slot.focusMuscles,
                    targetCount = targetCount,
                    setsOverride = sets,
                    repsOverride = reps,
                    restOverride = rest,
                    seedOffset = idx * 17 + trainingSlotCounter
                )

                val kcalPerMin = when (slot.imageKey) {
                    "hiit" -> 9.8
                    "mobility" -> 4.6
                    else -> 7.4
                }
                val eqLabel = if (eqSet.isEmpty() || eqSet == setOf("none") || eqSet == setOf("none", "mat")) {
                    "Bodyweight"
                } else {
                    profile.equipmentList.ifBlank { normalizedLoc.replaceFirstChar { it.uppercase() } }
                }

                PlannedDayWorkout(
                    dayIndex = idx,
                    dayShort = label,
                    isRestDay = false,
                    focusTitle = slot.focusTitle,
                    categoryTag = slot.categoryTag,
                    durationMinutes = safeMinutes,
                    estimatedCalories = (safeMinutes * kcalPerMin).toInt(),
                    equipmentSummary = eqLabel,
                    imageKey = slot.imageKey,
                    exercises = exercises
                )
            }
        }

        return PersonalizedWeeklyPlan(
            id = "plan_${UUID.randomUUID().toString().take(8)}",
            goal = normalizedGoal,
            experience = profile.fitnessExperience.ifBlank { "Intermediate" },
            location = profile.workoutLocation.ifBlank { "Both" },
            daysPerWeek = safeDays,
            sessionLengthMinutes = safeMinutes,
            equipmentList = profile.equipmentList.ifBlank { "None" },
            dailyCalories = profile.dailyCalorieTarget,
            proteinG = profile.proteinTargetG,
            carbsG = profile.carbsTargetG,
            fatG = profile.fatTargetG,
            waterMl = profile.waterGoalMl,
            stepGoal = profile.stepGoal,
            createdAtMillis = System.currentTimeMillis(),
            days = days
        )
    }

    /**
     * Quick Swap modes for Home Dashboard:
     * - "default" -> planned workout as generated
     * - "no_equipment" -> swaps all exercises to zero-equipment bodyweight alternatives
     * - "quick_15" -> condenses today's focus into a fast 15-minute express workout
     */
    fun adaptDayWorkout(
        day: PlannedDayWorkout,
        mode: String,
        goal: String,
        experience: String,
        index: List<CatalogIndexEntry>
    ): PlannedDayWorkout {
        if (mode == "default" || index.isEmpty()) return day

        return when (mode) {
            "no_equipment" -> {
                val baseCategories = day.exercises.map { it.category }.toSet().ifEmpty { setOf("full-body", "chest", "quads", "abs-core") }
                val swapped = pickExercisesForSlot(
                    index = index,
                    goal = if (goal == "Flexibility") "Mobility & Core" else if (goal == "Lose Fat") "Fat Loss" else "Strength",
                    location = "home",
                    equipment = setOf("none", "mat"),
                    difficulty = normalizeDifficulty(experience),
                    focusMuscles = baseCategories,
                    targetCount = day.exercises.size.coerceIn(4, 6),
                    setsOverride = 3,
                    repsOverride = 14,
                    restOverride = 40,
                    seedOffset = day.dayIndex + 303
                )
                day.copy(
                    focusTitle = if (day.isRestDay) day.focusTitle else "${day.focusTitle} (Bodyweight)",
                    equipmentSummary = "No Equipment",
                    exercises = swapped
                )
            }
            "quick_15" -> {
                val quickList = if (day.exercises.size >= 4) {
                    day.exercises.take(4).map {
                        it.copy(
                            sets = it.sets.coerceAtMost(3),
                            restSeconds = it.restSeconds.coerceAtMost(35)
                        )
                    }
                } else {
                    pickExercisesForSlot(
                        index = index,
                        goal = "Fat Loss",
                        location = "home",
                        equipment = setOf("none", "mat", "dumbbell"),
                        difficulty = normalizeDifficulty(experience),
                        focusMuscles = setOf("full-body", "hiit", "abs-core", "quads"),
                        targetCount = 4,
                        setsOverride = 3,
                        repsOverride = 12,
                        restOverride = 30,
                        seedOffset = day.dayIndex + 505
                    )
                }
                day.copy(
                    isRestDay = false,
                    focusTitle = "${day.focusTitle.substringBefore(" (")} Express",
                    durationMinutes = 15,
                    estimatedCalories = 145,
                    exercises = quickList
                )
            }
            else -> day
        }
    }

    private fun pickExercisesForSlot(
        index: List<CatalogIndexEntry>,
        goal: String,
        location: String,
        equipment: Set<String>,
        difficulty: String,
        focusMuscles: Set<String>,
        targetCount: Int,
        setsOverride: Int,
        repsOverride: Int,
        restOverride: Int,
        seedOffset: Int
    ): List<CustomWorkoutExerciseItem> {
        if (index.isEmpty()) {
            // Instant fallback from built-in 60-exercise animation library if JSON index isn't ready yet
            return ExerciseAnimationLibrary.allExercises
                .drop(seedOffset % 10)
                .take(targetCount)
                .map { ex ->
                    CustomWorkoutExerciseItem(
                        uid = UUID.randomUUID().toString().take(8),
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        category = ex.category.displayName.lowercase().replace(" ", "-"),
                        sets = setsOverride,
                        repsOrSeconds = ex.defaultRepsOrSeconds,
                        restSeconds = restOverride,
                        isTimed = ex.type.name == "TIMED",
                        template = ex.category.name.lowercase(),
                        equipmentProp = ex.animation.equipmentProp.name.lowercase()
                    )
                }
        }

        val pool = index.filter { ex ->
            val locOk = when (location) {
                "home" -> ex.location in setOf("home", "outdoor", "office", "travel")
                "gym" -> ex.location == "gym" || ex.location == "home"
                else -> true
            }
            val diffOk = difficulty == "all" || ex.difficulty == difficulty ||
                (difficulty == "intermediate" && ex.difficulty == "beginner")
            val eqOk = equipment.isEmpty() || "full_gym" in equipment ||
                ex.equipment.all { it == "none" || it == "mat" || it in equipment }
            locOk && diffOk && eqOk
        }.ifEmpty {
            index.filter { ex ->
                equipment.isEmpty() || ex.equipment.all { it == "none" || it == "mat" || it in equipment }
            }.ifEmpty { index }
        }

        val picked = mutableListOf<CatalogIndexEntry>()
        val usedIds = mutableSetOf<String>()

        fun pickDeterministic(candidates: List<CatalogIndexEntry>, step: Int): CatalogIndexEntry? {
            val fresh = candidates.filter { it.id !in usedIds }
            if (fresh.isEmpty()) return null
            val chosen = fresh[(seedOffset + step * 7) % fresh.size]
            picked.add(chosen)
            usedIds.add(chosen.id)
            return chosen
        }

        // Warmup opener
        pickDeterministic(pool.filter { it.category == "warmups" }, 1)

        val workingSlots = (targetCount - 2).coerceAtLeast(2)
        val mainCandidates = pool.filter { ex ->
            ex.category !in setOf("warmups", "cooldowns", "stretching") &&
                (focusMuscles.isEmpty() || ex.category in focusMuscles || ex.primaryMuscles.any { it in focusMuscles })
        }.ifEmpty {
            pool.filter { ex -> ex.category !in setOf("warmups", "cooldowns") }
        }.ifEmpty { pool }

        val grouped = mainCandidates.groupBy { it.category }.values.toList()
        var step = 0
        while (picked.size < workingSlots + 1 && grouped.isNotEmpty() && step < workingSlots * 4) {
            val bucket = grouped[(step + seedOffset) % grouped.size]
            pickDeterministic(bucket, step + 2)
            step++
        }
        var extraStep = 0
        while (picked.size < workingSlots + 1 && extraStep < 10) {
            pickDeterministic(pool, extraStep + 20) ?: break
            extraStep++
        }

        // Cooldown finisher
        pickDeterministic(pool.filter { it.category in setOf("cooldowns", "stretching") }, 99)

        return picked.map { ex ->
            val isWarmCool = ex.category in setOf("warmups", "cooldowns", "stretching")
            val isTimed = ex.type == "timed"
            CustomWorkoutExerciseItem(
                uid = UUID.randomUUID().toString().take(8),
                exerciseId = ex.id,
                exerciseName = ex.name,
                category = ex.category,
                sets = if (isWarmCool) 1 else setsOverride,
                repsOrSeconds = if (isTimed) (if (isWarmCool) 35 else 45) else repsOverride,
                restSeconds = if (isWarmCool) 15 else restOverride,
                isTimed = isTimed,
                template = ex.template,
                equipmentProp = ex.equipmentProp
            )
        }
    }

    private fun splitRotationForGoal(goal: String, daysPerWeek: Int): List<SplitSlot> {
        return when (goal) {
            "Build Muscle" -> when {
                daysPerWeek <= 3 -> listOf(
                    SplitSlot("Full Body Strength A", "Strength", setOf("chest", "quads", "back", "shoulders"), "Muscle Gain", "strength"),
                    SplitSlot("Full Body Posterior & Arms", "Strength", setOf("back", "hamstrings", "biceps", "triceps"), "Muscle Gain", "strength"),
                    SplitSlot("Full Body Hypertrophy", "Strength", setOf("chest", "glutes", "shoulders", "abs-core"), "Muscle Gain", "strength")
                )
                else -> listOf(
                    SplitSlot("Upper Body Push", "Strength", setOf("chest", "shoulders", "triceps"), "Muscle Gain", "strength"),
                    SplitSlot("Lower Body & Glutes", "Strength", setOf("quads", "hamstrings", "glutes", "calves"), "Muscle Gain", "strength"),
                    SplitSlot("Upper Body Pull", "Strength", setOf("back", "biceps", "forearms"), "Muscle Gain", "strength"),
                    SplitSlot("Shoulders, Arms & Core", "Strength", setOf("shoulders", "biceps", "triceps", "abs-core"), "Muscle Gain", "strength"),
                    SplitSlot("Lower Power & Conditioning", "Strength", setOf("quads", "glutes", "hamstrings", "kettlebell"), "Strength", "strength"),
                    SplitSlot("Full Body Pump", "Strength", setOf("chest", "back", "shoulders", "abs-core"), "Muscle Gain", "strength")
                )
            }
            "Lose Fat" -> listOf(
                SplitSlot("Metabolic HIIT Burn", "Fat Loss", setOf("hiit", "cardio", "full-body", "abs-core"), "Fat Loss", "hiit"),
                SplitSlot("Upper Body Circuit", "Strength", setOf("chest", "back", "shoulders", "triceps"), "Fat Loss", "strength"),
                SplitSlot("Lower Body & Glute Sweat", "Fat Loss", setOf("quads", "glutes", "hamstrings", "plyometrics"), "Fat Loss", "hiit"),
                SplitSlot("Core & Cardio Blast", "Fat Loss", setOf("abs-core", "hiit", "cardio"), "Fat Loss", "hiit"),
                SplitSlot("Full Body Conditioning", "Fat Loss", setOf("full-body", "kettlebell", "hiit"), "Fat Loss", "hiit")
            )
            "Flexibility" -> listOf(
                SplitSlot("Spine & Hip Mobility Flow", "Mobility", setOf("mobility", "yoga", "stretching"), "Mobility & Core", "mobility"),
                SplitSlot("Core Control & Pilates", "Mobility", setOf("pilates", "abs-core", "mobility"), "Mobility & Core", "mobility"),
                SplitSlot("Full Body Flexibility", "Mobility", setOf("stretching", "yoga", "rehab-prehab"), "Mobility & Core", "mobility"),
                SplitSlot("Shoulder & Posture Reset", "Mobility", setOf("mobility", "rehab-prehab", "stretching"), "Mobility & Core", "mobility")
            )
            else -> listOf( // "Get Fit"
                SplitSlot("Upper Body Push", "Strength", setOf("chest", "shoulders", "triceps", "abs-core"), "Strength", "strength"),
                SplitSlot("Athletic HIIT & Cardio", "HIIT", setOf("hiit", "cardio", "full-body"), "Fat Loss", "hiit"),
                SplitSlot("Lower Body & Core", "Strength", setOf("quads", "glutes", "hamstrings", "abs-core"), "Strength", "strength"),
                SplitSlot("Back, Pull & Mobility", "Strength", setOf("back", "biceps", "mobility"), "Muscle Gain", "strength"),
                SplitSlot("Full Body Conditioning", "HIIT", setOf("full-body", "kettlebell", "hiit"), "Athletic Conditioning", "hiit")
            )
        }
    }

    private fun setsRepsRestForGoal(goal: String, sessionMinutes: Int): Triple<Int, Int, Int> {
        val baseSets = if (sessionMinutes <= 20) 2 else if (sessionMinutes >= 45) 4 else 3
        return when (goal) {
            "Build Muscle" -> Triple(baseSets, 10, 75)
            "Lose Fat" -> Triple(baseSets, 15, 35)
            "Flexibility" -> Triple(2, 12, 25)
            else -> Triple(baseSets, 12, 50)
        }
    }

    fun normalizeGoal(raw: String): String {
        return when {
            raw.contains("lose", true) || raw.contains("fat", true) -> "Lose Fat"
            raw.contains("muscle", true) || raw.contains("gain", true) || raw.contains("strength", true) -> "Build Muscle"
            raw.contains("flex", true) || raw.contains("mobil", true) || raw.contains("yoga", true) -> "Flexibility"
            else -> "Get Fit"
        }
    }

    private fun normalizeLocation(raw: String): String {
        return when {
            raw.equals("Home", true) -> "home"
            raw.equals("Gym", true) -> "gym"
            raw.equals("Outdoor", true) -> "outdoor"
            else -> "all"
        }
    }

    private fun normalizeDifficulty(raw: String): String {
        return when {
            raw.contains("beg", true) -> "beginner"
            raw.contains("adv", true) -> "advanced"
            else -> "intermediate"
        }
    }

    private fun parseEquipmentTags(raw: String): Set<String> {
        val lower = raw.lowercase()
        if (lower.isBlank() || lower == "none" || lower.contains("bodyweight only")) return setOf("none", "mat")
        if (lower.contains("full gym")) return emptySet() // empty = all equipment allowed
        val tags = mutableSetOf("none", "mat")
        if (lower.contains("dumbbell")) tags.add("dumbbell")
        if (lower.contains("band")) tags.add("band")
        if (lower.contains("kettlebell")) tags.add("kettlebell")
        if (lower.contains("barbell")) tags.add("barbell")
        if (lower.contains("pull")) tags.add("pull-up bar")
        if (lower.contains("bench")) tags.add("bench")
        if (lower.contains("cable")) tags.add("cable")
        if (lower.contains("machine")) tags.add("machine")
        return tags
    }

    // --- JSON Serialization for FitLifePrefs ---

    fun toJson(plan: PersonalizedWeeklyPlan): String {
        return JSONObject().apply {
            put("id", plan.id)
            put("goal", plan.goal)
            put("experience", plan.experience)
            put("location", plan.location)
            put("daysPerWeek", plan.daysPerWeek)
            put("sessionLengthMinutes", plan.sessionLengthMinutes)
            put("equipmentList", plan.equipmentList)
            put("dailyCalories", plan.dailyCalories)
            put("proteinG", plan.proteinG)
            put("carbsG", plan.carbsG)
            put("fatG", plan.fatG)
            put("waterMl", plan.waterMl)
            put("stepGoal", plan.stepGoal)
            put("createdAtMillis", plan.createdAtMillis)
            put("days", JSONArray().apply {
                plan.days.forEach { d ->
                    put(JSONObject().apply {
                        put("dayIndex", d.dayIndex)
                        put("dayShort", d.dayShort)
                        put("isRestDay", d.isRestDay)
                        put("focusTitle", d.focusTitle)
                        put("categoryTag", d.categoryTag)
                        put("durationMinutes", d.durationMinutes)
                        put("estimatedCalories", d.estimatedCalories)
                        put("equipmentSummary", d.equipmentSummary)
                        put("imageKey", d.imageKey)
                        put("exercises", JSONArray().apply {
                            d.exercises.forEach { ex ->
                                put(JSONObject().apply {
                                    put("uid", ex.uid)
                                    put("exerciseId", ex.exerciseId)
                                    put("exerciseName", ex.exerciseName)
                                    put("category", ex.category)
                                    put("sets", ex.sets)
                                    put("repsOrSeconds", ex.repsOrSeconds)
                                    put("restSeconds", ex.restSeconds)
                                    put("isTimed", ex.isTimed)
                                    put("template", ex.template)
                                    put("equipmentProp", ex.equipmentProp)
                                })
                            }
                        })
                    })
                }
            })
        }.toString()
    }

    fun fromJson(raw: String): PersonalizedWeeklyPlan? {
        if (raw.isBlank()) return null
        return try {
            val o = JSONObject(raw)
            val daysArr = o.getJSONArray("days")
            val days = (0 until daysArr.length()).map { i ->
                val d = daysArr.getJSONObject(i)
                val exArr = d.getJSONArray("exercises")
                val exList = (0 until exArr.length()).map { j ->
                    val ex = exArr.getJSONObject(j)
                    CustomWorkoutExerciseItem(
                        uid = ex.getString("uid"),
                        exerciseId = ex.getString("exerciseId"),
                        exerciseName = ex.getString("exerciseName"),
                        category = ex.optString("category", "full-body"),
                        sets = ex.optInt("sets", 3),
                        repsOrSeconds = ex.optInt("repsOrSeconds", 12),
                        restSeconds = ex.optInt("restSeconds", 45),
                        isTimed = ex.optBoolean("isTimed", false),
                        template = ex.optString("template", "push"),
                        equipmentProp = ex.optString("equipmentProp", "none")
                    )
                }
                PlannedDayWorkout(
                    dayIndex = d.getInt("dayIndex"),
                    dayShort = d.getString("dayShort"),
                    isRestDay = d.optBoolean("isRestDay", false),
                    focusTitle = d.getString("focusTitle"),
                    categoryTag = d.optString("categoryTag", "Strength"),
                    durationMinutes = d.optInt("durationMinutes", 35),
                    estimatedCalories = d.optInt("estimatedCalories", 250),
                    equipmentSummary = d.optString("equipmentSummary", "Bodyweight"),
                    imageKey = d.optString("imageKey", "strength"),
                    exercises = exList
                )
            }
            PersonalizedWeeklyPlan(
                id = o.getString("id"),
                goal = o.getString("goal"),
                experience = o.optString("experience", "Intermediate"),
                location = o.optString("location", "Both"),
                daysPerWeek = o.optInt("daysPerWeek", 4),
                sessionLengthMinutes = o.optInt("sessionLengthMinutes", 35),
                equipmentList = o.optString("equipmentList", "None"),
                dailyCalories = o.optInt("dailyCalories", 2150),
                proteinG = o.optInt("proteinG", 150),
                carbsG = o.optInt("carbsG", 220),
                fatG = o.optInt("fatG", 65),
                waterMl = o.optInt("waterMl", 2590),
                stepGoal = o.optInt("stepGoal", 8000),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                days = days
            )
        } catch (_: Exception) {
            null
        }
    }
}
