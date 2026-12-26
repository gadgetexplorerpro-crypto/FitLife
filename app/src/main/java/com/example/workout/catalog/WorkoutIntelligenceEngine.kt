package com.example.workout.catalog

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SleepEntryEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Phase 3: Smart Training & Workout Intelligence Engine.
 * - Per-muscle Recovery & Readiness estimation from workout sessions, exercise logs, and sleep
 * - Progressive Overload target calculator & Epley 1RM estimator
 * - Visual Barbell Plate Loader calculator
 */

data class MuscleRecoveryStatus(
    val muscleName: String,
    val categoryId: String,
    val recoveryPercent: Int, // 0..100
    val hoursSinceLastTrained: Int? // null if fresh / never recently trained
)

data class TrainingReadinessReport(
    val overallReadinessPct: Int,
    val sleepAdjustmentNote: String,
    val muscles: List<MuscleRecoveryStatus>,
    val freshestMuscles: List<MuscleRecoveryStatus>,
    val recoveringMuscles: List<MuscleRecoveryStatus>
)

data class ProgressiveOverloadAdvice(
    val hasHistory: Boolean,
    val lastWeightKg: Float,
    val lastReps: Int,
    val estimated1RmKg: Float,
    val suggestedWeightKg: Float,
    val suggestedReps: Int,
    val headline: String,
    val subline: String
)

data class PlateLoadResult(
    val totalWeightKg: Float,
    val barWeightKg: Float,
    val perSidePlatesKg: List<Float>,
    val achievableWeightKg: Float
)

object WorkoutIntelligenceEngine {

    private val trackedMuscles = listOf(
        "Chest" to "chest",
        "Back" to "back",
        "Shoulders" to "shoulders",
        "Arms" to "biceps",
        "Core & Abs" to "abs-core",
        "Quads" to "quads",
        "Glutes" to "glutes",
        "Hamstrings" to "hamstrings"
    )

