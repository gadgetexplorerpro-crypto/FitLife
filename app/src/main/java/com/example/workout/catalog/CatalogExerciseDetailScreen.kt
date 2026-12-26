package com.example.workout.catalog

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CelebrationType
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeCelebrationModal
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.components.FitLifeSkeletonCard
import com.example.ui.components.SingleLineButtonText
import com.example.ui.theme.*
import com.example.workout.animation.AnimatedExercise
import com.example.workout.animation.ExerciseAnimationView
import com.example.workout.video.FitLifeVideoBadgeIcon
import com.example.workout.video.RelatedWorkoutVideosCard
import com.example.workout.video.YouTubeWorkoutVideo
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full Exercise Detail screen for any of the 1,135+ catalog or custom exercises.
 * Loads full JSON lazily, renders live parametric animation (or optional photo/video),
 * shows cues/mistakes/clickable variations, and tracks per-exercise PRs & progress charts.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CatalogExerciseDetailScreen(
    exerciseId: String,
    repository: ScalableExerciseRepository,
    reducedMotion: Boolean = false,
    onBack: () -> Unit,
    onSelectVariationId: (String) -> Unit,
    onStartPlayer: (AnimatedExercise) -> Unit,
    onAddToActiveWorkout: (CatalogExercise) -> Unit,
    onPopOutMiniPlayer: ((String, YouTubeWorkoutVideo, List<YouTubeWorkoutVideo>) -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    var exercise by remember(exerciseId) { mutableStateOf<CatalogExercise?>(null) }
    var easierName by remember(exerciseId) { mutableStateOf<String?>(null) }
    var harderName by remember(exerciseId) { mutableStateOf<String?>(null) }

    val favorites by repository.favoriteIds.collectAsStateWithLifecycle()
    val allHistory by repository.exerciseHistory.collectAsStateWithLifecycle()
    val history = remember(allHistory, exerciseId) {
        allHistory.filter { it.exerciseId == exerciseId }.sortedByDescending { it.timestampMillis }
    }

    var showLogSetDialog by remember { mutableStateOf(false) }
    var prCelebrationMetric by remember { mutableStateOf<String?>(null) }
    val detailListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val detailScope = rememberCoroutineScope()

    LaunchedEffect(exerciseId) {
        val loaded = repository.getExerciseById(exerciseId)
        exercise = loaded
        if (loaded != null) {
            easierName = loaded.easierVariationId?.let { repository.getExerciseById(it)?.name }
            harderName = loaded.harderVariationId?.let { repository.getExerciseById(it)?.name }
        }
    }

    val ex = exercise
    if (ex == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FitLifeSkeletonCard(height = 240.dp)
            FitLifeSkeletonCard(height = 110.dp)
            FitLifeSkeletonCard(height = 130.dp)
        }
        return
    }

    val animatedExercise = remember(ex) { MovementTemplateEngine.toAnimatedExercise(ex) }
    val isFav = ex.id in favorites

    val bestWeight = remember(history) { history.maxOfOrNull { it.weightKg } ?: 0f }
    val bestReps = remember(history) { history.maxOfOrNull { it.reps } ?: 0 }
    val best1Rm = remember(history) { history.maxOfOrNull { it.estimated1RmKg } ?: 0f }
    val lastRecord = history.firstOrNull()

    val responsive = LocalFitLifeResponsive.current
    val stageHeight = clampDp(200.dp, responsive.heightDp * 0.40f, 330.dp)

    LazyColumn(
        state = detailListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = responsive.screenPadding, end = responsive.screenPadding, top = 10.dp, bottom = responsive.bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        // Top navigation bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("catalog_detail_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "exercise_title_${ex.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }
                } else Modifier
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ex.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = titleSharedModifier
                    )
                    Text(
                        text = "${ex.category.replace("-", " ").uppercase()} • ${ex.location.uppercase()} • ${ex.difficulty.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricLime
                    )
                }
                IconButton(onClick = { repository.toggleFavorite(ex.id) }) {
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (isFav) ElectricLime else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Large Interactive Animation Stage (with Shared Element transition from library thumbnail)
        item {
            val stageSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                with(sharedTransitionScope) {
                    Modifier.sharedElement(
                        state = rememberSharedContentState(key = "exercise_thumb_${ex.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }
            } else Modifier
            ExerciseAnimationView(
                exercise = animatedExercise,
                isPlaying = true,
                isVisible = true,
                reducedMotion = reducedMotion,
                showPhaseOverlay = true,
                showBreathingCue = true,
                showControls = true,
                modifier = stageSharedModifier
                    .fillMaxWidth()
                    .height(stageHeight)
            )
        }

        // Primary Action Buttons (Progressive Disclosure: Play, Add, or Watch Video)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FitLifePrimaryButton(
                    text = "Start Exercise",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onStartPlayer(animatedExercise) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_detail_start_btn")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitLifeOutlinedButton(
                        text = "+ Active Plan",
                        onClick = { onAddToActiveWorkout(ex) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catalog_detail_add_btn")
                    )
                    OutlinedButton(
                        onClick = {
                            detailScope.launch {
                                detailListState.animateScrollToItem(4)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.9.dp, FitLifeTheme.colors.accent.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = FitLifeTheme.colors.accentGlow.copy(alpha = 0.4f),
                            contentColor = FitLifeTheme.colors.accentForText
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("catalog_detail_watch_video_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FitLifeVideoBadgeIcon(size = 18.dp)
                            SingleLineButtonText(
                                text = "Watch Video",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Related YouTube Workout Videos (small inline WebView player + related queue)
        item {
            RelatedWorkoutVideosCard(
                exerciseName = ex.name,
                muscleHint = ex.primaryMuscles.firstOrNull().orEmpty(),
                onPopOutMiniPlayer = onPopOutMiniPlayer?.let { popOut ->
                    { selectedVideo, allVideos ->
                        popOut(ex.name, selectedVideo, allVideos)
                    }
                }
            )
        }

        // Plain-Language Exercise Overview Card
        item {
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exercise Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetaStat("Suggested", "${ex.defaultSets} × ${ex.defaultRepsOrSeconds}${if (ex.type == "timed") "s" else " reps"}")
                        MetaStat("Rest", "${ex.restSeconds}s")
                        MetaStat("Type", ex.mechanics.replaceFirstChar { it.uppercase() })
                        MetaStat("Motion", ex.force.replaceFirstChar { it.uppercase() })
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        "Main muscles: ${ex.primaryMuscles.joinToString(", ") { it.replace("_", " ").replaceFirstChar { c -> c.uppercase() } }}" +
                            if (ex.secondaryMuscles.isNotEmpty()) "  •  Also works: ${ex.secondaryMuscles.joinToString(", ") { it.replace("_", " ").replaceFirstChar { c -> c.uppercase() } }}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Equipment: ${ex.equipment.joinToString(", ") { if (it.equals("none", true)) "Bodyweight" else it.replaceFirstChar { c -> c.uppercase() } }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Per-Exercise Personal Records, Progress Chart & History
        item {
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Personal Records & Progress", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (lastRecord != null) {
                                    "Last used: ${if (lastRecord.weightKg > 0f) "${lastRecord.weightKg}kg × " else ""}${lastRecord.reps} reps (${lastRecord.sets} sets)"
                                } else "Log a set to track weight, reps & PR progression",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showLogSetDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ElectricLime.copy(alpha = 0.18f),
                                contentColor = ElectricLime
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("log_exercise_pr_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log PR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetaStat("Best Weight", if (bestWeight > 0f) "${bestWeight} kg" else "Bodyweight")
                        MetaStat("Best Reps", if (bestReps > 0) "$bestReps" else "—")
                        MetaStat("Est. Max Lift", if (best1Rm > 0f) String.format(Locale.US, "%.1f kg", best1Rm) else "—")
                        MetaStat("Sessions", "${history.size}")
                    }

                    if (history.size >= 2) {
                        val chronological = remember(history) { history.reversed().takeLast(12) }
                        ExerciseProgressChart(records = chronological)
                    }

                    history.take(4).forEach { rec ->
                        val dateStr = remember(rec.timestampMillis) {
                            SimpleDateFormat("MMM d", Locale.US).format(Date(rec.timestampMillis))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$dateStr • ${rec.sets} sets × ${rec.reps} reps" + if (rec.weightKg > 0f) " @ ${rec.weightKg} kg" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Vol ${rec.volumeKg.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Form Cues & Common Mistakes
        item {
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Form Cues", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = ElectricLime)
                    ex.formCues.forEach { cue ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricLime, modifier = Modifier.size(16.dp))
                            Text(cue, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Common Mistakes", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = com.example.ui.theme.FitLifeTheme.colors.warning)
                    ex.commonMistakes.forEach { mistake ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = com.example.ui.theme.FitLifeTheme.colors.warning, modifier = Modifier.size(16.dp))
                            Text(mistake, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Progression Variations (Easier / Harder)
        if (ex.easierVariationId != null || ex.harderVariationId != null) {
            item {
                FitLifeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Progressions & Regressions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        if (ex.easierVariationId != null && easierName != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricCyan.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVariationId(ex.easierVariationId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Easier Variation", fontSize = 11.sp, color = ElectricCyan, fontWeight = FontWeight.Bold)
                                        Text(easierName!!, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                        }
                        if (ex.harderVariationId != null && harderName != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricLime.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVariationId(ex.harderVariationId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Harder Progression", fontSize = 11.sp, color = ElectricLime, fontWeight = FontWeight.Bold)
                                        Text(harderName!!, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ElectricLime)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogSetDialog) {
        var weightText by remember { mutableStateOf(lastRecord?.weightKg?.takeIf { it > 0f }?.toString() ?: "") }
        var repsText by remember { mutableStateOf((lastRecord?.reps ?: ex.defaultRepsOrSeconds).toString()) }
        var setsText by remember { mutableStateOf((lastRecord?.sets ?: ex.defaultSets).toString()) }
        var noteText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLogSetDialog = false },
            title = { Text("Log Performance • ${ex.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Weight (kg, 0 for bodyweight)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = setsText,
                            onValueChange = { setsText = it },
                            label = { Text("Sets") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { repsText = it },
                            label = { Text(if (ex.type == "timed") "Seconds" else "Reps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedWeight = weightText.toFloatOrNull() ?: 0f
                    val parsedReps = repsText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                    val parsedSets = setsText.toIntOrNull()?.coerceAtLeast(1) ?: 3
                    val est1Rm = if (parsedWeight > 0f) parsedWeight * (1f + parsedReps / 30f) else parsedReps.toFloat()
                    val achievedPr = history.isEmpty() || parsedWeight > bestWeight || est1Rm > best1Rm
                    repository.logExerciseHistory(
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        weightKg = parsedWeight,
                        reps = parsedReps,
                        sets = parsedSets,
                        notes = noteText
                    )
                    showLogSetDialog = false
                    if (achievedPr) {
                        prCelebrationMetric = if (parsedWeight > 0f) {
                            "${parsedWeight} kg × $parsedReps reps"
                        } else {
                            "$parsedReps reps × $parsedSets sets"
                        }
                    }
                }) {
                    Text("Save Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogSetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (prCelebrationMetric != null) {
        FitLifeCelebrationModal(
            type = CelebrationType.PERSONAL_RECORD,
            title = "New Personal Record!",
            subtitle = "You set a new all-time best on ${ex.name}. Progressive overload pays off.",
            highlightMetric = prCelebrationMetric!!,
            highlightLabel = "NEW EXERCISE PR",
            onDismiss = { prCelebrationMetric = null }
        )
    }
}

@Composable
private fun MetaStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ExerciseProgressChart(records: List<ExerciseHistoryRecord>) {
    val values = records.map { it.estimated1RmKg }
    val minV = (values.minOrNull() ?: 0f) * 0.9f
    val maxV = (values.maxOrNull() ?: 10f).coerceAtLeast(minV + 1f) * 1.05f

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .padding(vertical = 4.dp)
    ) {
        val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width
        val path = Path()
        val points = values.mapIndexed { idx, v ->
            val x = idx * stepX
            val norm = ((v - minV) / (maxV - minV)).coerceIn(0f, 1f)
            val y = size.height - norm * (size.height - 16f) - 8f
            Offset(x, y)
        }
        points.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = path,
            color = ElectricLime,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = ElectricCyan, radius = 7f, center = pt)
        }
    }
}
