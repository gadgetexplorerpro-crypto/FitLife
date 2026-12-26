package com.example.workout.animation

/**
 * Reusable anatomical base poses & helper builders so all 60 exercises have crisp,
 * anatomically grounded kinematics with natural tempo (e.g. down 1.5s, hold 0.3s, up 1.2s).
 */
internal object PosePresets {
    val standingNeutral = JointAngles(
        hipX = 0.50f, hipY = 0.50f, torsoTiltDeg = 2f, headTiltDeg = 0f,
        leftShoulderDeg = 6f, leftElbowDeg = 10f, rightShoulderDeg = -6f, rightElbowDeg = 10f,
        leftHipDeg = 3f, leftKneeDeg = -4f, rightHipDeg = -3f, rightKneeDeg = -4f,
        frontArmSpreadDeg = 10f, frontLegSpreadDeg = 8f
    )

    val plankHigh = JointAngles(
        hipX = 0.44f, hipY = 0.68f, torsoTiltDeg = 76f, headTiltDeg = -6f,
        leftShoulderDeg = 82f, leftElbowDeg = 4f, rightShoulderDeg = 78f, rightElbowDeg = 4f,
        leftHipDeg = -74f, leftKneeDeg = -2f, rightHipDeg = -76f, rightKneeDeg = -2f,
        frontArmSpreadDeg = 18f, frontLegSpreadDeg = 8f
    )

    val pushUpBottom = JointAngles(
        hipX = 0.44f, hipY = 0.78f, torsoTiltDeg = 85f, headTiltDeg = -4f,
        leftShoulderDeg = 36f, leftElbowDeg = 102f, rightShoulderDeg = 32f, rightElbowDeg = 100f,
        leftHipDeg = -84f, leftKneeDeg = -2f, rightHipDeg = -86f, rightKneeDeg = -2f,
        frontArmSpreadDeg = 44f, frontLegSpreadDeg = 8f
    )

    val forearmPlank = JointAngles(
        hipX = 0.44f, hipY = 0.74f, torsoTiltDeg = 83f, headTiltDeg = -6f,
        leftShoulderDeg = 74f, leftElbowDeg = 88f, rightShoulderDeg = 70f, rightElbowDeg = 86f,
        leftHipDeg = -82f, leftKneeDeg = -2f, rightHipDeg = -84f, rightKneeDeg = -2f,
        frontArmSpreadDeg = 16f, frontLegSpreadDeg = 8f
    )

    val squatDeep = JointAngles(
        hipX = 0.46f, hipY = 0.66f, torsoTiltDeg = 26f, headTiltDeg = -14f,
        leftShoulderDeg = 78f, leftElbowDeg = 12f, rightShoulderDeg = 72f, rightElbowDeg = 12f,
        leftHipDeg = 104f, leftKneeDeg = -108f, rightHipDeg = 98f, rightKneeDeg = -104f,
        frontArmSpreadDeg = 22f, frontLegSpreadDeg = 22f
    )

    val lungeDown = JointAngles(
        hipX = 0.50f, hipY = 0.64f, torsoTiltDeg = 6f, headTiltDeg = 0f,
        leftShoulderDeg = -12f, leftElbowDeg = 28f, rightShoulderDeg = 18f, rightElbowDeg = 28f,
        leftHipDeg = 88f, leftKneeDeg = -90f, rightHipDeg = -48f, rightKneeDeg = -86f,
        frontArmSpreadDeg = 14f, frontLegSpreadDeg = 12f
    )

    val supineBentKnee = JointAngles(
        hipX = 0.50f, hipY = 0.79f, torsoTiltDeg = -86f, headTiltDeg = 12f,
        leftShoulderDeg = -32f, leftElbowDeg = 105f, rightShoulderDeg = -26f, rightElbowDeg = 102f,
        leftHipDeg = 58f, leftKneeDeg = -114f, rightHipDeg = 54f, rightKneeDeg = -110f,
        frontArmSpreadDeg = 20f, frontLegSpreadDeg = 12f
    )

    val gluteBridgeTop = JointAngles(
        hipX = 0.50f, hipY = 0.66f, torsoTiltDeg = -66f, headTiltDeg = 18f,
        leftShoulderDeg = -82f, leftElbowDeg = 8f, rightShoulderDeg = -78f, rightElbowDeg = 8f,
        leftHipDeg = 14f, leftKneeDeg = -94f, rightHipDeg = 12f, rightKneeDeg = -92f,
        frontArmSpreadDeg = 14f, frontLegSpreadDeg = 14f
    )

    val hingeBottom = JointAngles(
        hipX = 0.46f, hipY = 0.54f, torsoTiltDeg = 62f, headTiltDeg = -12f,
        leftShoulderDeg = 12f, leftElbowDeg = 6f, rightShoulderDeg = 8f, rightElbowDeg = 6f,
        leftHipDeg = 24f, leftKneeDeg = -24f, rightHipDeg = 20f, rightKneeDeg = -22f,
        frontArmSpreadDeg = 14f, frontLegSpreadDeg = 12f
    )

    val benchSupine = JointAngles(
        hipX = 0.50f, hipY = 0.65f, torsoTiltDeg = -90f, headTiltDeg = 0f,
        leftShoulderDeg = 86f, leftElbowDeg = 14f, rightShoulderDeg = 82f, rightElbowDeg = 14f,
        leftHipDeg = 68f, leftKneeDeg = -92f, rightHipDeg = 64f, rightKneeDeg = -90f,
        frontArmSpreadDeg = 24f, frontLegSpreadDeg = 14f
    )

    val hangingBar = JointAngles(
        hipX = 0.50f, hipY = 0.50f, torsoTiltDeg = 0f, headTiltDeg = -6f,
        leftShoulderDeg = 172f, leftElbowDeg = 6f, rightShoulderDeg = 168f, rightElbowDeg = 6f,
        leftHipDeg = 6f, leftKneeDeg = -18f, rightHipDeg = -4f, rightKneeDeg = -18f,
        frontArmSpreadDeg = 28f, frontLegSpreadDeg = 8f
    )

    fun buildSpec(
        poses: List<KeyframePose>,
        defaultView: CameraViewAngle = CameraViewAngle.SIDE,
        prop: EquipmentPropType = EquipmentPropType.NONE,
        engine: AnimationEngineType = AnimationEngineType.SKELETON,
        source: String = ""
    ): ExerciseAnimationSpec = ExerciseAnimationSpec(
        engine = engine,
        source = source,
        loopDurationMs = poses.sumOf { it.durationMs }.coerceAtLeast(800),
        defaultView = defaultView,
        equipmentProp = prop,
        poses = poses
    )
}

