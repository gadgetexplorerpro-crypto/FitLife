package com.example

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.data.remote.FirestoreSyncRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.components.AiCoachBottomSheet
import com.example.ui.screens.*
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MintPrimaryDarkText
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.fitLifeAtmosphereBackground
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.FitLifeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class TopLevelDestination(
    val index: Int,
    val title: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        val launchIntent = intent
        setContent {
            val context = LocalContext.current
            val fitLifeViewModel: FitLifeViewModel = viewModel()
            var isAppReady by remember { mutableStateOf(false) }
            var preloadedProfile by remember { mutableStateOf<com.example.data.local.UserProfileEntity?>(null) }

            LaunchedEffect(Unit) {
                // Commit initial splash frames immediately so wmsSync-VRI[MainActivity]#2 completes well under 1000ms
                withFrameNanos { }
                withFrameNanos { }
                val startedAtMs = android.os.SystemClock.elapsedRealtime()
                val loadedProfile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    // Warm bundled TTF fonts off the main thread so Typeface creation never stalls UI sync
                    try {
                        androidx.core.content.res.ResourcesCompat.getFont(context, R.font.outfit)
                        androidx.core.content.res.ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
                        androidx.core.content.res.ResourcesCompat.getFont(context, R.font.inter)
                        androidx.core.content.res.ResourcesCompat.getFont(context, R.font.poppins)
                    } catch (_: Exception) {
                    }
                    // Open Room SQLite database & fetch persisted profile off the main thread
                    var dbProfile: com.example.data.local.UserProfileEntity? = null
                    try {
                        val db = com.example.data.local.FitLifeDatabase.getDatabase(context)
                        db.openHelper.writableDatabase
                        dbProfile = db.fitLifeDao().getUserProfileOnce()
                    } catch (_: Exception) {
                    }
                    try {
                        com.example.data.local.FitLifePrefs(context).onboardingSavedStep
                    } catch (_: Exception) {
                    }
                    try {
                        val catalogRepo = com.example.workout.catalog.ScalableExerciseRepository.getInstance(context)
                        catalogRepo.ensureIndexLoaded()
                    } catch (_: Exception) {
                    }
                    try {
                        Firebase.auth.currentUser
                        val databaseId = context.getString(R.string.firestore_database_id)
                        FirebaseFirestore.getInstance(databaseId)
                    } catch (_: Exception) {
                    }
                    configureAppCheck(context, launchIntent)
                    ReminderScheduler.ensureNotificationChannel(context)
                    registerDynamicAppShortcuts(context)
                    dbProfile
                }
                preloadedProfile = loadedProfile
                val elapsed = android.os.SystemClock.elapsedRealtime() - startedAtMs
                val remainingSplashMs = (340L - elapsed).coerceAtLeast(0L)
                if (remainingSplashMs > 0L) {
                    kotlinx.coroutines.delay(remainingSplashMs)
                }
                // Let any pending WindowManager surface transaction settle before heavy tree swap
                withFrameNanos { }
                isAppReady = true
            }

            if (!isAppReady) {
                com.example.ui.components.FitLifeAnimatedSplashScreen(
                    logoResId = R.drawable.img_fitlife_brand_logo
                )
                return@setContent
            }

            val liveProfile by fitLifeViewModel.userProfile.collectAsStateWithLifecycle()
            val isProfileHydrated by fitLifeViewModel.isProfileHydrated.collectAsStateWithLifecycle()
            val profile = if (!isProfileHydrated && preloadedProfile != null) {
                preloadedProfile!!
            } else {
                liveProfile
            }

            // Sync steps every time the app opens / resumes (after initial boot)
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, profile.onboardingCompleted, profile.isLoggedIn) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME && profile.onboardingCompleted && profile.isLoggedIn) {
                        fitLifeViewModel.refreshStepsOnAppOpen()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val useDarkTheme = when (profile.themeMode) {
                "Light" -> false
                "System" -> isSystemInDarkTheme()
                else -> true // Calm dark #0A0B0F default
            }

            val view = androidx.compose.ui.platform.LocalView.current
            var lastAppliedDarkBar by remember { mutableStateOf(true) }
            LaunchedEffect(useDarkTheme) {
                if (useDarkTheme != lastAppliedDarkBar) {
                    lastAppliedDarkBar = useDarkTheme
                    val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                    insetsController.isAppearanceLightStatusBars = !useDarkTheme
                    insetsController.isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            var requestedLoginPortalFromOnboarding by remember { mutableStateOf(false) }

            val habitSnapshot by fitLifeViewModel.habitSnapshot.collectAsStateWithLifecycle()
            val isAppLocked by fitLifeViewModel.isAppLocked.collectAsStateWithLifecycle()

            var lastAppliedSecureFlag by remember { mutableStateOf(false) }
            LaunchedEffect(habitSnapshot.privacy.hideInAppSwitcher) {
                val wantSecure = habitSnapshot.privacy.hideInAppSwitcher
                if (wantSecure != lastAppliedSecureFlag) {
                    lastAppliedSecureFlag = wantSecure
                    if (wantSecure) {
                        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }

            com.example.ui.theme.FitLifeResponsiveContainer {
                MyApplicationTheme(darkTheme = useDarkTheme) {
                    if (isAppLocked && habitSnapshot.privacy.appLockEnabled) {
                        AppLockGateOverlay(
                            privacy = habitSnapshot.privacy,
                            onVerifyPin = { pin -> fitLifeViewModel.verifyPinAndUnlock(pin) },
                            onBiometricUnlocked = { fitLifeViewModel.unlockAppViaBiometric() }
                        )
                    } else if (!profile.onboardingCompleted && !requestedLoginPortalFromOnboarding) {
                        OnboardingWizardScreen(
                            initialProfile = profile,
                            viewModel = fitLifeViewModel,
                            onFinishOnboarding = { _ ->
                                // OnboardingWizardScreen already invokes completeOnboardingAndSaveProfile(..., triggerFirstWorkout = true)
                            },
                            onAlreadyHaveAccount = {
                                requestedLoginPortalFromOnboarding = true
                            }
                        )
                    } else if (!profile.isLoggedIn) {
                        AuthAndLegalPortalScreen(viewModel = fitLifeViewModel)
                    } else {
                        val firebaseUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                            initialValue = Firebase.auth.currentUser
                        )
                        val activeUid = firebaseUser?.uid
                        if (activeUid != null) {
                            LaunchedEffect(activeUid) {
                                fitLifeViewModel.syncSignedInGoogleIdentityIfNeeded()
                            }
                            key(activeUid) {
                                val cloudSyncViewModel: CloudSyncViewModel = viewModel(
                                    key = activeUid,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                                "APPLICATION_KEY missing from CreationExtras"
                                            }
                                            val databaseId = app.getString(R.string.firestore_database_id)
                                            val db = FirebaseFirestore.getInstance(databaseId)
                                            CloudSyncViewModel(FirestoreSyncRepository(db), activeUid)
                                        }
                                    }
                                )
                                FitLifeRootApp(
                                    viewModel = fitLifeViewModel,
                                    cloudSyncViewModel = cloudSyncViewModel,
                                    initialShortcutAction = launchIntent?.getStringExtra("shortcut_action")
                                )
                            }
                        } else {
                            FitLifeRootApp(
                                viewModel = fitLifeViewModel,
                                cloudSyncViewModel = null,
                                initialShortcutAction = launchIntent?.getStringExtra("shortcut_action")
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun registerDynamicAppShortcuts(context: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
    try {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return
        val logFoodShortcut = ShortcutInfo.Builder(context, "shortcut_log_food")
            .setShortLabel("Log Food")
            .setLongLabel("Log Food in Diary")
            .setIcon(Icon.createWithResource(context, android.R.drawable.ic_menu_add))
            .setIntent(
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    putExtra("shortcut_action", "log_food")
                }
            )
            .build()

        val addWaterShortcut = ShortcutInfo.Builder(context, "shortcut_add_water")
            .setShortLabel("Add Water")
            .setLongLabel("Add +250 ml Water")
            .setIcon(Icon.createWithResource(context, android.R.drawable.ic_input_add))
            .setIntent(
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    putExtra("shortcut_action", "add_water_250")
                }
            )
            .build()

        val startWorkoutShortcut = ShortcutInfo.Builder(context, "shortcut_start_workout")
            .setShortLabel("Start Workout")
            .setLongLabel("Start Today's Workout")
            .setIcon(Icon.createWithResource(context, android.R.drawable.ic_media_play))
            .setIntent(
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    putExtra("shortcut_action", "start_workout")
                }
            )
            .build()

        shortcutManager.dynamicShortcuts = listOf(logFoodShortcut, addWaterShortcut, startWorkoutShortcut)
    } catch (_: Exception) {
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitLifeRootApp(
    viewModel: FitLifeViewModel,
    cloudSyncViewModel: CloudSyncViewModel? = null,
    initialShortcutAction: String? = null
) {
    val context = LocalContext.current
    val catalogRepo = remember(context) { com.example.workout.catalog.ScalableExerciseRepository.getInstance(context) }
    val globalLocationMode by catalogRepo.globalLocationMode.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedEpochDay.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(catalogRepo) {
        catalogRepo.ensureIndexLoaded()
    }

    val responsive = com.example.ui.theme.LocalFitLifeResponsive.current
    var currentTab by remember { mutableIntStateOf(0) }
    var showStepsScreen by remember { mutableStateOf(false) }
    var forceShowOnboarding by remember { mutableStateOf(false) }
    var showAiCoachSheet by remember { mutableStateOf(false) }
    var isFabVisible by remember { mutableStateOf(true) }

    val firebaseUser = Firebase.auth.currentUser
    val greetingDisplayName = com.example.data.repository.effectiveProfileDisplayName(
        profileName = profile.name,
        profileEmail = profile.email,
        firebaseDisplayName = firebaseUser?.displayName,
        firebaseEmail = firebaseUser?.email
    )

    LaunchedEffect(initialShortcutAction) {
        when (initialShortcutAction) {
            "log_food" -> currentTab = 1
            "start_workout" -> currentTab = 2
            "add_water_250" -> {
                viewModel.logWater(250, "Quick Shortcut (+250 ml)")
            }
        }
    }

    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10f) {
                    isFabVisible = false // Hide FAB while scrolling down
                } else if (available.y > 10f) {
                    isFabVisible = true  // Show FAB on scroll up
                }
                return Offset.Zero
            }
        }
    }

    val pendingFirstWorkoutTrigger by viewModel.pendingFirstWorkoutTrigger.collectAsStateWithLifecycle()
    val personalizedWeeklyPlan by viewModel.personalizedWeeklyPlan.collectAsStateWithLifecycle()
    var launchFirstWorkoutDay by remember { mutableStateOf<com.example.workout.catalog.PlannedDayWorkout?>(null) }

    LaunchedEffect(pendingFirstWorkoutTrigger, personalizedWeeklyPlan) {
        if (pendingFirstWorkoutTrigger && personalizedWeeklyPlan != null) {
            val plan = personalizedWeeklyPlan!!
            val todayIdx = com.example.workout.catalog.PersonalizedPlanEngine.todayMondayIndex()
            val today = plan.days.getOrElse(todayIdx) { plan.days.first() }
            val firstTrainingDay = if (today.isRestDay) {
                plan.days.firstOrNull { !it.isRestDay && it.exercises.isNotEmpty() } ?: today
            } else {
                today
            }
            launchFirstWorkoutDay = firstTrainingDay
            viewModel.consumePendingFirstWorkoutTrigger()
        }
    }

    val destinations = remember {
        listOf(
            TopLevelDestination(0, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelDestination(1, "Nutrition", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, "nav_nutrition"),
            TopLevelDestination(2, "Workouts", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workouts"),
            TopLevelDestination(3, "Trackers", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_wellness"),
            TopLevelDestination(4, "20 Tools", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calculators"),
            TopLevelDestination(5, "Progress", Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_analytics"),
            TopLevelDestination(6, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
            TopLevelDestination(7, "Quit", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_quit"),
            TopLevelDestination(8, "Grow", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph, "nav_grow"),
            TopLevelDestination(9, "Hubs", Icons.Rounded.Apps, Icons.Outlined.Apps, "nav_more")
        )
    }

    if (!profile.onboardingCompleted || forceShowOnboarding) {
        OnboardingWizardScreen(
            initialProfile = profile,
            viewModel = viewModel,
            onFinishOnboarding = { _ ->
                forceShowOnboarding = false
            }
        )
        return
    }

    if (showStepsScreen) {
        BackHandler { showStepsScreen = false }
    } else if (currentTab in listOf(3, 4, 7, 8, 9)) {
        BackHandler { currentTab = 0 }
    } else if (currentTab != 0) {
        BackHandler { currentTab = 0 }
    }

    val timeGreeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val formattedDate = remember(selectedDay) {
        val millis = TimeUnit.DAYS.toMillis(selectedDay)
        SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date(millis))
    }

    // Primary 5-tab flagship bottom bar: Home, Nutrition, Workout, Progress, Profile
    val bottomTabs = remember(destinations) {
        listOf(
            destinations[0], // Home
            destinations[1], // Nutrition
            destinations[2], // Workout
            destinations[5], // Progress
            destinations[6]  // Profile
        )
    }
    val railTabs = remember(destinations) {
        listOf(
            destinations[0], // Home
            destinations[1], // Nutrition
            destinations[2], // Workout
            destinations[5], // Progress
            destinations[7], // Quit
            destinations[8], // Grow
            destinations[6], // Profile
            destinations[9]  // Hubs
        )
    }

    val extColors = com.example.ui.theme.FitLifeTheme.colors

    Row(
        modifier = Modifier
            .fillMaxSize()
            .fitLifeAtmosphereBackground()
    ) {
        // Side NavigationRail on tablets/foldables (>= 768dp) or wide landscape
        if (responsive.useNavigationRail) {
            NavigationRail(
                containerColor = extColors.surfaceGlass,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = com.example.ui.theme.FitSurfaceLight,
                    border = BorderStroke(1.dp, extColors.accent.copy(alpha = 0.45f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(42.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_fitlife_brand_logo)
                            .size(144)
                            .crossfade(false)
                            .build(),
                        contentDescription = "FitLife Logo",
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                railTabs.forEach { dest ->
                    val isSelected = !showStepsScreen && (
                        currentTab == dest.index ||
                            (dest.index == 5 && (currentTab == 3 || currentTab == 4))
                        )
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = {
                            isFabVisible = true
                            showStepsScreen = false
                            currentTab = dest.index
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) dest.activeIcon else dest.inactiveIcon,
                                contentDescription = dest.title
                            )
                        },
                        label = {
                            Text(
                                text = dest.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = extColors.onAccent,
                            selectedTextColor = extColors.accentForText,
                            indicatorColor = extColors.accent,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(dest.tag)
                    )
                }
            }
            VerticalDivider(color = extColors.border)
        }

    Scaffold(
        modifier = Modifier
            .weight(1f)
            .nestedScroll(scrollConnection),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        topBar = {
            if (!showStepsScreen) {
                Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    title = {
                        // Editorial Header: emerald-halo brand logo + uppercase date eyebrow + Outfit user greeting
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (responsive.isSmallPhone) 9.dp else 12.dp),
                            modifier = Modifier.padding(start = 2.dp)
                        ) {
                            if (!responsive.useNavigationRail) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = com.example.ui.theme.FitSurfaceLight,
                                    border = BorderStroke(1.2.dp, extColors.accent.copy(alpha = 0.45f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(if (responsive.isSmallPhone) 32.dp else 36.dp)
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(R.drawable.img_fitlife_brand_logo)
                                            .size(128)
                                            .crossfade(false)
                                            .build(),
                                        contentDescription = "FitLife Logo",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                    )
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = formattedDate.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    color = extColors.accentForText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$timeGreeting, $greetingDisplayName",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = extColors.surfaceRaised.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, extColors.border),
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    ReminderScheduler.showImmediateNotification(
                                        context,
                                        997,
                                        "FitLife Smart Reminders",
                                        "Your step milestones, hydration, meal, and 6 PM walk check-in reminders are active."
                                    )
                                    viewModel.showBanner("Smart reminders active • Customize in Profile > Notifications")
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_bar_notifications_btn")
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(start = 4.dp, end = if (responsive.isSmallPhone) 6.dp else 12.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showStepsScreen = false
                                    currentTab = 6
                                }
                                .testTag("top_bar_profile_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = extColors.surfaceRaised,
                                border = BorderStroke(1.5.dp, extColors.accent.copy(alpha = 0.75f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = greetingDisplayName.trim().take(1).uppercase().ifBlank { "F" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = extColors.accentForText
                                    )
                                }
                            }
                        }
                    }
                )
                }
            }
        },
        bottomBar = {
            if (!responsive.useNavigationRail) {
                // Luxury Frosted Floating Pill Bottom Dock (64dp+ height + safe-area inset)
                val barOuterH = if (responsive.isSmallPhone) 8.dp else 14.dp
                val pillInnerH = if (responsive.isSmallPhone) 8.dp else 13.dp
                val labelFontSize = if (responsive.isSmallPhone || responsive.isHighFontScale) 10.sp else 11.sp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = barOuterH, vertical = if (responsive.isLandscapePhone) 4.dp else 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = extColors.surfaceGlass,
                        border = BorderStroke(
                            1.dp,
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(extColors.borderHighlight, extColors.border)
                            )
                        ),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .heightIn(min = 66.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (responsive.isSmallPhone) 4.dp else 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomTabs.forEach { dest ->
                                val isSelected = !showStepsScreen && (
                                    currentTab == dest.index ||
                                        (dest.index == 5 && currentTab in listOf(3, 4))
                                    )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            isFabVisible = true
                                            showStepsScreen = false
                                            currentTab = dest.index
                                        }
                                        .testTag(dest.tag),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(vertical = 3.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) com.example.ui.theme.FitLifeTheme.colors.accent else androidx.compose.ui.graphics.Color.Transparent,
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = pillInnerH),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) dest.activeIcon else dest.inactiveIcon,
                                                    contentDescription = dest.title,
                                                    tint = if (isSelected) com.example.ui.theme.FitLifeTheme.colors.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = dest.title,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = labelFontSize,
                                            lineHeight = (labelFontSize.value + 3f).sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) com.example.ui.theme.FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            AnimatedContent(
                targetState = Pair(showStepsScreen, currentTab),
                transitionSpec = {
                    fadeIn(androidx.compose.animation.core.tween(200)) togetherWith
                        fadeOut(androidx.compose.animation.core.tween(160))
                },
                label = "fitlife_screen_transition"
            ) { (isStepsExpanded, tab) ->
                val allowFullWidth = !isStepsExpanded && tab == 2 && responsive.useTwoPaneLayout
                val paneModifier = if (allowFullWidth) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = responsive.contentMaxWidth)
                }
                Box(modifier = paneModifier) {
                    if (isStepsExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .then(if (responsive.useNavigationRail) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            StepsDetailScreen(
                                viewModel = viewModel,
                                onBack = { showStepsScreen = false }
                            )
                        }
                    } else {
                        when (tab) {
                            0 -> HomeDashboardScreen(
                                viewModel = viewModel,
                                onNavigateToTab = { currentTab = it },
                                onOpenAiCoach = { showAiCoachSheet = true },
                                onOpenStepsScreen = { showStepsScreen = true }
                            )
                            1 -> NutritionHubScreen(viewModel = viewModel)
                            2 -> WorkoutsHubScreen(viewModel = viewModel)
                            3 -> WellnessTrackersHubScreen(viewModel = viewModel)
                            4 -> CalculatorsHubScreen(viewModel = viewModel)
                            5 -> AnalyticsAndAchievementsScreen(
                                viewModel = viewModel,
                                onOpenStepsScreen = { showStepsScreen = true }
                            )
                            6 -> ProfileAndSettingsScreen(
                                viewModel = viewModel,
                                cloudSyncViewModel = cloudSyncViewModel,
                                onNavigateToTab = { currentTab = it },
                                onOpenStepsScreen = { showStepsScreen = true }
                            )
                            7 -> QuitHabitsScreen(
                                viewModel = viewModel,
                                onOpenAiCoach = { showAiCoachSheet = true }
                            )
                            8 -> GrowHabitsScreen(
                                viewModel = viewModel
                            )
                            9 -> MoreHubScreen(
                                viewModel = viewModel,
                                onNavigateToTab = { currentTab = it },
                                onOpenAiCoach = { showAiCoachSheet = true },
                                onOpenStepsScreen = { showStepsScreen = true }
                            )
                        }
                    }
                }
            }

            // Auto-dismissing 3-second toast pill at the top (replaces permanent banners)
            androidx.compose.animation.AnimatedVisibility(
                visible = bannerMessage != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                bannerMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.6f)),
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MintPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Movable, edge-snapping AI Coach Orb (drag anywhere on screen; snaps to left/right safe edge)
            MovableAiCoachOrb(
                visible = isFabVisible,
                initialSnapRight = viewModel.prefs.aiOrbSnapRight,
                initialYFraction = viewModel.prefs.aiOrbYFraction,
                onPositionSaved = { snapRight, yFraction ->
                    viewModel.prefs.aiOrbSnapRight = snapRight
                    viewModel.prefs.aiOrbYFraction = yFraction
                },
                onOpenCoach = { showAiCoachSheet = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
    }

    if (showAiCoachSheet) {
        AiCoachBottomSheet(
            viewModel = viewModel,
            onDismiss = { showAiCoachSheet = false }
        )
    }

    launchFirstWorkoutDay?.let { firstDay ->
        val playlist = remember(firstDay, personalizedWeeklyPlan) {
            personalizedWeeklyPlan?.toAnimatedPlaylistForDay(firstDay) ?: emptyList()
        }
        if (playlist.isNotEmpty()) {
            com.example.workout.animation.WorkoutAnimationPlayerDialog(
                workoutTitle = firstDay.focusTitle,
                playlist = playlist,
                voiceCoachingInitiallyEnabled = viewModel.prefs.voiceCoachingEnabled,
                reducedMotionInitiallyEnabled = viewModel.prefs.reducedMotionEnabled,
                onVoiceCoachingToggled = { enabled -> viewModel.prefs.voiceCoachingEnabled = enabled },
                onWorkoutFinished = { durationMin, kcal, setsDone, summary ->
                    viewModel.startActiveWorkout(firstDay.focusTitle, "Personalized", playlist.firstOrNull()?.name ?: "Workout")
                    viewModel.finishAndSaveActiveWorkout("First workout ($setsDone sets, ~$kcal kcal, ${durationMin}m) • $summary")
                    launchFirstWorkoutDay = null
                },
                onDismiss = { launchFirstWorkoutDay = null }
            )
        } else {
            launchFirstWorkoutDay = null
        }
    }
}

@Composable
private fun MovableAiCoachOrb(
    visible: Boolean,
    initialSnapRight: Boolean,
    initialYFraction: Float,
    onPositionSaved: (snapRight: Boolean, yFraction: Float) -> Unit,
    onOpenCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val orbSizeDp = 48.dp
    val edgeMarginDp = 12.dp
    val orbSizePx = with(density) { orbSizeDp.toPx() }
    val marginPx = with(density) { edgeMarginDp.toPx() }

    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var orbCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var snapRight by remember { mutableStateOf(initialSnapRight) }
    var yFraction by remember { mutableFloatStateOf(initialYFraction.coerceIn(0f, 1f)) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var grabOffsetInOrb by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .onGloballyPositioned { containerCoords = it }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val minX = marginPx
        val maxX = (widthPx - orbSizePx - marginPx).coerceAtLeast(minX)
        val minY = marginPx
        val maxY = (heightPx - orbSizePx - marginPx).coerceAtLeast(minY)
        val usableHeight = (maxY - minY).coerceAtLeast(1f)

        val restedX = if (snapRight) maxX else minX
        val restedY = minY + yFraction * usableHeight

        val targetX = if (isDragging) dragOffsetX else restedX
        val targetY = if (isDragging) dragOffsetY else restedY

        val animatedX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = if (isDragging) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "ai_orb_x"
        )
        val animatedY by animateFloatAsState(
            targetValue = targetY,
            animationSpec = if (isDragging) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            },
            label = "ai_orb_y"
        )
        val dragScale by animateFloatAsState(
            targetValue = if (isDragging) 1.08f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "ai_orb_scale"
        )

        if (widthPx > 0f && heightPx > 0f) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (if (isDragging) dragOffsetX else animatedX).roundToInt(),
                            y = (if (isDragging) dragOffsetY else animatedY).roundToInt()
                        )
                    }
                    .size(orbSizeDp)
                    .onGloballyPositioned { orbCoords = it },
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = visible || isDragging,
                    enter = scaleIn(androidx.compose.animation.core.tween(180)) + fadeIn(androidx.compose.animation.core.tween(180)),
                    exit = scaleOut(androidx.compose.animation.core.tween(150)) + fadeOut(androidx.compose.animation.core.tween(150))
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(dragScale)
                            .clip(CircleShape)
                            .clickable {
                                if (!isDragging) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenCoach()
                                }
                            }
                            .pointerInput(widthPx, heightPx, orbSizePx, marginPx) {
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isDragging = true
                                        grabOffsetInOrb = startOffset
                                        dragOffsetX = restedX
                                        dragOffsetY = restedY
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val cCoords = containerCoords
                                        val oCoords = orbCoords
                                        if (cCoords != null && oCoords != null && cCoords.isAttached && oCoords.isAttached) {
                                            val pointerInContainer = cCoords.localPositionOf(oCoords, change.position)
                                            dragOffsetX = (pointerInContainer.x - grabOffsetInOrb.x).coerceIn(minX, maxX)
                                            dragOffsetY = (pointerInContainer.y - grabOffsetInOrb.y).coerceIn(minY, maxY)
                                        } else {
                                            dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(minX, maxX)
                                            dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(minY, maxY)
                                        }
                                    },
                                    onDragEnd = {
                                        val centerX = dragOffsetX + orbSizePx / 2f
                                        val nextSnapRight = centerX >= (widthPx / 2f)
                                        val nextFraction = ((dragOffsetY - minY) / usableHeight).coerceIn(0f, 1f)
                                        snapRight = nextSnapRight
                                        yFraction = nextFraction
                                        isDragging = false
                                        onPositionSaved(nextSnapRight, nextFraction)
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                    }
                                )
                            }
                            .testTag("ai_coach_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        com.example.ui.components.FitLifeBrandMiniBadge(
                            size = 40.dp,
                            showAiBadge = true,
                            highlighted = isDragging
                        )
                    }
                }
            }
        }
    }
}
