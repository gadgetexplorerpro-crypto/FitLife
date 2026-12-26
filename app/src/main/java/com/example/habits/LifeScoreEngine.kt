package com.example.habits

import com.example.data.local.FoodDiaryEntryEntity
import com.example.data.local.StepEntryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutSessionEntity
import kotlin.math.abs
import kotlin.math.roundToInt

data class LifeScoreBreakdown(
    val totalScore: Int,
    val workoutPoints: Int,      // / 20
    val nutritionPoints: Int,    // / 20
    val stepsPoints: Int,        // / 20
    val quitStreakPoints: Int,   // / 20
    val goodHabitsPoints: Int,   // / 20
    val statusLabel: String
)

data class TriggerInsightsSummary(
    val totalLogs: Int,
    val urgesBeatenTotal: Int,
    val riskyTimeWindow: String,
    val topMood: String,
    val topPlace: String,
    val topTriggers: List<Pair<String, Int>>,
    val actionableTips: List<String>
)

object LifeScoreEngine {

    fun calculateDailyScore(
        epochDay: Long,
        profile: UserProfileEntity,
        diaryEntries: List<FoodDiaryEntryEntity>,
        waterMl: Int,
        steps: StepEntryEntity?,
        workouts: List<WorkoutSessionEntity>,
        vault: HabitVaultSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): LifeScoreBreakdown {
        // 1. Workout (0-20)
        val dayWorkouts = workouts.filter { it.dateEpochDay == epochDay }
        val workoutMins = dayWorkouts.sumOf { it.durationMinutes }
        val workoutPts = when {
            dayWorkouts.isEmpty() -> 0
            workoutMins >= 30 -> 20
            else -> (10 + (workoutMins / 30.0 * 10.0)).roundToInt().coerceIn(0, 20)
        }

        // 2. Nutrition & Hydration (0-20)
        val dayMeals = diaryEntries.filter { it.dateEpochDay == epochDay }
        val calIn = dayMeals.sumOf { it.calories }
        val calTarget = profile.dailyCalorieTarget.coerceAtLeast(1200)
        val nutritionPts = if (dayMeals.isEmpty() && waterMl <= 0) {
            0
        } else {
            val mealLogPts = if (dayMeals.isNotEmpty()) 6 else 0
            val calRatioDiff = abs(calIn - calTarget).toDouble() / calTarget.toDouble()
            val calAlignmentPts = when {
                calIn <= 0 -> 0
                calRatioDiff <= 0.15 -> 8
                calRatioDiff <= 0.30 -> 5
                else -> 3
            }
            val waterRatio = (waterMl.toDouble() / profile.waterGoalMl.coerceAtLeast(1).toDouble()).coerceIn(0.0, 1.0)
            val waterPts = (waterRatio * 6.0).roundToInt()
            (mealLogPts + calAlignmentPts + waterPts).coerceIn(0, 20)
        }

        // 3. Steps (0-20)
        val stepCount = steps?.steps ?: 0
        val stepGoal = profile.stepGoal.coerceAtLeast(1000)
        val stepsPts = ((stepCount.toDouble() / stepGoal.toDouble()).coerceIn(0.0, 1.0) * 20.0).roundToInt()

        // 4. Quit-Habit Streaks (0-20)
        val quitPts = if (vault.quitHabits.isEmpty()) {
            10 // Neutral baseline when user hasn't added any quit habits yet
        } else {
            val dayCheckIns = vault.quitCheckIns.filter { it.dateEpochDay == epochDay }
            val anyRelapsedToday = dayCheckIns.any { it.status == QuitCheckInStatus.RELAPSED }
            val anyCleanOrStruggledToday = dayCheckIns.any {
                it.status == QuitCheckInStatus.CLEAN || it.status == QuitCheckInStatus.STRUGGLED
            }
            val maxCleanHours = vault.quitHabits.maxOfOrNull { it.currentStreakHours(nowMillis) } ?: 0L
            val urgeWinsToday = vault.urgeRescueLogs.count { it.dateEpochDay == epochDay && it.beaten }
            when {
                anyRelapsedToday && urgeWinsToday == 0 -> 6 // Restarting without shame still preserves momentum points
                anyCleanOrStruggledToday -> (15 + minOf(5, (maxCleanHours / 24L).toInt() + urgeWinsToday * 2)).coerceIn(0, 20)
                maxCleanHours >= 24L -> 18
                maxCleanHours >= 1L -> 14
                else -> 10
            }
        }

        // 5. Good-Habit Completion (0-20)
        val growPts = if (vault.growHabits.isEmpty()) {
            val bonusMed = if (vault.meditationLogs.any { it.dateEpochDay == epochDay }) 5 else 0
            val bonusJournal = if (vault.journalEntries.any { it.dateEpochDay == epochDay }) 5 else 0
            (8 + bonusMed + bonusJournal).coerceIn(0, 20)
        } else {
            val completedCount = vault.growHabits.count { epochDay in it.completedEpochDays }
            val ratio = completedCount.toDouble() / vault.growHabits.size.toDouble()
            val basePts = (ratio * 16.0).roundToInt()
            val bonusMed = if (vault.meditationLogs.any { it.dateEpochDay == epochDay }) 2 else 0
            val bonusJournal = if (vault.journalEntries.any { it.dateEpochDay == epochDay }) 2 else 0
            (basePts + bonusMed + bonusJournal).coerceIn(0, 20)
        }

        val total = (workoutPts + nutritionPts + stepsPts + quitPts + growPts).coerceIn(0, 100)
        val label = when {
            total >= 85 -> "Thriving"
            total >= 70 -> "Strong Momentum"
            total >= 50 -> "Steady Progress"
            total >= 25 -> "Building Rhythm"
            else -> "Fresh Start"
        }

        return LifeScoreBreakdown(
            totalScore = total,
            workoutPoints = workoutPts,
            nutritionPoints = nutritionPts,
            stepsPoints = stepsPts,
            quitStreakPoints = quitPts,
            goodHabitsPoints = growPts,
            statusLabel = label
        )
    }