/**
 * Central Exercise Animation Library with 60 complete, biomechanically animated exercises across
 * Chest, Back, Shoulders, Arms, Core/Abs, Legs, Glutes, Full Body, Cardio/HIIT, Stretching, and Yoga/Mobility.
 */
object ExerciseAnimationLibrary {

    val allExercises: List<AnimatedExercise> by lazy {
        firstThirtyExercises + secondThirtyExercises
    }

    private val byIdMap: Map<String, AnimatedExercise> by lazy {
        allExercises.associateBy { it.id }
    }

    fun getById(id: String): AnimatedExercise? = byIdMap[id]

    /**
     * Fuzzy matches any existing FitLife Room exercise name or ID to its best animated exercise.
     */
    fun findBestMatch(query: String): AnimatedExercise {
        val q = query.trim().lowercase()
        byIdMap[q]?.let { return it }
        allExercises.firstOrNull { it.name.equals(q, ignoreCase = true) }?.let { return it }
        allExercises.firstOrNull { it.name.lowercase().contains(q) || q.contains(it.name.lowercase()) }?.let { return it }
        val keywordMap = listOf(
            "push" to "push_up",
            "bench" to "dumbbell_bench_press",
            "fly" to "dumbbell_chest_fly",
            "pull-up" to "pull_up",
            "pull up" to "pull_up",
            "lat" to "lat_pulldown",
            "row" to "dumbbell_bent_over_row",
            "superman" to "superman_hold",
            "shoulder press" to "overhead_shoulder_press",
            "overhead" to "overhead_shoulder_press",
            "lateral" to "dumbbell_lateral_raise",
            "bicep" to "bicep_curl",
            "curl" to "bicep_curl",
            "dip" to "tricep_dip",
            "tricep" to "overhead_tricep_extension",
            "plank" to "plank",
            "bicycle" to "bicycle_crunch",
            "crunch" to "crunch",
            "sit-up" to "sit_up",
            "sit up" to "sit_up",
            "leg raise" to "leg_raise",
            "twist" to "russian_twist",
            "deadlift" to "romanian_deadlift",
            "bulgarian" to "bulgarian_split_squat",
            "sumo" to "sumo_squat",
            "goblet" to "goblet_squat",
            "squat" to "bodyweight_squat",
            "reverse lunge" to "reverse_lunge",
            "lunge" to "forward_lunge",
            "calf" to "calf_raise",
            "bridge" to "glute_bridge",
            "hip thrust" to "hip_thrust",
            "donkey" to "donkey_kick",
            "burpee" to "burpee",
            "mountain" to "mountain_climber",
            "thruster" to "thruster",
            "swing" to "kettlebell_swing",
            "jumping jack" to "jumping_jack",
            "high knee" to "high_knees",
            "jump rope" to "jump_rope",
            "skater" to "skater_hop",
            "cobra" to "cobra_stretch",
            "child" to "childs_pose",
            "cat" to "cat_cow",
            "downward" to "downward_dog",
            "hamstring" to "hamstring_stretch",
            "quad" to "quad_stretch"
        )
        for ((kw, targetId) in keywordMap) {
            if (q.contains(kw)) {
                byIdMap[targetId]?.let { return it }
            }
        }
        return allExercises.first()
    }