    fun computeMuscleRecovery(
        sessions: List<WorkoutSessionEntity>,
        exerciseHistory: List<ExerciseHistoryRecord>,
        sleepEntries: List<SleepEntryEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): TrainingReadinessReport {
        val lastTrainedByMuscle = mutableMapOf<String, Long>()

        fun markTrained(muscleName: String, timestamp: Long) {
            val prev = lastTrainedByMuscle[muscleName]
            if (prev == null || timestamp > prev) {
                lastTrainedByMuscle[muscleName] = timestamp
            }
        }

        // Map recent exercise logs directly to muscles
        exerciseHistory.take(40).forEach { rec ->
            val lower = rec.exerciseName.lowercase()
            when {
                lower.contains("bench") || lower.contains("push") || lower.contains("chest") || lower.contains("fly") ->
                    { markTrained("Chest", rec.timestampMillis); markTrained("Shoulders", rec.timestampMillis); markTrained("Arms", rec.timestampMillis) }
                lower.contains("row") || lower.contains("pull") || lower.contains("lat") || lower.contains("deadlift") ->
                    { markTrained("Back", rec.timestampMillis); markTrained("Arms", rec.timestampMillis); markTrained("Hamstrings", rec.timestampMillis) }
                lower.contains("shoulder") || lower.contains("press") || lower.contains("raise") ->
                    { markTrained("Shoulders", rec.timestampMillis); markTrained("Arms", rec.timestampMillis) }
                lower.contains("curl") || lower.contains("tricep") || lower.contains("dip") ->
                    markTrained("Arms", rec.timestampMillis)
                lower.contains("plank") || lower.contains("crunch") || lower.contains("core") || lower.contains("twist") ->
                    markTrained("Core & Abs", rec.timestampMillis)
                lower.contains("squat") || lower.contains("lunge") || lower.contains("leg") ->
                    { markTrained("Quads", rec.timestampMillis); markTrained("Glutes", rec.timestampMillis) }
                lower.contains("hip") || lower.contains("glute") || lower.contains("bridge") ->
                    { markTrained("Glutes", rec.timestampMillis); markTrained("Hamstrings", rec.timestampMillis) }
                else -> markTrained("Core & Abs", rec.timestampMillis)
            }
        }

        // Map recent WorkoutSessionEntity entries
        sessions.take(14).forEach { s ->
            val text = "${s.title} ${s.category} ${s.notes}".lowercase()
            when {
                text.contains("upper") || text.contains("push") || text.contains("chest") -> {
                    markTrained("Chest", s.timestamp)
                    markTrained("Shoulders", s.timestamp)
                    markTrained("Arms", s.timestamp)
                }
                text.contains("pull") || text.contains("back") -> {
                    markTrained("Back", s.timestamp)
                    markTrained("Arms", s.timestamp)
                }
                text.contains("leg") || text.contains("lower") || text.contains("glute") || text.contains("squat") -> {
                    markTrained("Quads", s.timestamp)
                    markTrained("Glutes", s.timestamp)
                    markTrained("Hamstrings", s.timestamp)
                }
                text.contains("hiit") || text.contains("full") || text.contains("strength") -> {
                    markTrained("Chest", s.timestamp)
                    markTrained("Back", s.timestamp)
                    markTrained("Quads", s.timestamp)
                    markTrained("Core & Abs", s.timestamp)
                }
                text.contains("core") || text.contains("abs") -> markTrained("Core & Abs", s.timestamp)
            }
        }

        val latestSleep = sleepEntries.firstOrNull()
        val sleepHours = latestSleep?.durationHours ?: 7.5
        val sleepFactor = when {
            sleepHours >= 8.0 -> 1.06f
            sleepHours >= 7.0 -> 1.0f
            sleepHours >= 6.0 -> 0.92f
            else -> 0.84f
        }
        val sleepNote = when {
            latestSleep == null -> "Normal recovery curve"
            sleepHours >= 7.5 -> String.format(Locale.US, "Sleep boost (%.1fh logged)", sleepHours)
            sleepHours < 6.5 -> String.format(Locale.US, "Short sleep (%.1fh) • slower recovery", sleepHours)
            else -> String.format(Locale.US, "Balanced recovery (%.1fh sleep)", sleepHours)
        }

        val statuses = trackedMuscles.map { (name, catId) ->
            val lastTs = lastTrainedByMuscle[name]
            if (lastTs == null) {
                MuscleRecoveryStatus(name, catId, (100 * sleepFactor).roundToInt().coerceIn(78, 100), null)
            } else {
                val hoursAgo = ((nowMillis - lastTs).coerceAtLeast(0L) / (1000L * 60 * 60)).toInt()
                // Core recovers faster (~24-36h), large muscles ~48-60h
                val fullWindowHours = if (name == "Core & Abs" || name == "Arms") 36f else 54f
                val basePct = (28f + (hoursAgo / fullWindowHours) * 72f).coerceIn(28f, 100f)
                val adjusted = (basePct * sleepFactor).roundToInt().coerceIn(25, 100)
                MuscleRecoveryStatus(name, catId, adjusted, hoursAgo)
            }
        }

        val avgOverall = statuses.map { it.recoveryPercent }.average().roundToInt().coerceIn(30, 100)
        val freshest = statuses.sortedByDescending { it.recoveryPercent }.take(3)
        val recovering = statuses.filter { it.recoveryPercent < 85 }.sortedBy { it.recoveryPercent }.take(3)

        return TrainingReadinessReport(
            overallReadinessPct = avgOverall,
            sleepAdjustmentNote = sleepNote,
            muscles = statuses,
            freshestMuscles = freshest,
            recoveringMuscles = recovering
        )
    }

    fun computeEpley1Rm(weightKg: Float, reps: Int): Float {
        if (weightKg <= 0f || reps <= 0) return 0f
        if (reps == 1) return weightKg
        return weightKg * (1f + reps / 30f)
    }

