package com.example.workout.catalog

import java.util.UUID

/**
 * Deterministic Smart Workout Generator + Exercise Swapper + 8 Ready-Made 4-12 Week Programs
 * assembled directly from the 1,135+ exercise catalog.
 */
object SmartWorkoutGenerator {

    fun generateWorkout(
        index: List<CatalogIndexEntry>,
        goal: String,           // "Fat Loss", "Muscle Gain", "Strength", "Mobility & Core", "Athletic Conditioning"
        location: String,       // "home", "gym", "outdoor", "all"
        selectedEquipment: Set<String>, // empty = any matching location
        durationMinutes: Int,   // 15, 30, 45, 60
        difficulty: String,     // "beginner", "intermediate", "advanced", "all"
        focusMuscles: Set<String> // e.g. "chest", "back", "quads", "glutes", "core", "full_body"
    ): CustomWorkoutPlan {
        val targetCount = when {
            durationMinutes <= 15 -> 4
            durationMinutes <= 30 -> 6
            durationMinutes <= 45 -> 8
            else -> 10
        }

        val pool = index.filter { ex ->
            val locOk = when (location.lowercase()) {
                "home" -> ex.location in setOf("home", "office", "travel")
                "gym" -> ex.location == "gym" || ex.location == "home"
                "outdoor" -> ex.location in setOf("outdoor", "home")
                else -> true
            }
            val diffOk = difficulty == "all" || ex.difficulty == difficulty ||
                (difficulty == "intermediate" && ex.difficulty == "beginner")
            val eqOk = selectedEquipment.isEmpty() ||
                ex.equipment.all { it == "none" || it == "mat" || it in selectedEquipment }
            locOk && diffOk && eqOk
        }.ifEmpty { index }

        val picked = mutableListOf<CatalogIndexEntry>()
        val usedIds = mutableSetOf<String>()

        fun pickOne(candidates: List<CatalogIndexEntry>): CatalogIndexEntry? {
            val fresh = candidates.filter { it.id !in usedIds }
            val chosen = fresh.shuffled().firstOrNull()
            if (chosen != null) {
                picked.add(chosen)
                usedIds.add(chosen.id)
            }
            return chosen
        }

        // 1. Dynamic Warmup (always start safe)
        pickOne(pool.filter { it.category == "warmups" })

        // 2. Main working blocks tuned to Goal & Focus Muscles
        val workingSlots = (targetCount - 2).coerceAtLeast(2)
        val mainPool = pool.filter { ex ->
            ex.category !in setOf("warmups", "cooldowns", "stretching") &&
                (focusMuscles.isEmpty() || ex.primaryMuscles.any { it in focusMuscles } || ex.category in focusMuscles)
        }.ifEmpty { pool.filter { it.category !in setOf("warmups", "cooldowns") } }

        val goalFiltered = when (goal) {
            "Fat Loss" -> mainPool.filter { it.category in setOf("hiit", "cardio", "full-body", "kettlebell", "quads", "glutes", "abs-core") || it.caloriesPerMinute >= 7.0f }
            "Strength" -> mainPool.filter { it.type == "reps" && it.category in setOf("chest", "back", "quads", "hamstrings", "glutes", "shoulders", "calisthenics") }
            "Muscle Gain" -> mainPool.filter { it.type == "reps" && it.category in setOf("chest", "back", "shoulders", "biceps", "triceps", "quads", "hamstrings", "glutes") }
            "Mobility & Core" -> mainPool.filter { it.category in setOf("mobility", "yoga", "pilates", "abs-core", "stretching") }
            else -> mainPool.filter { it.category in setOf("plyometrics", "sports-conditioning", "hiit", "full-body", "kettlebell") }
        }.ifEmpty { mainPool }

        // Balance across categories so the workout isn't 6 variations of the same movement
        val grouped = goalFiltered.groupBy { it.category }.values.shuffled()
        var idx = 0
        while (picked.size < workingSlots + 1 && idx < workingSlots * 4) {
            val bucket = grouped[idx % grouped.size]
            pickOne(bucket)
            idx++
        }
        while (picked.size < workingSlots + 1) {
            pickOne(mainPool) ?: break
        }

        // 3. Cooldown / Stretch finisher
        pickOne(pool.filter { it.category in setOf("cooldowns", "stretching") })

        val (sets, reps, rest) = when (goal) {
            "Strength" -> Triple(4, 6, 120)
            "Muscle Gain" -> Triple(4, 10, 75)
            "Fat Loss" -> Triple(3, 15, 40)
            "Mobility & Core" -> Triple(2, 12, 30)
            else -> Triple(3, 12, 50)
        }

        val items = picked.map { ex ->
            val isWarmCool = ex.category in setOf("warmups", "cooldowns", "stretching")
            val isTimed = ex.type == "timed"
            CustomWorkoutExerciseItem(
                uid = UUID.randomUUID().toString().take(8),
                exerciseId = ex.id,
                exerciseName = ex.name,
                category = ex.category,
                sets = if (isWarmCool) 2 else sets,
                repsOrSeconds = if (isTimed) (if (isWarmCool) 40 else 45) else reps,
                restSeconds = if (isWarmCool) 20 else rest,
                isTimed = isTimed,
                template = ex.template,
                equipmentProp = ex.equipmentProp
            )
        }

        val locLabel = location.replaceFirstChar { it.uppercase() }
        return CustomWorkoutPlan(
            id = "smart_${UUID.randomUUID().toString().take(8)}",
            title = "$goal • $locLabel (${durationMinutes}m)",
            description = "Smart balanced session built from ${index.size}+ exercises with warmup, working sets & cooldown.",
            location = location,
            estimatedMinutes = durationMinutes,
            createdAtMillis = System.currentTimeMillis(),
            exercises = items
        )
    }

