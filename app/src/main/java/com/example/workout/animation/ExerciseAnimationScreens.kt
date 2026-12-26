package com.example.workout.animation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.theme.*
import kotlin.math.min

/**
 * Animated Exercise Library Grid (60 exercises) with search, muscle/equipment/difficulty filters,
 * battery-saving visibility-aware live animation cards, Exercise Detail view, and Dev Animation Lab.
 */
@Composable
fun AnimatedExerciseLibraryScreen(
    reducedMotion: Boolean = false,
    onAddToWorkout: (AnimatedExercise) -> Unit,
    onStartExercisePlayer: (AnimatedExercise) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExerciseCategory?>(null) }
    var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }
    var selectedDifficulty by remember { mutableStateOf<DifficultyLevel?>(null) }

    var activeDetailExercise by remember { mutableStateOf<AnimatedExercise?>(null) }
    var showAnimationLab by remember { mutableStateOf(false) }

    if (showAnimationLab) {
        BackHandler { showAnimationLab = false }
        AnimationLabScreen(
            initialExercise = activeDetailExercise ?: ExerciseAnimationLibrary.allExercises.first(),
            onBack = { showAnimationLab = false }
        )
        return
    }

    if (activeDetailExercise != null) {
        val detailEx = activeDetailExercise!!
        BackHandler { activeDetailExercise = null }
        ExerciseAnimationDetailScreen(
            exercise = detailEx,
            reducedMotion = reducedMotion,
            onBack = { activeDetailExercise = null },
            onSelectVariation = { variation -> activeDetailExercise = variation },
            onAddToWorkout = { onAddToWorkout(detailEx) },
            onStartExercise = { onStartExercisePlayer(detailEx) },
            onOpenInLab = { showAnimationLab = true }
        )
        return
    }

    val filtered = remember(searchQuery, selectedCategory, selectedEquipment, selectedDifficulty) {
        ExerciseAnimationLibrary.allExercises.filter { ex ->
            val qMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.category.displayName.contains(searchQuery, ignoreCase = true) ||
                ex.primaryMuscles.any { it.displayName.contains(searchQuery, ignoreCase = true) }
            val cMatch = selectedCategory == null || ex.category == selectedCategory
            val eMatch = selectedEquipment == null || ex.equipment == selectedEquipment
            val dMatch = selectedDifficulty == null || ex.difficulty == selectedDifficulty
            qMatch && cMatch && eMatch && dMatch
        }
    }

    // Track visible grid indices to pause off-screen animations and save battery
    val gridState = rememberLazyGridState()
    val visibleKeys by remember {
        derivedStateOf {
            gridState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Animation Lab Dev Button
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "60 Animated Exercises",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${filtered.size} matching • 60fps offline form guides",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricLime.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showAnimationLab = true }
                        .testTag("open_animation_lab_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Open Animation Lab",
                            tint = ElectricLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Animation Lab",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricLime
                        )
                    }
                }
            }
        }

        // Search Bar
        item(span = { GridItemSpan(2) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search squat, push-up, glutes, yoga...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricLime) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anim_library_search")
            )
        }

        // Muscle Category Chips
        item(span = { GridItemSpan(2) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Muscles") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = ElectricLimeOnPrimary
                        )
                    )
                }
                items(ExerciseCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = ElectricLimeOnPrimary
                        )
                    )
                }
            }
        }

        // Equipment & Difficulty Chips Row
        item(span = { GridItemSpan(2) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EquipmentType.entries) { eq ->
                    FilterChip(
                        selected = selectedEquipment == eq,
                        onClick = { selectedEquipment = if (selectedEquipment == eq) null else eq },
                        label = { Text(eq.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                }
                items(DifficultyLevel.entries) { diff ->
                    FilterChip(
                        selected = selectedDifficulty == diff,
                        onClick = { selectedDifficulty = if (selectedDifficulty == diff) null else diff },
                        label = { Text(diff.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricViolet
                        )
                    )
                }
            }
        }

        // 2-Column Live Animated Exercise Preview Cards
        items(filtered, key = { it.id }) { exercise ->
            val isCardVisible = visibleKeys.isEmpty() || exercise.id in visibleKeys
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { activeDetailExercise = exercise }
                    .testTag("anim_ex_card_${exercise.id}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseAnimationView(
                        exercise = exercise,
                        isPlaying = true,
                        isVisible = isCardVisible,
                        reducedMotion = reducedMotion,
                        showPhaseOverlay = false,
                        showBreathingCue = false,
                        compactPreview = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${exercise.category.displayName} • ${exercise.difficulty.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (exercise.type == ExerciseTrackingType.TIMED)
                                    "${exercise.defaultSets}×${exercise.defaultRepsOrSeconds}s"
                                else "${exercise.defaultSets}×${exercise.defaultRepsOrSeconds}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ElectricLime
                            )
                            Text(
                                text = "${exercise.caloriesPerMinute.toInt()} kcal/m",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exercise Detail Screen: Large interactive ExerciseAnimationView with controls,
 * Highlighted Muscle Body Map, Form Cues, Common Mistakes, Variations, and Add/Start CTAs.
 */
@Composable
fun ExerciseAnimationDetailScreen(
    exercise: AnimatedExercise,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    onSelectVariation: (AnimatedExercise) -> Unit,
    onAddToWorkout: () -> Unit,
    onStartExercise: () -> Unit,
    onOpenInLab: () -> Unit
) {
    val easierVar = remember(exercise.easierVariationId) {
        exercise.easierVariationId?.let { ExerciseAnimationLibrary.getById(it) }
    }
    val harderVar = remember(exercise.harderVariationId) {
        exercise.harderVariationId?.let { ExerciseAnimationLibrary.getById(it) }
    }

    val responsive = LocalFitLifeResponsive.current
    val detailStageHeight = clampDp(210.dp, responsive.heightDp * 0.42f, 370.dp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = responsive.screenPadding, end = responsive.screenPadding, top = 12.dp, bottom = responsive.bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                    }
                    Column {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${exercise.category.displayName} • ${exercise.equipment.displayName} • ${exercise.difficulty.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricLime
                        )
                    }
                }
                IconButton(onClick = onOpenInLab) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Edit in Animation Lab", tint = ElectricCyan)
                }
            }
        }

        // Large Interactive Animation Stage + Built-In Player Controls
        item {
            ExerciseAnimationView(
                exercise = exercise,
                isPlaying = true,
                reducedMotion = reducedMotion,
                showPhaseOverlay = true,
                showBreathingCue = true,
                showControls = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(detailStageHeight)
            )
        }

        // Quick Action CTAs: Start Guided Player + Add to Active Workout
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FitLifePrimaryButton(
                    text = "Start Exercise",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onStartExercise,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("detail_start_exercise_btn")
                )
                FitLifeOutlinedButton(
                    text = "Add to Workout",
                    icon = Icons.Rounded.Add,
                    onClick = onAddToWorkout,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_add_to_workout_btn")
                )
            }
        }

        // Muscles Worked + Highlighted Body Map
        item {
            FitLifeCard {
                Text(
                    text = "Muscles Worked",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HighlightedMuscleBodyMap(
                        primary = exercise.primaryMuscles,
                        secondary = exercise.secondaryMuscles,
                        modifier = Modifier.size(112.dp, 152.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "PRIMARY TARGET",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ElectricLime
                            )
                            Text(
                                text = exercise.primaryMuscles.joinToString(" • ") { it.displayName },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (exercise.secondaryMuscles.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "SECONDARY SYNERGISTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = exercise.secondaryMuscles.joinToString(" • ") { it.displayName },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Default: ${exercise.defaultSets} sets × ${if (exercise.type == ExerciseTrackingType.TIMED) "${exercise.defaultRepsOrSeconds}s" else "${exercise.defaultRepsOrSeconds} reps"} • Rest ${exercise.restSeconds}s • ~${exercise.caloriesPerMinute} kcal/min",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Form Cues
        item {
            FitLifeCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricLime)
                    Text("Form Cues", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                exercise.formCues.forEachIndexed { idx, cue ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ElectricLime.copy(alpha = 0.16f),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricLime
                                )
                            }
                        }
                        Text(text = cue, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Common Mistakes
        item {
            FitLifeCard(borderColor = DangerRed.copy(alpha = 0.35f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = DangerRed)
                    Text("Common Mistakes to Avoid", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                exercise.commonMistakes.forEach { mistake ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = mistake,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Easier & Harder Variations
        if (easierVar != null || harderVar != null) {
            item {
                FitLifeCard {
                    Text(
                        text = "Progressions & Variations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (easierVar != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElectricCyan.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectVariation(easierVar) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("EASIER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ElectricCyan)
                                    Text(easierVar.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(easierVar.difficulty.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (harderVar != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElectricLime.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectVariation(harderVar) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("HARDER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ElectricLime)
                                    Text(harderVar.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(harderVar.difficulty.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Anatomical Highlighted Muscle Body Map Canvas.
 * Primary working muscles glow in Electric Lime; secondary synergists glow in Electric Cyan.
 */
@Composable
private fun HighlightedMuscleBodyMap(
    primary: List<MuscleGroup>,
    secondary: List<MuscleGroup>,
    modifier: Modifier = Modifier
) {
    val inactiveMuscleColor = com.example.ui.theme.FitLifeTheme.colors.surfaceRaised
    val headTone = com.example.ui.theme.FitLifeTheme.colors.textDisabled

    fun colorFor(vararg groups: MuscleGroup): Color {
        if (MuscleGroup.FULL_BODY in primary) return ElectricLime
        if (groups.any { it in primary }) return ElectricLime
        if (groups.any { it in secondary }) return com.example.ui.theme.FitChartSecondary
        return inactiveMuscleColor
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val unit = min(w, h)

        // Head
        drawCircle(color = headTone, radius = unit * 0.11f, center = Offset(cx, h * 0.11f))

        // Shoulders
        val shColor = colorFor(MuscleGroup.SHOULDERS)
        drawCircle(color = shColor, radius = unit * 0.085f, center = Offset(cx - w * 0.24f, h * 0.25f))
        drawCircle(color = shColor, radius = unit * 0.085f, center = Offset(cx + w * 0.24f, h * 0.25f))

        // Chest / Upper Back
        drawRoundRect(
            color = colorFor(MuscleGroup.CHEST, MuscleGroup.BACK),
            topLeft = Offset(cx - w * 0.18f, h * 0.21f),
            size = Size(w * 0.36f, h * 0.15f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
        )

        // Core / Abs
        drawRoundRect(
            color = colorFor(MuscleGroup.CORE),
            topLeft = Offset(cx - w * 0.14f, h * 0.37f),
            size = Size(w * 0.28f, h * 0.16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
        )

        // Arms (Biceps / Triceps)
        val armColor = colorFor(MuscleGroup.BICEPS, MuscleGroup.TRICEPS)
        drawLine(armColor, Offset(cx - w * 0.26f, h * 0.28f), Offset(cx - w * 0.34f, h * 0.52f), strokeWidth = unit * 0.10f, cap = StrokeCap.Round)
        drawLine(armColor, Offset(cx + w * 0.26f, h * 0.28f), Offset(cx + w * 0.34f, h * 0.52f), strokeWidth = unit * 0.10f, cap = StrokeCap.Round)

        // Glutes / Hips
        drawRoundRect(
            color = colorFor(MuscleGroup.GLUTES),
            topLeft = Offset(cx - w * 0.16f, h * 0.54f),
            size = Size(w * 0.32f, h * 0.09f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
        )

        // Quads / Hamstrings
        val thighColor = colorFor(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS)
        drawLine(thighColor, Offset(cx - w * 0.10f, h * 0.62f), Offset(cx - w * 0.12f, h * 0.78f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)
        drawLine(thighColor, Offset(cx + w * 0.10f, h * 0.62f), Offset(cx + w * 0.12f, h * 0.78f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)

        // Calves
        val calfColor = colorFor(MuscleGroup.CALVES)
        drawLine(calfColor, Offset(cx - w * 0.12f, h * 0.80f), Offset(cx - w * 0.13f, h * 0.94f), strokeWidth = unit * 0.09f, cap = StrokeCap.Round)
        drawLine(calfColor, Offset(cx + w * 0.12f, h * 0.80f), Offset(cx + w * 0.13f, h * 0.94f), strokeWidth = unit * 0.09f, cap = StrokeCap.Round)
    }
}

/**
 * Developer & Coach "Animation Lab" Screen:
 * Preview any of the 60 exercises, scrub sliders for every joint angle per keyframe pose,
 * switch views & equipment props in real time, and export/copy/share the complete JSON specification.
 */
@Composable
fun AnimationLabScreen(
    initialExercise: AnimatedExercise,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedExercise by remember { mutableStateOf(initialExercise) }
    var editablePoses by remember(selectedExercise.id) { mutableStateOf(selectedExercise.animation.poses) }
    var selectedPoseIdx by remember(selectedExercise.id) { mutableIntStateOf(0) }
    var previewView by remember(selectedExercise.id) { mutableStateOf(selectedExercise.animation.defaultView) }
    var previewProp by remember(selectedExercise.id) { mutableStateOf(selectedExercise.animation.equipmentProp) }
    var isPlayingPreview by remember { mutableStateOf(true) }
    var showExportDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }

    val safePoseIdx = selectedPoseIdx.coerceIn(0, editablePoses.lastIndex.coerceAtLeast(0))
    val currentPose = editablePoses[safePoseIdx]

    fun updateCurrentPose(transform: (KeyframePose) -> KeyframePose) {
        editablePoses = editablePoses.mapIndexed { idx, pose ->
            if (idx == safePoseIdx) transform(pose) else pose
        }
    }

    val exportedJson = remember(selectedExercise, editablePoses, previewView, previewProp) {
        selectedExercise.copy(
            animation = selectedExercise.animation.copy(
                defaultView = previewView,
                equipmentProp = previewProp,
                loopDurationMs = editablePoses.sumOf { it.durationMs },
                poses = editablePoses
            )
        ).toPrettyJson()
    }

    val responsive = LocalFitLifeResponsive.current
    val labStageHeight = clampDp(170.dp, responsive.heightDp * 0.30f, 260.dp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = responsive.screenPadding, end = responsive.screenPadding, top = 12.dp, bottom = responsive.bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Animation Lab")
                    }
                    Column {
                        Text("Animation Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("Edit 16-joint poses & export JSON", style = MaterialTheme.typography.labelSmall, color = ElectricLime)
                    }
                }
                FitLifePrimaryButton(
                    text = "Export JSON",
                    icon = Icons.Rounded.Code,
                    onClick = { showExportDialog = true },
                    modifier = Modifier.testTag("lab_export_json_btn")
                )
            }
        }

        // Exercise Picker Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExerciseAnimationLibrary.allExercises, key = { it.id }) { ex ->
                    FilterChip(
                        selected = selectedExercise.id == ex.id,
                        onClick = { selectedExercise = ex },
                        label = { Text(ex.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = ElectricLimeOnPrimary
                        )
                    )
                }
            }
        }

        // Live Interactive Stage Preview
        item {
            ExerciseAnimationView(
                exercise = selectedExercise,
                isPlaying = isPlayingPreview,
                viewAngle = previewView,
                reducedMotion = !isPlayingPreview,
                staticPoseIndex = safePoseIdx,
                overridePoses = editablePoses,
                overrideProp = previewProp,
                showPhaseOverlay = true,
                showBreathingCue = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(labStageHeight)
            )
        }

        // Play / Pause + View + Equipment Prop Pickers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FitLifeOutlinedButton(
                    text = if (isPlayingPreview) "Pause & Edit Pose" else "Play Loop",
                    icon = if (isPlayingPreview) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    onClick = { isPlayingPreview = !isPlayingPreview },
                    modifier = Modifier.weight(1f)
                )
                FitLifeOutlinedButton(
                    text = "${previewView.label} View",
                    icon = Icons.Rounded.Cameraswitch,
                    onClick = {
                        previewView = if (previewView == CameraViewAngle.SIDE) CameraViewAngle.FRONT else CameraViewAngle.SIDE
                    },
                    modifier = Modifier.weight(0.8f)
                )
            }
        }

        // Equipment Prop Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EquipmentPropType.entries) { prop ->
                    FilterChip(
                        selected = previewProp == prop,
                        onClick = { previewProp = prop },
                        label = { Text(prop.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                }
            }
        }

        // Keyframe Pose Selector + Add Pose
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(editablePoses.indices.toList()) { idx ->
                    FilterChip(
                        selected = safePoseIdx == idx,
                        onClick = { selectedPoseIdx = idx },
                        label = { Text("Pose ${idx + 1}: ${editablePoses[idx].phaseLabel}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = ElectricLimeOnPrimary
                        )
                    )
                }
                item {
                    AssistChip(
                        onClick = {
                            editablePoses = editablePoses + currentPose.copy(phaseLabel = "Pose ${editablePoses.size + 1}")
                            selectedPoseIdx = editablePoses.lastIndex
                        },
                        label = { Text("+ Duplicate Pose") }
                    )
                }
            }
        }

        // Joint Angle Sliders Card
        item {
            FitLifeCard {
                Text(
                    text = "Pose ${safePoseIdx + 1} Angles & Timing (${currentPose.durationMs} ms)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LabAngleSlider("Duration (ms)", currentPose.durationMs.toFloat(), 200f..2500f) { v ->
                    updateCurrentPose { it.copy(durationMs = v.toInt()) }
                }
                LabAngleSlider("Hip X", currentPose.angles.hipX, 0.20f..0.80f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(hipX = v)) }
                }
                LabAngleSlider("Hip Y", currentPose.angles.hipY, 0.25f..0.84f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(hipY = v)) }
                }
                LabAngleSlider("Torso Tilt (°)", currentPose.angles.torsoTiltDeg, -110f..145f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(torsoTiltDeg = v)) }
                }
                LabAngleSlider("Left Shoulder (°)", currentPose.angles.leftShoulderDeg, -90f..180f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(leftShoulderDeg = v)) }
                }
                LabAngleSlider("Left Elbow (°)", currentPose.angles.leftElbowDeg, -130f..145f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(leftElbowDeg = v)) }
                }
                LabAngleSlider("Right Shoulder (°)", currentPose.angles.rightShoulderDeg, -90f..180f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(rightShoulderDeg = v)) }
                }
                LabAngleSlider("Right Elbow (°)", currentPose.angles.rightElbowDeg, -130f..145f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(rightElbowDeg = v)) }
                }
                LabAngleSlider("Left Hip (°)", currentPose.angles.leftHipDeg, -110f..170f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(leftHipDeg = v)) }
                }
                LabAngleSlider("Left Knee (°)", currentPose.angles.leftKneeDeg, -145f..15f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(leftKneeDeg = v)) }
                }
                LabAngleSlider("Right Hip (°)", currentPose.angles.rightHipDeg, -110f..170f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(rightHipDeg = v)) }
                }
                LabAngleSlider("Right Knee (°)", currentPose.angles.rightKneeDeg, -145f..15f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(rightKneeDeg = v)) }
                }
                LabAngleSlider("Front Arm Spread (°)", currentPose.angles.frontArmSpreadDeg, -45f..165f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(frontArmSpreadDeg = v)) }
                }
                LabAngleSlider("Front Leg Spread (°)", currentPose.angles.frontLegSpreadDeg, 0f..65f) { v ->
                    updateCurrentPose { it.copy(angles = it.angles.copy(frontLegSpreadDeg = v)) }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = {
                showExportDialog = false
                copiedNotice = false
            },
            title = { Text("Exercise Animation JSON", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (copiedNotice) {
                        Text("Copied JSON to clipboard!", color = ElectricLime, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DarkBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = clampDp(160.dp, responsive.heightDp * 0.38f, 260.dp))
                    ) {
                        LazyColumn(modifier = Modifier.padding(10.dp)) {
                            item {
                                Text(
                                    text = exportedJson,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = ElectricLime
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(exportedJson))
                            copiedNotice = true
                        }
                    ) { Text("Copy", color = ElectricLime, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "${selectedExercise.id}_animation.json")
                                putExtra(Intent.EXTRA_TEXT, exportedJson)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Exercise Animation JSON"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricLime, contentColor = ElectricLimeOnPrimary)
                    ) { Text("Share JSON", fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun LabAngleSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = if (range.endInclusive <= 1f) String.format(java.util.Locale.US, "%.2f", value) else "${value.toInt()}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ElectricLime
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricLime,
                activeTrackColor = ElectricLime
            )
        )
    }
}
