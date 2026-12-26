package com.example.habits

import java.util.UUID
import java.util.concurrent.TimeUnit

val QUIT_MILESTONE_DAYS = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)

enum class QuitCheckInStatus(val label: String) {
    CLEAN("Clean"),
    STRUGGLED("Struggled"),
    RELAPSED("Relapsed")
}

data class QuitHabitPreset(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val defaultMoneyPerDay: Double,
    val defaultMinutesPerDay: Int
)

val QUIT_HABIT_PRESETS = listOf(
    QuitHabitPreset("porn", "Pornography", "Reclaim focus, energy, and real connection", 0.0, 35),
    QuitHabitPreset("masturbation", "Masturbation", "Build self-mastery and steady drive", 0.0, 25),
    QuitHabitPreset("smoking", "Smoking", "Cleaner lungs, stronger stamina, saved money", 8.0, 45),
    QuitHabitPreset("vaping", "Vaping", "Break nicotine loops and breathe easier", 6.0, 30),
    QuitHabitPreset("social_media", "Social Media Addiction", "Win back hours of deep attention", 0.0, 90),
    QuitHabitPreset("junk_food", "Junk Food", "Fuel clean energy and steady weight", 10.0, 20),
    QuitHabitPreset("sugar", "Added Sugar", "Calm cravings and stabilize daily mood", 4.0, 15),
    QuitHabitPreset("gaming", "Excessive Gaming", "Balance rest, movement, and real goals", 2.0, 90),
    QuitHabitPreset("procrastination", "Procrastination", "Start small and keep promises to yourself", 0.0, 60)
)

data class GrowHabitPreset(
    val key: String,
    val displayName: String,
    val defaultTargetLabel: String,
    val defaultHour: Int,
    val defaultMinute: Int
)

val GROW_HABIT_PRESETS = listOf(
    GrowHabitPreset("water", "Drink Water", "2.5L daily hydration", 9, 0),
    GrowHabitPreset("sleep", "Sleep 7.5+ Hours", "Lights out on schedule", 22, 30),
    GrowHabitPreset("prayer_meditation", "Prayer / Meditation", "10 min stillness & gratitude", 7, 0),
    GrowHabitPreset("reading", "Reading", "15+ pages or 20 minutes", 20, 30),
    GrowHabitPreset("journaling", "Daily Journaling", "Mood & gratitude check-in", 21, 0),
    GrowHabitPreset("morning_routine", "Morning Routine", "Sunlight, stretch, no phone first 20m", 7, 30),
    GrowHabitPreset("walking", "Daily Walk", "15–30 min brisk walk", 18, 0)
)

data class QuitHabit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val presetKey: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val lastRelapseAtMillis: Long? = null,
    val bestStreakHours: Long = 0L,
    val dailyMoneySaved: Double = 0.0,
    val dailyMinutesSaved: Int = 30,
    val urgesBeatenCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun currentStreakHours(nowMillis: Long = System.currentTimeMillis()): Long {
        val elapsedMs = (nowMillis - startedAtMillis).coerceAtLeast(0L)
        return TimeUnit.MILLISECONDS.toHours(elapsedMs)
    }

    fun currentStreakDays(nowMillis: Long = System.currentTimeMillis()): Int =
        (currentStreakHours(nowMillis) / 24L).toInt()

    fun remainingHoursToday(nowMillis: Long = System.currentTimeMillis()): Int =
        (currentStreakHours(nowMillis) % 24L).toInt()

    fun effectiveBestStreakHours(nowMillis: Long = System.currentTimeMillis()): Long =
        maxOf(bestStreakHours, currentStreakHours(nowMillis))

    fun effectiveBestStreakDays(nowMillis: Long = System.currentTimeMillis()): Int =
        (effectiveBestStreakHours(nowMillis) / 24L).toInt()

    fun moneySavedTotal(nowMillis: Long = System.currentTimeMillis()): Double {
        if (dailyMoneySaved <= 0.0) return 0.0
        return (currentStreakHours(nowMillis) / 24.0) * dailyMoneySaved
    }

    fun minutesSavedTotal(nowMillis: Long = System.currentTimeMillis()): Int {
        if (dailyMinutesSaved <= 0) return 0
        return ((currentStreakHours(nowMillis) / 24.0) * dailyMinutesSaved).toInt()
    }

    fun unlockedMilestones(nowMillis: Long = System.currentTimeMillis()): List<Int> {
        val bestDays = effectiveBestStreakDays(nowMillis)
        return QUIT_MILESTONE_DAYS.filter { bestDays >= it }
    }

    fun nextMilestoneDays(nowMillis: Long = System.currentTimeMillis()): Int? {
        val days = currentStreakDays(nowMillis)
        return QUIT_MILESTONE_DAYS.firstOrNull { it > days }
    }
}

data class QuitCheckIn(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val dateEpochDay: Long,
    val status: QuitCheckInStatus,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class TriggerLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val habitName: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val hourOfDay: Int,
    val mood: String,
    val place: String,
    val beforeEvent: String
)

data class UrgeRescueLog(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateEpochDay: Long,
    val beaten: Boolean,
    val durationSeconds: Int
)

data class GrowHabit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val presetKey: String,
    val targetLabel: String = "Daily check-in",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val completedEpochDays: Set<Long> = emptySet(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun currentStreak(todayEpochDay: Long): Int {
        if (completedEpochDays.isEmpty()) return 0
        var cursor = if (todayEpochDay in completedEpochDays) todayEpochDay else todayEpochDay - 1
        var streak = 0
        while (cursor in completedEpochDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun bestStreak(): Int {
        if (completedEpochDays.isEmpty()) return 0
        val sorted = completedEpochDays.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }
}

data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateEpochDay: Long,
    val mood: String,
    val gratitudePrompt: String,
    val gratitudeText: String,
    val reflectionText: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class WeeklyReflection(
    val id: String = UUID.randomUUID().toString(),
    val weekStartEpochDay: Long,
    val wins: String,
    val challenges: String,
    val nextWeekFocus: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class MeditationSessionLog(
    val id: String = UUID.randomUUID().toString(),
    val style: String,
    val durationMinutes: Int,
    val dateEpochDay: Long,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class HabitPrivacySettings(
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val hideInAppSwitcher: Boolean = false,
    val quitIntroSeen: Boolean = false,
    val myWhyText: String = ""
)

data class HabitVaultSnapshot(
    val quitHabits: List<QuitHabit> = emptyList(),
    val quitCheckIns: List<QuitCheckIn> = emptyList(),
    val triggerLogs: List<TriggerLogEntry> = emptyList(),
    val urgeRescueLogs: List<UrgeRescueLog> = emptyList(),
    val growHabits: List<GrowHabit> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val weeklyReflections: List<WeeklyReflection> = emptyList(),
    val meditationLogs: List<MeditationSessionLog> = emptyList(),
    val privacy: HabitPrivacySettings = HabitPrivacySettings()
)

sealed interface HabitVaultUiState {
    data object Loading : HabitVaultUiState
    data class Ready(val snapshot: HabitVaultSnapshot) : HabitVaultUiState
    data class Error(val message: String) : HabitVaultUiState
}
