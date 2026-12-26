package com.example.workout.animation

import org.json.JSONArray
import org.json.JSONObject

enum class ExerciseCategory(val displayName: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    CORE_ABS("Core / Abs"),
    LEGS("Legs"),
    GLUTES("Glutes"),
    FULL_BODY("Full Body"),
    CARDIO_HIIT("Cardio / HIIT"),
    STRETCHING("Stretching"),
    YOGA_MOBILITY("Yoga / Mobility")
}

enum class EquipmentType(val displayName: String) {
    NONE("No Equipment"),
    DUMBBELL("Dumbbell"),
    BAND("Resistance Band"),
    GYM("Gym Machine / Bar")
}

enum class DifficultyLevel(val displayName: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

enum class ExerciseTrackingType {
    REPS,
    TIMED
}

enum class AnimationEngineType {
    SKELETON,
    LOTTIE,
    VIDEO
}

enum class CameraViewAngle(val label: String) {
    SIDE("Side"),
    FRONT("Front")
}

enum class EquipmentPropType(val displayName: String) {
    NONE("None"),
    DUMBBELL("Dumbbells"),
    BARBELL("Barbell"),
    MAT("Exercise Mat"),
    BAND("Resistance Band"),
    BENCH("Weight Bench"),
    PULL_UP_BAR("Pull-Up Bar"),
    JUMP_ROPE("Jump Rope")
}

enum class MuscleGroup(val displayName: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    CORE("Core & Abs"),
    QUADS("Quadriceps"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    CALVES("Calves"),
    FULL_BODY("Full Body")
}

/**
 * 16-joint kinematic pose definition.
 *
 * Angle convention (degrees, in standard 2D screen coordinates where +Y is downward):
 * - 0 deg = straight down (anatomical neutral for hanging limbs)
 * - Positive angles rotate counter-clockwise / forward (toward +X in side view)
 * - Negative angles rotate clockwise / backward (toward -X in side view)
 * - torsoTiltDeg: 0 = upright vertical (+upward from hip), +90 = horizontal plank facing right,
 *   -90 = supine lying on back facing up.
 * - hipX / hipY: normalized stage coordinates (0f..1f), where floor line sits at y = 0.84f.
 */
data class JointAngles(
    val hipX: Float = 0.50f,
    val hipY: Float = 0.52f,
    val torsoTiltDeg: Float = 0f,
    val headTiltDeg: Float = 0f,
    val leftShoulderDeg: Float = 10f,
    val leftElbowDeg: Float = 15f,
    val rightShoulderDeg: Float = -8f,
    val rightElbowDeg: Float = 12f,
    val leftHipDeg: Float = 4f,
    val leftKneeDeg: Float = -4f,
    val rightHipDeg: Float = -4f,
    val rightKneeDeg: Float = -4f,
    val frontArmSpreadDeg: Float = 12f,
    val frontLegSpreadDeg: Float = 8f
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("hipX", hipX.toDouble())
        put("hipY", hipY.toDouble())
        put("torsoTiltDeg", torsoTiltDeg.toDouble())
        put("headTiltDeg", headTiltDeg.toDouble())
        put("leftShoulderDeg", leftShoulderDeg.toDouble())
        put("leftElbowDeg", leftElbowDeg.toDouble())
        put("rightShoulderDeg", rightShoulderDeg.toDouble())
        put("rightElbowDeg", rightElbowDeg.toDouble())
        put("leftHipDeg", leftHipDeg.toDouble())
        put("leftKneeDeg", leftKneeDeg.toDouble())
        put("rightHipDeg", rightHipDeg.toDouble())
        put("rightKneeDeg", rightKneeDeg.toDouble())
        put("frontArmSpreadDeg", frontArmSpreadDeg.toDouble())
        put("frontLegSpreadDeg", frontLegSpreadDeg.toDouble())
    }
}

data class KeyframePose(
    val durationMs: Int,
    val phaseLabel: String,
    val breathingCue: String = "Breathe",
    val angles: JointAngles
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("durationMs", durationMs)
        put("phaseLabel", phaseLabel)
        put("breathingCue", breathingCue)
        put("angles", angles.toJsonObject())
    }
}

