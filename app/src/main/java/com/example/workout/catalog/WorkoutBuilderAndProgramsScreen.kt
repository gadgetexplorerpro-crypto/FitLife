package com.example.workout.catalog

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeEmptyIllustration
import com.example.ui.components.FitLifeEmptyStateCard
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.theme.*
import com.example.workout.animation.AnimatedExercise
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Combined Custom Workout Builder (drag/drop reorder, sets/reps/rest, save, duplicate, share),
 * Smart Workout Generator (with per-exercise Swap), and 8 Ready-Made 4-12 Week Programs.
 */
@Composable
fun WorkoutBuilderAndProgramsHub(
    repository: ScalableExerciseRepository,
    initialMode: Int = 0, // 0 = Builder, 1 = Smart Generator, 2 = 4-12 Week Programs
    onStartPlaylistInPlayer: (title: String, playlist: List<AnimatedExercise>) -> Unit,
    onShowBanner: (String) -> Unit
) {
    var mode by remember(initialMode) { mutableIntStateOf(initialMode) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        repository.ensureIndexLoaded()
    }

    fun launchExerciseIds(title: String, ids: List<String>) {
        scope.launch {
            val loaded = repository.getExercisesByIds(ids)
            if (loaded.isNotEmpty()) {
                val animated = loaded.map { MovementTemplateEngine.toAnimatedExercise(it) }
                onStartPlaylistInPlayer(title, animated)
            } else {
                onShowBanner("Add at least one exercise to start the player.")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "Builder",
                1 to "Generator",
                2 to "Plans"
            ).forEach { (idx, label) ->
                val selected = mode == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.surfaceRaised.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) FitLifeTheme.colors.accentBright.copy(alpha = 0.8f) else FitLifeTheme.colors.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clickable { mode = idx }
                        .testTag("builder_hub_tab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        when (mode) {
            0 -> CustomWorkoutBuilderScreen(
                repository = repository,
                onLaunchIds = ::launchExerciseIds,
                onShowBanner = onShowBanner
            )
            1 -> SmartWorkoutGeneratorScreen(
                repository = repository,
                onLaunchIds = ::launchExerciseIds,
                onSavedToBuilder = {
                    onShowBanner("Saved to My Custom Workouts!")
                    mode = 0
                }
            )
            else -> ReadyMadeProgramsScreen(
                repository = repository,
                onLaunchIds = ::launchExerciseIds,
                onCopyToBuilder = { plan ->
                    repository.saveCustomWorkoutPlan(plan)
                    onShowBanner("Copied '${plan.title}' to Workout Builder!")
                    mode = 0
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomWorkoutBuilderScreen(
    repository: ScalableExerciseRepository,
    onLaunchIds: (String, List<String>) -> Unit,
    onShowBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val savedWorkouts by repository.savedWorkouts.collectAsStateWithLifecycle()
    val searchIndex by repository.searchIndex.collectAsStateWithLifecycle()
    val globalMode by repository.globalLocationMode.collectAsStateWithLifecycle()

    var workoutTitle by remember { mutableStateOf("My Custom Workout") }
    var editingId by remember { mutableStateOf<String?>(null) }
    val draftItems = remember { mutableStateListOf<CustomWorkoutExerciseItem>() }
    var showPickerSheet by remember { mutableStateOf(false) }

    fun sharePlan(title: String, items: List<CustomWorkoutExerciseItem>) {
        val text = buildString {
            appendLine("FitLife Workout: $title")
            appendLine("-------------------------")
            items.forEachIndexed { idx, it ->
                val target = if (it.isTimed) "${it.repsOrSeconds}s" else "${it.repsOrSeconds} reps"
                val ssTag = if (it.supersetGroup.isNotBlank()) " [Superset ${it.supersetGroup}]" else ""
                appendLine("${idx + 1}. ${it.exerciseName}$ssTag — ${it.sets} × $target (Rest ${it.restSeconds}s)")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "FitLife Workout: $title")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Workout"))
    }

    fun nextSupersetLabel(): String {
        val used = draftItems.mapNotNull { it.supersetGroup.takeIf { g -> g.isNotBlank() } }.toSet()
        val letters = listOf("A", "B", "C", "D", "E", "F")
        return letters.firstOrNull { it !in used } ?: "S${used.size + 1}"
    }

    fun togglePairWithNext(index: Int) {
        if (index !in 0 until draftItems.lastIndex) return
        val first = draftItems[index]
        val second = draftItems[index + 1]
        if (first.supersetGroup.isNotBlank() && first.supersetGroup == second.supersetGroup) {
            // Unlink this superset pair
            draftItems[index] = first.copy(supersetGroup = "", restSeconds = if (first.restSeconds < 45) 60 else first.restSeconds)
            draftItems[index + 1] = second.copy(supersetGroup = "")
        } else {
            val label = first.supersetGroup.takeIf { it.isNotBlank() } ?: nextSupersetLabel()
            draftItems[index] = first.copy(supersetGroup = label, restSeconds = 15)
            draftItems[index + 1] = second.copy(supersetGroup = label)
        }
    }

    fun unlinkItem(index: Int) {
        val target = draftItems.getOrNull(index) ?: return
        val grp = target.supersetGroup
        draftItems[index] = target.copy(supersetGroup = "", restSeconds = if (target.restSeconds < 45) 60 else target.restSeconds)
        if (grp.isNotBlank()) {
            val remainingInGroup = draftItems.count { it.supersetGroup == grp }
            if (remainingInGroup <= 1) {
                draftItems.forEachIndexed { idx, it ->
                    if (it.supersetGroup == grp) {
                        draftItems[idx] = it.copy(supersetGroup = "", restSeconds = if (it.restSeconds < 45) 60 else it.restSeconds)
                    }
                }
            }
        }
    }

    val totalSets by remember {
        derivedStateOf { draftItems.sumOf { it.sets } }
    }
    val estMinutes by remember {
        derivedStateOf {
            if (draftItems.isEmpty()) 0
            else {
                val secs = draftItems.sumOf { it.sets * ((if (it.isTimed) it.repsOrSeconds else 38) + it.restSeconds) }
                (secs / 60).coerceAtLeast(8)
            }
        }
    }
    val estKcal by remember {
        derivedStateOf { (estMinutes * 7.2f).toInt() }
    }
    val activeSupersets by remember {
        derivedStateOf { draftItems.mapNotNull { it.supersetGroup.takeIf { g -> g.isNotBlank() } }.distinct().size }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Workout Builder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${draftItems.size} exercises",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricLime,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = workoutTitle,
                        onValueChange = { workoutTitle = it },
                        label = { Text("Workout Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("builder_title_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FitLifeOutlinedButton(
                            text = "Add Move",
                            icon = Icons.Rounded.Add,
                            onClick = { showPickerSheet = true },
                            modifier = Modifier.weight(1f).testTag("builder_add_exercise_btn")
                        )
                        FitLifePrimaryButton(
                            text = "Save",
                            enabled = draftItems.isNotEmpty() && workoutTitle.isNotBlank(),
                            onClick = {
                                val plan = CustomWorkoutPlan(
                                    id = editingId ?: "wk_${UUID.randomUUID().toString().take(8)}",
                                    title = workoutTitle.trim(),
                                    description = "${draftItems.size} custom exercises • ${globalMode.label}",
                                    location = globalMode.name.lowercase(),
                                    estimatedMinutes = estMinutes.coerceAtLeast(8),
                                    createdAtMillis = System.currentTimeMillis(),
                                    exercises = draftItems.toList()
                                )
                                repository.saveCustomWorkoutPlan(plan)
                                editingId = plan.id
                                onShowBanner("Saved '${plan.title}'!")
                            },
                            modifier = Modifier.weight(1f).testTag("builder_save_btn")
                        )
                    }

                    if (draftItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FitLifeTheme.colors.surfaceRaised,
                            border = BorderStroke(1.dp, FitLifeTheme.colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "$totalSets sets • ~$estMinutes min • ~$estKcal kcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (activeSupersets > 0) {
                                    Text(
                                        "$activeSupersets Superset${if (activeSupersets > 1) "s" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { onLaunchIds(workoutTitle, draftItems.map { it.exerciseId }) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = ElectricLime.copy(alpha = 0.2f),
                                    contentColor = ElectricLime
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            FilledTonalButton(
                                onClick = { sharePlan(workoutTitle, draftItems.toList()) },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (draftItems.isEmpty()) {
            item {
                FitLifeEmptyStateCard(
                    illustrationType = FitLifeEmptyIllustration.WORKOUT,
                    title = "Build your own workout",
                    subtitle = "Tap Add Move above to pick exercises, set your reps and rest, then save or start.",
                    actionLabel = "Add Move",
                    onActionClick = { showPickerSheet = true }
                )
            }
        } else {
            itemsIndexed(draftItems, key = { _, item -> item.uid }) { index, item ->
                var dragAccum by remember { mutableFloatStateOf(0f) }
                val inSuperset = item.supersetGroup.isNotBlank()
                val sameAsNext = inSuperset && index < draftItems.lastIndex && draftItems[index + 1].supersetGroup == item.supersetGroup
                val supersetSubIndex = if (inSuperset) {
                    val order = draftItems.take(index + 1).count { it.supersetGroup == item.supersetGroup }
                    "${item.supersetGroup}$order"
                } else ""
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (inSuperset) FitLifeTheme.colors.accentGlow.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (inSuperset) 1.5.dp else 1.dp,
                        color = if (inSuperset) FitLifeTheme.colors.accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(item.uid, draftItems.size) {
                            detectDragGesturesAfterLongPress(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccum += dragAmount.y
                                    val curIdx = draftItems.indexOfFirst { it.uid == item.uid }
                                    if (dragAccum > 70f && curIdx in 0 until draftItems.lastIndex) {
                                        val moved = draftItems.removeAt(curIdx)
                                        draftItems.add(curIdx + 1, moved)
                                        dragAccum = 0f
                                    } else if (dragAccum < -70f && curIdx > 0) {
                                        val moved = draftItems.removeAt(curIdx)
                                        draftItems.add(curIdx - 1, moved)
                                        dragAccum = 0f
                                    }
                                },
                                onDragEnd = { dragAccum = 0f },
                                onDragCancel = { dragAccum = 0f }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.DragHandle, contentDescription = "Long press to drag", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${index + 1}. ${item.exerciseName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (inSuperset) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = FitLifeTheme.colors.accent
                                        ) {
                                            Text(
                                                "SS $supersetSubIndex",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = FitLifeTheme.colors.onAccent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(item.category.replace("-", " ").uppercase(), fontSize = 10.sp, color = ElectricCyan)
                            }
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val m = draftItems.removeAt(index)
                                        draftItems.add(index - 1, m)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up")
                            }
                            IconButton(
                                onClick = {
                                    if (index < draftItems.lastIndex) {
                                        val m = draftItems.removeAt(index)
                                        draftItems.add(index + 1, m)
                                    }
                                },
                                enabled = index < draftItems.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down")
                            }
                            IconButton(
                                onClick = {
                                    if (inSuperset) unlinkItem(index)
                                    draftItems.removeAt(index)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = com.example.ui.theme.FitLifeTheme.colors.error)
                            }
                        }

                        // Inline Sets / Reps / Rest controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompactStepper("Sets", "${item.sets}",
                                onMinus = { if (item.sets > 1) draftItems[index] = item.copy(sets = item.sets - 1) },
                                onPlus = { if (item.sets < 10) draftItems[index] = item.copy(sets = item.sets + 1) }
                            )
                            CompactStepper(if (item.isTimed) "Sec" else "Reps", "${item.repsOrSeconds}",
                                onMinus = {
                                    val step = if (item.isTimed) 5 else 1
                                    if (item.repsOrSeconds > step) draftItems[index] = item.copy(repsOrSeconds = item.repsOrSeconds - step)
                                },
                                onPlus = {
                                    val step = if (item.isTimed) 5 else 1
                                    draftItems[index] = item.copy(repsOrSeconds = item.repsOrSeconds + step)
                                }
                            )
                            CompactStepper("Rest", "${item.restSeconds}s",
                                onMinus = { if (item.restSeconds >= 15) draftItems[index] = item.copy(restSeconds = item.restSeconds - 15) },
                                onPlus = { if (item.restSeconds <= 240) draftItems[index] = item.copy(restSeconds = item.restSeconds + 15) }
                            )
                        }

                        // Superset pairing action bar
                        if (index < draftItems.lastIndex || inSuperset) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (index < draftItems.lastIndex) {
                                    AssistChip(
                                        onClick = { togglePairWithNext(index) },
                                        leadingIcon = {
                                            Icon(
                                                if (sameAsNext) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                if (sameAsNext) "Unlink Superset ${item.supersetGroup}" else "Superset w/ Next",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        modifier = Modifier.testTag("builder_superset_toggle_$index")
                                    )
                                } else if (inSuperset) {
                                    AssistChip(
                                        onClick = { unlinkItem(index) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text("Leave Superset ${item.supersetGroup}", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Custom Workouts list with Load, Duplicate, Share, Play, Delete
        if (savedWorkouts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Saved Workouts (${savedWorkouts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(savedWorkouts, key = { it.id }) { plan ->
                FitLifeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                val ssCount = plan.exercises.mapNotNull { it.supersetGroup.takeIf { g -> g.isNotBlank() } }.distinct().size
                                Text(
                                    "${plan.exercises.size} exercises • ~${plan.estimatedMinutes} min" + if (ssCount > 0) " • $ssCount Superset${if (ssCount > 1) "s" else ""}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onLaunchIds(plan.title, plan.exercises.map { it.exerciseId }) }) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Start", tint = ElectricLime)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                AssistChip(onClick = {
                                    editingId = plan.id
                                    workoutTitle = plan.title
                                    draftItems.clear()
                                    draftItems.addAll(plan.exercises)
                                }, label = { Text("Edit", fontSize = 11.sp, maxLines = 1, softWrap = false) })
                            }
                            item {
                                AssistChip(onClick = {
                                    repository.duplicateCustomWorkoutPlan(plan.id)
                                    onShowBanner("Duplicated '${plan.title}'")
                                }, label = { Text("Duplicate", fontSize = 11.sp, maxLines = 1, softWrap = false) })
                            }
                            item {
                                AssistChip(onClick = { sharePlan(plan.title, plan.exercises) }, label = { Text("Share", fontSize = 11.sp, maxLines = 1, softWrap = false) })
                            }
                            item {
                                AssistChip(onClick = { repository.deleteCustomWorkoutPlan(plan.id) }, label = { Text("Delete", fontSize = 11.sp, maxLines = 1, softWrap = false, color = com.example.ui.theme.FitLifeTheme.colors.error) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPickerSheet) {
        var pickerQuery by remember { mutableStateOf("") }
        val filteredPicker by remember(pickerQuery, globalMode, searchIndex) {
            derivedStateOf {
                repository.searchAndFilter(query = pickerQuery, locationMode = globalMode).take(80)
            }
        }
        val responsive = LocalFitLifeResponsive.current
        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = responsive.modalMaxHeight)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = responsive.screenPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add from 1,135+ Exercises", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Search name, muscle or equipment...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredPicker, key = { it.id }) { ex ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftItems.add(
                                        CustomWorkoutExerciseItem(
                                            uid = UUID.randomUUID().toString().take(8),
                                            exerciseId = ex.id,
                                            exerciseName = ex.name,
                                            category = ex.category,
                                            sets = 3,
                                            repsOrSeconds = if (ex.type == "timed") 40 else 12,
                                            restSeconds = 60,
                                            isTimed = ex.type == "timed",
                                            template = ex.template,
                                            equipmentProp = ex.equipmentProp
                                        )
                                    )
                                    showPickerSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${ex.category} • ${ex.location.uppercase()} • ${ex.equipment.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Rounded.AddCircle, contentDescription = "Add", tint = ElectricLime)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("$label:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = onMinus, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
        }
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onPlus, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Increase $label", modifier = Modifier.size(16.dp), tint = ElectricLime)
        }
    }
}

@Composable
private fun SmartWorkoutGeneratorScreen(
    repository: ScalableExerciseRepository,
    onLaunchIds: (String, List<String>) -> Unit,
    onSavedToBuilder: () -> Unit
) {
    val searchIndex by repository.searchIndex.collectAsStateWithLifecycle()
    val globalMode by repository.globalLocationMode.collectAsStateWithLifecycle()

    var goal by remember { mutableStateOf("Fat Loss") }
    var durationMin by remember { mutableIntStateOf(30) }
    var difficulty by remember { mutableStateOf("beginner") }
    val selectedEquipment = remember { mutableStateListOf<String>() }
    val focusMuscles = remember { mutableStateListOf<String>() }
    var generatedPlan by remember { mutableStateOf<CustomWorkoutPlan?>(null) }

    val locString = when (globalMode) {
        HomeGymFilterMode.HOME -> "home"
        HomeGymFilterMode.GYM -> "gym"
        HomeGymFilterMode.ALL -> "all"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Smart Workout Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Assembles a balanced warmup + working sets + cooldown from ${searchIndex.size}+ exercises with instant Swap per movement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Goal", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Fat Loss", "Muscle Gain", "Strength", "Mobility & Core", "Athletic Conditioning")) { g ->
                            FilterChip(selected = goal == g, onClick = { goal = g }, label = { Text(g, fontSize = 12.sp) })
                        }
                    }

                    Text("Duration & Level", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(15, 30, 45, 60)) { m ->
                            FilterChip(selected = durationMin == m, onClick = { durationMin = m }, label = { Text("${m}m", fontSize = 12.sp, maxLines = 1, softWrap = false) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("beginner", "intermediate", "advanced", "all")) { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d.replaceFirstChar { it.uppercase() }, fontSize = 11.sp, maxLines = 1, softWrap = false) })
                        }
                    }

                    Text("Available Equipment (leave blank for any)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("none", "dumbbell", "barbell", "kettlebell", "band", "cable", "machine", "bench", "pull-up bar")) { eq ->
                            val sel = eq in selectedEquipment
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) selectedEquipment.remove(eq) else selectedEquipment.add(eq) },
                                label = { Text(eq.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Focus Muscles (optional)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("chest", "back", "shoulders", "biceps", "triceps", "core", "glutes", "quads", "hamstrings", "full_body")) { m ->
                            val sel = m in focusMuscles
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) focusMuscles.remove(m) else focusMuscles.add(m) },
                                label = { Text(m.replace("_", " ").replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                            )
                        }
                    }

                    FitLifePrimaryButton(
                        text = "Generate Balanced Workout",
                        onClick = {
                            generatedPlan = SmartWorkoutGenerator.generateWorkout(
                                index = repository.getAllIndexEntries(),
                                goal = goal,
                                location = locString,
                                selectedEquipment = selectedEquipment.toSet(),
                                durationMinutes = durationMin,
                                difficulty = difficulty,
                                focusMuscles = focusMuscles.toSet()
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("smart_generate_workout_btn")
                    )
                }
            }
        }

        val plan = generatedPlan
        if (plan != null) {
            item {
                FitLifeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ElectricLime)
                        Text(plan.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        plan.exercises.forEachIndexed { idx, item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${idx + 1}. ${item.exerciseName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        val target = if (item.isTimed) "${item.repsOrSeconds}s" else "${item.repsOrSeconds} reps"
                                        Text(
                                            "${item.sets} × $target • Rest ${item.restSeconds}s • ${item.category}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            val currentIds = plan.exercises.map { it.exerciseId }.toSet()
                                            val swapped = SmartWorkoutGenerator.findSmartSwap(
                                                current = item,
                                                index = repository.getAllIndexEntries(),
                                                locationMode = globalMode,
                                                excludeIds = currentIds
                                            )
                                            if (swapped != null) {
                                                val mutable = plan.exercises.toMutableList()
                                                mutable[idx] = swapped
                                                generatedPlan = plan.copy(exercises = mutable)
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("smart_swap_btn_$idx")
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap exercise", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Swap", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FitLifePrimaryButton(
                                text = "Start Player",
                                onClick = { onLaunchIds(plan.title, plan.exercises.map { it.exerciseId }) },
                                modifier = Modifier.weight(1f)
                            )
                            FitLifeOutlinedButton(
                                text = "Save Plan",
                                onClick = {
                                    repository.saveCustomWorkoutPlan(plan)
                                    onSavedToBuilder()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadyMadeProgramsScreen(
    repository: ScalableExerciseRepository,
    onLaunchIds: (String, List<String>) -> Unit,
    onCopyToBuilder: (CustomWorkoutPlan) -> Unit
) {
    val globalMode by repository.globalLocationMode.collectAsStateWithLifecycle()
    val programs = remember(globalMode) {
        SmartWorkoutGenerator.readyMadePrograms.filter { p ->
            when (globalMode) {
                HomeGymFilterMode.HOME -> p.location == "home" || p.location == "all"
                HomeGymFilterMode.GYM -> p.location == "gym" || p.location == "all"
                HomeGymFilterMode.ALL -> true
            }
        }
    }
    var expandedId by remember { mutableStateOf<String?>(programs.firstOrNull()?.id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Ready-Made 4–12 Week Programs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Assembled directly from the 1,135+ exercise library • Filtered by ${globalMode.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(programs, key = { it.id }) { prog ->
            val isExpanded = expandedId == prog.id
            FitLifeCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (isExpanded) null else prog.id },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prog.title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                            Text(prog.subtitle, style = MaterialTheme.typography.bodySmall, color = ElectricLime, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(
                            if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand"
                        )
                    }
                    Text(prog.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (isExpanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        prog.days.forEach { day ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${day.dayLabel}: ${day.focusTitle}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${day.exerciseIds.size} animated exercises", fontSize = 11.sp, color = ElectricCyan)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalButton(
                                            onClick = { onLaunchIds("${prog.title} • ${day.dayLabel}", day.exerciseIds) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = ElectricLime,
                                                contentColor = ElectricLimeOnPrimary
                                            )
                                        ) {
                                            Text("Start", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(
                                            onClick = {
                                                val allIdx = repository.getAllIndexEntries().associateBy { it.id }
                                                val items = day.exerciseIds.mapNotNull { eid ->
                                                    val e = allIdx[eid] ?: return@mapNotNull null
                                                    CustomWorkoutExerciseItem(
                                                        uid = UUID.randomUUID().toString().take(8),
                                                        exerciseId = e.id,
                                                        exerciseName = e.name,
                                                        category = e.category,
                                                        sets = 3,
                                                        repsOrSeconds = if (e.type == "timed") 40 else 12,
                                                        restSeconds = 60,
                                                        isTimed = e.type == "timed",
                                                        template = e.template,
                                                        equipmentProp = e.equipmentProp
                                                    )
                                                }
                                                onCopyToBuilder(
                                                    CustomWorkoutPlan(
                                                        id = "wk_${UUID.randomUUID().toString().take(8)}",
                                                        title = "${prog.title} - ${day.dayLabel}",
                                                        description = day.focusTitle,
                                                        location = prog.location,
                                                        estimatedMinutes = items.size * 5,
                                                        createdAtMillis = System.currentTimeMillis(),
                                                        exercises = items
                                                    )
                                                )
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.EditNote, contentDescription = "Copy to Builder", tint = ElectricCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