    fun calculateLifeScoreHistory(
        todayEpochDay: Long,
        daysCount: Int,
        profile: UserProfileEntity,
        allDiary: List<FoodDiaryEntryEntity>,
        waterByDay: Map<Long, Int>,
        stepsByDay: Map<Long, StepEntryEntity>,
        workouts: List<WorkoutSessionEntity>,
        vault: HabitVaultSnapshot
    ): List<Float> {
        return (daysCount - 1 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val score = calculateDailyScore(
                epochDay = day,
                profile = profile,
                diaryEntries = allDiary,
                waterMl = waterByDay[day] ?: 0,
                steps = stepsByDay[day],
                workouts = workouts,
                vault = vault
            ).totalScore
            score.toFloat()
        }
    }

    fun analyzeTriggers(
        triggers: List<TriggerLogEntry>,
        urgeLogs: List<UrgeRescueLog>
    ): TriggerInsightsSummary {
        val urgesBeaten = urgeLogs.count { it.beaten }
        if (triggers.isEmpty()) {
            return TriggerInsightsSummary(
                totalLogs = 0,
                urgesBeatenTotal = urgesBeaten,
                riskyTimeWindow = "Not enough logs yet",
                topMood = "—",
                topPlace = "—",
                topTriggers = emptyList(),
                actionableTips = listOf(
                    "Log triggers right after an urge or close call to uncover your highest-risk times.",
                    "Keep your phone out of reach during late evenings and replace scrolling with a 2-minute movement set."
                )
            )
        }

        val windowCounts = triggers.groupingBy { entry ->
            when (entry.hourOfDay) {
                in 5..11 -> "Morning (5 AM – 12 PM)"
                in 12..16 -> "Afternoon (12 PM – 5 PM)"
                in 17..20 -> "Evening (5 PM – 9 PM)"
                else -> "Late Night (9 PM – 5 AM)"
            }
        }.eachCount()
        val riskyWindow = windowCounts.maxByOrNull { it.value }?.key ?: "Evening"

        val moodCounts = triggers.groupingBy { it.mood.ifBlank { "Stressed" } }.eachCount()
        val placeCounts = triggers.groupingBy { it.place.ifBlank { "Home" } }.eachCount()
        val topMood = moodCounts.maxByOrNull { it.value }?.key ?: "Stressed"
        val topPlace = placeCounts.maxByOrNull { it.value }?.key ?: "Home"

        val triggerPatterns = triggers
            .mapNotNull { it.beforeEvent.trim().takeIf { b -> b.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key to it.value }

        val tips = buildList {
            add("Your highest-risk window is $riskyWindow — set a 5-minute wind-down or workout routine before that hour.")
            when (topMood.lowercase()) {
                "stressed", "anxious", "overwhelmed" ->
                    add("When feeling $topMood, try 60 seconds of 4-7-8 breathing or a brisk walk before acting on impulse.")
                "bored", "lonely" ->
                    add("Notice when boredom or loneliness hits at $topPlace — message a trusted friend, read, or open Urge SOS.")
                "tired" ->
                    add("Fatigue weakens willpower. Protect an earlier bedtime and charge devices outside your sleeping area.")
                else ->
                    add("Pause for 90 seconds when triggered at $topPlace — most urges peak and fade like a wave.")
            }
            if (urgesBeaten > 0) {
                add("You've already overridden $urgesBeaten urge${if (urgesBeaten == 1) "" else "s"} — every win rewires your brain's default response.")
            }
        }

        return TriggerInsightsSummary(
            totalLogs = triggers.size,
            urgesBeatenTotal = urgesBeaten,
            riskyTimeWindow = riskyWindow,
            topMood = topMood,
            topPlace = topPlace,
            topTriggers = triggerPatterns,
            actionableTips = tips
        )
    }
}