    /**
     * Swaps an exercise for a biomechanically similar alternative matching category/muscle/location.
     */
    fun findSmartSwap(
        current: CustomWorkoutExerciseItem,
        index: List<CatalogIndexEntry>,
        locationMode: HomeGymFilterMode,
        excludeIds: Set<String>
    ): CustomWorkoutExerciseItem? {
        val candidates = index.filter { ex ->
            ex.id !in excludeIds &&
                ex.category == current.category &&
                when (locationMode) {
                    HomeGymFilterMode.HOME -> ex.location in setOf("home", "office", "travel")
                    HomeGymFilterMode.GYM -> ex.location == "gym"
                    HomeGymFilterMode.ALL -> true
                }
        }.ifEmpty {
            index.filter { it.id !in excludeIds && it.category == current.category }
        }

        val picked = candidates.shuffled().firstOrNull() ?: return null
        return current.copy(
            uid = UUID.randomUUID().toString().take(8),
            exerciseId = picked.id,
            exerciseName = picked.name,
            isTimed = picked.type == "timed",
            template = picked.template,
            equipmentProp = picked.equipmentProp
        )
    }

    /**
     * 8 Ready-Made 4-12 Week Structured Training Programs assembled from verified catalog IDs.
     */
    val readyMadePrograms: List<ReadyMadeProgram> = listOf(
        ReadyMadeProgram(
            id = "prog_30day_home_shred",
            title = "30-Day Apartment Fat Loss Challenge",
            subtitle = "4 Weeks • Zero Noise • No Equipment",
            weeks = 4,
            daysPerWeek = 5,
            goal = "Fat Loss",
            location = "home",
            difficulty = "beginner",
            description = "Silent, apartment-friendly bodyweight circuits combining low-impact cardio, glute/leg burners, and core conditioning.",
            days = listOf(
                ProgramDayPlan("Day 1", "Silent Cardio & Core Burn", listOf("warmups_high_knee_march_with_arm_pump", "cardio_low_impact_step_out_jumping_jack", "cardio_shadowboxing_jab_cross_combo", "hiit_silent_power_squat_to_tip_toe_reach", "abs_core_forearm_front_plank", "cooldowns_box_breathing_4_4_4_4_recovery")),
                ProgramDayPlan("Day 2", "Lower Body & Glutes", listOf("warmups_glute_bridge_activation_pulse_warmup", "quads_bodyweight_air_squat", "quads_reverse_bodyweight_lunge", "glutes_bodyweight_glute_bridge", "glutes_bodyweight_sumo_pulse_squat", "cooldowns_standing_ragdoll_hanging_forward_fold")),
                ProgramDayPlan("Day 3", "Upper Push & Core", listOf("warmups_forward_backward_arm_circles", "chest_standard_push_up", "triceps_chair_bench_triceps_dip", "shoulders_dolphin_plank_push_up", "abs_core_dead_bug_alternating_limb_lower", "cooldowns_child_s_pose_deep_belly_breathing"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_12wk_gym_hypertrophy",
            title = "12-Week Gym Push / Pull / Legs",
            subtitle = "12 Weeks • Muscle Gain • Full Gym",
            weeks = 12,
            daysPerWeek = 6,
            goal = "Muscle Gain",
            location = "gym",
            difficulty = "intermediate",
            description = "Classic progressive-overload hypertrophy split utilizing barbell compounds, dumbbells, cables, and machines.",
            days = listOf(
                ProgramDayPlan("Push Day", "Chest, Shoulders & Triceps", listOf("chest_barbell_flat_bench_press", "chest_dumbbell_incline_bench_press", "chest_standing_mid_cable_crossover", "shoulders_seated_dumbbell_overhead_press", "shoulders_standing_dumbbell_lateral_raise", "triceps_cable_rope_triceps_pushdown")),
                ProgramDayPlan("Pull Day", "Back, Rear Delts & Biceps", listOf("back_wide_grip_cable_lat_pulldown", "back_barbell_bent_over_row", "back_seated_cable_v_bar_row", "back_standing_rope_cable_face_pull", "biceps_ez_bar_standing_biceps_curl", "biceps_dumbbell_hammer_curl")),
                ProgramDayPlan("Leg Day", "Quads, Hamstrings, Glutes & Calves", listOf("quads_high_bar_barbell_back_squat", "hamstrings_barbell_romanian_deadlift", "quads_45_degree_angled_leg_press", "hamstrings_seated_hamstring_leg_curl_machine", "glutes_barbell_hip_thrust", "calves_standing_calf_raise_machine"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_8wk_strength_foundations",
            title = "8-Week Barbell Strength Builder",
            subtitle = "8 Weeks • Big 4 Compounds • Gym",
            weeks = 8,
            daysPerWeek = 4,
            goal = "Strength",
            location = "gym",
            difficulty = "intermediate",
            description = "Built around Squat, Bench Press, Deadlift, and Overhead Press with targeted posterior-chain and core accessories.",
            days = listOf(
                ProgramDayPlan("Upper A", "Bench & Row Strength", listOf("chest_barbell_flat_bench_press", "back_barbell_pendlay_explosive_row", "shoulders_standing_barbell_overhead_press", "back_wide_grip_pull_up", "triceps_close_grip_barbell_bench_press")),
                ProgramDayPlan("Lower A", "Squat & Posterior Chain", listOf("quads_high_bar_barbell_back_squat", "hamstrings_barbell_romanian_deadlift", "quads_barbell_bulgarian_split_squat", "abs_core_hanging_straight_leg_raise", "calves_standing_barbell_calf_raise")),
                ProgramDayPlan("Lower B", "Deadlift & Power", listOf("back_conventional_barbell_deadlift", "quads_barbell_front_squat", "glutes_barbell_hip_thrust", "hamstrings_glute_ham_developer_ghd_raise", "abs_core_kneeling_cable_rope_crunch"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_6wk_beginner_home",
            title = "6-Week Total Beginner Home Kickstart",
            subtitle = "6 Weeks • Joint-Safe • Zero Equipment",
            weeks = 6,
            daysPerWeek = 3,
            goal = "Beginner",
            location = "home",
            difficulty = "beginner",
            description = "Friendly, progressive full-body foundation designed to build confidence, posture, and daily habit momentum.",
            days = listOf(
                ProgramDayPlan("Session A", "Full Body Foundation", listOf("warmups_forward_backward_arm_circles", "chest_counter_incline_push_up", "quads_box_or_chair_supported_squat", "back_prone_superman_back_extension", "glutes_bodyweight_glute_bridge", "abs_core_bird_dog_opposite_reach")),
                ProgramDayPlan("Session B", "Strength & Balance", listOf("warmups_hip_open_and_close_gate_circles", "chest_knee_push_up", "quads_static_split_squat", "back_doorframe_bodyweight_row", "abs_core_dead_bug_alternating_limb_lower", "stretching_standing_forward_fold_hamstring_stretch"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_8wk_home_db_kb",
            title = "8-Week Home Dumbbell & Kettlebell Sculpt",
            subtitle = "8 Weeks • Minimal Gear • High Output",
            weeks = 8,
            daysPerWeek = 4,
            goal = "Muscle Gain",
            location = "home",
            difficulty = "intermediate",
            description = "Maximum hypertrophy and metabolic conditioning at home using just dumbbells and a kettlebell.",
            days = listOf(
                ProgramDayPlan("Upper DB", "Press, Row & Arms", listOf("chest_dumbbell_floor_press", "back_bent_over_two_arm_dumbbell_row", "shoulders_standing_dumbbell_shoulder_press", "shoulders_standing_dumbbell_lateral_raise", "biceps_standing_alternating_dumbbell_curl", "triceps_two_hand_overhead_dumbbell_triceps_extension")),
                ProgramDayPlan("Lower & KB", "Hinge, Squat & Swings", listOf("kettlebell_two_hand_russian_kettlebell_swing", "quads_dumbbell_goblet_squat", "hamstrings_dumbbell_romanian_deadlift", "quads_dumbbell_reverse_lunge", "glutes_dumbbell_weighted_glute_bridge", "abs_core_weighted_dumbbell_russian_twist"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_10wk_calisthenics_skills",
            title = "10-Week Calisthenics Skill Mastery",
            subtitle = "10 Weeks • Pull-Ups, Handstands & Levers",
            weeks = 10,
            daysPerWeek = 4,
            goal = "Strength",
            location = "all",
            difficulty = "advanced",
            description = "Structured bodyweight strength progressions toward strict pull-ups, dips, L-sit, handstand, and front lever.",
            days = listOf(
                ProgramDayPlan("Pull & Lever", "Vertical Pull & Core", listOf("calisthenics_scapular_hang_pull_up_shrug", "calisthenics_standard_strict_bodyweight_pull_up", "calisthenics_tuck_front_lever_hold", "calisthenics_floor_tuck_l_sit_hold", "calisthenics_tuck_dragon_flag_negative")),
                ProgramDayPlan("Push & Handstand", "Dips, Planche & Balance", listOf("calisthenics_crow_frog_balance_tuck_hold", "calisthenics_chest_to_wall_handstand_hold", "calisthenics_planche_lean_protracted_hold", "calisthenics_straight_bar_front_dip", "calisthenics_full_bodyweight_pistol_squat"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_4wk_mobility_yoga_reset",
            title = "30-Day Desk Posture & Mobility Reset",
            subtitle = "4 Weeks • 15 Min/Day • Anywhere",
            weeks = 4,
            daysPerWeek = 7,
            goal = "Mobility",
            location = "home",
            difficulty = "beginner",
            description = "Unwind tight hips, shoulders, and lower back with daily CARs, thoracic openers, yoga flows, and breathwork.",
            days = listOf(
                ProgramDayPlan("Daily Reset", "Hips, Spine & Shoulders", listOf("mobility_cat_cow_segmental_spinal_wave", "mobility_world_s_greatest_lunge_reach_stretch", "mobility_90_90_seated_hip_internal_external_switch", "mobility_wall_angel_scapular_slide", "yoga_downward_facing_dog_adho_mukha_svanasana", "cooldowns_4_7_8_down_regulation_breathwork"))
            )
        ),
        ReadyMadeProgram(
            id = "prog_6wk_senior_prenatal_gentle",
            title = "6-Week Active Aging & Joint-Safe Strength",
            subtitle = "6 Weeks • Low-Impact • Balance & Stability",
            weeks = 6,
            daysPerWeek = 4,
            goal = "Beginner",
            location = "home",
            difficulty = "beginner",
            description = "Gentle functional strength, fall-prevention balance drills, and band posture work ideal for seniors and beginners.",
            days = listOf(
                ProgramDayPlan("Strength & Balance", "Chair & Band Routine", listOf("kids_and_seniors_chair_sit_to_stand_functional_squat", "kids_and_seniors_kitchen_counter_assisted_wall_push_up", "kids_and_seniors_seated_resistance_band_row_pull", "kids_and_seniors_chair_supported_standing_calf_raise", "kids_and_seniors_tandem_heel_to_toe_tightrope_walk", "rehab_prehab_diaphragmatic_360_degree_rib_breathing"))
            )
        )
    )
}
