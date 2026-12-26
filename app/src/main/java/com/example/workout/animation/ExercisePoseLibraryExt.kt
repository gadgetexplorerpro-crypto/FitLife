package com.example.workout.animation

/**
 * Part 2 of the 60-Exercise Animation Library (30 exercises):
 * Legs (7), Glutes (5), Full Body (5), Cardio/HIIT (5), Stretching (4), Yoga/Mobility (4).
 */
internal val secondThirtyExercises: List<AnimatedExercise> = listOf(
    // ---------------- LEGS (7) ----------------
    AnimatedExercise(
        id = "bodyweight_squat",
        name = "Bodyweight Squat",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 4, defaultRepsOrSeconds = 15, restSeconds = 60, caloriesPerMinute = 7.0f,
        formCues = listOf(
            "Stand feet shoulder-width apart, toes turned slightly out",
            "Sit hips back and down until thighs reach parallel",
            "Keep chest proud and knees tracking over toes",
            "Drive through mid-foot and exhale on the way up"
        ),
        commonMistakes = listOf("Letting knees cave inward", "Lifting heels off the floor"),
        easierVariationId = null,
        harderVariationId = "goblet_squat",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(1500, "Down", "Inhale", PosePresets.standingNeutral),
                KeyframePose(300, "Hold", "Brace", PosePresets.squatDeep),
                KeyframePose(1200, "Up", "Exhale", PosePresets.squatDeep),
                KeyframePose(250, "Stand", "Reset", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "goblet_squat",
        name = "Dumbbell Goblet Squat",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BACK),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 4, defaultRepsOrSeconds = 12, restSeconds = 75, caloriesPerMinute = 8.0f,
        formCues = listOf(
            "Hold dumbbell vertically against your upper chest",
            "Keep elbows tucked pointing straight down",
            "Descend cleanly between your knees with tall torso",
            "Drive up strongly and squeeze glutes at top"
        ),
        commonMistakes = listOf("Tipping chest forward under load", "Cutting squat depth shallow"),
        easierVariationId = "bodyweight_squat",
        harderVariationId = "bulgarian_split_squat",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.DUMBBELL,
            poses = listOf(
                KeyframePose(1500, "Down", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 28f, leftElbowDeg = 104f, rightShoulderDeg = 24f, rightElbowDeg = 102f)),
                KeyframePose(350, "Hold", "Brace", PosePresets.squatDeep.copy(torsoTiltDeg = 18f, leftShoulderDeg = 34f, leftElbowDeg = 104f, rightShoulderDeg = 30f, rightElbowDeg = 102f)),
                KeyframePose(1200, "Drive Up", "Exhale", PosePresets.squatDeep.copy(torsoTiltDeg = 18f, leftShoulderDeg = 34f, leftElbowDeg = 104f, rightShoulderDeg = 30f, rightElbowDeg = 102f)),
                KeyframePose(250, "Top", "Reset", PosePresets.standingNeutral.copy(leftShoulderDeg = 28f, leftElbowDeg = 104f, rightShoulderDeg = 24f, rightElbowDeg = 102f))
            )
        )
    ),
    AnimatedExercise(
        id = "forward_lunge",
        name = "Forward Lunge",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 7.2f,
        formCues = listOf(
            "Step forward far enough so both knees bend to 90 degrees",
            "Keep front heel flat and torso upright",
            "Tap back knee lightly near the floor",
            "Push off front foot cleanly back to standing"
        ),
        commonMistakes = listOf("Taking a tiny step that crowds the front knee", "Leaning heavily forward"),
        easierVariationId = "bodyweight_squat",
        harderVariationId = "reverse_lunge",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(1250, "Step & Lower", "Inhale", PosePresets.standingNeutral),
                KeyframePose(300, "Hold", "Balance", PosePresets.lungeDown),
                KeyframePose(1100, "Push Back", "Exhale", PosePresets.lungeDown),
                KeyframePose(250, "Stand", "Reset", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "reverse_lunge",
        name = "Dumbbell Reverse Lunge",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 7.8f,
        formCues = listOf(
            "Hold dumbbells at sides with shoulders pulled back",
            "Step one foot cleanly backward into a smooth split stance",
            "Keep weight centered through your front heel",
            "Drive front leg straight to return to standing"
        ),
        commonMistakes = listOf("Walking on a narrow tightrope losing balance", "Slamming the back knee"),
        easierVariationId = "forward_lunge",
        harderVariationId = "bulgarian_split_squat",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.DUMBBELL,
            poses = listOf(
                KeyframePose(1300, "Step Back", "Inhale", PosePresets.standingNeutral),
                KeyframePose(300, "Hold", "Brace", PosePresets.lungeDown.copy(leftShoulderDeg = 4f, leftElbowDeg = 6f, rightShoulderDeg = -4f, rightElbowDeg = 6f)),
                KeyframePose(1100, "Drive Up", "Exhale", PosePresets.lungeDown.copy(leftShoulderDeg = 4f, leftElbowDeg = 6f, rightShoulderDeg = -4f, rightElbowDeg = 6f)),
                KeyframePose(250, "Stand", "Reset", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "romanian_deadlift",
        name = "Romanian Deadlift",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 4, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 7.4f,
        formCues = listOf(
            "Unlock knees softly and push hips straight backward",
            "Slide weights close down the front of your shins",
            "Keep your spine completely flat from neck to tailbone",
            "Drive hips forward and squeeze glutes at lockout"
        ),
        commonMistakes = listOf("Rounding the lower back to reach lower", "Squatting down instead of hinging"),
        easierVariationId = "glute_bridge",
        harderVariationId = "kettlebell_swing",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.BARBELL,
            poses = listOf(
                KeyframePose(1600, "Hinge Down", "Inhale", PosePresets.standingNeutral),
                KeyframePose(350, "Stretch", "Hold", PosePresets.hingeBottom),
                KeyframePose(1100, "Drive Up", "Exhale", PosePresets.hingeBottom),
                KeyframePose(300, "Lockout", "Squeeze", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "calf_raise",
        name = "Standing Calf Raise",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = listOf(MuscleGroup.QUADS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 20, restSeconds = 45, caloriesPerMinute = 4.2f,
        formCues = listOf(
            "Stand tall with weight evenly over the balls of your feet",
            "Rise as high onto your tiptoes as possible",
            "Pause cleanly for 1 full second at the peak",
            "Lower heels slowly all the way down"
        ),
        commonMistakes = listOf("Bouncing rapidly at the bottom", "Rolling ankles outward"),
        easierVariationId = null,
        harderVariationId = "jump_rope",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(850, "Rise", "Exhale", PosePresets.standingNeutral),
                KeyframePose(450, "Peak Hold", "Squeeze", PosePresets.standingNeutral.copy(hipY = 0.44f)),
                KeyframePose(1000, "Lower", "Inhale", PosePresets.standingNeutral.copy(hipY = 0.44f)),
                KeyframePose(250, "Reset", "Relax", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "bulgarian_split_squat",
        name = "Bulgarian Split Squat",
        category = ExerciseCategory.LEGS,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.ADVANCED,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 75, caloriesPerMinute = 8.4f,
        formCues = listOf(
            "Rest back laces lightly on a bench behind you",
            "Lean torso slightly forward for deep glute recruitment",
            "Drop hips straight down until front thigh is parallel",
            "Push strongly through front mid-foot"
        ),
        commonMistakes = listOf("Standing too close to the bench", "Pushing heavily with the back foot"),
        easierVariationId = "reverse_lunge",
        harderVariationId = null,
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.BENCH,
            poses = listOf(
                KeyframePose(1450, "Lower", "Inhale", PosePresets.standingNeutral.copy(rightHipDeg = -32f, rightKneeDeg = -46f)),
                KeyframePose(300, "Hold", "Brace", PosePresets.lungeDown.copy(torsoTiltDeg = 14f, rightHipDeg = -42f, rightKneeDeg = -96f)),
                KeyframePose(1150, "Drive Up", "Exhale", PosePresets.lungeDown.copy(torsoTiltDeg = 14f, rightHipDeg = -42f, rightKneeDeg = -96f)),
                KeyframePose(250, "Top", "Reset", PosePresets.standingNeutral.copy(rightHipDeg = -32f, rightKneeDeg = -46f))
            )
        )
    ),

    // ---------------- GLUTES (5) ----------------
    AnimatedExercise(
        id = "glute_bridge",
        name = "Glute Bridge",
        category = ExerciseCategory.GLUTES,
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 5.2f,
        formCues = listOf(
            "Lie on your back with knees bent and heels close to glutes",
            "Drive through your heels to lift hips straight up",
            "Form a clean ramp from knees to shoulders—squeeze glutes hard",
            "Lower smoothly without hyperextending your back"
        ),
        commonMistakes = listOf("Arching the lower back instead of squeezing glutes", "Placing feet too far away"),
        easierVariationId = null,
        harderVariationId = "hip_thrust",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(1000, "Lift Hips", "Exhale", PosePresets.supineBentKnee.copy(leftShoulderDeg = -82f, leftElbowDeg = 8f, rightShoulderDeg = -78f, rightElbowDeg = 8f)),
                KeyframePose(450, "Squeeze", "Hold", PosePresets.gluteBridgeTop),
                KeyframePose(1250, "Lower", "Inhale", PosePresets.gluteBridgeTop),
                KeyframePose(250, "Reset", "Brace", PosePresets.supineBentKnee.copy(leftShoulderDeg = -82f, leftElbowDeg = 8f, rightShoulderDeg = -78f, rightElbowDeg = 8f))
            )
        )
    ),
    AnimatedExercise(
        id = "hip_thrust",
        name = "Elevated Hip Thrust",
        category = ExerciseCategory.GLUTES,
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS),
        equipment = EquipmentType.GYM,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 4, defaultRepsOrSeconds = 12, restSeconds = 75, caloriesPerMinute = 6.8f,
        formCues = listOf(
            "Rest upper shoulder blades securely against bench",
            "Keep chin tucked slightly and eyes looking forward",
            "Drive hips up until shins are vertical and torso is flat",
            "Hold top glute squeeze for 1 full beat"
        ),
        commonMistakes = listOf("Throwing head backward at the top", "Letting knees collapse inward"),
        easierVariationId = "glute_bridge",
        harderVariationId = "romanian_deadlift",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.BENCH,
            poses = listOf(
                KeyframePose(1000, "Thrust Up", "Exhale", JointAngles(0.50f, 0.72f, -44f, 18f, -18f, 38f, -16f, 36f, 76f, -102f, 72f, -98f)),
                KeyframePose(450, "Lockout", "Squeeze", JointAngles(0.50f, 0.58f, -88f, 22f, -14f, 30f, -12f, 28f, 2f, -92f, 0f, -90f)),
                KeyframePose(1300, "Lower", "Inhale", JointAngles(0.50f, 0.58f, -88f, 22f, -14f, 30f, -12f, 28f, 2f, -92f, 0f, -90f)),
                KeyframePose(250, "Bottom", "Brace", JointAngles(0.50f, 0.72f, -44f, 18f, -18f, 38f, -16f, 36f, 76f, -102f, 72f, -98f))
            )
        )
    ),
    AnimatedExercise(
        id = "donkey_kick",
        name = "Quadruped Donkey Kick",
        category = ExerciseCategory.GLUTES,
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 5.0f,
        formCues = listOf(
            "Start on hands and knees with a flat tabletop back",
            "Keep working knee bent at 90 degrees",
            "Drive heel straight toward the ceiling squeezing glute",
            "Keep hips square—avoid twisting your lower back"
        ),
        commonMistakes = listOf("Arching the lower back excessively at top", "Swinging leg rapidly"),
        easierVariationId = null,
        harderVariationId = "glute_bridge",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(950, "Kick Up", "Exhale", JointAngles(0.42f, 0.64f, 88f, -8f, 88f, 4f, 84f, 4f, 2f, -90f, 0f, -90f)),
                KeyframePose(350, "Squeeze", "Hold", JointAngles(0.42f, 0.64f, 88f, -8f, 88f, 4f, 84f, 4f, -72f, -90f, 0f, -90f)),
                KeyframePose(1100, "Return", "Inhale", JointAngles(0.42f, 0.64f, 88f, -8f, 88f, 4f, 84f, 4f, -72f, -90f, 0f, -90f)),
                KeyframePose(250, "Reset", "Brace", JointAngles(0.42f, 0.64f, 88f, -8f, 88f, 4f, 84f, 4f, 2f, -90f, 0f, -90f))
            )
        )
    ),
    AnimatedExercise(
        id = "fire_hydrant",
        name = "Fire Hydrant Hip Abduction",
        category = ExerciseCategory.GLUTES,
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 15, restSeconds = 45, caloriesPerMinute = 4.8f,
        formCues = listOf(
            "Stack wrists under shoulders and knees under hips",
            "Lift bent knee directly out to the side",
            "Keep arms straight and torso level without leaning",
            "Lower smoothly under control"
        ),
        commonMistakes = listOf("Shifting all weight to the opposite arm", "Bending the supporting elbow"),
        easierVariationId = null,
        harderVariationId = "sumo_squat",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(950, "Lift Side", "Exhale", JointAngles(0.50f, 0.64f, 82f, -6f, 84f, 4f, 84f, 4f, 4f, -88f, 4f, -88f, 16f, 10f)),
                KeyframePose(350, "Hold", "Squeeze", JointAngles(0.50f, 0.64f, 82f, -6f, 84f, 4f, 84f, 4f, 4f, -88f, 4f, -88f, 16f, 52f)),
                KeyframePose(1100, "Lower", "Inhale", JointAngles(0.50f, 0.64f, 82f, -6f, 84f, 4f, 84f, 4f, 4f, -88f, 4f, -88f, 16f, 52f)),
                KeyframePose(250, "Reset", "Brace", JointAngles(0.50f, 0.64f, 82f, -6f, 84f, 4f, 84f, 4f, 4f, -88f, 4f, -88f, 16f, 10f))
            )
        )
    ),
    AnimatedExercise(
        id = "sumo_squat",
        name = "Sumo Dumbbell Squat",
        category = ExerciseCategory.GLUTES,
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 7.5f,
        formCues = listOf(
            "Take a wide stance with toes angled out 45 degrees",
            "Hold dumbbell vertically centered between legs",
            "Drop hips straight down keeping torso upright",
            "Push knees outward and squeeze glutes at top"
        ),
        commonMistakes = listOf("Letting knees collapse inward", "Hunching shoulders forward"),
        easierVariationId = "bodyweight_squat",
        harderVariationId = "hip_thrust",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            prop = EquipmentPropType.DUMBBELL,
            poses = listOf(
                KeyframePose(1450, "Down", "Inhale", PosePresets.standingNeutral.copy(frontLegSpreadDeg = 28f, frontArmSpreadDeg = 6f)),
                KeyframePose(350, "Hold", "Brace", PosePresets.squatDeep.copy(torsoTiltDeg = 12f, leftShoulderDeg = 6f, rightShoulderDeg = 6f, frontArmSpreadDeg = 6f, frontLegSpreadDeg = 46f)),
                KeyframePose(1150, "Drive Up", "Exhale", PosePresets.squatDeep.copy(torsoTiltDeg = 12f, leftShoulderDeg = 6f, rightShoulderDeg = 6f, frontArmSpreadDeg = 6f, frontLegSpreadDeg = 46f)),
                KeyframePose(250, "Squeeze", "Reset", PosePresets.standingNeutral.copy(frontLegSpreadDeg = 28f, frontArmSpreadDeg = 6f))
            )
        )
    ),

    // ---------------- FULL BODY (5) ----------------
    AnimatedExercise(
        id = "burpee",
        name = "Full Burpee",
        category = ExerciseCategory.FULL_BODY,
        primaryMuscles = listOf(MuscleGroup.FULL_BODY, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.CORE, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.ADVANCED,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 10, restSeconds = 60, caloriesPerMinute = 11.5f,
        formCues = listOf(
            "Drop cleanly into a squat and plant hands firmly",
            "Jump feet back into a tight, straight plank",
            "Snap feet forward outside your hands",
            "Explode straight up with hands overhead and soft landing"
        ),
        commonMistakes = listOf("Letting hips collapse in the plank phase", "Landing stiff-legged from the jump"),
        easierVariationId = "squat_jump",
        harderVariationId = null,
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(550, "Drop", "Inhale", PosePresets.standingNeutral),
                KeyframePose(600, "Squat Plant", "Brace", PosePresets.squatDeep.copy(hipY = 0.72f, torsoTiltDeg = 48f, leftShoulderDeg = 32f, rightShoulderDeg = 28f)),
                KeyframePose(650, "Plank", "Exhale", PosePresets.plankHigh),
                KeyframePose(550, "Snap In", "Inhale", PosePresets.squatDeep.copy(hipY = 0.72f, torsoTiltDeg = 48f, leftShoulderDeg = 32f, rightShoulderDeg = 28f)),
                KeyframePose(600, "Jump!", "Exhale", PosePresets.standingNeutral.copy(hipY = 0.36f, leftShoulderDeg = 168f, rightShoulderDeg = 164f)),
                KeyframePose(350, "Land", "Reset", PosePresets.standingNeutral)
            )
        )
    ),
    AnimatedExercise(
        id = "mountain_climber",
        name = "Mountain Climber",
        category = ExerciseCategory.FULL_BODY,
        primaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.FULL_BODY),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.QUADS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 40, restSeconds = 45, caloriesPerMinute = 10.0f,
        formCues = listOf(
            "Start in a strong high plank with wrists under shoulders",
            "Drive knees rapidly straight toward your chest",
            "Keep hips low and steady—avoid bouncing upward",
            "Maintain crisp, rhythmic breathing"
        ),
        commonMistakes = listOf("Piking hips way up into the air", "Drifting shoulders backward behind wrists"),
        easierVariationId = "plank",
        harderVariationId = "burpee",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(420, "Left Drive", "Exhale", PosePresets.plankHigh.copy(leftHipDeg = 12f, leftKneeDeg = -96f, rightHipDeg = -76f, rightKneeDeg = -4f)),
                KeyframePose(420, "Right Drive", "Exhale", PosePresets.plankHigh.copy(leftHipDeg = -76f, leftKneeDeg = -4f, rightHipDeg = 12f, rightKneeDeg = -96f))
            )
        )
    ),
    AnimatedExercise(
        id = "thruster",
        name = "Dumbbell Squat Thruster",
        category = ExerciseCategory.FULL_BODY,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.CORE, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.ADVANCED,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 75, caloriesPerMinute = 9.8f,
        formCues = listOf(
            "Rack dumbbells cleanly on top of shoulders",
            "Drop into a full parallel squat keeping elbows high",
            "Use leg drive smoothly to launch dumbbells overhead",
            "Re-rack weights smoothly as you descend into the next rep"
        ),
        commonMistakes = listOf("Pausing between squat and press losing momentum", "Rounding back at bottom"),
        easierVariationId = "goblet_squat",
        harderVariationId = "burpee",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.DUMBBELL,
            poses = listOf(
                KeyframePose(1350, "Squat", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 46f, leftElbowDeg = 112f, rightShoulderDeg = 42f, rightElbowDeg = 110f)),
                KeyframePose(300, "Drive", "Brace", PosePresets.squatDeep.copy(torsoTiltDeg = 20f, leftShoulderDeg = 48f, leftElbowDeg = 112f, rightShoulderDeg = 44f, rightElbowDeg = 110f)),
                KeyframePose(1000, "Press Overhead", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 168f, rightElbowDeg = 4f)),
                KeyframePose(350, "Re-Rack", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 172f, leftElbowDeg = 4f, rightShoulderDeg = 168f, rightElbowDeg = 4f))
            )
        )
    ),
    AnimatedExercise(
        id = "bear_crawl",
        name = "Bear Crawl Hold & Step",
        category = ExerciseCategory.FULL_BODY,
        primaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.FULL_BODY),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 30, restSeconds = 45, caloriesPerMinute = 8.5f,
        formCues = listOf(
            "Hover knees just 2 inches above the floor",
            "Keep back flat enough to balance a water bottle",
            "Step opposite hand and foot forward softly",
            "Keep core tightly braced throughout"
        ),
        commonMistakes = listOf("Lifting hips too high", "Swaying hips side to side"),
        easierVariationId = "plank",
        harderVariationId = "mountain_climber",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(700, "Step Left", "Exhale", JointAngles(0.46f, 0.66f, 88f, -6f, 96f, 6f, 76f, 6f, 12f, -84f, -12f, -84f)),
                KeyframePose(700, "Step Right", "Inhale", JointAngles(0.50f, 0.66f, 88f, -6f, 76f, 6f, 96f, 6f, -12f, -84f, 12f, -84f))
            )
        )
    ),
    AnimatedExercise(
        id = "kettlebell_swing",
        name = "Dumbbell Power Swing",
        category = ExerciseCategory.FULL_BODY,
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BACK, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.DUMBBELL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.REPS,
        defaultSets = 4, defaultRepsOrSeconds = 15, restSeconds = 60, caloriesPerMinute = 10.5f,
        formCues = listOf(
            "Hinge hips sharply back—this is a hinge, not a squat",
            "Snap hips powerfully forward to float weight to chest height",
            "Keep arms relaxed like ropes—power comes from glutes",
            "Exhale crisply at the top of every swing"
        ),
        commonMistakes = listOf("Lifting the weight with shoulders instead of hip drive", "Overarching lower back at top"),
        easierVariationId = "romanian_deadlift",
        harderVariationId = "thruster",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.DUMBBELL,
            poses = listOf(
                KeyframePose(750, "Hinge Back", "Inhale", PosePresets.hingeBottom.copy(torsoTiltDeg = 54f, leftShoulderDeg = -28f, rightShoulderDeg = -26f)),
                KeyframePose(650, "Snap & Swing", "Exhale", PosePresets.standingNeutral.copy(torsoTiltDeg = -2f, leftShoulderDeg = 92f, leftElbowDeg = 4f, rightShoulderDeg = 88f, rightElbowDeg = 4f)),
                KeyframePose(300, "Float", "Brace", PosePresets.standingNeutral.copy(torsoTiltDeg = -2f, leftShoulderDeg = 92f, leftElbowDeg = 4f, rightShoulderDeg = 88f, rightElbowDeg = 4f))
            )
        )
    ),

    // ---------------- CARDIO / HIIT (5) ----------------
    AnimatedExercise(
        id = "jumping_jack",
        name = "Jumping Jack",
        category = ExerciseCategory.CARDIO_HIIT,
        primaryMuscles = listOf(MuscleGroup.FULL_BODY, MuscleGroup.CALVES),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.QUADS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 45, restSeconds = 30, caloriesPerMinute = 9.2f,
        formCues = listOf(
            "Land lightly on the balls of your feet",
            "Sweep arms cleanly overhead in a full wide arc",
            "Keep core lightly engaged and knees soft",
            "Maintain a steady, rhythmic tempo"
        ),
        commonMistakes = listOf("Landing heavily on flat heels", "Slouching shoulders forward"),
        easierVariationId = null,
        harderVariationId = "high_knees",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            poses = listOf(
                KeyframePose(480, "Jump Out", "Inhale", PosePresets.standingNeutral.copy(hipY = 0.50f, frontArmSpreadDeg = 8f, frontLegSpreadDeg = 6f)),
                KeyframePose(480, "Jump In", "Exhale", PosePresets.standingNeutral.copy(hipY = 0.43f, leftShoulderDeg = 166f, rightShoulderDeg = 166f, frontArmSpreadDeg = 158f, frontLegSpreadDeg = 32f))
            )
        )
    ),
    AnimatedExercise(
        id = "high_knees",
        name = "High Knees Sprint",
        category = ExerciseCategory.CARDIO_HIIT,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.CORE),
        secondaryMuscles = listOf(MuscleGroup.CALVES, MuscleGroup.FULL_BODY),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 30, restSeconds = 30, caloriesPerMinute = 10.8f,
        formCues = listOf(
            "Drive knees swiftly up to hip height",
            "Pump opposite arms briskly in athletic sprint form",
            "Stay springy on the balls of your feet",
            "Keep torso tall—never lean backward"
        ),
        commonMistakes = listOf("Leaning far back to get knees higher", "Slapping feet loudly onto the floor"),
        easierVariationId = "jumping_jack",
        harderVariationId = "burpee",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(340, "Left Knee", "Exhale", PosePresets.standingNeutral.copy(hipY = 0.46f, leftShoulderDeg = -32f, leftElbowDeg = 86f, rightShoulderDeg = 52f, rightElbowDeg = 88f, leftHipDeg = 94f, leftKneeDeg = -96f, rightHipDeg = -8f, rightKneeDeg = -10f)),
                KeyframePose(340, "Right Knee", "Inhale", PosePresets.standingNeutral.copy(hipY = 0.46f, leftShoulderDeg = 52f, leftElbowDeg = 88f, rightShoulderDeg = -32f, rightElbowDeg = 86f, leftHipDeg = -8f, leftKneeDeg = -10f, rightHipDeg = 94f, rightKneeDeg = -96f))
            )
        )
    ),
    AnimatedExercise(
        id = "jump_rope",
        name = "Jump Rope",
        category = ExerciseCategory.CARDIO_HIIT,
        primaryMuscles = listOf(MuscleGroup.CALVES, MuscleGroup.FULL_BODY),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 60, restSeconds = 30, caloriesPerMinute = 11.2f,
        formCues = listOf(
            "Keep elbows close to your ribs and turn from the wrists",
            "Bounce just 1–2 inches off the floor on balls of feet",
            "Keep knees softly flexed to absorb every landing",
            "Look straight ahead with relaxed shoulders"
        ),
        commonMistakes = listOf("Jumping way too high", "Swinging entire arms in giant circles"),
        easierVariationId = "calf_raise",
        harderVariationId = "high_knees",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            prop = EquipmentPropType.JUMP_ROPE,
            poses = listOf(
                KeyframePose(260, "Hop", "Breathe", PosePresets.standingNeutral.copy(hipY = 0.44f, leftShoulderDeg = 18f, leftElbowDeg = 74f, rightShoulderDeg = 18f, rightElbowDeg = 74f, leftKneeDeg = -14f, rightKneeDeg = -14f, frontArmSpreadDeg = 28f, frontLegSpreadDeg = 6f)),
                KeyframePose(260, "Land", "Steady", PosePresets.standingNeutral.copy(hipY = 0.51f, leftShoulderDeg = 14f, leftElbowDeg = 78f, rightShoulderDeg = 14f, rightElbowDeg = 78f, leftKneeDeg = -18f, rightKneeDeg = -18f, frontArmSpreadDeg = 32f, frontLegSpreadDeg = 8f))
            )
        )
    ),
    AnimatedExercise(
        id = "skater_hop",
        name = "Lateral Skater Hop",
        category = ExerciseCategory.CARDIO_HIIT,
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.CALVES, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.INTERMEDIATE,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 3, defaultRepsOrSeconds = 40, restSeconds = 45, caloriesPerMinute = 9.5f,
        formCues = listOf(
            "Bound laterally off your outside foot with power",
            "Land softly on one leg and sweep back foot behind",
            "Swing arms across body like a speed skater",
            "Pause briefly on each landing for knee control"
        ),
        commonMistakes = listOf("Landing with a locked straight knee", "Rounding the back deeply"),
        easierVariationId = "jumping_jack",
        harderVariationId = "squat_jump",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            poses = listOf(
                KeyframePose(680, "Bound Left", "Exhale", PosePresets.squatDeep.copy(hipX = 0.36f, hipY = 0.58f, torsoTiltDeg = 22f, frontArmSpreadDeg = -34f, frontLegSpreadDeg = 28f)),
                KeyframePose(680, "Bound Right", "Exhale", PosePresets.squatDeep.copy(hipX = 0.64f, hipY = 0.58f, torsoTiltDeg = 22f, frontArmSpreadDeg = 34f, frontLegSpreadDeg = 28f))
            )
        )
    ),
    AnimatedExercise(
        id = "squat_jump",
        name = "Explosive Squat Jump",
        category = ExerciseCategory.CARDIO_HIIT,
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.CALVES, MuscleGroup.CORE),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.ADVANCED,
        type = ExerciseTrackingType.REPS,
        defaultSets = 3, defaultRepsOrSeconds = 12, restSeconds = 60, caloriesPerMinute = 11.0f,
        formCues = listOf(
            "Load hips smoothly into a crisp athletic squat",
            "Swing arms up and explode vertically off the ground",
            "Land softly toe-to-heel directly into the next squat",
            "Keep knees aligned over toes on takeoff and landing"
        ),
        commonMistakes = listOf("Landing hard with straight knees", "Letting knees buckle inward"),
        easierVariationId = "bodyweight_squat",
        harderVariationId = "burpee",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(900, "Load", "Inhale", PosePresets.standingNeutral),
                KeyframePose(450, "Explode!", "Exhale", PosePresets.squatDeep.copy(leftShoulderDeg = -34f, rightShoulderDeg = -32f)),
                KeyframePose(550, "Airborne", "Peak", PosePresets.standingNeutral.copy(hipY = 0.33f, leftShoulderDeg = 162f, rightShoulderDeg = 158f)),
                KeyframePose(450, "Soft Land", "Inhale", PosePresets.squatDeep.copy(hipY = 0.60f, leftShoulderDeg = 34f, rightShoulderDeg = 30f))
            )
        )
    ),

    // ---------------- STRETCHING (4) ----------------
    AnimatedExercise(
        id = "hamstring_stretch",
        name = "Seated Hamstring Stretch",
        category = ExerciseCategory.STRETCHING,
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CALVES),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 30, restSeconds = 20, caloriesPerMinute = 2.4f,
        formCues = listOf(
            "Sit tall with legs extended straight in front",
            "Hinge forward from the hips with a long spine",
            "Reach comfortably toward shins or toes without forcing",
            "Deepen gently with each slow exhale"
        ),
        commonMistakes = listOf("Bouncing aggressively to reach farther", "Rounding upper back sharply"),
        easierVariationId = null,
        harderVariationId = "downward_dog",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(1800, "Reach Forward", "Exhale", JointAngles(0.40f, 0.78f, 10f, 4f, 52f, 8f, 48f, 8f, 88f, -2f, 86f, -2f)),
                KeyframePose(1200, "Hold Stretch", "Inhale", JointAngles(0.40f, 0.78f, 54f, 8f, 94f, 6f, 90f, 6f, 88f, -2f, 86f, -2f)),
                KeyframePose(1400, "Release", "Breathe", JointAngles(0.40f, 0.78f, 54f, 8f, 94f, 6f, 90f, 6f, 88f, -2f, 86f, -2f))
            )
        )
    ),
    AnimatedExercise(
        id = "quad_stretch",
        name = "Standing Quad Stretch",
        category = ExerciseCategory.STRETCHING,
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 30, restSeconds = 20, caloriesPerMinute = 2.5f,
        formCues = listOf(
            "Stand tall and bring one heel gently toward your glute",
            "Keep both knees close together pointing downward",
            "Tuck pelvis lightly to feel a clean front-thigh stretch",
            "Keep chest proud and breathe steadily"
        ),
        commonMistakes = listOf("Arching lower back strongly", "Pulling knee far out to the side"),
        easierVariationId = null,
        harderVariationId = "forward_lunge",
        animation = PosePresets.buildSpec(
            poses = listOf(
                KeyframePose(1700, "Hold Stretch", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = -22f, leftElbowDeg = 28f, rightShoulderDeg = 20f, leftHipDeg = -8f, leftKneeDeg = -132f)),
                KeyframePose(1700, "Deepen", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = -26f, leftElbowDeg = 32f, rightShoulderDeg = 24f, leftHipDeg = -12f, leftKneeDeg = -138f))
            )
        )
    ),
    AnimatedExercise(
        id = "chest_doorway_stretch",
        name = "Standing Chest Opener Stretch",
        category = ExerciseCategory.STRETCHING,
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 30, restSeconds = 20, caloriesPerMinute = 2.2f,
        formCues = listOf(
            "Open both arms wide with elbows softly bent",
            "Draw shoulder blades smoothly together behind you",
            "Lift sternum gently and take deep belly breaths",
            "Keep ribs stacked—avoid flaring lower back"
        ),
        commonMistakes = listOf("Shrugging shoulders up toward ears", "Over-arching the neck"),
        easierVariationId = null,
        harderVariationId = "cobra_stretch",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            poses = listOf(
                KeyframePose(1600, "Open Chest", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 82f, leftElbowDeg = 42f, rightShoulderDeg = 82f, rightElbowDeg = 42f, frontArmSpreadDeg = 68f)),
                KeyframePose(1600, "Deepen", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 92f, leftElbowDeg = 36f, rightShoulderDeg = 92f, rightElbowDeg = 36f, frontArmSpreadDeg = 86f))
            )
        )
    ),
    AnimatedExercise(
        id = "shoulder_cross_stretch",
        name = "Cross-Body Shoulder Stretch",
        category = ExerciseCategory.STRETCHING,
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 30, restSeconds = 20, caloriesPerMinute = 2.1f,
        formCues = listOf(
            "Sweep one straight arm smoothly across your chest",
            "Support gently above or below the elbow joint",
            "Drop the stretched shoulder away from your ear",
            "Hold steadily and breathe into the upper back"
        ),
        commonMistakes = listOf("Pressing directly onto the elbow joint", "Twisting entire torso sideways"),
        easierVariationId = null,
        harderVariationId = "childs_pose",
        animation = PosePresets.buildSpec(
            defaultView = CameraViewAngle.FRONT,
            poses = listOf(
                KeyframePose(1600, "Hold Left", "Inhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 76f, leftElbowDeg = 14f, rightShoulderDeg = 52f, rightElbowDeg = 84f, frontArmSpreadDeg = -28f)),
                KeyframePose(1600, "Hold Right", "Exhale", PosePresets.standingNeutral.copy(leftShoulderDeg = 52f, leftElbowDeg = 84f, rightShoulderDeg = 76f, rightElbowDeg = 14f, frontArmSpreadDeg = 28f))
            )
        )
    ),

    // ---------------- YOGA / MOBILITY (4) ----------------
    AnimatedExercise(
        id = "cobra_stretch",
        name = "Cobra Spine Extension",
        category = ExerciseCategory.YOGA_MOBILITY,
        primaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 30, restSeconds = 20, caloriesPerMinute = 2.8f,
        formCues = listOf(
            "Plant palms beneath shoulders with elbows tucked in",
            "Press chest gently upward while keeping hips grounded",
            "Roll shoulders back and down away from ears",
            "Take slow, expansive breaths into your ribcage"
        ),
        commonMistakes = listOf("Locking elbows aggressively if lower back feels tight", "Hunching shoulders up"),
        easierVariationId = "childs_pose",
        harderVariationId = "downward_dog",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(1500, "Lift Chest", "Inhale", JointAngles(0.46f, 0.80f, 86f, -4f, 64f, 88f, 60f, 86f, -88f, 0f, -88f, 0f)),
                KeyframePose(1200, "Open Heart", "Hold", JointAngles(0.46f, 0.78f, 38f, -14f, 32f, 18f, 28f, 16f, -88f, 0f, -88f, 0f)),
                KeyframePose(1500, "Lower", "Exhale", JointAngles(0.46f, 0.78f, 38f, -14f, 32f, 18f, 28f, 16f, -88f, 0f, -88f, 0f))
            )
        )
    ),
    AnimatedExercise(
        id = "childs_pose",
        name = "Child's Pose Recovery",
        category = ExerciseCategory.YOGA_MOBILITY,
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 40, restSeconds = 15, caloriesPerMinute = 2.0f,
        formCues = listOf(
            "Sink hips comfortably back onto your heels",
            "Walk fingertips far forward to lengthen your spine",
            "Rest forehead lightly toward the mat",
            "Breathe deeply into your back ribs"
        ),
        commonMistakes = listOf("Tensing the neck and shoulders", "Holding your breath"),
        easierVariationId = null,
        harderVariationId = "cat_cow",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(2000, "Lengthen", "Inhale", JointAngles(0.36f, 0.74f, 82f, 8f, 152f, 6f, 148f, 6f, 44f, -138f, 42f, -136f)),
                KeyframePose(2000, "Soften", "Exhale", JointAngles(0.35f, 0.75f, 86f, 10f, 156f, 8f, 152f, 8f, 46f, -140f, 44f, -138f))
            )
        )
    ),
    AnimatedExercise(
        id = "cat_cow",
        name = "Cat-Cow Spinal Mobility",
        category = ExerciseCategory.YOGA_MOBILITY,
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.REPS,
        defaultSets = 2, defaultRepsOrSeconds = 10, restSeconds = 20, caloriesPerMinute = 3.0f,
        formCues = listOf(
            "Align hands under shoulders and knees under hips",
            "Inhale: drop belly gently and lift chest & tailbone (Cow)",
            "Exhale: push mat away and round spine high (Cat)",
            "Flow smoothly in sync with every breath"
        ),
        commonMistakes = listOf("Rushing faster than your breath", "Bending elbows instead of mobilizing spine"),
        easierVariationId = "childs_pose",
        harderVariationId = "downward_dog",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(1500, "Cow Arch", "Inhale", JointAngles(0.42f, 0.64f, 96f, -22f, 86f, 4f, 82f, 4f, -6f, -86f, -8f, -86f)),
                KeyframePose(400, "Hold", "Open", JointAngles(0.42f, 0.64f, 96f, -22f, 86f, 4f, 82f, 4f, -6f, -86f, -8f, -86f)),
                KeyframePose(1500, "Cat Round", "Exhale", JointAngles(0.42f, 0.61f, 74f, 24f, 94f, 4f, 90f, 4f, 12f, -94f, 10f, -94f)),
                KeyframePose(400, "Hold", "Stretch", JointAngles(0.42f, 0.61f, 74f, 24f, 94f, 4f, 90f, 4f, 12f, -94f, 10f, -94f))
            )
        )
    ),
    AnimatedExercise(
        id = "downward_dog",
        name = "Downward-Facing Dog",
        category = ExerciseCategory.YOGA_MOBILITY,
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.CALVES, MuscleGroup.BACK),
        equipment = EquipmentType.NONE,
        difficulty = DifficultyLevel.BEGINNER,
        type = ExerciseTrackingType.TIMED,
        defaultSets = 2, defaultRepsOrSeconds = 35, restSeconds = 20, caloriesPerMinute = 3.6f,
        formCues = listOf(
            "Press palms firmly down and lift sit bones high",
            "Create a long straight line from wrists through tailbone",
            "Press heels gently toward the floor (soft knees are fine)",
            "Relax neck between upper arms and breathe slowly"
        ),
        commonMistakes = listOf("Rounding upper back to force heels down", "Shifting too much weight onto wrists"),
        easierVariationId = "cat_cow",
        harderVariationId = "pike_push_up",
        animation = PosePresets.buildSpec(
            prop = EquipmentPropType.MAT,
            poses = listOf(
                KeyframePose(1800, "Lengthen", "Inhale", JointAngles(0.46f, 0.44f, 134f, 0f, 168f, 4f, 164f, 4f, -38f, -4f, -42f, -4f)),
                KeyframePose(1800, "Press Heels", "Exhale", JointAngles(0.45f, 0.43f, 136f, 2f, 170f, 4f, 166f, 4f, -40f, -2f, -44f, -2f))
            )
        )
    )
)
