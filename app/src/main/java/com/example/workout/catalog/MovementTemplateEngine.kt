package com.example.workout.catalog

import com.example.workout.animation.*

/**
 * Reusable parametric biomechanical movement template engine.
 * Converts any of the 15 movement templates + parameters (stanceWidth, grip, rangeScale, tempo,
 * equipmentProp, view, optional image/lottie/video URL) into a full 60fps AnimatedExercise
 * that runs directly in ExerciseAnimationView and WorkoutAnimationPlayerDialog.
 */
object MovementTemplateEngine {

    fun toAnimatedExercise(ex: CatalogExercise): AnimatedExercise {
        val poses = buildTemplatePoses(ex.animation)
        val totalLoopMs = poses.sumOf { it.durationMs }.coerceAtLeast(1000)

        val resolvedEngine = when {
            ex.animation.videoUrl.isNotBlank() -> AnimationEngineType.VIDEO
            ex.animation.lottieUrl.isNotBlank() -> AnimationEngineType.LOTTIE
            else -> AnimationEngineType.SKELETON
        }
        val resolvedSource = when (resolvedEngine) {
            AnimationEngineType.VIDEO -> ex.animation.videoUrl
            AnimationEngineType.LOTTIE -> ex.animation.lottieUrl
            AnimationEngineType.SKELETON -> ex.animation.imageUrl
        }

        return AnimatedExercise(
            id = ex.id,
            name = ex.name,
            category = mapCategory(ex.category),
            primaryMuscles = ex.primaryMuscles.map(::mapMuscle).distinct().ifEmpty { listOf(MuscleGroup.FULL_BODY) },
            secondaryMuscles = ex.secondaryMuscles.map(::mapMuscle).distinct(),
            equipment = mapEquipment(ex.equipment),
            difficulty = mapDifficulty(ex.difficulty),
            type = if (ex.type == "timed") ExerciseTrackingType.TIMED else ExerciseTrackingType.REPS,
            defaultSets = ex.defaultSets,
            defaultRepsOrSeconds = ex.defaultRepsOrSeconds,
            restSeconds = ex.restSeconds,
            caloriesPerMinute = ex.caloriesPerMinute,
            formCues = ex.formCues,
            commonMistakes = ex.commonMistakes,
            easierVariationId = ex.easierVariationId,
            harderVariationId = ex.harderVariationId,
            animation = ExerciseAnimationSpec(
                engine = resolvedEngine,
                source = resolvedSource,
                loopDurationMs = totalLoopMs,
                defaultView = if (ex.animation.defaultView == "front") CameraViewAngle.FRONT else CameraViewAngle.SIDE,
                equipmentProp = mapProp(ex.animation.equipmentProp),
                poses = poses
            )
        )
    }

    /**
     * Fast lightweight conversion from index entry (for list thumbnails without loading full JSON).
     */
    fun previewFromIndex(entry: CatalogIndexEntry): AnimatedExercise {
        val cfg = CatalogAnimationConfig(
            template = entry.template,
            equipmentProp = entry.equipmentProp,
            defaultView = if (entry.template in setOf("raise", "jump") && entry.tags.any { it.contains("front") }) "front" else "side",
            imageUrl = entry.customImageUri
        )
        val poses = buildTemplatePoses(cfg)
        return AnimatedExercise(
            id = entry.id,
            name = entry.name,
            category = mapCategory(entry.category),
            primaryMuscles = entry.primaryMuscles.map(::mapMuscle).distinct().ifEmpty { listOf(MuscleGroup.FULL_BODY) },
            secondaryMuscles = emptyList(),
            equipment = mapEquipment(entry.equipment),
            difficulty = mapDifficulty(entry.difficulty),
            type = if (entry.type == "timed") ExerciseTrackingType.TIMED else ExerciseTrackingType.REPS,
            defaultSets = 3,
            defaultRepsOrSeconds = if (entry.type == "timed") 40 else 12,
            restSeconds = 60,
            caloriesPerMinute = entry.caloriesPerMinute,
            formCues = emptyList(),
            commonMistakes = emptyList(),
            animation = ExerciseAnimationSpec(
                engine = AnimationEngineType.SKELETON,
                source = entry.customImageUri,
                loopDurationMs = poses.sumOf { it.durationMs }.coerceAtLeast(1000),
                defaultView = CameraViewAngle.SIDE,
                equipmentProp = mapProp(entry.equipmentProp),
                poses = poses
            )
        )
    }