    // =========================================================================
    // PART 1 (30 Exercises): Chest (6), Back (6), Shoulders (5), Arms (6), Core/Abs (7)
    // =========================================================================
    private val firstThirtyExercises: List<AnimatedExercise> = listOf(
        // ---------------- CHEST (6) ----------------
        AnimatedExercise(
            id = "push_up",
            name = "Push-Up",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 7.5f,
            formCues = listOf(
                "Keep a rigid straight line from head to heels",
                "Track elbows back at a 45-degree angle",
                "Lower chest until just above the floor",
                "Breathe out firmly as you press up"
            ),
            commonMistakes = listOf("Letting hips sag toward the floor", "Flaring elbows straight out to 90 degrees"),
            easierVariationId = "incline_push_up",
            harderVariationId = "diamond_push_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1300, "Down", "Inhale", PosePresets.plankHigh),
                    KeyframePose(300, "Hold", "Brace", PosePresets.pushUpBottom),
                    KeyframePose(1000, "Up", "Exhale", PosePresets.pushUpBottom),
                    KeyframePose(300, "Lockout", "Reset", PosePresets.plankHigh)
                )
            )
        ),
        AnimatedExercise(
            id = "incline_push_up",
            name = "Incline Push-Up",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 5.5f,
            formCues = listOf(
                "Place hands shoulder-width on a stable bench",
                "Brace your glutes and core throughout",
                "Lower chest cleanly to the bench edge",
                "Press back up without shrugging shoulders"
            ),
            commonMistakes = listOf("Bending at the hips instead of staying straight", "Dropping head forward"),
            easierVariationId = null,
            harderVariationId = "push_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BENCH,
                poses = listOf(
                    KeyframePose(1300, "Down", "Inhale", PosePresets.plankHigh.copy(hipY = 0.62f, torsoTiltDeg = 60f, leftHipDeg = -58f, rightHipDeg = -60f)),
                    KeyframePose(300, "Hold", "Brace", PosePresets.pushUpBottom.copy(hipY = 0.70f, torsoTiltDeg = 68f, leftHipDeg = -66f, rightHipDeg = -68f)),
                    KeyframePose(1000, "Up", "Exhale", PosePresets.pushUpBottom.copy(hipY = 0.70f, torsoTiltDeg = 68f, leftHipDeg = -66f, rightHipDeg = -68f)),
                    KeyframePose(250, "Top", "Reset", PosePresets.plankHigh.copy(hipY = 0.62f, torsoTiltDeg = 60f, leftHipDeg = -58f, rightHipDeg = -60f))
                )
            )
        ),
        AnimatedExercise(
            id = "diamond_push_up",
            name = "Diamond Push-Up",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 8.2f,
            formCues = listOf(
                "Form a diamond with thumbs and index fingers under chest",
                "Keep elbows tucked close to your ribcage",
                "Lower smoothly with full core tension",
                "Exhale and squeeze triceps at lockout"
            ),
            commonMistakes = listOf("Placing hands too far forward above the shoulders", "Cutting depth short"),
            easierVariationId = "push_up",
            harderVariationId = "decline_push_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1400, "Down", "Inhale", PosePresets.plankHigh.copy(frontArmSpreadDeg = 6f)),
                    KeyframePose(350, "Hold", "Squeeze", PosePresets.pushUpBottom.copy(leftElbowDeg = 114f, rightElbowDeg = 112f, frontArmSpreadDeg = 10f)),
                    KeyframePose(1050, "Up", "Exhale", PosePresets.pushUpBottom.copy(leftElbowDeg = 114f, rightElbowDeg = 112f, frontArmSpreadDeg = 10f)),
                    KeyframePose(250, "Lockout", "Reset", PosePresets.plankHigh.copy(frontArmSpreadDeg = 6f))
                )
            )
        ),
        AnimatedExercise(
            id = "decline_push_up",
            name = "Decline Push-Up",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CORE),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 8.5f,
            formCues = listOf(
                "Elevate feet securely on a bench behind you",
                "Keep hips aligned—do not pike upward",
                "Lower upper chest slowly toward the floor",
                "Drive powerfully through your palms"
            ),
            commonMistakes = listOf("Arching the lower back", "Rushing the eccentric descent"),
            easierVariationId = "push_up",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BENCH,
                poses = listOf(
                    KeyframePose(1400, "Down", "Inhale", PosePresets.plankHigh.copy(hipY = 0.60f, torsoTiltDeg = 94f, leftHipDeg = -96f, rightHipDeg = -98f)),
                    KeyframePose(300, "Hold", "Brace", PosePresets.pushUpBottom.copy(hipY = 0.72f, torsoTiltDeg = 98f, leftHipDeg = -98f, rightHipDeg = -100f)),
                    KeyframePose(1050, "Up", "Exhale", PosePresets.pushUpBottom.copy(hipY = 0.72f, torsoTiltDeg = 98f, leftHipDeg = -98f, rightHipDeg = -100f)),
                    KeyframePose(250, "Top", "Reset", PosePresets.plankHigh.copy(hipY = 0.60f, torsoTiltDeg = 94f, leftHipDeg = -96f, rightHipDeg = -98f))
                )
            )
        ),
        AnimatedExercise(
            id = "dumbbell_bench_press",
            name = "Dumbbell Bench Press",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 4, defaultRepsOrSeconds = 10, restSeconds = 90, caloriesPerMinute = 6.5f,
            formCues = listOf(
                "Plant both feet firmly on the floor",
                "Retract shoulder blades into the bench",
                "Lower dumbbells to mid-chest with control",
                "Press straight up and exhale at the top"
            ),
            commonMistakes = listOf("Bouncing dumbbells off the chest", "Lifting feet off the floor"),
            easierVariationId = "incline_push_up",
            harderVariationId = "dumbbell_chest_fly",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BENCH,
                poses = listOf(
                    KeyframePose(1400, "Lower", "Inhale", PosePresets.benchSupine.copy(leftShoulderDeg = 88f, leftElbowDeg = 6f, rightShoulderDeg = 84f, rightElbowDeg = 6f)),
                    KeyframePose(300, "Stretch", "Hold", PosePresets.benchSupine.copy(leftShoulderDeg = 22f, leftElbowDeg = 86f, rightShoulderDeg = 18f, rightElbowDeg = 84f)),
                    KeyframePose(1000, "Press", "Exhale", PosePresets.benchSupine.copy(leftShoulderDeg = 22f, leftElbowDeg = 86f, rightShoulderDeg = 18f, rightElbowDeg = 84f)),
                    KeyframePose(300, "Lockout", "Squeeze", PosePresets.benchSupine.copy(leftShoulderDeg = 88f, leftElbowDeg = 6f, rightShoulderDeg = 84f, rightElbowDeg = 6f))
                )
            )
        ),
        AnimatedExercise(
            id = "dumbbell_chest_fly",
            name = "Dumbbell Chest Fly",
            category = ExerciseCategory.CHEST,
            primaryMuscles = listOf(MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BICEPS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 5.8f,
            formCues = listOf(
                "Maintain a soft 15-degree bend in both elbows",
                "Open arms in a wide arc until chest feels a gentle stretch",
                "Squeeze pecs as if hugging a wide tree",
                "Control every inch of the descent"
            ),
            commonMistakes = listOf("Dropping elbows too deep past shoulder line", "Straightening elbows completely"),
            easierVariationId = "dumbbell_bench_press",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1500, "Open", "Inhale", PosePresets.benchSupine.copy(frontArmSpreadDeg = 12f)),
                    KeyframePose(350, "Stretch", "Hold", PosePresets.benchSupine.copy(leftShoulderDeg = 26f, rightShoulderDeg = 26f, frontArmSpreadDeg = 84f)),
                    KeyframePose(1100, "Squeeze", "Exhale", PosePresets.benchSupine.copy(leftShoulderDeg = 26f, rightShoulderDeg = 26f, frontArmSpreadDeg = 84f)),
                    KeyframePose(300, "Top", "Hold", PosePresets.benchSupine.copy(frontArmSpreadDeg = 12f))
                )
            )
        ),

        // ---------------- BACK (6) ----------------
        AnimatedExercise(
            id = "pull_up",
            name = "Pull-Up",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 4, defaultRepsOrSeconds = 8, restSeconds = 90, caloriesPerMinute = 9.0f,
            formCues = listOf(
                "Start from a controlled dead hang with active shoulders",
                "Drive elbows down toward your back pockets",
                "Pull until your chin clears the bar smoothly",
                "Lower all the way down with zero kipping"
            ),
            commonMistakes = listOf("Swinging legs for momentum", "Stopping halfway down"),
            easierVariationId = "lat_pulldown",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.PULL_UP_BAR,
                poses = listOf(
                    KeyframePose(1200, "Pull", "Exhale", PosePresets.hangingBar),
                    KeyframePose(400, "Top Hold", "Squeeze", PosePresets.hangingBar.copy(hipY = 0.36f, leftShoulderDeg = 128f, leftElbowDeg = 112f, rightShoulderDeg = 128f, rightElbowDeg = 112f, frontArmSpreadDeg = 46f)),
                    KeyframePose(1400, "Lower", "Inhale", PosePresets.hangingBar.copy(hipY = 0.36f, leftShoulderDeg = 128f, leftElbowDeg = 112f, rightShoulderDeg = 128f, rightElbowDeg = 112f, frontArmSpreadDeg = 46f)),
                    KeyframePose(300, "Hang", "Reset", PosePresets.hangingBar)
                )
            )
        ),
        AnimatedExercise(
            id = "lat_pulldown",
            name = "Lat Pulldown",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK),
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.SHOULDERS),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 6.0f,
            formCues = listOf(
                "Grip slightly wider than shoulder width",
                "Lean torso back 10 degrees and lift chest",
                "Pull bar to upper collarbone by driving elbows down",
                "Control the bar back up to full overhead stretch"
            ),
            commonMistakes = listOf("Pulling the bar behind the neck", "Rocking far backward with lower back"),
            easierVariationId = "band_face_pull",
            harderVariationId = "pull_up",
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.PULL_UP_BAR,
                poses = listOf(
                    KeyframePose(1100, "Pull Down", "Exhale", PosePresets.standingNeutral.copy(hipY = 0.62f, leftShoulderDeg = 166f, rightShoulderDeg = 166f, leftHipDeg = 88f, leftKneeDeg = -88f, rightHipDeg = 88f, rightKneeDeg = -88f, frontArmSpreadDeg = 32f)),
                    KeyframePose(350, "Squeeze", "Hold", PosePresets.standingNeutral.copy(hipY = 0.62f, leftShoulderDeg = 118f, leftElbowDeg = 110f, rightShoulderDeg = 118f, rightElbowDeg = 110f, leftHipDeg = 88f, leftKneeDeg = -88f, rightHipDeg = 88f, rightKneeDeg = -88f, frontArmSpreadDeg = 52f)),
                    KeyframePose(1350, "Release", "Inhale", PosePresets.standingNeutral.copy(hipY = 0.62f, leftShoulderDeg = 118f, leftElbowDeg = 110f, rightShoulderDeg = 118f, rightElbowDeg = 110f, leftHipDeg = 88f, leftKneeDeg = -88f, rightHipDeg = 88f, rightKneeDeg = -88f, frontArmSpreadDeg = 52f)),
                    KeyframePose(250, "Stretch", "Reset", PosePresets.standingNeutral.copy(hipY = 0.62f, leftShoulderDeg = 166f, rightShoulderDeg = 166f, leftHipDeg = 88f, leftKneeDeg = -88f, rightHipDeg = 88f, rightKneeDeg = -88f, frontArmSpreadDeg = 32f))
                )
            )
        ),
        AnimatedExercise(
            id = "dumbbell_bent_over_row",
            name = "Dumbbell Bent-Over Row",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK),
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.CORE),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 4, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 7.0f,
            formCues = listOf(
                "Hinge hips back 45 degrees with a flat neutral spine",
                "Let dumbbells hang straight below your shoulders",
                "Row elbows back toward your hips, not straight up",
                "Pause and squeeze shoulder blades at the top"
            ),
            commonMistakes = listOf("Rounding the lower back", "Jerking torso upright on each rep"),
            easierVariationId = "band_face_pull",
            harderVariationId = "pull_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1000, "Row Up", "Exhale", PosePresets.hingeBottom.copy(torsoTiltDeg = 48f, leftShoulderDeg = 6f, rightShoulderDeg = 4f)),
                    KeyframePose(350, "Squeeze", "Hold", PosePresets.hingeBottom.copy(torsoTiltDeg = 48f, leftShoulderDeg = -42f, leftElbowDeg = 92f, rightShoulderDeg = -38f, rightElbowDeg = 90f)),
                    KeyframePose(1300, "Lower", "Inhale", PosePresets.hingeBottom.copy(torsoTiltDeg = 48f, leftShoulderDeg = -42f, leftElbowDeg = 92f, rightShoulderDeg = -38f, rightElbowDeg = 90f)),
                    KeyframePose(250, "Extend", "Reset", PosePresets.hingeBottom.copy(torsoTiltDeg = 48f, leftShoulderDeg = 6f, rightShoulderDeg = 4f))
                )
            )
        ),
        AnimatedExercise(
            id = "superman_hold",
            name = "Superman Back Extension",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.SHOULDERS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 45, caloriesPerMinute = 4.5f,
            formCues = listOf(
                "Lie face down with arms extended overhead",
                "Lift chest, arms, and thighs gently off the mat",
                "Keep neck neutral—gaze down at the floor",
                "Hold 2 seconds and lower smoothly"
            ),
            commonMistakes = listOf("Cranking the neck backward", "Hyperextending the lower back forcefully"),
            easierVariationId = "cat_cow",
            harderVariationId = "dumbbell_bent_over_row",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1000, "Lift", "Exhale", JointAngles(0.50f, 0.80f, 88f, 0f, 168f, 6f, 164f, 6f, -88f, 0f, -88f, 0f)),
                    KeyframePose(600, "Hold", "Squeeze", JointAngles(0.50f, 0.80f, 70f, -8f, 146f, 10f, 142f, 10f, -104f, -4f, -102f, -4f)),
                    KeyframePose(1100, "Lower", "Inhale", JointAngles(0.50f, 0.80f, 70f, -8f, 146f, 10f, 142f, 10f, -104f, -4f, -102f, -4f)),
                    KeyframePose(300, "Rest", "Relax", JointAngles(0.50f, 0.80f, 88f, 0f, 168f, 6f, 164f, 6f, -88f, 0f, -88f, 0f))
                )
            )
        ),
        AnimatedExercise(
            id = "band_face_pull",
            name = "Resistance Band Face Pull",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.BICEPS),
            equipment = EquipmentType.BAND,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 4.8f,
            formCues = listOf(
                "Hold band at eye level with palms facing inward",
                "Pull band apart toward your forehead",
                "Externally rotate forearms at peak contraction",
                "Return slowly without losing band tension"
            ),
            commonMistakes = listOf("Leaning backward to cheat the pull", "Dropping elbows below shoulder height"),
            easierVariationId = null,
            harderVariationId = "dumbbell_bent_over_row",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BAND,
                poses = listOf(
                    KeyframePose(1000, "Pull", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 92f, leftElbowDeg = 6f, rightShoulderDeg = 88f, rightElbowDeg = 6f)),
                    KeyframePose(450, "Hold", "Squeeze", PosePresets.standingNeutral.copy(torsoTiltDeg = -4f, leftShoulderDeg = 68f, leftElbowDeg = 104f, rightShoulderDeg = 64f, rightElbowDeg = 102f)),
                    KeyframePose(1200, "Return", "Inhale", PosePresets.standingNeutral.copy(torsoTiltDeg = -4f, leftShoulderDeg = 68f, leftElbowDeg = 104f, rightShoulderDeg = 64f, rightElbowDeg = 102f)),
                    KeyframePose(250, "Reset", "Brace", PosePresets.standingNeutral.copy(leftShoulderDeg = 92f, leftElbowDeg = 6f, rightShoulderDeg = 88f, rightElbowDeg = 6f))
                )
            )
        ),
        AnimatedExercise(
            id = "inverted_row",
            name = "Bodyweight Inverted Row",
            category = ExerciseCategory.BACK,
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.SHOULDERS),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 60, caloriesPerMinute = 7.2f,
            formCues = listOf(
                "Hang beneath a waist-high bar with body straight",
                "Squeeze glutes and brace abs like a reverse plank",
                "Pull chest cleanly up to touch the bar",
                "Lower with control to full arm extension"
            ),
            commonMistakes = listOf("Letting hips drop below the torso line", "Shrugging shoulders toward ears"),
            easierVariationId = "band_face_pull",
            harderVariationId = "pull_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.PULL_UP_BAR,
                poses = listOf(
                    KeyframePose(1100, "Pull", "Exhale", JointAngles(0.50f, 0.72f, -64f, 10f, 84f, 8f, 80f, 8f, 64f, -2f, 62f, -2f)),
                    KeyframePose(350, "Hold", "Squeeze", JointAngles(0.50f, 0.56f, -54f, 8f, 34f, 102f, 30f, 100f, 54f, -2f, 52f, -2f)),
                    KeyframePose(1300, "Lower", "Inhale", JointAngles(0.50f, 0.56f, -54f, 8f, 34f, 102f, 30f, 100f, 54f, -2f, 52f, -2f)),
                    KeyframePose(250, "Extend", "Reset", JointAngles(0.50f, 0.72f, -64f, 10f, 84f, 8f, 80f, 8f, 64f, -2f, 62f, -2f))
                )
            )
        ),

        // ---------------- SHOULDERS (5) ----------------
        AnimatedExercise(
            id = "overhead_shoulder_press",
            name = "Dumbbell Shoulder Press",
            category = ExerciseCategory.SHOULDERS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CORE),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 4, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 6.4f,
            formCues = listOf(
                "Start with dumbbells at ear level, wrists stacked over elbows",
                "Brace your core so your lower back does not arch",
                "Press smoothly overhead until arms lock near ears",
                "Lower with control back to shoulder height"
            ),
            commonMistakes = listOf("Excessively arching the lumbar spine", "Pushing weights forward instead of overhead"),
            easierVariationId = "front_raise",
            harderVariationId = "arnold_press",
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1000, "Press Up", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 108f, leftElbowDeg = 82f, rightShoulderDeg = 108f, rightElbowDeg = 82f, frontArmSpreadDeg = 64f)),
                    KeyframePose(300, "Lockout", "Hold", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 172f, rightElbowDeg = 4f, frontArmSpreadDeg = 18f)),
                    KeyframePose(1300, "Lower", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 172f, rightElbowDeg = 4f, frontArmSpreadDeg = 18f)),
                    KeyframePose(250, "Rack", "Brace", PosePresets.standingNeutral.copy(leftShoulderDeg = 108f, leftElbowDeg = 82f, rightShoulderDeg = 108f, rightElbowDeg = 82f, frontArmSpreadDeg = 64f))
                )
            )
        ),
        AnimatedExercise(
            id = "dumbbell_lateral_raise",
            name = "Dumbbell Lateral Raise",
            category = ExerciseCategory.SHOULDERS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.BACK),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 14, restSeconds = 45, caloriesPerMinute = 5.0f,
            formCues = listOf(
                "Stand tall with a slight bend in both elbows",
                "Raise dumbbells out to your sides to shoulder height",
                "Lead with your elbows—not your wrists",
                "Lower slowly to resist gravity"
            ),
            commonMistakes = listOf("Swinging hips to heave heavy weights", "Shrugging traps upward"),
            easierVariationId = null,
            harderVariationId = "overhead_shoulder_press",
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1000, "Raise", "Exhale", PosePresets.standingNeutral.copy(frontArmSpreadDeg = 12f)),
                    KeyframePose(350, "Hold", "Squeeze", PosePresets.standingNeutral.copy(leftShoulderDeg = 88f, leftElbowDeg = 12f, rightShoulderDeg = 88f, rightElbowDeg = 12f, frontArmSpreadDeg = 88f)),
                    KeyframePose(1350, "Lower", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 88f, leftElbowDeg = 12f, rightShoulderDeg = 88f, rightElbowDeg = 12f, frontArmSpreadDeg = 88f)),
                    KeyframePose(250, "Reset", "Relax", PosePresets.standingNeutral.copy(frontArmSpreadDeg = 12f))
                )
            )
        ),
        AnimatedExercise(
            id = "front_raise",
            name = "Dumbbell Front Raise",
            category = ExerciseCategory.SHOULDERS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.CORE),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 45, caloriesPerMinute = 4.8f,
            formCues = listOf(
                "Keep shoulders down and back away from ears",
                "Lift dumbbells straight ahead to eye height",
                "Keep torso rock-steady without leaning back",
                "Lower smoothly back in front of thighs"
            ),
            commonMistakes = listOf("Using torso momentum", "Raising arms way above head"),
            easierVariationId = null,
            harderVariationId = "overhead_shoulder_press",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1050, "Raise", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 10f, rightShoulderDeg = 6f)),
                    KeyframePose(300, "Hold", "Squeeze", PosePresets.standingNeutral.copy(leftShoulderDeg = 94f, leftElbowDeg = 10f, rightShoulderDeg = 90f, rightElbowDeg = 10f)),
                    KeyframePose(1350, "Lower", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 94f, leftElbowDeg = 10f, rightShoulderDeg = 90f, rightElbowDeg = 10f)),
                    KeyframePose(250, "Reset", "Brace", PosePresets.standingNeutral.copy(leftShoulderDeg = 10f, rightShoulderDeg = 6f))
                )
            )
        ),
        AnimatedExercise(
            id = "pike_push_up",
            name = "Pike Push-Up",
            category = ExerciseCategory.SHOULDERS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.CORE),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 7.8f,
            formCues = listOf(
                "Pike hips high into an inverted V shape",
                "Lower the crown of your head forward past your hands",
                "Keep elbows angled slightly back, not flared",
                "Press straight back into the inverted V"
            ),
            commonMistakes = listOf("Lowering straight between hands instead of forward", "Collapsing the shoulders"),
            easierVariationId = "push_up",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1350, "Lower", "Inhale", JointAngles(0.46f, 0.48f, 128f, -10f, 152f, 4f, 148f, 4f, -38f, -4f, -42f, -4f)),
                    KeyframePose(300, "Tap", "Hold", JointAngles(0.48f, 0.56f, 134f, -12f, 102f, 92f, 98f, 90f, -46f, -6f, -50f, -6f)),
                    KeyframePose(1050, "Press", "Exhale", JointAngles(0.48f, 0.56f, 134f, -12f, 102f, 92f, 98f, 90f, -46f, -6f, -50f, -6f)),
                    KeyframePose(250, "Top", "Reset", JointAngles(0.46f, 0.48f, 128f, -10f, 152f, 4f, 148f, 4f, -38f, -4f, -42f, -4f))
                )
            )
        ),
        AnimatedExercise(
            id = "arnold_press",
            name = "Arnold Dumbbell Press",
            category = ExerciseCategory.SHOULDERS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.BICEPS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 6.8f,
            formCues = listOf(
                "Begin with dumbbells tucked in front of your chin",
                "Rotate elbows outward smoothly as you press up",
                "Finish overhead with palms facing forward",
                "Reverse the rotation cleanly on the way down"
            ),
            commonMistakes = listOf("Rushing the rotation before lifting", "Flaring ribs outward"),
            easierVariationId = "overhead_shoulder_press",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(700, "Rotate Out", "Brace", PosePresets.standingNeutral.copy(leftShoulderDeg = 76f, leftElbowDeg = 112f, rightShoulderDeg = 76f, rightElbowDeg = 112f, frontArmSpreadDeg = 16f)),
                    KeyframePose(950, "Press Up", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 112f, leftElbowDeg = 82f, rightShoulderDeg = 112f, rightElbowDeg = 82f, frontArmSpreadDeg = 68f)),
                    KeyframePose(350, "Lockout", "Hold", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 172f, rightElbowDeg = 4f, frontArmSpreadDeg = 18f)),
                    KeyframePose(1250, "Lower & Rotate", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 172f, rightElbowDeg = 4f, frontArmSpreadDeg = 18f))
                )
            )
        ),

        // ---------------- ARMS (6) ----------------
        AnimatedExercise(
            id = "bicep_curl",
            name = "Dumbbell Bicep Curl",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.BICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 5.2f,
            formCues = listOf(
                "Pin elbows snugly at your ribcage",
                "Curl dumbbells smoothly up toward shoulders",
                "Squeeze biceps hard for half a second at top",
                "Lower all the way down with zero swinging"
            ),
            commonMistakes = listOf("Swinging the torso backward", "Drifting elbows far forward"),
            easierVariationId = null,
            harderVariationId = "hammer_curl",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1000, "Curl Up", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 4f, leftElbowDeg = 8f, rightShoulderDeg = 0f, rightElbowDeg = 8f)),
                    KeyframePose(350, "Squeeze", "Hold", PosePresets.standingNeutral.copy(leftShoulderDeg = 14f, leftElbowDeg = 132f, rightShoulderDeg = 10f, rightElbowDeg = 128f)),
                    KeyframePose(1350, "Lower", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 14f, leftElbowDeg = 132f, rightShoulderDeg = 10f, rightElbowDeg = 128f)),
                    KeyframePose(250, "Extend", "Reset", PosePresets.standingNeutral.copy(leftShoulderDeg = 4f, leftElbowDeg = 8f, rightShoulderDeg = 0f, rightElbowDeg = 8f))
                )
            )
        ),
        AnimatedExercise(
            id = "hammer_curl",
            name = "Alternating Hammer Curl",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.BICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 5.4f,
            formCues = listOf(
                "Hold dumbbells with neutral palms-in grip",
                "Keep wrists straight and elbows locked at sides",
                "Alternate smooth controlled reps left then right",
                "Avoid leaning sideways as you lift"
            ),
            commonMistakes = listOf("Twisting the torso to lift heavier weight", "Bouncing at the bottom"),
            easierVariationId = "bicep_curl",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(950, "Left Curl", "Exhale", PosePresets.standingNeutral.copy(leftElbowDeg = 10f, rightElbowDeg = 10f)),
                    KeyframePose(950, "Switch", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 10f, leftElbowDeg = 128f, rightShoulderDeg = 0f, rightElbowDeg = 10f)),
                    KeyframePose(950, "Right Curl", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 0f, leftElbowDeg = 10f, rightShoulderDeg = 10f, rightElbowDeg = 128f)),
                    KeyframePose(250, "Reset", "Inhale", PosePresets.standingNeutral.copy(leftElbowDeg = 10f, rightElbowDeg = 10f))
                )
            )
        ),
        AnimatedExercise(
            id = "tricep_dip",
            name = "Bench Tricep Dip",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CHEST),
            equipment = EquipmentType.GYM,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 6.5f,
            formCues = listOf(
                "Keep hips close to the edge of the bench",
                "Point elbows straight back as you lower",
                "Descend until upper arms are parallel to the floor",
                "Press through your palms to lock out triceps"
            ),
            commonMistakes = listOf("Shrugging shoulders up toward ears", "Drifting hips far forward away from bench"),
            easierVariationId = "overhead_tricep_extension",
            harderVariationId = "diamond_push_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BENCH,
                poses = listOf(
                    KeyframePose(1300, "Lower", "Inhale", JointAngles(0.50f, 0.62f, 4f, 0f, -26f, 8f, -22f, 8f, 86f, -68f, 82f, -66f)),
                    KeyframePose(300, "Hold", "Brace", JointAngles(0.50f, 0.72f, 8f, 0f, -58f, 88f, -54f, 86f, 96f, -78f, 92f, -76f)),
                    KeyframePose(1000, "Press Up", "Exhale", JointAngles(0.50f, 0.72f, 8f, 0f, -58f, 88f, -54f, 86f, 96f, -78f, 92f, -76f)),
                    KeyframePose(250, "Lockout", "Squeeze", JointAngles(0.50f, 0.62f, 4f, 0f, -26f, 8f, -22f, 8f, 86f, -68f, 82f, -66f))
                )
            )
        ),
        AnimatedExercise(
            id = "overhead_tricep_extension",
            name = "Overhead Tricep Extension",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 45, caloriesPerMinute = 4.9f,
            formCues = listOf(
                "Raise dumbbell overhead with elbows tucked near temples",
                "Keep upper arms vertical and stationary",
                "Lower weight cleanly behind your head",
                "Extend forearms straight up and squeeze triceps"
            ),
            commonMistakes = listOf("Flaring elbows wide to the sides", "Arching the lower back"),
            easierVariationId = null,
            harderVariationId = "tricep_dip",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(1300, "Lower", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 6f, rightShoulderDeg = 168f, rightElbowDeg = 6f)),
                    KeyframePose(300, "Stretch", "Hold", PosePresets.standingNeutral.copy(leftShoulderDeg = 170f, leftElbowDeg = -114f, rightShoulderDeg = 166f, rightElbowDeg = -112f)),
                    KeyframePose(1000, "Extend", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 170f, leftElbowDeg = -114f, rightShoulderDeg = 166f, rightElbowDeg = -112f)),
                    KeyframePose(250, "Squeeze", "Reset", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 6f, rightShoulderDeg = 168f, rightElbowDeg = 6f))
                )
            )
        ),
        AnimatedExercise(
            id = "tricep_kickback",
            name = "Dumbbell Tricep Kickback",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 14, restSeconds = 45, caloriesPerMinute = 5.0f,
            formCues = listOf(
                "Hinge hips back with flat back and high elbows",
                "Lock upper arms parallel to your torso",
                "Extend dumbbells straight behind you until arms straighten",
                "Pause 1 second at full extension"
            ),
            commonMistakes = listOf("Dropping elbows down during the rep", "Swinging weight with shoulders"),
            easierVariationId = null,
            harderVariationId = "tricep_dip",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.DUMBBELL,
                poses = listOf(
                    KeyframePose(950, "Extend", "Exhale", PosePresets.hingeBottom.copy(torsoTiltDeg = 52f, leftShoulderDeg = -34f, leftElbowDeg = 94f, rightShoulderDeg = -30f, rightElbowDeg = 92f)),
                    KeyframePose(400, "Squeeze", "Hold", PosePresets.hingeBottom.copy(torsoTiltDeg = 52f, leftShoulderDeg = -48f, leftElbowDeg = 6f, rightShoulderDeg = -44f, rightElbowDeg = 6f)),
                    KeyframePose(1200, "Return", "Inhale", PosePresets.hingeBottom.copy(torsoTiltDeg = 52f, leftShoulderDeg = -48f, leftElbowDeg = 6f, rightShoulderDeg = -44f, rightElbowDeg = 6f)),
                    KeyframePose(250, "Reset", "Brace", PosePresets.hingeBottom.copy(torsoTiltDeg = 52f, leftShoulderDeg = -34f, leftElbowDeg = 94f, rightShoulderDeg = -30f, rightElbowDeg = 92f))
                )
            )
        ),
        AnimatedExercise(
            id = "close_grip_press",
            name = "Close-Grip Dumbbell Press",
            category = ExerciseCategory.ARMS,
            primaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipment = EquipmentType.DUMBBELL,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 60, caloriesPerMinute = 6.2f,
            formCues = listOf(
                "Press two dumbbells together vertically over your chest",
                "Keep elbows tucked close to your sides on the descent",
                "Touch weights lightly to your sternum",
                "Drive straight up squeezing inner chest and triceps"
            ),
            commonMistakes = listOf("Letting weights drift apart", "Flaring elbows outward"),
            easierVariationId = "overhead_tricep_extension",
            harderVariationId = "diamond_push_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.BENCH,
                poses = listOf(
                    KeyframePose(1350, "Lower", "Inhale", PosePresets.benchSupine.copy(leftShoulderDeg = 88f, leftElbowDeg = 4f, rightShoulderDeg = 86f, rightElbowDeg = 4f, frontArmSpreadDeg = 8f)),
                    KeyframePose(300, "Touch", "Hold", PosePresets.benchSupine.copy(leftShoulderDeg = 14f, leftElbowDeg = 98f, rightShoulderDeg = 12f, rightElbowDeg = 96f, frontArmSpreadDeg = 10f)),
                    KeyframePose(950, "Press", "Exhale", PosePresets.benchSupine.copy(leftShoulderDeg = 14f, leftElbowDeg = 98f, rightShoulderDeg = 12f, rightElbowDeg = 96f, frontArmSpreadDeg = 10f)),
                    KeyframePose(250, "Lockout", "Squeeze", PosePresets.benchSupine.copy(leftShoulderDeg = 88f, leftElbowDeg = 4f, rightShoulderDeg = 86f, rightElbowDeg = 4f, frontArmSpreadDeg = 8f))
                )
            )
        ),

        // ---------------- CORE / ABS (7) ----------------
        AnimatedExercise(
            id = "plank",
            name = "Forearm Plank",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.GLUTES),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.TIMED,
            defaultSets = 3, defaultRepsOrSeconds = 45, restSeconds = 45, caloriesPerMinute = 4.5f,
            formCues = listOf(
                "Stack elbows directly beneath your shoulders",
                "Tuck pelvis slightly and squeeze glutes tight",
                "Push forearms actively into the mat",
                "Take slow, rhythmic breaths through your nose"
            ),
            commonMistakes = listOf("Letting lower back sag", "Piking hips high into the air"),
            easierVariationId = null,
            harderVariationId = "mountain_climber",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1800, "Brace & Hold", "Inhale", PosePresets.forearmPlank),
                    KeyframePose(1800, "Core Tight", "Exhale", PosePresets.forearmPlank.copy(hipY = 0.732f, torsoTiltDeg = 81.5f))
                )
            )
        ),
        AnimatedExercise(
            id = "side_plank",
            name = "Side Plank Hold",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.GLUTES),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.TIMED,
            defaultSets = 3, defaultRepsOrSeconds = 30, restSeconds = 45, caloriesPerMinute = 4.8f,
            formCues = listOf(
                "Align elbow directly beneath your bottom shoulder",
                "Lift hips high until body forms a crisp diagonal line",
                "Reach top arm straight to the ceiling",
                "Keep chest open—do not roll forward"
            ),
            commonMistakes = listOf("Letting bottom hip dip toward the floor", "Collapsing into the supporting shoulder"),
            easierVariationId = "plank",
            harderVariationId = "russian_twist",
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1700, "Lift Hips", "Inhale", JointAngles(0.50f, 0.70f, 70f, 0f, 76f, 84f, 168f, 4f, -72f, 0f, -74f, 0f, 30f, 4f)),
                    KeyframePose(1700, "Hold Tall", "Exhale", JointAngles(0.50f, 0.685f, 68f, 0f, 76f, 84f, 170f, 4f, -70f, 0f, -72f, 0f, 30f, 4f))
                )
            )
        ),
        AnimatedExercise(
            id = "crunch",
            name = "Abdominal Crunch",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.QUADS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.BEGINNER,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 16, restSeconds = 45, caloriesPerMinute = 5.0f,
            formCues = listOf(
                "Keep lower back gently pressed into the mat",
                "Support your head lightly—never pull on your neck",
                "Curl shoulder blades off the floor and exhale hard",
                "Lower slowly with constant ab tension"
            ),
            commonMistakes = listOf("Yanking the head forward with hands", "Using momentum instead of abs"),
            easierVariationId = null,
            harderVariationId = "sit_up",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(950, "Crunch Up", "Exhale", PosePresets.supineBentKnee),
                    KeyframePose(350, "Squeeze", "Hold", PosePresets.supineBentKnee.copy(torsoTiltDeg = -58f, headTiltDeg = 18f)),
                    KeyframePose(1200, "Lower", "Inhale", PosePresets.supineBentKnee.copy(torsoTiltDeg = -58f, headTiltDeg = 18f)),
                    KeyframePose(250, "Reset", "Brace", PosePresets.supineBentKnee)
                )
            )
        ),
        AnimatedExercise(
            id = "sit_up",
            name = "Full Sit-Up",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.QUADS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 6.0f,
            formCues = listOf(
                "Anchor heels comfortably on the mat",
                "Roll smoothly vertebra by vertebra up to seated",
                "Exhale on the way up and keep chin slightly tucked",
                "Control the descent back down without slamming"
            ),
            commonMistakes = listOf("Throwing arms wildly to sit up", "Lifting feet off the floor"),
            easierVariationId = "crunch",
            harderVariationId = "bicycle_crunch",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1150, "Sit Up", "Exhale", PosePresets.supineBentKnee),
                    KeyframePose(300, "Top", "Hold", PosePresets.supineBentKnee.copy(torsoTiltDeg = -10f, headTiltDeg = 8f, leftShoulderDeg = 46f, leftElbowDeg = 20f, rightShoulderDeg = 42f, rightElbowDeg = 20f)),
                    KeyframePose(1350, "Roll Down", "Inhale", PosePresets.supineBentKnee.copy(torsoTiltDeg = -10f, headTiltDeg = 8f, leftShoulderDeg = 46f, leftElbowDeg = 20f, rightShoulderDeg = 42f, rightElbowDeg = 20f)),
                    KeyframePose(250, "Reset", "Brace", PosePresets.supineBentKnee)
                )
            )
        ),
        AnimatedExercise(
            id = "bicycle_crunch",
            name = "Bicycle Crunch",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.QUADS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 20, restSeconds = 45, caloriesPerMinute = 7.2f,
            formCues = listOf(
                "Press lower back firmly into the mat",
                "Bring opposite shoulder toward driving knee",
                "Fully extend the other leg hovering above the floor",
                "Keep pace crisp and controlled, not frantic"
            ),
            commonMistakes = listOf("Pulling elbows together instead of rotating ribcage", "Pedaling too fast without engagement"),
            easierVariationId = "crunch",
            harderVariationId = "leg_raise",
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(800, "Left Twist", "Exhale", PosePresets.supineBentKnee.copy(torsoTiltDeg = -58f, leftHipDeg = 108f, leftKneeDeg = -96f, rightHipDeg = 74f, rightKneeDeg = -8f)),
                    KeyframePose(800, "Right Twist", "Exhale", PosePresets.supineBentKnee.copy(torsoTiltDeg = -58f, leftHipDeg = 74f, leftKneeDeg = -8f, rightHipDeg = 108f, rightKneeDeg = -96f))
                )
            )
        ),
        AnimatedExercise(
            id = "leg_raise",
            name = "Lying Leg Raise",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.QUADS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.ADVANCED,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 6.2f,
            formCues = listOf(
                "Keep legs straight and glued together",
                "Press lower back flat into the floor throughout",
                "Raise legs smoothly up to 90 degrees",
                "Lower slowly until heels hover 2 inches off the mat"
            ),
            commonMistakes = listOf("Arching lower back off the mat as legs descend", "Letting heels slam onto the floor"),
            easierVariationId = "crunch",
            harderVariationId = null,
            animation = PosePresets.buildSpec(
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(1100, "Lift Legs", "Exhale", JointAngles(0.50f, 0.80f, -88f, 6f, -84f, 6f, -80f, 6f, 82f, -4f, 80f, -4f)),
                    KeyframePose(300, "Top Hold", "Hold", JointAngles(0.50f, 0.80f, -88f, 6f, -84f, 6f, -80f, 6f, 166f, -4f, 164f, -4f)),
                    KeyframePose(1500, "Slow Lower", "Inhale", JointAngles(0.50f, 0.80f, -88f, 6f, -84f, 6f, -80f, 6f, 166f, -4f, 164f, -4f)),
                    KeyframePose(300, "Hover", "Brace", JointAngles(0.50f, 0.80f, -88f, 6f, -84f, 6f, -80f, 6f, 82f, -4f, 80f, -4f))
                )
            )
        ),
        AnimatedExercise(
            id = "russian_twist",
            name = "Russian Twist",
            category = ExerciseCategory.CORE_ABS,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.QUADS),
            equipment = EquipmentType.NONE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            type = ExerciseTrackingType.REPS,
            defaultSets = 3, defaultRepsOrSeconds = 20, restSeconds = 45, caloriesPerMinute = 6.6f,
            formCues = listOf(
                "Lean torso back 45 degrees with chest lifted tall",
                "Balance on sit bones with heels hovered or grounded",
                "Rotate torso cleanly side to side—follow hands with eyes",
                "Breathe steadily on every twist"
            ),
            commonMistakes = listOf("Rounding the spine deeply", "Moving only the arms without turning the ribcage"),
            easierVariationId = "crunch",
            harderVariationId = "leg_raise",
            animation = PosePresets.buildSpec(
                defaultView = CameraViewAngle.FRONT,
                prop = EquipmentPropType.MAT,
                poses = listOf(
                    KeyframePose(750, "Twist Left", "Exhale", JointAngles(0.50f, 0.72f, -34f, 6f, 44f, 52f, 38f, 52f, 102f, -72f, 98f, -70f, -42f, 12f)),
                    KeyframePose(750, "Twist Right", "Exhale", JointAngles(0.50f, 0.72f, -34f, 6f, 38f, 52f, 44f, 52f, 98f, -70f, 102f, -72f, 42f, 12f))
                )
            )
        )
    )
}