    fun suggestProgressiveOverload(
        exerciseName: String,
        history: List<ExerciseHistoryRecord>,
        defaultWeightKg: Float = 20f,
        defaultReps: Int = 10
    ): ProgressiveOverloadAdvice {
        val matching = history.filter {
            it.exerciseName.equals(exerciseName, ignoreCase = true) ||
                it.exerciseName.contains(exerciseName.take(10), ignoreCase = true)
        }.sortedByDescending { it.timestampMillis }

        val last = matching.firstOrNull()
        if (last == null) {
            return ProgressiveOverloadAdvice(
                hasHistory = false,
                lastWeightKg = defaultWeightKg,
                lastReps = defaultReps,
                estimated1RmKg = computeEpley1Rm(defaultWeightKg, defaultReps),
                suggestedWeightKg = defaultWeightKg,
                suggestedReps = defaultReps,
                headline = "Starting Target: ${formatKg(defaultWeightKg)} kg × $defaultReps reps",
                subline = "Log sets to unlock automatic weight and rep targets."
            )
        }

        val best1Rm = matching.maxOfOrNull { computeEpley1Rm(it.weightKg, it.reps) } ?: 0f
        val isBodyweight = last.weightKg <= 0.5f
        val lowerName = exerciseName.lowercase()
        val isCompound = lowerName.contains("squat") || lowerName.contains("bench") ||
            lowerName.contains("deadlift") || lowerName.contains("press") || lowerName.contains("row")

        val nextWeight: Float
        val nextReps: Int
        val reason: String
        if (isBodyweight) {
            nextWeight = 0f
            nextReps = (last.reps + 2).coerceAtMost(35)
            reason = "+2 reps progressive target vs last session (${last.reps} reps)"
        } else if (last.reps >= 12) {
            val step = if (isCompound) 2.5f else 1.25f
            nextWeight = ((last.weightKg + step) * 4f).roundToInt() / 4f
            nextReps = 10
            reason = "You hit ${last.reps} reps last time — step up +${formatKg(step)} kg"
        } else {
            nextWeight = last.weightKg
            nextReps = last.reps + 1
            reason = "Aim for +1 rep at ${formatKg(last.weightKg)} kg to build strength endurance"
        }

        return ProgressiveOverloadAdvice(
            hasHistory = true,
            lastWeightKg = last.weightKg,
            lastReps = last.reps,
            estimated1RmKg = best1Rm,
            suggestedWeightKg = nextWeight,
            suggestedReps = nextReps,
            headline = if (isBodyweight) {
                "Target Today: $nextReps reps (Last: ${last.reps})"
            } else {
                "Target Today: ${formatKg(nextWeight)} kg × $nextReps • Best Est. ${formatKg(best1Rm)} kg"
            },
            subline = reason
        )
    }

    fun calculateBarbellPlates(
        targetWeightKg: Float,
        barWeightKg: Float = 20f
    ): PlateLoadResult {
        val standardPlates = listOf(25f, 20f, 15f, 10f, 5f, 2.5f, 1.25f)
        val clampedTarget = targetWeightKg.coerceAtLeast(barWeightKg)
        var remainingPerSide = ((clampedTarget - barWeightKg) / 2f).coerceAtLeast(0f)
        val sidePlates = mutableListOf<Float>()

        for (plate in standardPlates) {
            while (remainingPerSide + 0.01f >= plate && sidePlates.size < 8) {
                sidePlates.add(plate)
                remainingPerSide -= plate
            }
        }
        val achievable = barWeightKg + sidePlates.sum() * 2f
        return PlateLoadResult(
            totalWeightKg = clampedTarget,
            barWeightKg = barWeightKg,
            perSidePlatesKg = sidePlates,
            achievableWeightKg = achievable
        )
    }

    private fun formatKg(value: Float): String {
        return if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    }
}

