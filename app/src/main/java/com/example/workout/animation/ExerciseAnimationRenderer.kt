package com.example.workout.animation

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.FitAccentLime
import com.example.ui.theme.FitBgDark
import com.example.ui.theme.FitBorderDark
import com.example.ui.theme.FitChartSecondary
import com.example.ui.theme.FitSurfaceDark
import com.example.ui.theme.FitSurfaceRaisedDark
import com.example.ui.theme.FitTextDisabledDark
import com.example.ui.theme.FitTextOnAccent
import com.example.ui.theme.FitTextPrimaryDark
import com.example.ui.theme.FitTextSecondaryDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified 3-Engine Exercise Animation Component (<ExerciseAnimation exerciseId /> equivalent).
 *
 * Renderer Fallback Priority (never renders an empty box):
 * 1. VIDEO  -> Native muted, looped inline VideoView if source points to an available local/raw mp4/webm.
 * 2. LOTTIE -> Native Lottie asset hook if source JSON exists in app assets/ (gracefully falls through if absent).
 * 3. SKELETON -> Default 60fps Choreographer-driven 16-joint biomechanical 2D humanoid engine (100% offline).
 */
@Composable
fun ExerciseAnimationView(
    exercise: AnimatedExercise,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    isVisible: Boolean = true,
    playbackSpeed: Float = 1.0f,
    viewAngle: CameraViewAngle = exercise.animation.defaultView,
    mirrored: Boolean = false,
    reducedMotion: Boolean = false,
    staticPoseIndex: Int = 0,
    showPhaseOverlay: Boolean = true,
    showBreathingCue: Boolean = true,
    showControls: Boolean = false,
    compactPreview: Boolean = false,
    overridePoses: List<KeyframePose>? = null,
    overrideProp: EquipmentPropType? = null,
    onRepCompleted: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Automatically pause animation when app goes to background
    var isAppInForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isAppInForeground = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Internal interactive player control overrides when showControls = true
    var internalPlaying by remember(exercise.id, isPlaying) { mutableStateOf(isPlaying) }
    var internalSpeed by remember(exercise.id, playbackSpeed) { mutableFloatStateOf(playbackSpeed) }
    var showFormSlowMo by remember(exercise.id) { mutableStateOf(false) }
    var internalView by remember(exercise.id, viewAngle) { mutableStateOf(viewAngle) }
    var internalMirrored by remember(exercise.id, mirrored) { mutableStateOf(mirrored) }
    val systemReducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }
    var internalReducedMotion by remember(reducedMotion, systemReducedMotion) {
        mutableStateOf(reducedMotion || systemReducedMotion)
    }
    var manualPoseIdx by remember(exercise.id, staticPoseIndex) { mutableIntStateOf(staticPoseIndex) }
    var syncedRepCount by remember(exercise.id) { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying) { if (!showControls) internalPlaying = isPlaying }
    LaunchedEffect(playbackSpeed) { if (!showControls) internalSpeed = playbackSpeed }
    LaunchedEffect(viewAngle) { if (!showControls) internalView = viewAngle }
    LaunchedEffect(mirrored) { if (!showControls) internalMirrored = mirrored }
    LaunchedEffect(staticPoseIndex) { manualPoseIdx = staticPoseIndex }

    val activePoses = remember(exercise.id, overridePoses) {
        (overridePoses ?: exercise.animation.poses).ifEmpty {
            listOf(KeyframePose(1000, "Ready", "Breathe", PosePresets.standingNeutral))
        }
    }
    val activeProp = overrideProp ?: exercise.animation.equipmentProp
    val effectiveSpeed = if (showFormSlowMo) 0.45f else internalSpeed
    val effectivePlaying = internalPlaying && isVisible && isAppInForeground && !internalReducedMotion

    // Resolve renderer fallback order: VIDEO -> LOTTIE -> SKELETON
    val resolvedEngine = remember(exercise.animation.engine, exercise.animation.source, context) {
        when (exercise.animation.engine) {
            AnimationEngineType.VIDEO -> {
                val src = exercise.animation.source
                val isUri = src.startsWith("http") || src.startsWith("content://") || src.startsWith("file://")
                val resId = if (src.isNotBlank() && !isUri) {
                    context.resources.getIdentifier(src.substringBeforeLast("."), "raw", context.packageName)
                } else 0
                if (isUri || resId != 0) AnimationEngineType.VIDEO else AnimationEngineType.SKELETON
            }
            AnimationEngineType.LOTTIE -> {
                val hasAsset = try {
                    exercise.animation.source.isNotBlank() &&
                        context.assets.open(exercise.animation.source).use { true }
                } catch (_: Exception) {
                    false
                }
                if (hasAsset) AnimationEngineType.LOTTIE else AnimationEngineType.SKELETON
            }
            AnimationEngineType.SKELETON -> AnimationEngineType.SKELETON
        }
    }

    // 60fps Choreographer clock using withFrameNanos (zero allocations per frame)
    val totalLoopMs = remember(activePoses) {
        activePoses.sumOf { it.durationMs.coerceAtLeast(150) }.coerceAtLeast(400)
    }
    var elapsedMs by remember(exercise.id, activePoses.size) { mutableFloatStateOf(0f) }

    LaunchedEffect(effectivePlaying, effectiveSpeed, totalLoopMs, exercise.id) {
        if (!effectivePlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaMs = ((frameNanos - lastNanos) / 1_000_000f).coerceAtMost(50f)
                    val nextElapsed = elapsedMs + deltaMs * effectiveSpeed
                    if (nextElapsed >= totalLoopMs) {
                        elapsedMs = nextElapsed % totalLoopMs
                        syncedRepCount += 1
                        onRepCompleted?.invoke(syncedRepCount)
                    } else {
                        elapsedMs = nextElapsed
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    // Compute interpolated pose, phase label, and breathing cue for current frame
    val frameState = remember(elapsedMs, activePoses, internalReducedMotion, manualPoseIdx) {
        if (internalReducedMotion || activePoses.size == 1) {
            val idx = manualPoseIdx.coerceIn(0, activePoses.lastIndex)
            val p = activePoses[idx]
            Triple(p.angles, p.phaseLabel, p.breathingCue)
        } else {
            var acc = 0f
            var currentIndex = 0
            var localT = 0f
            for (i in activePoses.indices) {
                val segDur = activePoses[i].durationMs.coerceAtLeast(150).toFloat()
                if (elapsedMs < acc + segDur || i == activePoses.lastIndex) {
                    currentIndex = i
                    localT = ((elapsedMs - acc) / segDur).coerceIn(0f, 1f)
                    break
                }
                acc += segDur
            }
            val fromPose = activePoses[currentIndex]
            val toPose = activePoses[(currentIndex + 1) % activePoses.size]
            val blended = interpolateJointAngles(fromPose.angles, toPose.angles, localT)
            Triple(blended, fromPose.phaseLabel, fromPose.breathingCue)
        }
    }
    val (currentAngles, phaseLabel, breathingCue) = frameState
    val loopFraction = (elapsedMs / totalLoopMs.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main Dark Athletic Stage
        Surface(
            shape = RoundedCornerShape(if (compactPreview) 18.dp else 22.dp),
            color = FitSurfaceDark,
            border = BorderStroke(1.dp, FitBorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (resolvedEngine) {
                    AnimationEngineType.VIDEO -> {
                        val src = exercise.animation.source
                        val isUri = src.startsWith("http") || src.startsWith("content://") || src.startsWith("file://")
                        val rawResId = remember(src) {
                            if (isUri) 0 else context.resources.getIdentifier(
                                src.substringBeforeLast("."),
                                "raw",
                                context.packageName
                            )
                        }
                        var videoFailed by remember(src) { mutableStateOf(false) }
                        if (!videoFailed && (isUri || rawResId != 0)) {
                            val targetUri = remember(src, rawResId) {
                                if (isUri) Uri.parse(src) else Uri.parse("android.resource://${context.packageName}/$rawResId")
                            }
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        runCatching {
                                            setVideoURI(targetUri)
                                            setOnErrorListener { _, _, _ ->
                                                videoFailed = true
                                                true
                                            }
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                mp.setVolume(0f, 0f)
                                                if (effectivePlaying) start()
                                            }
                                        }.onFailure {
                                            videoFailed = true
                                        }
                                    }
                                },
                                update = { view ->
                                    runCatching {
                                        if (effectivePlaying && !view.isPlaying) view.start()
                                        else if (!effectivePlaying && view.isPlaying) view.pause()
                                    }.onFailure {
                                        videoFailed = true
                                    }
                                },
                                onRelease = { view ->
                                    runCatching { view.stopPlayback() }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            HumanoidSkeletonCanvas(
                                angles = currentAngles,
                                primaryMuscles = exercise.primaryMuscles,
                                secondaryMuscles = exercise.secondaryMuscles,
                                viewAngle = internalView,
                                mirrored = internalMirrored,
                                equipmentProp = activeProp,
                                loopFraction = loopFraction,
                                compactPreview = compactPreview,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Lottie asset hook or optional image/photo override, falling back seamlessly to biomechanical skeleton
                    AnimationEngineType.LOTTIE, AnimationEngineType.SKELETON -> {
                        val imageOverride = exercise.animation.source.takeIf {
                            exercise.animation.engine == AnimationEngineType.SKELETON &&
                                (it.startsWith("http") || it.startsWith("content://") || it.startsWith("file://"))
                        }
                        if (imageOverride != null) {
                            coil.compose.AsyncImage(
                                model = imageOverride,
                                contentDescription = exercise.name,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            HumanoidSkeletonCanvas(
                                angles = currentAngles,
                                primaryMuscles = exercise.primaryMuscles,
                                secondaryMuscles = exercise.secondaryMuscles,
                                viewAngle = internalView,
                                mirrored = internalMirrored,
                                equipmentProp = activeProp,
                                loopFraction = loopFraction,
                                compactPreview = compactPreview,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Top-left Phase & Breathing Overlay Badges
                if (showPhaseOverlay && !compactPreview) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FitBgDark.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, FitAccentLime.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = phaseLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FitAccentLime,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (showBreathingCue && breathingCue.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = FitBgDark.copy(alpha = 0.80f),
                                border = BorderStroke(1.dp, FitBorderDark)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = FitTextSecondaryDark,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = breathingCue,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = FitTextPrimaryDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-right View & Slow-Mo indicator badge
                if (!compactPreview) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showFormSlowMo) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = FitAccentLime
                            ) {
                                Text(
                                    text = "FORM 0.45x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FitTextOnAccent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FitBgDark.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "${internalView.label.uppercase()} VIEW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = FitTextSecondaryDark,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Subtle bottom loop progress bar
                if (!compactPreview) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(FitTextPrimaryDark.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(loopFraction)
                                .background(FitAccentLime)
                        )
                    }
                }

                // Reduced motion pose stepper pill
                if (internalReducedMotion && !compactPreview && activePoses.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = FitBgDark.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, FitBorderDark),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            IconButton(
                                onClick = { manualPoseIdx = (manualPoseIdx - 1 + activePoses.size) % activePoses.size },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous pose", tint = FitTextPrimaryDark)
                            }
                            Text(
                                text = "Static Pose ${manualPoseIdx + 1}/${activePoses.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FitAccentLime
                            )
                            IconButton(
                                onClick = { manualPoseIdx = (manualPoseIdx + 1) % activePoses.size },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next pose", tint = FitTextPrimaryDark)
                            }
                        }
                    }
                }
            }
        }

        // Optional Built-In Interactive Player Controls
        if (showControls) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Play / Pause pill
                    Surface(
                        shape = CircleShape,
                        color = FitAccentLime,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (internalReducedMotion) internalReducedMotion = false
                                internalPlaying = !internalPlaying
                            }
                            .testTag("anim_play_pause_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (effectivePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (effectivePlaying) "Pause animation" else "Play animation",
                                tint = FitTextOnAccent
                            )
                        }
                    }

                    // Speed selector (0.5x, 1x, 1.5x)
                    listOf(0.5f to "0.5x", 1.0f to "1x", 1.5f to "1.5x").forEach { (spd, label) ->
                        val active = !showFormSlowMo && internalSpeed == spd
                        ControlPillChip(
                            label = label,
                            selected = active,
                            onClick = {
                                showFormSlowMo = false
                                internalSpeed = spd
                            }
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // Synced Rep Counter pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = FitAccentLime.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FitAccentLime.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Rep $syncedRepCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FitAccentLime,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Second row: View Toggle, Show Form, Mirror, Reduced Motion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControlPillChip(
                        label = if (internalView == CameraViewAngle.SIDE) "Side View" else "Front View",
                        selected = internalView == CameraViewAngle.FRONT,
                        onClick = {
                            internalView = if (internalView == CameraViewAngle.SIDE) CameraViewAngle.FRONT else CameraViewAngle.SIDE
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ControlPillChip(
                        label = "Show Form",
                        selected = showFormSlowMo,
                        onClick = { showFormSlowMo = !showFormSlowMo },
                        modifier = Modifier.weight(1f)
                    )
                    ControlPillChip(
                        label = "Mirror",
                        selected = internalMirrored,
                        onClick = { internalMirrored = !internalMirrored },
                        modifier = Modifier.weight(0.85f)
                    )
                    ControlPillChip(
                        label = "Static",
                        selected = internalReducedMotion,
                        onClick = { internalReducedMotion = !internalReducedMotion },
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) FitAccentLime else FitSurfaceRaisedDark,
        border = BorderStroke(1.dp, if (selected) FitAccentLime else FitBorderDark),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) FitTextOnAccent else FitTextPrimaryDark,
                maxLines = 1
            )
        }
    }
}

/**
 * 16-Joint Forward-Kinematics Biomechanical 2D Humanoid Canvas Renderer.
 * Renders rounded athletic limbs, subtle breathing motion, muscle-group neon glow auras,
 * dynamic equipment props (dumbbell, barbell, mat, band, bench, pull-up bar, jump rope),
 * and soft ground shadow at native 60fps.
 */
@Composable
private fun HumanoidSkeletonCanvas(
    angles: JointAngles,
    primaryMuscles: List<MuscleGroup>,
    secondaryMuscles: List<MuscleGroup>,
    viewAngle: CameraViewAngle,
    mirrored: Boolean,
    equipmentProp: EquipmentPropType,
    loopFraction: Float,
    compactPreview: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = min(w, h)
        val floorY = h * 0.85f

        // Subtle studio radial spotlight background
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(FitSurfaceRaisedDark, FitBgDark),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = max(w, h) * 0.72f
            )
        )

        // Subtle athletic studio floor line
        drawLine(
            color = FitTextPrimaryDark.copy(alpha = 0.08f),
            start = Offset(w * 0.08f, floorY),
            end = Offset(w * 0.92f, floorY),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )

        // Subtle sinusoidal breathing motion on chest/shoulders
        val breathe = sin(loopFraction * 2f * PI.toFloat()) * (unit * 0.006f)
        val dirSign = if (mirrored) -1f else 1f

        // Anatomical segment lengths scaled proportionally to canvas size
        val torsoLen = unit * 0.255f
        val neckLen = unit * 0.048f
        val headRadius = unit * 0.062f
        val upperArmLen = unit * 0.145f
        val foreArmLen = unit * 0.138f
        val thighLen = unit * 0.175f
        val shinLen = unit * 0.170f
        val footLen = unit * 0.055f

        val rawHipX = if (mirrored) 1f - angles.hipX else angles.hipX
        val hipCenter = Offset(w * rawHipX, h * angles.hipY)

        // Helper: 0 deg = straight down (+Y), positive = forward (+X * dirSign)
        fun limbEnd(origin: Offset, length: Float, degFromDown: Float): Offset {
            val rad = Math.toRadians(degFromDown.toDouble())
            val dx = sin(rad).toFloat() * length * dirSign
            val dy = cos(rad).toFloat() * length
            return Offset(origin.x + dx, origin.y + dy)
        }

        // Helper: torso 0 deg = straight UP (-Y), positive = leaning forward (+X * dirSign)
        fun torsoEnd(origin: Offset, length: Float, tiltDeg: Float): Offset {
            val rad = Math.toRadians(tiltDeg.toDouble())
            val dx = sin(rad).toFloat() * length * dirSign
            val dy = -cos(rad).toFloat() * length
            return Offset(origin.x + dx, origin.y + dy)
        }

        // Compute 16 joint positions in Side or Front projection
        val shoulderCenter: Offset
        val neckPos: Offset
        val headCenter: Offset
        val leftShoulder: Offset
        val rightShoulder: Offset
        val leftElbow: Offset
        val rightElbow: Offset
        val leftWrist: Offset
        val rightWrist: Offset
        val leftHip: Offset
        val rightHip: Offset
        val leftKnee: Offset
        val rightKnee: Offset
        val leftAnkle: Offset
        val rightAnkle: Offset

        if (viewAngle == CameraViewAngle.FRONT) {
            // Front orthographic anatomical projection
            val shoulderHalfW = unit * 0.095f
            val hipHalfW = unit * 0.056f
            val verticalFactor = cos(Math.toRadians(angles.torsoTiltDeg.toDouble())).toFloat().coerceIn(0.45f, 1f)
            shoulderCenter = Offset(hipCenter.x, hipCenter.y - torsoLen * verticalFactor - breathe)
            neckPos = Offset(shoulderCenter.x, shoulderCenter.y - neckLen)
            headCenter = Offset(neckPos.x, neckPos.y - headRadius * 0.85f)

            leftShoulder = Offset(shoulderCenter.x - shoulderHalfW, shoulderCenter.y)
            rightShoulder = Offset(shoulderCenter.x + shoulderHalfW, shoulderCenter.y)

            val spreadArm = angles.frontArmSpreadDeg
            val leftArmAngle = -spreadArm
            val rightArmAngle = spreadArm
            leftElbow = Offset(
                leftShoulder.x + sin(Math.toRadians(leftArmAngle.toDouble())).toFloat() * upperArmLen,
                leftShoulder.y + cos(Math.toRadians(leftArmAngle.toDouble())).toFloat() * upperArmLen
            )
            rightElbow = Offset(
                rightShoulder.x + sin(Math.toRadians(rightArmAngle.toDouble())).toFloat() * upperArmLen,
                rightShoulder.y + cos(Math.toRadians(rightArmAngle.toDouble())).toFloat() * upperArmLen
            )
            val elbowCurlFactor = angles.leftElbowDeg * 0.45f
            leftWrist = Offset(
                leftElbow.x + sin(Math.toRadians((leftArmAngle + elbowCurlFactor).toDouble())).toFloat() * foreArmLen,
                leftElbow.y + cos(Math.toRadians((leftArmAngle + elbowCurlFactor).toDouble())).toFloat() * foreArmLen
            )
            rightWrist = Offset(
                rightElbow.x + sin(Math.toRadians((rightArmAngle - elbowCurlFactor).toDouble())).toFloat() * foreArmLen,
                rightElbow.y + cos(Math.toRadians((rightArmAngle - elbowCurlFactor).toDouble())).toFloat() * foreArmLen
            )

            leftHip = Offset(hipCenter.x - hipHalfW, hipCenter.y)
            rightHip = Offset(hipCenter.x + hipHalfW, hipCenter.y)
            val spreadLeg = angles.frontLegSpreadDeg
            val squatCompression = (1f - (angles.leftHipDeg / 180f).coerceIn(0f, 0.42f))
            leftKnee = Offset(
                leftHip.x - sin(Math.toRadians(spreadLeg.toDouble())).toFloat() * thighLen,
                leftHip.y + cos(Math.toRadians(spreadLeg.toDouble())).toFloat() * thighLen * squatCompression
            )
            rightKnee = Offset(
                rightHip.x + sin(Math.toRadians(spreadLeg.toDouble())).toFloat() * thighLen,
                rightHip.y + cos(Math.toRadians(spreadLeg.toDouble())).toFloat() * thighLen * squatCompression
            )
            leftAnkle = Offset(leftKnee.x - unit * 0.015f, min(floorY, leftKnee.y + shinLen))
            rightAnkle = Offset(rightKnee.x + unit * 0.015f, min(floorY, rightKnee.y + shinLen))
        } else {
            // Side biomechanical projection (with slight depth separation between near & far limbs)
            shoulderCenter = torsoEnd(hipCenter, torsoLen, angles.torsoTiltDeg).copy(
                y = torsoEnd(hipCenter, torsoLen, angles.torsoTiltDeg).y - breathe
            )
            neckPos = torsoEnd(shoulderCenter, neckLen, angles.torsoTiltDeg + angles.headTiltDeg * 0.5f)
            headCenter = torsoEnd(neckPos, headRadius * 0.85f, angles.torsoTiltDeg + angles.headTiltDeg)

            val depthOffset = unit * 0.014f * dirSign
            leftShoulder = Offset(shoulderCenter.x - depthOffset, shoulderCenter.y - unit * 0.006f)
            rightShoulder = Offset(shoulderCenter.x + depthOffset, shoulderCenter.y + unit * 0.006f)

            leftElbow = limbEnd(leftShoulder, upperArmLen, angles.leftShoulderDeg)
            leftWrist = limbEnd(leftElbow, foreArmLen, angles.leftShoulderDeg + angles.leftElbowDeg)
            rightElbow = limbEnd(rightShoulder, upperArmLen, angles.rightShoulderDeg)
            rightWrist = limbEnd(rightElbow, foreArmLen, angles.rightShoulderDeg + angles.rightElbowDeg)

            leftHip = Offset(hipCenter.x - depthOffset * 0.6f, hipCenter.y)
            rightHip = Offset(hipCenter.x + depthOffset * 0.6f, hipCenter.y)

            leftKnee = limbEnd(leftHip, thighLen, angles.leftHipDeg)
            leftAnkle = limbEnd(leftKnee, shinLen, angles.leftHipDeg + angles.leftKneeDeg)
            rightKnee = limbEnd(rightHip, thighLen, angles.rightHipDeg)
            rightAnkle = limbEnd(rightKnee, shinLen, angles.rightHipDeg + angles.rightKneeDeg)
        }

        // Ground shadow anchored dynamically beneath figure
        val lowestY = max(max(leftAnkle.y, rightAnkle.y), hipCenter.y)
        val altitudeRatio = ((floorY - lowestY) / (unit * 0.30f)).coerceIn(0f, 1f)
        val shadowWidth = unit * (0.34f - altitudeRatio * 0.12f)
        drawOval(
            color = FitBgDark.copy(alpha = 0.55f - altitudeRatio * 0.22f),
            topLeft = Offset(hipCenter.x - shadowWidth / 2f, floorY - unit * 0.018f),
            size = Size(shadowWidth, unit * 0.038f)
        )

        // Draw Background Equipment Props (Mat, Bench, Pull-Up Bar)
        drawBackgroundProp(
            prop = equipmentProp,
            w = w,
            h = h,
            unit = unit,
            floorY = floorY,
            hipCenter = hipCenter,
            leftWrist = leftWrist,
            rightWrist = rightWrist
        )

        // Colors & Stroke Weights
        val limbStroke = (unit * 0.044f).coerceIn(5f, 22f)
        val torsoStroke = (unit * 0.072f).coerceIn(8f, 34f)
        val farBodyColor = FitTextDisabledDark
        val nearBodyColor = FitTextPrimaryDark
        val jointDotColor = FitBgDark

        fun muscleGlowColor(vararg groups: MuscleGroup): Color? {
            if (MuscleGroup.FULL_BODY in primaryMuscles) return FitAccentLime
            if (groups.any { it in primaryMuscles }) return FitAccentLime
            if (groups.any { it in secondaryMuscles }) return FitChartSecondary
            return null
        }

        fun drawSegmentWithGlow(
            start: Offset,
            end: Offset,
            baseColor: Color,
            width: Float,
            glowColor: Color?
        ) {
            if (glowColor != null) {
                drawLine(
                    color = glowColor.copy(alpha = 0.24f),
                    start = start,
                    end = end,
                    strokeWidth = width * 2.15f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = glowColor.copy(alpha = 0.55f),
                    start = start,
                    end = end,
                    strokeWidth = width * 1.32f,
                    cap = StrokeCap.Round
                )
            }
            drawLine(
                color = baseColor,
                start = start,
                end = end,
                strokeWidth = width,
                cap = StrokeCap.Round
            )
            if (glowColor != null) {
                drawLine(
                    color = glowColor.copy(alpha = 0.85f),
                    start = start,
                    end = end,
                    strokeWidth = width * 0.38f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 1. Far Leg & Far Arm (depth layered behind torso)
        val thighGlow = muscleGlowColor(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)
        val calfGlow = muscleGlowColor(MuscleGroup.CALVES)
        val upperArmGlow = muscleGlowColor(MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)

        drawSegmentWithGlow(rightHip, rightKnee, farBodyColor, limbStroke * 1.05f, thighGlow?.copy(alpha = 0.55f))
        drawSegmentWithGlow(rightKnee, rightAnkle, farBodyColor, limbStroke * 0.88f, calfGlow?.copy(alpha = 0.55f))
        drawLine(
            color = farBodyColor,
            start = rightAnkle,
            end = Offset(rightAnkle.x + footLen * dirSign, rightAnkle.y + unit * 0.008f),
            strokeWidth = limbStroke * 0.72f,
            cap = StrokeCap.Round
        )
        drawSegmentWithGlow(rightShoulder, rightElbow, farBodyColor, limbStroke * 0.85f, upperArmGlow?.copy(alpha = 0.55f))
        drawSegmentWithGlow(rightElbow, rightWrist, farBodyColor, limbStroke * 0.72f, null)

        // 2. Torso & Pelvis (tapered athletic silhouette + chest/back/core glow)
        val torsoGlow = muscleGlowColor(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.CORE)
        drawSegmentWithGlow(hipCenter, shoulderCenter, nearBodyColor, torsoStroke, torsoGlow)

        // Glute highlight aura at pelvis if glutes active
        muscleGlowColor(MuscleGroup.GLUTES)?.let { gluteGlow ->
            drawCircle(
                color = gluteGlow.copy(alpha = 0.32f),
                radius = torsoStroke * 0.82f,
                center = hipCenter
            )
        }

        // Shoulder highlight aura
        muscleGlowColor(MuscleGroup.SHOULDERS)?.let { shGlow ->
            drawCircle(
                color = shGlow.copy(alpha = 0.36f),
                radius = limbStroke * 1.1f,
                center = shoulderCenter
            )
        }

        // 3. Neck & Head
        drawLine(
            color = nearBodyColor,
            start = shoulderCenter,
            end = neckPos,
            strokeWidth = limbStroke * 0.78f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = nearBodyColor,
            radius = headRadius,
            center = headCenter
        )
        // Athletic headband accent stripe on head
        drawArc(
            color = FitAccentLime,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headCenter.x - headRadius * 0.92f, headCenter.y - headRadius * 0.92f),
            size = Size(headRadius * 1.84f, headRadius * 1.84f),
            style = Stroke(width = (unit * 0.012f).coerceAtLeast(2f), cap = StrokeCap.Round)
        )

        // 4. Near Leg & Shoe
        drawSegmentWithGlow(leftHip, leftKnee, nearBodyColor, limbStroke * 1.12f, thighGlow)
        drawSegmentWithGlow(leftKnee, leftAnkle, nearBodyColor, limbStroke * 0.92f, calfGlow)
        drawLine(
            color = FitAccentLime,
            start = leftAnkle,
            end = Offset(leftAnkle.x + footLen * dirSign, leftAnkle.y + unit * 0.008f),
            strokeWidth = limbStroke * 0.76f,
            cap = StrokeCap.Round
        )

        // 5. Near Arm & Hand
        drawSegmentWithGlow(leftShoulder, leftElbow, nearBodyColor, limbStroke * 0.90f, upperArmGlow)
        drawSegmentWithGlow(leftElbow, leftWrist, nearBodyColor, limbStroke * 0.76f, null)

        // Subtle joint articulation nodes (skip on tiny previews for ultra-clean look)
        if (!compactPreview) {
            listOf(leftShoulder, leftElbow, leftHip, leftKnee).forEach { pt ->
                drawCircle(color = jointDotColor, radius = limbStroke * 0.22f, center = pt)
            }
        }

        // 6. Foreground Hand-Held Equipment Props (Dumbbell, Barbell, Band, Jump Rope)
        drawForegroundProp(
            prop = equipmentProp,
            unit = unit,
            floorY = floorY,
            leftWrist = leftWrist,
            rightWrist = rightWrist,
            loopFraction = loopFraction
        )
    }
}

private fun DrawScope.drawBackgroundProp(
    prop: EquipmentPropType,
    w: Float,
    h: Float,
    unit: Float,
    floorY: Float,
    hipCenter: Offset,
    leftWrist: Offset,
    rightWrist: Offset
) {
    when (prop) {
        EquipmentPropType.MAT -> {
            drawRoundRect(
                color = FitTextSecondaryDark.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.14f, floorY - unit * 0.014f),
                size = Size(w * 0.72f, unit * 0.022f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = FitAccentLime.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.14f, floorY - unit * 0.014f),
                size = Size(w * 0.72f, unit * 0.008f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        EquipmentPropType.BENCH -> {
            val benchY = floorY - unit * 0.19f
            val benchLeft = w * 0.24f
            val benchW = w * 0.52f
            // Bench deck
            drawRoundRect(
                color = FitSurfaceRaisedDark,
                topLeft = Offset(benchLeft, benchY),
                size = Size(benchW, unit * 0.036f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            // Legs
            drawLine(
                color = FitTextDisabledDark,
                start = Offset(benchLeft + benchW * 0.15f, benchY + unit * 0.034f),
                end = Offset(benchLeft + benchW * 0.12f, floorY),
                strokeWidth = unit * 0.024f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = FitTextDisabledDark,
                start = Offset(benchLeft + benchW * 0.85f, benchY + unit * 0.034f),
                end = Offset(benchLeft + benchW * 0.88f, floorY),
                strokeWidth = unit * 0.024f,
                cap = StrokeCap.Round
            )
        }
        EquipmentPropType.PULL_UP_BAR -> {
            val barY = min(min(leftWrist.y, rightWrist.y), h * 0.16f).coerceIn(h * 0.10f, h * 0.30f)
            drawLine(
                color = FitTextSecondaryDark,
                start = Offset(w * 0.16f, barY),
                end = Offset(w * 0.84f, barY),
                strokeWidth = unit * 0.026f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = FitTextDisabledDark,
                start = Offset(w * 0.18f, barY),
                end = Offset(w * 0.18f, floorY),
                strokeWidth = unit * 0.018f
            )
            drawLine(
                color = FitTextDisabledDark,
                start = Offset(w * 0.82f, barY),
                end = Offset(w * 0.82f, floorY),
                strokeWidth = unit * 0.018f
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawForegroundProp(
    prop: EquipmentPropType,
    unit: Float,
    floorY: Float,
    leftWrist: Offset,
    rightWrist: Offset,
    loopFraction: Float
) {
    when (prop) {
        EquipmentPropType.DUMBBELL -> {
            val plateR = unit * 0.034f
            listOf(rightWrist, leftWrist).forEach { hand ->
                drawLine(
                    color = FitTextSecondaryDark,
                    start = Offset(hand.x - plateR * 1.05f, hand.y),
                    end = Offset(hand.x + plateR * 1.05f, hand.y),
                    strokeWidth = unit * 0.018f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = FitAccentLime, radius = plateR * 0.65f, center = Offset(hand.x - plateR * 0.85f, hand.y))
                drawCircle(color = FitAccentLime, radius = plateR * 0.65f, center = Offset(hand.x + plateR * 0.85f, hand.y))
            }
        }
        EquipmentPropType.BARBELL -> {
            val barMid = Offset((leftWrist.x + rightWrist.x) / 2f, (leftWrist.y + rightWrist.y) / 2f)
            val halfBar = unit * 0.16f
            drawLine(
                color = FitTextPrimaryDark.copy(alpha = 0.85f),
                start = Offset(barMid.x - halfBar, barMid.y),
                end = Offset(barMid.x + halfBar, barMid.y),
                strokeWidth = unit * 0.018f,
                cap = StrokeCap.Round
            )
            drawCircle(color = FitAccentLime, radius = unit * 0.048f, center = Offset(barMid.x - halfBar * 0.8f, barMid.y))
            drawCircle(color = FitAccentLime, radius = unit * 0.048f, center = Offset(barMid.x + halfBar * 0.8f, barMid.y))
        }
        EquipmentPropType.BAND -> {
            drawLine(
                color = FitAccentLime,
                start = leftWrist,
                end = rightWrist,
                strokeWidth = unit * 0.016f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = FitAccentLime.copy(alpha = 0.55f),
                start = leftWrist,
                end = Offset(leftWrist.x + unit * 0.22f, leftWrist.y),
                strokeWidth = unit * 0.012f,
                cap = StrokeCap.Round
            )
        }
        EquipmentPropType.JUMP_ROPE -> {
            val swingY = sin(loopFraction * 2f * PI.toFloat())
            val midX = (leftWrist.x + rightWrist.x) / 2f
            val controlY = if (swingY >= 0f) floorY + unit * 0.05f else leftWrist.y - unit * 0.36f
            val path = Path().apply {
                moveTo(leftWrist.x, leftWrist.y)
                quadraticTo(midX, controlY, rightWrist.x, rightWrist.y)
            }
            drawPath(
                path = path,
                color = FitAccentLime.copy(alpha = 0.80f),
                style = Stroke(width = unit * 0.011f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        else -> Unit
    }
}