    fun buildTemplatePoses(cfg: CatalogAnimationConfig): List<KeyframePose> {
        val (eccMs, holdMs, conMs) = parseTempo(cfg.tempo)
        val range = cfg.rangeScale.coerceIn(0.65f, 1.3f)
        val stanceSpread = when (cfg.stanceWidth.lowercase()) {
            "wide" -> 26f
            "narrow" -> 4f
            else -> 12f
        }
        val armSpread = when (cfg.grip.lowercase()) {
            "wide" -> 34f
            "narrow" -> 6f
            else -> 16f
        }

        fun mod(base: JointAngles, active: Boolean = false): JointAngles {
            val scale = if (active) range else 1f
            return base.copy(
                frontLegSpreadDeg = if (base.frontLegSpreadDeg > 16f) base.frontLegSpreadDeg else stanceSpread,
                frontArmSpreadDeg = if (base.frontArmSpreadDeg > 28f) base.frontArmSpreadDeg else armSpread,
                leftKneeDeg = base.leftKneeDeg * scale,
                rightKneeDeg = base.rightKneeDeg * scale
            )
        }

        val overheadTop = PosePresets.standingNeutral.copy(
            leftShoulderDeg = 168f, leftElbowDeg = 8f,
            rightShoulderDeg = 164f, rightElbowDeg = 8f,
            frontArmSpreadDeg = armSpread + 4f
        )
        val crunchPeakPose = PosePresets.supineBentKnee.copy(
            torsoTiltDeg = -52f, headTiltDeg = 22f,
            leftShoulderDeg = 40f, leftElbowDeg = 35f,
            rightShoulderDeg = 36f, rightElbowDeg = 35f
        )
        val jumpAirPose = PosePresets.standingNeutral.copy(
            hipY = 0.45f,
            leftShoulderDeg = 152f, leftElbowDeg = 12f,
            rightShoulderDeg = 148f, rightElbowDeg = 12f,
            frontArmSpreadDeg = 125f, frontLegSpreadDeg = 32f
        )

        return when (cfg.template.lowercase()) {
            "squat" -> listOf(
                KeyframePose(eccMs, "Lower", "Inhale down", mod(PosePresets.standingNeutral)),
                KeyframePose(holdMs, "Depth", "Brace core", mod(PosePresets.squatDeep, active = true)),
                KeyframePose(conMs, "Drive Up", "Exhale up", mod(PosePresets.standingNeutral))
            )
            "hinge" -> listOf(
                KeyframePose(eccMs, "Hinge Back", "Inhale hinge", mod(PosePresets.standingNeutral)),
                KeyframePose(holdMs, "Stretch", "Flat back", mod(PosePresets.hingeBottom, active = true)),
                KeyframePose(conMs, "Lockout", "Exhale squeeze", mod(PosePresets.standingNeutral))
            )
            "lunge" -> listOf(
                KeyframePose(eccMs, "Step & Lower", "Inhale down", mod(PosePresets.standingNeutral)),
                KeyframePose(holdMs, "Split Depth", "Torso tall", mod(PosePresets.lungeDown, active = true)),
                KeyframePose(conMs, "Push Back", "Exhale up", mod(PosePresets.standingNeutral))
            )
            "push" -> listOf(
                KeyframePose(eccMs, "Lower Chest", "Inhale down", mod(PosePresets.plankHigh)),
                KeyframePose(holdMs, "Bottom", "Elbows 45°", mod(PosePresets.pushUpBottom, active = true)),
                KeyframePose(conMs, "Push Up", "Exhale press", mod(PosePresets.plankHigh))
            )
            "pull" -> listOf(
                KeyframePose(conMs, "Pull Back", "Exhale pull", mod(PosePresets.hingeBottom.copy(
                    torsoTiltDeg = 42f, leftShoulderDeg = 28f, leftElbowDeg = 22f,
                    rightShoulderDeg = 24f, rightElbowDeg = 20f
                ))),
                KeyframePose(holdMs, "Squeeze", "Retract blades", mod(PosePresets.hingeBottom.copy(
                    torsoTiltDeg = 42f, leftShoulderDeg = -34f, leftElbowDeg = 96f,
                    rightShoulderDeg = -30f, rightElbowDeg = 92f
                ), active = true)),
                KeyframePose(eccMs, "Control Extend", "Inhale slow", mod(PosePresets.hingeBottom.copy(
                    torsoTiltDeg = 42f, leftShoulderDeg = 28f, leftElbowDeg = 22f,
                    rightShoulderDeg = 24f, rightElbowDeg = 20f
                )))
            )
            "press" -> listOf(
                KeyframePose(conMs, "Press Up", "Exhale press", mod(PosePresets.standingNeutral.copy(
                    leftShoulderDeg = 55f, leftElbowDeg = 105f, rightShoulderDeg = 50f, rightElbowDeg = 100f,
                    frontArmSpreadDeg = armSpread + 12f
                ))),
                KeyframePose(holdMs, "Lockout", "Ribs tucked", mod(overheadTop, active = true)),
                KeyframePose(eccMs, "Lower", "Inhale down", mod(PosePresets.standingNeutral.copy(
                    leftShoulderDeg = 55f, leftElbowDeg = 105f, rightShoulderDeg = 50f, rightElbowDeg = 100f
                )))
            )
            "curl" -> listOf(
                KeyframePose(conMs, "Curl Up", "Exhale curl", mod(PosePresets.standingNeutral.copy(
                    leftShoulderDeg = 6f, leftElbowDeg = 10f, rightShoulderDeg = 4f, rightElbowDeg = 10f
                ))),
                KeyframePose(holdMs, "Peak Squeeze", "Elbows pinned", mod(PosePresets.standingNeutral.copy(
                    leftShoulderDeg = 14f, leftElbowDeg = 132f, rightShoulderDeg = 12f, rightElbowDeg = 128f
                ), active = true)),
                KeyframePose(eccMs, "Lower Slow", "Inhale down", mod(PosePresets.standingNeutral.copy(
                    leftShoulderDeg = 6f, leftElbowDeg = 10f, rightShoulderDeg = 4f, rightElbowDeg = 10f
                )))
            )
            "extension" -> listOf(
                KeyframePose(eccMs, "Flex & Load", "Inhale control", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 18f, leftShoulderDeg = -10f, leftElbowDeg = 110f,
                    rightShoulderDeg = -10f, rightElbowDeg = 110f
                ))),
                KeyframePose(holdMs, "Full Extend", "Exhale lock", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 18f, leftShoulderDeg = -32f, leftElbowDeg = 12f,
                    rightShoulderDeg = -32f, rightElbowDeg = 12f
                ), active = true)),
                KeyframePose(conMs, "Return", "Keep steady", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 18f, leftShoulderDeg = -10f, leftElbowDeg = 110f,
                    rightShoulderDeg = -10f, rightElbowDeg = 110f
                )))
            )
            "raise" -> listOf(
                KeyframePose(conMs, "Lift Smooth", "Exhale lift", mod(PosePresets.standingNeutral.copy(
                    frontArmSpreadDeg = 10f, leftShoulderDeg = 6f, rightShoulderDeg = -6f
                ))),
                KeyframePose(holdMs, "Pause Top", "Shoulders low", mod(PosePresets.standingNeutral.copy(
                    frontArmSpreadDeg = 86f, leftShoulderDeg = 82f, leftElbowDeg = 18f,
                    rightShoulderDeg = 78f, rightElbowDeg = 18f
                ), active = true)),
                KeyframePose(eccMs, "Lower", "Inhale slow", mod(PosePresets.standingNeutral.copy(
                    frontArmSpreadDeg = 10f, leftShoulderDeg = 6f, rightShoulderDeg = -6f
                )))
            )
            "crunch" -> listOf(
                KeyframePose(conMs, "Curl Up", "Exhale crunch", mod(PosePresets.supineBentKnee)),
                KeyframePose(holdMs, "Contract Abs", "Squeeze core", mod(crunchPeakPose, active = true)),
                KeyframePose(eccMs, "Lower Control", "Inhale down", mod(PosePresets.supineBentKnee))
            )
            "rotation" -> listOf(
                KeyframePose(conMs, "Rotate Right", "Exhale twist", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 14f, leftShoulderDeg = 62f, leftElbowDeg = 60f,
                    rightShoulderDeg = -25f, rightElbowDeg = 55f, frontArmSpreadDeg = 28f
                ))),
                KeyframePose(holdMs, "Center Brace", "Core tight", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 10f, leftShoulderDeg = 32f, leftElbowDeg = 70f,
                    rightShoulderDeg = 32f, rightElbowDeg = 70f
                ))),
                KeyframePose(conMs, "Rotate Left", "Exhale twist", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 14f, leftShoulderDeg = -25f, leftElbowDeg = 55f,
                    rightShoulderDeg = 62f, rightElbowDeg = 60f, frontArmSpreadDeg = 28f
                )))
            )
            "plank-hold" -> listOf(
                KeyframePose(1400, "Hold Steady", "Breathe deep", mod(PosePresets.plankHigh)),
                KeyframePose(1400, "Brace Core", "Glutes tight", mod(PosePresets.plankHigh.copy(
                    hipY = PosePresets.plankHigh.hipY - 0.015f,
                    torsoTiltDeg = PosePresets.plankHigh.torsoTiltDeg - 2f
                )))
            )
            "jump" -> listOf(
                KeyframePose(450, "Load Hips", "Inhale load", mod(PosePresets.squatDeep.copy(hipY = 0.62f))),
                KeyframePose(350, "Explode Up", "Exhale jump", mod(jumpAirPose)),
                KeyframePose(450, "Soft Land", "Absorb knees", mod(PosePresets.squatDeep.copy(hipY = 0.58f)))
            )
            "run" -> listOf(
                KeyframePose(320, "Drive Left", "Rhythm breath", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 10f, hipY = 0.48f, leftHipDeg = 68f, leftKneeDeg = -85f,
                    rightHipDeg = -26f, rightKneeDeg = -24f, leftShoulderDeg = -32f, leftElbowDeg = 86f,
                    rightShoulderDeg = 52f, rightElbowDeg = 88f
                ))),
                KeyframePose(320, "Drive Right", "Light feet", mod(PosePresets.standingNeutral.copy(
                    torsoTiltDeg = 10f, hipY = 0.48f, rightHipDeg = 68f, rightKneeDeg = -85f,
                    leftHipDeg = -26f, leftKneeDeg = -24f, rightShoulderDeg = -32f, rightElbowDeg = 86f,
                    leftShoulderDeg = 52f, leftElbowDeg = 88f
                )))
            )
            "stretch" -> listOf(
                KeyframePose(1800, "Ease In", "Slow inhale", mod(PosePresets.hingeBottom.copy(
                    hipY = 0.54f, torsoTiltDeg = 55f, leftShoulderDeg = 45f, rightShoulderDeg = 45f
                ))),
                KeyframePose(1800, "Deepen", "Long exhale", mod(PosePresets.hingeBottom.copy(
                    hipY = 0.58f, torsoTiltDeg = 82f, leftShoulderDeg = 68f, rightShoulderDeg = 68f
                )))
            )
            else -> listOf(
                KeyframePose(1000, "Move", "Inhale", mod(PosePresets.standingNeutral)),
                KeyframePose(1000, "Return", "Exhale", mod(PosePresets.squatDeep))
            )
        }
    }

    private fun parseTempo(tempo: String): Triple<Int, Int, Int> {
        val parts = tempo.split("-").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size >= 3) {
            val ecc = (parts[0].coerceIn(1, 5) * 550)
            val hold = (parts[1].coerceIn(0, 4) * 350).coerceAtLeast(250)
            val con = (parts[2].coerceIn(1, 5) * 550)
            return Triple(ecc, hold, con)
        }
        return Triple(1100, 350, 1000)
    }

    fun mapCategory(slug: String): ExerciseCategory = when (slug.lowercase()) {
        "chest" -> ExerciseCategory.CHEST
        "back" -> ExerciseCategory.BACK
        "shoulders" -> ExerciseCategory.SHOULDERS
        "biceps", "triceps", "forearms" -> ExerciseCategory.ARMS
        "abs-core", "pilates" -> ExerciseCategory.CORE_ABS
        "quads", "hamstrings", "calves" -> ExerciseCategory.LEGS
        "glutes" -> ExerciseCategory.GLUTES
        "cardio", "hiit", "plyometrics", "sports-conditioning" -> ExerciseCategory.CARDIO_HIIT
        "stretching", "cooldowns" -> ExerciseCategory.STRETCHING
        "yoga", "mobility", "rehab-prehab", "warmups" -> ExerciseCategory.YOGA_MOBILITY
        else -> ExerciseCategory.FULL_BODY
    }

    fun mapMuscle(raw: String): MuscleGroup = when (raw.lowercase()) {
        "chest" -> MuscleGroup.CHEST
        "back" -> MuscleGroup.BACK
        "shoulders" -> MuscleGroup.SHOULDERS
        "biceps" -> MuscleGroup.BICEPS
        "triceps" -> MuscleGroup.TRICEPS
        "core", "abs" -> MuscleGroup.CORE
        "quads" -> MuscleGroup.QUADS
        "hamstrings" -> MuscleGroup.HAMSTRINGS
        "glutes" -> MuscleGroup.GLUTES
        "calves" -> MuscleGroup.CALVES
        else -> MuscleGroup.FULL_BODY
    }

    fun mapEquipment(list: List<String>): EquipmentType = when {
        list.any { it in setOf("barbell", "cable", "machine") } -> EquipmentType.GYM
        list.any { it in setOf("dumbbell", "kettlebell", "medicine ball") } -> EquipmentType.DUMBBELL
        list.any { it in setOf("band", "trx") } -> EquipmentType.BAND
        else -> EquipmentType.NONE
    }

    fun mapDifficulty(raw: String): DifficultyLevel = when (raw.lowercase()) {
        "beginner" -> DifficultyLevel.BEGINNER
        "advanced" -> DifficultyLevel.ADVANCED
        else -> DifficultyLevel.INTERMEDIATE
    }

    fun mapProp(raw: String): EquipmentPropType = when (raw.lowercase()) {
        "dumbbell" -> EquipmentPropType.DUMBBELL
        "barbell" -> EquipmentPropType.BARBELL
        "mat" -> EquipmentPropType.MAT
        "band" -> EquipmentPropType.BAND
        "bench" -> EquipmentPropType.BENCH
        "pull_up_bar", "pull-up bar" -> EquipmentPropType.PULL_UP_BAR
        "jump_rope" -> EquipmentPropType.JUMP_ROPE
        else -> EquipmentPropType.NONE
    }
}