data class ExerciseAnimationSpec(
    val engine: AnimationEngineType = AnimationEngineType.SKELETON,
    val source: String = "",
    val loopDurationMs: Int,
    val defaultView: CameraViewAngle = CameraViewAngle.SIDE,
    val equipmentProp: EquipmentPropType = EquipmentPropType.NONE,
    val poses: List<KeyframePose>
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("engine", engine.name.lowercase())
        put("source", source)
        put("loopDurationMs", loopDurationMs)
        put("defaultView", defaultView.name.lowercase())
        put("equipmentProp", equipmentProp.name.lowercase())
        put("poses", JSONArray().apply {
            poses.forEach { put(it.toJsonObject()) }
        })
    }
}

data class AnimatedExercise(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val equipment: EquipmentType,
    val difficulty: DifficultyLevel,
    val type: ExerciseTrackingType,
    val defaultSets: Int,
    val defaultRepsOrSeconds: Int,
    val restSeconds: Int,
    val caloriesPerMinute: Float,
    val formCues: List<String>,
    val commonMistakes: List<String>,
    val easierVariationId: String? = null,
    val harderVariationId: String? = null,
    val animation: ExerciseAnimationSpec
) {
    fun toPrettyJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("category", category.name.lowercase())
        put("primaryMuscles", JSONArray().apply { primaryMuscles.forEach { put(it.name.lowercase()) } })
        put("secondaryMuscles", JSONArray().apply { secondaryMuscles.forEach { put(it.name.lowercase()) } })
        put("equipment", equipment.name.lowercase())
        put("difficulty", difficulty.name.lowercase())
        put("type", type.name.lowercase())
        put("defaultSets", defaultSets)
        put("defaultRepsOrSeconds", defaultRepsOrSeconds)
        put("restSeconds", restSeconds)
        put("caloriesPerMinute", caloriesPerMinute.toDouble())
        put("formCues", JSONArray().apply { formCues.forEach { put(it) } })
        put("commonMistakes", JSONArray().apply { commonMistakes.forEach { put(it) } })
        if (easierVariationId != null) put("easierVariationId", easierVariationId)
        if (harderVariationId != null) put("harderVariationId", harderVariationId)
        put("animation", animation.toJsonObject())
    }.toString(2)
}

/**
 * Smooth cubic easeInOut for natural biomechanical movement acceleration & deceleration.
 */
fun easeInOutCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) {
        4f * x * x * x
    } else {
        1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f
    }
}

fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun interpolateJointAngles(from: JointAngles, to: JointAngles, rawT: Float): JointAngles {
    val t = easeInOutCubic(rawT)
    return JointAngles(
        hipX = lerpFloat(from.hipX, to.hipX, t),
        hipY = lerpFloat(from.hipY, to.hipY, t),
        torsoTiltDeg = lerpFloat(from.torsoTiltDeg, to.torsoTiltDeg, t),
        headTiltDeg = lerpFloat(from.headTiltDeg, to.headTiltDeg, t),
        leftShoulderDeg = lerpFloat(from.leftShoulderDeg, to.leftShoulderDeg, t),
        leftElbowDeg = lerpFloat(from.leftElbowDeg, to.leftElbowDeg, t),
        rightShoulderDeg = lerpFloat(from.rightShoulderDeg, to.rightShoulderDeg, t),
        rightElbowDeg = lerpFloat(from.rightElbowDeg, to.rightElbowDeg, t),
        leftHipDeg = lerpFloat(from.leftHipDeg, to.leftHipDeg, t),
        leftKneeDeg = lerpFloat(from.leftKneeDeg, to.leftKneeDeg, t),
        rightHipDeg = lerpFloat(from.rightHipDeg, to.rightHipDeg, t),
        rightKneeDeg = lerpFloat(from.rightKneeDeg, to.rightKneeDeg, t),
        frontArmSpreadDeg = lerpFloat(from.frontArmSpreadDeg, to.frontArmSpreadDeg, t),
        frontLegSpreadDeg = lerpFloat(from.frontLegSpreadDeg, to.frontLegSpreadDeg, t)
    )
}
