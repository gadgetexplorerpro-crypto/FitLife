package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight, instant key-value store for step-by-step onboarding resume state,
 * Ramadan Mode, Health Connect sync status, First-Run Tour state, and one-time toast flags.
 * Preserves full binary compatibility with existing Room database tables.
 */
class FitLifePrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("fitlife_premium_prefs", Context.MODE_PRIVATE)

    var onboardingSavedStep: Int
        get() = prefs.getInt("onboarding_saved_step", 1)
        set(value) = prefs.edit().putInt("onboarding_saved_step", value).apply()

    var ramadanModeEnabled: Boolean
        get() = prefs.getBoolean("ramadan_mode_enabled", false)
        set(value) = prefs.edit().putBoolean("ramadan_mode_enabled", value).apply()

    var workoutDaysPerWeek: Int
        get() = prefs.getInt("workout_days_per_week", 4)
        set(value) = prefs.edit().putInt("workout_days_per_week", value.coerceIn(2, 6)).apply()

    var selectedOnboardingHabits: Set<String>
        get() = prefs.getStringSet(
            "selected_onboarding_habits",
            setOf("Drink more water", "Sleep better", "Walk more")
        ) ?: emptySet()
        set(value) = prefs.edit().putStringSet("selected_onboarding_habits", value).apply()

    var healthConnectConnected: Boolean
        get() = prefs.getBoolean("health_connect_connected", false)
        set(value) = prefs.edit().putBoolean("health_connect_connected", value).apply()

    var firstRunTourCompleted: Boolean
        get() = prefs.getBoolean("first_run_tour_completed", false)
        set(value) = prefs.edit().putBoolean("first_run_tour_completed", value).apply()

    var dashboardGeneratedToastShown: Boolean
        get() = prefs.getBoolean("dashboard_generated_toast_shown", false)
        set(value) = prefs.edit().putBoolean("dashboard_generated_toast_shown", value).apply()

    var activeChallengeIds: Set<String>
        get() = prefs.getStringSet("active_challenge_ids", setOf("7day_hydration", "30day_desi_fit")) ?: emptySet()
        set(value) = prefs.edit().putStringSet("active_challenge_ids", value).apply()

    // Draft onboarding fields saved after every step so the user can close the app and resume
    var draftName: String
        get() = prefs.getString("draft_name", "") ?: ""
        set(value) = prefs.edit().putString("draft_name", value).apply()

    var draftGoal: String
        get() = prefs.getString("draft_goal", "Lose weight") ?: "Lose weight"
        set(value) = prefs.edit().putString("draft_goal", value).apply()

    var draftGender: String
        get() = prefs.getString("draft_gender", "Male") ?: "Male"
        set(value) = prefs.edit().putString("draft_gender", value).apply()

    var draftAge: Int
        get() = prefs.getInt("draft_age", 25)
        set(value) = prefs.edit().putInt("draft_age", value).apply()

    var draftHeightCm: Double
        get() = prefs.getFloat("draft_height_cm", 175f).toDouble()
        set(value) = prefs.edit().putFloat("draft_height_cm", value.toFloat()).apply()

    var draftCurrentWeightKg: Double
        get() = prefs.getFloat("draft_current_weight_kg", 74f).toDouble()
        set(value) = prefs.edit().putFloat("draft_current_weight_kg", value.toFloat()).apply()

    var draftTargetWeightKg: Double
        get() = prefs.getFloat("draft_target_weight_kg", 68f).toDouble()
        set(value) = prefs.edit().putFloat("draft_target_weight_kg", value.toFloat()).apply()

    var draftUseMetric: Boolean
        get() = prefs.getBoolean("draft_use_metric", true)
        set(value) = prefs.edit().putBoolean("draft_use_metric", value).apply()

    var draftActivityLevel: String
        get() = prefs.getString("draft_activity_level", "Active") ?: "Active"
        set(value) = prefs.edit().putString("draft_activity_level", value).apply()

    var draftWorkoutLocation: String
        get() = prefs.getString("draft_workout_location", "Both") ?: "Both"
        set(value) = prefs.edit().putString("draft_workout_location", value).apply()

    var draftEquipment: String
        get() = prefs.getString("draft_equipment", "Dumbbells, Bands") ?: "Dumbbells, Bands"
        set(value) = prefs.edit().putString("draft_equipment", value).apply()

    var draftExperience: String
        get() = prefs.getString("draft_experience", "Intermediate") ?: "Intermediate"
        set(value) = prefs.edit().putString("draft_experience", value).apply()

    var draftDietStyle: String
        get() = prefs.getString("draft_diet_style", "Desi-friendly") ?: "Desi-friendly"
        set(value) = prefs.edit().putString("draft_diet_style", value).apply()

    var draftDislikedFoods: String
        get() = prefs.getString("draft_disliked_foods", "None") ?: "None"
        set(value) = prefs.edit().putString("draft_disliked_foods", value).apply()

    fun saveOnboardingDraftBatch(
        stepNumber: Int,
        profile: UserProfileEntity,
        workoutDays: Int,
        habits: Set<String>,
        ramadan: Boolean,
        healthConnect: Boolean
    ) {
        prefs.edit()
            .putInt("onboarding_saved_step", stepNumber)
            .putString("draft_name", profile.name)
            .putString("draft_goal", profile.mainGoal)
            .putString("draft_gender", profile.sex)
            .putInt("draft_age", profile.age)
            .putFloat("draft_height_cm", profile.heightCm.toFloat())
            .putFloat("draft_current_weight_kg", profile.currentWeightKg.toFloat())
            .putFloat("draft_target_weight_kg", profile.targetWeightKg.toFloat())
            .putBoolean("draft_use_metric", profile.useMetricUnits)
            .putString("draft_activity_level", profile.activityLevel)
            .putString("draft_workout_location", profile.workoutLocation)
            .putString("draft_equipment", profile.equipmentList)
            .putString("draft_experience", profile.fitnessExperience)
            .putString("draft_diet_style", profile.dietaryPreference)
            .putString("draft_disliked_foods", profile.dislikedFoods)
            .putInt("workout_days_per_week", workoutDays.coerceIn(2, 6))
            .putStringSet("selected_onboarding_habits", habits)
            .putBoolean("ramadan_mode_enabled", ramadan)
            .putBoolean("health_connect_connected", healthConnect)
            .apply()
    }

    var motionPermissionExplained: Boolean
        get() = prefs.getBoolean("motion_permission_explained", false)
        set(value) = prefs.edit().putBoolean("motion_permission_explained", value).apply()

    var lastHealthConnectSyncMillis: Long
        get() = prefs.getLong("last_hc_sync_millis", 0L)
        set(value) = prefs.edit().putLong("last_hc_sync_millis", value).apply()

    var dismissedSmartGoalEpochDay: Long
        get() = prefs.getLong("dismissed_smart_goal_day", -1L)
        set(value) = prefs.edit().putLong("dismissed_smart_goal_day", value).apply()

    fun isHalfwayStepNotified(epochDay: Long): Boolean =
        prefs.getBoolean("step_halfway_notified_$epochDay", false)

    fun setHalfwayStepNotified(epochDay: Long) {
        prefs.edit().putBoolean("step_halfway_notified_$epochDay", true).apply()
    }

    fun isGoalStepNotified(epochDay: Long): Boolean =
        prefs.getBoolean("step_goal_notified_$epochDay", false)

    fun setGoalStepNotified(epochDay: Long) {
        prefs.edit().putBoolean("step_goal_notified_$epochDay", true).apply()
    }

    fun isSixPmNudgeNotified(epochDay: Long): Boolean =
        prefs.getBoolean("step_6pm_nudge_$epochDay", false)

    fun setSixPmNudgeNotified(epochDay: Long) {
        prefs.edit().putBoolean("step_6pm_nudge_$epochDay", true).apply()
    }

    /**
     * Returns 24 hourly step buckets (00:00 through 23:00) for the given epochDay.
     */
    fun getHourlySteps(epochDay: Long, fallbackTotalSteps: Int = 0): List<Int> {
        val raw = prefs.getString("hourly_steps_$epochDay", null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.toIntOrNull() }
            if (parsed.size == 24) {
                val sum = parsed.sum()
                if (fallbackTotalSteps <= sum) return parsed
                // Attribute any new delta to the current hour
                val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                val updated = parsed.toMutableList()
                updated[currentHour] = updated[currentHour] + (fallbackTotalSteps - sum)
                saveHourlySteps(epochDay, updated)
                return updated
            }
        }
        if (fallbackTotalSteps <= 0) return List(24) { 0 }
        val distributed = distributeStepsAcrossDay(fallbackTotalSteps)
        saveHourlySteps(epochDay, distributed)
        return distributed
    }

    fun addStepsToCurrentHour(epochDay: Long, deltaSteps: Int, currentTotalSteps: Int) {
        if (deltaSteps <= 0) return
        val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).coerceIn(0, 23)
        val buckets = getHourlySteps(epochDay, (currentTotalSteps - deltaSteps).coerceAtLeast(0)).toMutableList()
        buckets[currentHour] = (buckets[currentHour] + deltaSteps).coerceAtLeast(0)
        saveHourlySteps(epochDay, buckets)
    }

    private fun saveHourlySteps(epochDay: Long, buckets: List<Int>) {
        prefs.edit().putString("hourly_steps_$epochDay", buckets.joinToString(",")).apply()
    }

    private fun distributeStepsAcrossDay(totalSteps: Int): List<Int> {
        val buckets = MutableList(24) { 0 }
        val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).coerceIn(8, 22)
        val weights = listOf(7 to 0.12, 9 to 0.18, 12 to 0.22, 15 to 0.16, 18 to 0.20, 20 to 0.12)
        var allocated = 0
        for ((hour, weight) in weights) {
            val targetHour = minOf(hour, currentHour)
            val share = (totalSteps * weight).toInt()
            buckets[targetHour] += share
            allocated += share
        }
        val remainder = (totalSteps - allocated).coerceAtLeast(0)
        buckets[currentHour] += remainder
        return buckets
    }

    // --- Streak Freeze (1 free per week) ---
    private fun currentEpochWeek(): Long = (System.currentTimeMillis() / (1000L * 60 * 60 * 24 * 7))

    fun isStreakFreezeAvailableThisWeek(): Boolean {
        val usedWeek = prefs.getLong("streak_freeze_used_week", -1L)
        return usedWeek != currentEpochWeek()
    }

    fun isStreakFreezeActiveThisWeek(): Boolean {
        val activeWeek = prefs.getLong("streak_freeze_active_week", -1L)
        return activeWeek == currentEpochWeek()
    }

    fun activateWeeklyStreakFreeze(): Boolean {
        val week = currentEpochWeek()
        if (prefs.getLong("streak_freeze_used_week", -1L) == week) return false
        prefs.edit()
            .putLong("streak_freeze_used_week", week)
            .putLong("streak_freeze_active_week", week)
            .apply()
        return true
    }

    // --- Smart Notifications Cap (Max 3 per day, never spammy) ---
    fun canSendSmartNotification(epochDay: Long): Boolean {
        val sentToday = prefs.getInt("smart_notif_count_$epochDay", 0)
        return sentToday < 3
    }

    fun recordSmartNotificationSent(epochDay: Long) {
        val current = prefs.getInt("smart_notif_count_$epochDay", 0)
        prefs.edit().putInt("smart_notif_count_$epochDay", current + 1).apply()
    }

    // --- Pro 4 Accent Color Themes ("Mint", "Cyan", "Cobalt", "Coral") ---
    var proAccentTheme: String
        get() = prefs.getString("pro_accent_theme", "Mint") ?: "Mint"
        set(value) = prefs.edit().putString("pro_accent_theme", value).apply()

    // --- Referral ("Invite 3 friends -> 1 month Pro free") ---
    var referredFriendsCount: Int
        get() = prefs.getInt("referred_friends_count", 1)
        set(value) = prefs.edit().putInt("referred_friends_count", value.coerceIn(0, 10)).apply()

    var referralProMonthClaimed: Boolean
        get() = prefs.getBoolean("referral_pro_month_claimed", false)
        set(value) = prefs.edit().putBoolean("referral_pro_month_claimed", value).apply()

    // --- Friends & Cheers ---
    var customFriendsListRaw: String
        get() = prefs.getString("custom_friends_list_raw", "") ?: ""
        set(value) = prefs.edit().putString("custom_friends_list_raw", value).apply()

    var customGroupChallengesRaw: String
        get() = prefs.getString("custom_group_challenges_raw", "") ?: ""
        set(value) = prefs.edit().putString("custom_group_challenges_raw", value).apply()

    fun getFriendCheers(friendName: String): Int =
        prefs.getInt("friend_cheers_${friendName.lowercase().replace(" ", "_")}", 3)

    fun incrementFriendCheers(friendName: String): Int {
        val key = "friend_cheers_${friendName.lowercase().replace(" ", "_")}"
        val next = prefs.getInt(key, 3) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }

    // --- Rate FitLife Happy-Moment Prompt (Max once a month) ---
    fun canShowRatePromptThisMonth(): Boolean {
        val lastShownMillis = prefs.getLong("last_rate_prompt_millis", 0L)
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000L
        return (System.currentTimeMillis() - lastShownMillis) >= thirtyDaysMillis
    }

    fun markRatePromptShown() {
        prefs.edit().putLong("last_rate_prompt_millis", System.currentTimeMillis()).apply()
    }

    // --- 2-Week AI Adaptive Calorie Target Adjustment ---
    var lastBiweeklyCalorieAdjustmentEpochDay: Long
        get() = prefs.getLong("last_biweekly_cal_adj_day", 0L)
        set(value) = prefs.edit().putLong("last_biweekly_cal_adj_day", value).apply()

    // --- Workout Animation & Voice Coaching Settings ---
    var voiceCoachingEnabled: Boolean
        get() = prefs.getBoolean("voice_coaching_enabled", true)
        set(value) = prefs.edit().putBoolean("voice_coaching_enabled", value).apply()

    var reducedMotionEnabled: Boolean
        get() = prefs.getBoolean("reduced_motion_enabled", false)
        set(value) = prefs.edit().putBoolean("reduced_motion_enabled", value).apply()

    // --- Phase 2: 6-Step Personalization & Adaptive Home State ---
    var sessionLengthMinutes: Int
        get() = prefs.getInt("session_length_minutes", 35).coerceIn(15, 90)
        set(value) = prefs.edit().putInt("session_length_minutes", value.coerceIn(15, 90)).apply()

    var personalizedWeeklyPlanJson: String
        get() = prefs.getString("personalized_weekly_plan_json", "") ?: ""
        set(value) = prefs.edit().putString("personalized_weekly_plan_json", value).apply()

    var todayQuickSwapMode: String
        get() = prefs.getString("today_quick_swap_mode", "default") ?: "default"
        set(value) = prefs.edit().putString("today_quick_swap_mode", value).apply()

    var todayFocusDayOffset: Int
        get() = prefs.getInt("today_focus_day_offset", 0)
        set(value) = prefs.edit().putInt("today_focus_day_offset", value).apply()

    // --- Movable AI Coach Orb Position ---
    var aiOrbSnapRight: Boolean
        get() = prefs.getBoolean("ai_orb_snap_right", true)
        set(value) = prefs.edit().putBoolean("ai_orb_snap_right", value).apply()

    var aiOrbYFraction: Float
        get() = prefs.getFloat("ai_orb_y_fraction", 0.90f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat("ai_orb_y_fraction", value.coerceIn(0f, 1f)).apply()

    // --- First-Time UX: Getting Started Checklist, First Workout Launch & One-Time Coach Marks ---
    var gettingStartedDismissed: Boolean
        get() = prefs.getBoolean("getting_started_dismissed", false)
        set(value) = prefs.edit().putBoolean("getting_started_dismissed", value).apply()

    var pendingFirstWorkoutTrigger: Boolean
        get() = prefs.getBoolean("pending_first_workout_trigger", false)
        set(value) = prefs.edit().putBoolean("pending_first_workout_trigger", value).apply()

    var seenCoachMarkKeys: Set<String>
        get() = prefs.getStringSet("seen_coach_mark_keys", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("seen_coach_mark_keys", value).apply()

    fun hasSeenCoachMark(key: String): Boolean = seenCoachMarkKeys.contains(key)

    fun markCoachMarkSeen(key: String) {
        val next = seenCoachMarkKeys.toMutableSet().apply { add(key) }
        seenCoachMarkKeys = next
    }
}
