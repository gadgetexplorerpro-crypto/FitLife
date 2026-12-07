package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.remote.FirestoreSyncRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.FitLifeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

data class TopLevelDestination(
    val index: Int,
    val title: String,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannel(this)
        setContent {
            val fitLifeViewModel: FitLifeViewModel = viewModel()
            val profile by fitLifeViewModel.userProfile.collectAsStateWithLifecycle()
            val firebaseUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            val useDarkTheme = when (profile.themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                if (!profile.isLoggedIn) {
                    AuthAndLegalPortalScreen(viewModel = fitLifeViewModel)
                } else {
                    val activeUid = firebaseUser?.uid
                    if (activeUid != null) {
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
                                cloudSyncViewModel = cloudSyncViewModel
                            )
                        }
                    } else {
                        FitLifeRootApp(
                            viewModel = fitLifeViewModel,
                            cloudSyncViewModel = null
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitLifeRootApp(
    viewModel: FitLifeViewModel,
    cloudSyncViewModel: CloudSyncViewModel? = null
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var forceShowOnboarding by remember { mutableStateOf(false) }

    val destinations = remember {
        listOf(
            TopLevelDestination(0, "Home", Icons.Default.Dashboard, "nav_home"),
            TopLevelDestination(1, "Diet & Food", Icons.Default.RestaurantMenu, "nav_nutrition"),
            TopLevelDestination(2, "Workouts", Icons.Default.FitnessCenter, "nav_workouts"),
            TopLevelDestination(3, "Trackers", Icons.Default.Favorite, "nav_wellness"),
            TopLevelDestination(4, "20 Tools", Icons.Default.Calculate, "nav_calculators"),
            TopLevelDestination(5, "Analytics", Icons.Default.Insights, "nav_analytics"),
            TopLevelDestination(6, "Profile", Icons.Default.Person, "nav_profile")
        )
    }

    if (!profile.onboardingCompleted || forceShowOnboarding) {
        OnboardingWizardScreen(
            initialProfile = profile,
            onFinishOnboarding = { updatedProfile ->
                forceShowOnboarding = false
                viewModel.completeOnboardingAndSaveProfile(updatedProfile)
            }
        )
        return
    }

    if (currentTab != 0) {
        BackHandler {
            currentTab = 0
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Eco,
                            contentDescription = "FitLife Logo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                "FitLife",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${profile.dailyCalorieTarget} kcal target • ${profile.mainGoal}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { currentTab = 4 },
                        modifier = Modifier.testTag("top_bar_calculators_btn")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = "Health Calculators")
                    }
                    IconButton(
                        onClick = { currentTab = 6 },
                        modifier = Modifier.testTag("top_bar_profile_btn")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Profile & Reminders")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val bottomTabs = listOf(
                    destinations[0],
                    destinations[1],
                    destinations[2],
                    destinations[3],
                    destinations[5]
                )
                bottomTabs.forEach { dest ->
                    NavigationBarItem(
                        selected = currentTab == dest.index,
                        onClick = { currentTab = dest.index },
                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                        label = { Text(dest.title) },
                        modifier = Modifier.testTag(dest.tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = bannerMessage != null) {
                bannerMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearBanner() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    0 -> HomeDashboardScreen(
                        viewModel = viewModel,
                        onNavigateToTab = { currentTab = it }
                    )
                    1 -> NutritionHubScreen(viewModel = viewModel)
                    2 -> WorkoutsHubScreen(viewModel = viewModel)
                    3 -> WellnessTrackersHubScreen(viewModel = viewModel)
                    4 -> CalculatorsHubScreen(viewModel = viewModel)
                    5 -> AnalyticsAndAchievementsScreen(viewModel = viewModel)
                    6 -> ProfileAndSettingsScreen(
                        viewModel = viewModel,
                        cloudSyncViewModel = cloudSyncViewModel
                    )
                }
            }
        }
    }
}