@Composable
fun MuscleRecoveryReadinessCard(
    report: TrainingReadinessReport,
    onBuildFreshWorkout: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val animReadiness by animateIntAsState(
        targetValue = report.overallReadinessPct,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "readiness_anim"
    )

    FitLifeCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FitLifeTheme.colors.accentGlow,
                        border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.4f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$animReadiness%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = FitLifeTheme.colors.accentForText
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Muscle Recovery & Readiness",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${report.sleepAdjustmentNote} • Fresh: ${report.freshestMuscles.take(2).joinToString { it.muscleName }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle muscle recovery breakdown",
                    tint = FitLifeTheme.colors.accentForText
                )
            }

            // Compact top summary chips: Fresh vs Recovering
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                report.freshestMuscles.take(3).forEach { m ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FitLifeTheme.colors.surfaceRaised,
                        border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = m.muscleName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${m.recoveryPercent}% Ready",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (m.recoveryPercent >= 85) FitLifeTheme.colors.accentForText else FitLifeTheme.colors.warning
                            )
                        }
                    }
                }
            }

            if (expanded) {
                HorizontalDivider(color = FitLifeTheme.colors.border)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.muscles.forEach { m ->
                        val frac by animateFloatAsState(
                            targetValue = m.recoveryPercent / 100f,
                            animationSpec = tween(550, easing = FastOutSlowInEasing),
                            label = "muscle_bar_${m.muscleName}"
                        )
                        val barColor = when {
                            m.recoveryPercent >= 85 -> FitLifeTheme.colors.accent
                            m.recoveryPercent >= 60 -> FitLifeTheme.colors.warning
                            else -> FitLifeTheme.colors.error
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = m.muscleName,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(86.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(FitLifeTheme.colors.surfaceRaised)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                            Text(
                                text = "${m.recoveryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = barColor,
                                modifier = Modifier.width(38.dp)
                            )
                        }
                    }
                }
            }

            FitLifeOutlinedButton(
                text = "Train Fresh Focus",
                icon = Icons.Rounded.Bolt,
                onClick = { onBuildFreshWorkout(report.freshestMuscles.map { it.categoryId }) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarbellPlateCalculatorSheet(
    initialWeightKg: Float = 60f,
    onDismiss: () -> Unit,
    onApplyWeightKg: ((Float) -> Unit)? = null
) {
    var weightKg by remember(initialWeightKg) { mutableFloatStateOf(initialWeightKg.coerceIn(20f, 260f)) }
    var barKg by remember { mutableFloatStateOf(20f) }
    val result = remember(weightKg, barKg) {
        WorkoutIntelligenceEngine.calculateBarbellPlates(weightKg, barKg)
    }

    val responsive = LocalFitLifeResponsive.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = responsive.modalMaxHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = responsive.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Barbell Plate Calculator", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Exact plates per side for your lift", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close plate calculator")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = barKg == 20f,
                    onClick = { barKg = 20f },
                    label = { Text("20 kg Olympic Bar") }
                )
                FilterChip(
                    selected = barKg == 15f,
                    onClick = { barKg = 15f },
                    label = { Text("15 kg Technique Bar") }
                )
            }

            FitLifeCard(selected = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f kg Total", result.achievableWeightKg),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = FitLifeTheme.colors.accentForText
                    )

                    // Visual Barbell + Color-coded Plates Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    ) {
                        val cy = size.height / 2f
                        // Bar shaft
                        drawRoundRect(
                            color = Color(0xFF9AA0AE),
                            topLeft = Offset(16.dp.toPx(), cy - 5.dp.toPx()),
                            size = Size(size.width - 32.dp.toPx(), 10.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        val plates = result.perSidePlatesKg
                        val plateStartLeft = size.width * 0.28f
                        val plateStartRight = size.width * 0.72f
                        plates.forEachIndexed { idx, p ->
                            val plateHeight = when (p) {
                                25f -> 68.dp.toPx()
                                20f -> 64.dp.toPx()
                                15f -> 56.dp.toPx()
                                10f -> 48.dp.toPx()
                                5f -> 38.dp.toPx()
                                2.5f -> 30.dp.toPx()
                                else -> 24.dp.toPx()
                            }
                            val plateColor = when (p) {
                                25f -> Color(0xFFFF5C6C)
                                20f -> Color(0xFF6C8CFF)
                                15f -> Color(0xFFFFB84D)
                                10f -> FitBrandGreen
                                else -> Color(0xFFCBD2DF)
                            }
                            val pw = 10.dp.toPx()
                            val gap = 3.dp.toPx()
                            val lx = plateStartLeft - (idx + 1) * (pw + gap)
                            val rx = plateStartRight + idx * (pw + gap)
                            drawRoundRect(
                                color = plateColor,
                                topLeft = Offset(lx, cy - plateHeight / 2f),
                                size = Size(pw, plateHeight),
                                cornerRadius = CornerRadius(3.dp.toPx())
                            )
                            drawRoundRect(
                                color = plateColor,
                                topLeft = Offset(rx, cy - plateHeight / 2f),
                                size = Size(pw, plateHeight),
                                cornerRadius = CornerRadius(3.dp.toPx())
                            )
                        }
                    }

                    Text(
                        text = if (result.perSidePlatesKg.isEmpty()) {
                            "Empty bar only (${barKg.toInt()} kg)"
                        } else {
                            "Per side: " + result.perSidePlatesKg.joinToString(" + ") {
                                if (it % 1f == 0f) "${it.toInt()}kg" else "${it}kg"
                            }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Slider(
                        value = weightKg,
                        onValueChange = { weightKg = (it * 2f).roundToInt() / 2f },
                        valueRange = barKg..220f,
                        colors = SliderDefaults.colors(
                            thumbColor = FitLifeTheme.colors.accent,
                            activeTrackColor = FitLifeTheme.colors.accent
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FitLifeOutlinedButton(
                            text = "- 2.5 kg",
                            onClick = { weightKg = (weightKg - 2.5f).coerceAtLeast(barKg) },
                            modifier = Modifier.weight(1f)
                        )
                        FitLifeOutlinedButton(
                            text = "+ 2.5 kg",
                            onClick = { weightKg = (weightKg + 2.5f).coerceAtMost(220f) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (onApplyWeightKg != null) {
                FitLifePrimaryButton(
                    text = String.format(Locale.US, "Use %.1f kg", result.achievableWeightKg),
                    icon = Icons.Rounded.Check,
                    onClick = {
                        onApplyWeightKg(result.achievableWeightKg)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
