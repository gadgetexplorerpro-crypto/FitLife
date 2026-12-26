package com.example.workout.animation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Calm Full-Screen Guided Workout Player powered by the 60fps Workout Animation System.
 *
 * Distraction-free layout:
 * - Animation stage + big timer/rep counter + ONE clean Pause/Next control row.
 * - Extra options (Voice coaching, Playback speed, Camera angle, Show Form slow-mo, Mirror, Static poses)
 *   live cleanly inside a collapsible Options sheet triggered from the top-right Tune button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutAnimationPlayerDialog(
    workoutTitle: String,
    playlist: List<AnimatedExercise>,
    voiceCoachingInitiallyEnabled: Boolean,
    reducedMotionInitiallyEnabled: Boolean,
    onVoiceCoachingToggled: (Boolean) -> Unit,
    onWorkoutFinished: (durationMinutes: Int, estimatedCalories: Int, completedSets: Int, prSummary: String) -> Unit,
    onDismiss: () -> Unit
) {
    if (playlist.isEmpty()) {
        onDismiss()
        return
    }
    val context = LocalContext.current

    var exerciseIdx by remember { mutableIntStateOf(0) }
    var currentSet by remember { mutableIntStateOf(1) }
    var isPaused by remember { mutableStateOf(false) }
    var isResting by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var showControlsSheet by remember { mutableStateOf(false) }

    var voiceEnabled by remember { mutableStateOf(voiceCoachingInitiallyEnabled) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showFormMode by remember { mutableStateOf(false) }
    var mirrored by remember { mutableStateOf(false) }
    var reducedMotion by remember { mutableStateOf(reducedMotionInitiallyEnabled) }
    var showPlateCalculator by remember { mutableStateOf(false) }
    var selectedSetRpe by remember(exerciseIdx, currentSet) { mutableIntStateOf(0) }
    var rpeAdviceMessage by remember(exerciseIdx, currentSet) { mutableStateOf<String?>(null) }

    val currentExercise = playlist[exerciseIdx.coerceIn(0, playlist.lastIndex)]
    var currentViewAngle by remember(currentExercise.id) { mutableStateOf(currentExercise.animation.defaultView) }

    val totalSetsTarget = remember(playlist) { playlist.sumOf { it.defaultSets } }
    var completedSetsCount by remember { mutableIntStateOf(0) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var totalCaloriesAcc by remember { mutableFloatStateOf(0f) }

    var timedRemainingSec by remember(exerciseIdx, currentSet) {
        mutableIntStateOf(currentExercise.defaultRepsOrSeconds)
    }
    var syncedReps by remember(exerciseIdx, currentSet) { mutableIntStateOf(0) }
    var restRemainingSec by remember { mutableIntStateOf(currentExercise.restSeconds) }
    var restTotalSec by remember { mutableIntStateOf(currentExercise.restSeconds) }
    var cueIndex by remember(exerciseIdx, currentSet) { mutableIntStateOf(0) }

    val voiceCoach = rememberWorkoutVoiceCoach(enabled = voiceEnabled)
    KeepScreenAwakeEffect(keepAwake = !isCompleted && !isPaused)

    val nextExercisePreview = remember(exerciseIdx, currentSet, playlist) {
        if (currentSet < currentExercise.defaultSets) currentExercise
        else playlist.getOrNull(exerciseIdx + 1)
    }

    fun triggerFinishWorkout() {
        isCompleted = true
        isResting = false
        val cal = totalCaloriesAcc.roundToInt().coerceAtLeast(15)
        WorkoutHaptics.workoutComplete(context)
        voiceCoach.announceWorkoutComplete(cal)
    }

    fun advanceAfterSet() {
        completedSetsCount += 1
        WorkoutHaptics.setEnd(context)
        val hasMoreSets = currentSet < currentExercise.defaultSets
        val hasMoreExercises = exerciseIdx < playlist.lastIndex
        if (!hasMoreSets && !hasMoreExercises) {
            triggerFinishWorkout()
        } else {
            val nextEx = if (hasMoreSets) currentExercise else playlist[exerciseIdx + 1]
            restTotalSec = currentExercise.restSeconds.coerceAtLeast(15)
            restRemainingSec = restTotalSec
            isResting = true
            voiceCoach.announceRest(nextEx.name, restRemainingSec)
        }
    }

    fun startNextSetOrExercise() {
        isResting = false
        if (currentSet < currentExercise.defaultSets) {
            currentSet += 1
        } else if (exerciseIdx < playlist.lastIndex) {
            exerciseIdx += 1
            currentSet = 1
        } else {
            triggerFinishWorkout()
            return
        }
        val activeEx = playlist[exerciseIdx]
        timedRemainingSec = activeEx.defaultRepsOrSeconds
        syncedReps = 0
        WorkoutHaptics.setStart(context)
        voiceCoach.announceExerciseStart(activeEx.name, activeEx.formCues.firstOrNull())
    }

    LaunchedEffect(Unit) {
        WorkoutHaptics.setStart(context)
        delay(250L)
        voiceCoach.announceExerciseStart(currentExercise.name, currentExercise.formCues.firstOrNull())
    }

    LaunchedEffect(isPaused, isResting, isCompleted, exerciseIdx, currentSet) {
        if (isPaused || isCompleted) return@LaunchedEffect
        while (!isPaused && !isCompleted) {
            delay(1000L)
            totalElapsedSec += 1
            totalCaloriesAcc += (currentExercise.caloriesPerMinute / 60f)

            if (isResting) {
                if (restRemainingSec > 1) {
                    restRemainingSec -= 1
                    if (restRemainingSec <= 3) {
                        WorkoutHaptics.countdownTick(context)
                        voiceCoach.announceCountdown(restRemainingSec)
                    }
                } else {
                    startNextSetOrExercise()
                }
            } else {
                if (totalElapsedSec % 6 == 0 && currentExercise.formCues.isNotEmpty()) {
                    cueIndex = (cueIndex + 1) % currentExercise.formCues.size
                }
                if (currentExercise.type == ExerciseTrackingType.TIMED) {
                    if (timedRemainingSec > 1) {
                        timedRemainingSec -= 1
                        val half = currentExercise.defaultRepsOrSeconds / 2
                        if (timedRemainingSec == half && half >= 10) {
                            voiceCoach.announceHalfway(currentExercise.formCues.getOrNull(1))
                        } else if (timedRemainingSec in 1..5) {
                            WorkoutHaptics.countdownTick(context)
                            voiceCoach.announceCountdown(timedRemainingSec)
                        }
                    } else {
                        advanceAfterSet()
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true
        )
    ) {
        BackHandler { onDismiss() }

        // Force Dialog window into true edge-to-edge mode so statusBars/navigationBars/displayCutout insets
        // are always reported accurately and never overlap Pause / Done set buttons.
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                val controller = WindowCompat.getInsetsController(window, dialogView)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }

        FitLifeResponsiveContainer(
            modifier = Modifier
                .fillMaxSize()
                .background(FitBgDark)
        ) { responsive ->
            val playerIsLandscape = maxWidth > maxHeight && maxHeight < 540.dp
            val playerIsCompact = maxWidth < 360.dp || maxHeight < 600.dp
            val playerPadH = if (playerIsCompact) 12.dp else 20.dp
            val playerPadV = if (playerIsLandscape || playerIsCompact) 8.dp else 14.dp
            val stageMaxHeight = maxHeight
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val extraBottomGuard = if (navBarBottom < 12.dp) 24.dp else 12.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        start = playerPadH,
                        end = playerPadH,
                        top = playerPadV,
                        bottom = playerPadV + extraBottomGuard
                    ),
                verticalArrangement = Arrangement.spacedBy(if (playerIsLandscape || playerIsCompact) 8.dp else 12.dp)
            ) {
                // Minimal Top Bar: Close • Title/Set • Collapsible Options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(FitSurfaceDark)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close workout player",
                            tint = FitTextPrimaryDark
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = workoutTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FitTextPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCompleted) "Session complete" else "Exercise ${exerciseIdx + 1}/${playlist.size} • Set $currentSet/${currentExercise.defaultSets}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitTextSecondaryDark
                        )
                    }

                    IconButton(
                        onClick = { showControlsSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(FitSurfaceDark)
                            .testTag("player_controls_sheet_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Player options",
                            tint = if (showFormMode || mirrored || playbackSpeed != 1f) FitAccentLime else FitTextPrimaryDark
                        )
                    }
                }

                // Thin overall workout progress bar
                val overallProgress = (completedSetsCount.toFloat() / totalSetsTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { if (isCompleted) 1f else overallProgress },
                    color = FitAccentLime,
                    trackColor = FitSurfaceRaisedDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )

                AnimatedContent(
                    targetState = when {
                        isCompleted -> "COMPLETE"
                        isResting -> "REST"
                        else -> "ACTIVE"
                    },
                    label = "workout_player_mode",
                    modifier = Modifier.weight(1f)
                ) { mode ->
                    when (mode) {
                        "COMPLETE" -> {
                            val totalMin = (totalElapsedSec / 60).coerceAtLeast(1)
                            val kcal = totalCaloriesAcc.roundToInt().coerceAtLeast(25)
                            var badgePopped by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { badgePopped = true }
                            val badgeScale by animateFloatAsState(
                                targetValue = if (badgePopped) 1f else 0.35f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "player_complete_badge"
                            )
                            val confettiTransition = rememberInfiniteTransition(label = "player_confetti")
                            val confettiT by confettiTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 3200, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "player_confetti_t"
                            )
                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val palette = listOf(FitAccentLime, FitChartSecondary, FitWarning, FitTextPrimaryDark)
                                    for (i in 0 until 28) {
                                        val phase = (confettiT * (0.7f + (i % 4) * 0.14f) + (i % 10) / 10f) % 1f
                                        val y = phase * (size.height * 0.72f)
                                        val x = size.width * (((i * 31 + 11) % 100) / 100f) +
                                            kotlin.math.sin(phase * 12.0 + i).toFloat() * 18f
                                        val pSize = (5f + (i % 3) * 2f).dp.toPx()
                                        rotate(degrees = phase * 360f, pivot = Offset(x, y)) {
                                            drawRoundRect(
                                                color = palette[i % palette.size].copy(alpha = (1f - phase * 0.65f).coerceIn(0.15f, 0.9f)),
                                                topLeft = Offset(x, y),
                                                size = Size(pSize, pSize * 0.65f),
                                                cornerRadius = CornerRadius(2.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(if (playerIsCompact || playerIsLandscape) 12.dp else 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Spacer(Modifier.height(if (playerIsCompact || playerIsLandscape) 4.dp else 14.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = FitAccentLime.copy(alpha = 0.18f),
                                        border = BorderStroke(1.5.dp, FitAccentLime.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .size(if (playerIsCompact || playerIsLandscape) 60.dp else 76.dp)
                                            .scale(badgeScale)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.EmojiEvents,
                                                contentDescription = "Workout complete trophy",
                                                tint = FitAccentLime,
                                                modifier = Modifier.size(if (playerIsCompact || playerIsLandscape) 30.dp else 38.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Workout complete",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = FitTextPrimaryDark
                                        )
                                        Text(
                                            text = workoutTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FitTextSecondaryDark,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    FitLifeCard(
                                        containerColor = FitSurfaceDark,
                                        borderColor = FitBorderDark,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            CompletionStatCol(
                                                value = String.format(Locale.US, "%02d:%02d", totalElapsedSec / 60, totalElapsedSec % 60),
                                                label = "Time",
                                                accent = FitAccentLime
                                            )
                                            CompletionStatCol(
                                                value = "$kcal",
                                                label = "Calories",
                                                accent = FitTextPrimaryDark
                                            )
                                            CompletionStatCol(
                                                value = "$completedSetsCount",
                                                label = "Sets",
                                                accent = FitTextPrimaryDark
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                FitLifePrimaryButton(
                                    text = "Save workout",
                                    icon = Icons.Rounded.Check,
                                    onClick = {
                                        onWorkoutFinished(
                                            totalMin,
                                            kcal,
                                            completedSetsCount,
                                            "${playlist.size} exercises • $completedSetsCount sets"
                                        )
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("workout_complete_save_btn")
                                )
                            }
                            }
                        }

                        "REST" -> {
                            val restRingSize = if (playerIsLandscape || playerIsCompact) 112.dp else 156.dp
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (playerIsCompact) 12.dp else 16.dp)
                            ) {
                                Text(
                                    text = "Rest",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FitTextSecondaryDark
                                )

                                Box(
                                    modifier = Modifier.size(restRingSize),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        progress = { 1f },
                                        color = FitSurfaceRaisedDark,
                                        strokeWidth = 8.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    CircularProgressIndicator(
                                        progress = { (restRemainingSec.toFloat() / restTotalSec.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                        color = FitAccentLime,
                                        strokeWidth = 8.dp,
                                        trackColor = Color.Transparent,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${restRemainingSec}s",
                                            style = if (playerIsCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
                                            color = FitTextPrimaryDark
                                        )
                                        Text(
                                            text = "Breathe",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FitTextSecondaryDark
                                        )
                                    }
                                }

                                // Post-set effort check-in in plain English
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = rpeAdviceMessage ?: "How did that set feel?",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rpeAdviceMessage != null) FitAccentLime else FitTextSecondaryDark,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            6 to "Easy",
                                            8 to "Good",
                                            9 to "Hard",
                                            10 to "Max"
                                        ).forEach { (rpeVal, label) ->
                                            val chosen = selectedSetRpe == rpeVal
                                            PlayerOptionChip(
                                                text = label,
                                                active = chosen,
                                                onClick = {
                                                    selectedSetRpe = rpeVal
                                                    rpeAdviceMessage = when (rpeVal) {
                                                        6 -> "Felt light — try +2.5 kg or +2 reps next set."
                                                        8 -> "Right on target — stay steady."
                                                        9 -> "Strong push! Keep this weight next set."
                                                        else -> {
                                                            restRemainingSec += 15
                                                            restTotalSec += 15
                                                            "Max effort! Added +15s rest so you recover."
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FitLifeOutlinedButton(
                                        text = "-15s",
                                        onClick = {
                                            if (restRemainingSec > 16) {
                                                restRemainingSec -= 15
                                            } else {
                                                startNextSetOrExercise()
                                            }
                                        },
                                        borderColor = FitBorderDark,
                                        contentColor = FitTextPrimaryDark,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    FitLifeOutlinedButton(
                                        text = "+20s",
                                        onClick = {
                                            restRemainingSec += 20
                                            restTotalSec += 20
                                        },
                                        borderColor = FitBorderDark,
                                        contentColor = FitTextPrimaryDark,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    FitLifePrimaryButton(
                                        text = "Skip rest",
                                        onClick = { startNextSetOrExercise() },
                                        modifier = Modifier.weight(1.3f)
                                    )
                                }

                                if (nextExercisePreview != null) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = FitSurfaceDark,
                                        border = BorderStroke(1.dp, FitBorderDark),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 148.dp, max = (stageMaxHeight * 0.36f).coerceAtLeast(156.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Up next",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = FitTextSecondaryDark
                                                    )
                                                    Text(
                                                        text = nextExercisePreview.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = FitTextPrimaryDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (nextExercisePreview.type == ExerciseTrackingType.TIMED)
                                                        "${nextExercisePreview.defaultRepsOrSeconds}s"
                                                    else "${nextExercisePreview.defaultRepsOrSeconds} reps",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = FitAccentLime
                                                )
                                            }
                                            ExerciseAnimationView(
                                                exercise = nextExercisePreview,
                                                isPlaying = !isPaused,
                                                reducedMotion = reducedMotion,
                                                showPhaseOverlay = false,
                                                showBreathingCue = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // ACTIVE STAGE: Side-by-side on Landscape Phones; Animation <= 44% height on Portrait so Timer + Pause/Next are ALWAYS visible on 320x568!
                            val timerFontSize = if (playerIsCompact || playerIsLandscape) 38.sp else 54.sp
                            val animationPane: @Composable (Modifier) -> Unit = { animMod ->
                                Box(modifier = animMod) {
                                    ExerciseAnimationView(
                                        exercise = currentExercise,
                                        isPlaying = !isPaused,
                                        playbackSpeed = if (showFormMode) 0.45f else playbackSpeed,
                                        viewAngle = currentViewAngle,
                                        mirrored = mirrored,
                                        reducedMotion = reducedMotion,
                                        showPhaseOverlay = true,
                                        showBreathingCue = !playerIsCompact,
                                        onRepCompleted = { rep ->
                                            if (currentExercise.type == ExerciseTrackingType.REPS && !isPaused) {
                                                syncedReps = rep
                                                if (rep == currentExercise.defaultRepsOrSeconds / 2) {
                                                    voiceCoach.announceHalfway(currentExercise.formCues.getOrNull(1))
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            val controlsPane: @Composable (Modifier) -> Unit = { ctrlMod ->
                                Column(
                                    modifier = ctrlMod,
                                    verticalArrangement = Arrangement.spacedBy(if (playerIsCompact || playerIsLandscape) 8.dp else 12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = currentExercise.name,
                                            style = if (playerIsCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                            color = FitTextPrimaryDark,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(if (playerIsCompact) 2.dp else 6.dp))

                                        if (currentExercise.type == ExerciseTrackingType.TIMED) {
                                            Text(
                                                text = String.format(Locale.US, "00:%02d", timedRemainingSec),
                                                fontSize = timerFontSize,
                                                fontWeight = FontWeight.Bold,
                                                color = FitAccentLime,
                                                letterSpacing = (-1).sp
                                            )
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.Bottom,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "$syncedReps",
                                                    fontSize = timerFontSize,
                                                    fontWeight = FontWeight.Bold,
                                                    color = FitAccentLime
                                                )
                                                Text(
                                                    text = "/ ${currentExercise.defaultRepsOrSeconds} reps",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = FitTextSecondaryDark,
                                                    modifier = Modifier.padding(bottom = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Single Primary Control Row (Pause + Next/Done) — always pinned safely above bottom gesture bar!
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FitLifeOutlinedButton(
                                            text = if (isPaused) "Resume" else "Pause",
                                            icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            onClick = { isPaused = !isPaused },
                                            borderColor = FitBorderDark,
                                            contentColor = FitTextPrimaryDark,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                        )
                                        FitLifePrimaryButton(
                                            text = if (currentSet < currentExercise.defaultSets) "Next" else if (exerciseIdx < playlist.lastIndex) "Next" else "Finish",
                                            icon = Icons.Rounded.Check,
                                            onClick = { advanceAfterSet() },
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .heightIn(min = 52.dp)
                                        )
                                    }
                                }
                            }

                            if (playerIsLandscape) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    animationPane(
                                        Modifier
                                            .weight(0.50f)
                                            .fillMaxHeight()
                                    )
                                    controlsPane(
                                        Modifier
                                            .weight(0.50f)
                                            .fillMaxHeight()
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(if (playerIsCompact) 8.dp else 12.dp)
                                ) {
                                    // Proportional animation stage: generous on large phones (~48%), compact on 320x568 so timer + buttons always breathe
                                    animationPane(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(
                                                min = 160.dp,
                                                max = (stageMaxHeight * 0.48f).coerceAtLeast(170.dp)
                                            )
                                            .weight(0.56f)
                                    )
                                    controlsPane(
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(0.44f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Extra Controls Bottom Sheet (Voice, Speed, Camera Angle, Form Slow-Mo, Mirror, Static)
        if (showControlsSheet) {
            val responsive = LocalFitLifeResponsive.current
            ModalBottomSheet(
                onDismissRequest = { showControlsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = FitSurfaceDark,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = responsive.modalMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = responsive.screenPadding, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Player controls",
                            style = MaterialTheme.typography.titleLarge,
                            color = FitTextPrimaryDark
                        )
                        IconButton(
                            onClick = { showControlsSheet = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close player controls",
                                tint = FitTextPrimaryDark
                            )
                        }
                    }

                    // Playback Speed
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Animation speed",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitTextSecondaryDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.5f to "0.5x", 1.0f to "1x", 1.5f to "1.5x").forEach { (spd, label) ->
                                PlayerOptionChip(
                                    text = label,
                                    active = !showFormMode && playbackSpeed == spd,
                                    onClick = {
                                        showFormMode = false
                                        playbackSpeed = spd
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            PlayerOptionChip(
                                text = "Form 0.45x",
                                active = showFormMode,
                                onClick = { showFormMode = !showFormMode },
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }

                    // Camera View & Mirror
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Display",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitTextSecondaryDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerOptionChip(
                                text = if (currentViewAngle == CameraViewAngle.SIDE) "Side view" else "Front view",
                                active = currentViewAngle == CameraViewAngle.FRONT,
                                onClick = {
                                    currentViewAngle = if (currentViewAngle == CameraViewAngle.SIDE)
                                        CameraViewAngle.FRONT else CameraViewAngle.SIDE
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PlayerOptionChip(
                                text = "Mirror",
                                active = mirrored,
                                onClick = { mirrored = !mirrored },
                                modifier = Modifier.weight(1f)
                            )
                            PlayerOptionChip(
                                text = "Static poses",
                                active = reducedMotion,
                                onClick = { reducedMotion = !reducedMotion },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Voice Coaching Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("player_voice_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Voice coaching",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FitTextPrimaryDark
                            )
                            Text(
                                text = "Spoken cues and countdowns",
                                style = MaterialTheme.typography.labelSmall,
                                color = FitTextSecondaryDark
                            )
                        }
                        Switch(
                            checked = voiceEnabled,
                            onCheckedChange = {
                                voiceEnabled = it
                                onVoiceCoachingToggled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FitTextOnAccent,
                                checkedTrackColor = FitAccentLime
                            )
                        )
                    }

                    FitLifeOutlinedButton(
                        text = "Barbell Plate Calculator",
                        icon = Icons.Rounded.FitnessCenter,
                        onClick = {
                            showControlsSheet = false
                            showPlateCalculator = true
                        },
                        borderColor = FitBorderDark,
                        contentColor = FitTextPrimaryDark,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        if (showPlateCalculator) {
            com.example.workout.catalog.BarbellPlateCalculatorSheet(
                initialWeightKg = 60f,
                onDismiss = { showPlateCalculator = false }
            )
        }
    }
}

@Composable
private fun PlayerOptionChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) FitAccentLime else FitSurfaceRaisedDark,
        border = BorderStroke(1.dp, if (active) FitAccentLime else FitBorderDark),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (active) FitTextOnAccent else FitTextPrimaryDark,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompletionStatCol(value: String, label: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = FitTextSecondaryDark)
    }
}
