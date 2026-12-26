package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FitLifeBrandMiniBadge
import com.example.ui.components.FitLifeCard
import com.example.ui.theme.FitLifeTheme
import com.example.ui.theme.LocalFitLifeResponsive
import com.example.viewmodel.FitLifeViewModel
import java.util.Locale

@Composable
fun MoreHubScreen(
    viewModel: FitLifeViewModel,
    onNavigateToTab: (Int) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenStepsScreen: () -> Unit
) {
    val responsive = LocalFitLifeResponsive.current
    val snapshot by viewModel.habitSnapshot.collectAsStateWithLifecycle()
    val lifeScore by viewModel.lifeScoreToday.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val todayDiary by viewModel.todayDiaryEntries.collectAsStateWithLifecycle()
    val eatenKcal = todayDiary.sumOf { it.calories }
    val proteinG = todayDiary.sumOf { it.proteinG }.toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("more_hub_screen"),
        contentPadding = PaddingValues(
            start = responsive.screenPadding,
            end = responsive.screenPadding,
            top = 12.dp,
            bottom = responsive.bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(responsive.sectionGap)
    ) {
        // Spotlight Grid: Primary Food & Nutrition + Progress & Analytics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "NUTRITION & INSIGHTS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FitLifeTheme.colors.accentForText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitLifeCard(
                        onClick = { onNavigateToTab(1) },
                        raised = true,
                        selected = true,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("more_open_food_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FitLifeTheme.colors.accent,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Restaurant,
                                    contentDescription = "Food & Nutrition",
                                    tint = FitLifeTheme.colors.onAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Food & Nutrition",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${String.format(Locale.US, "%,d", eatenKcal)} / ${String.format(Locale.US, "%,d", profile.dailyCalorieTarget)} kcal • ${proteinG}g P",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitLifeTheme.colors.accentForText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FitLifeCard(
                        onClick = { onNavigateToTab(5) },
                        raised = true,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("more_open_progress_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FitLifeTheme.colors.accentGlow,
                            border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.4f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Insights,
                                    contentDescription = "Progress & Charts",
                                    tint = FitLifeTheme.colors.accentForText,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Progress & Charts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Life Score ${lifeScore.totalScore}/100 • Streaks & Badges",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Grouped Health & Body Tools
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "TRACKERS & HEALTH TOOLS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FitLifeCard {
                    MoreDestinationRow(
                        icon = Icons.Rounded.DirectionsWalk,
                        title = "Steps & Hourly Activity",
                        subtitle = "Live sensor step tracker & distance breakdown",
                        testTag = "more_open_steps_btn",
                        onClick = onOpenStepsScreen
                    )
                    HorizontalDivider(color = FitLifeTheme.colors.border)
                    MoreDestinationRow(
                        icon = Icons.Rounded.Favorite,
                        title = "Wellness & Body Trackers",
                        subtitle = "Weight trend, body measurements, fasting & sleep",
                        testTag = "more_open_trackers_btn",
                        onClick = { onNavigateToTab(3) }
                    )
                    HorizontalDivider(color = FitLifeTheme.colors.border)
                    MoreDestinationRow(
                        icon = Icons.Rounded.Calculate,
                        title = "20 Health Calculators",
                        subtitle = "BMR, TDEE, BMI, body fat, water & macro tools",
                        testTag = "more_open_calculators_btn",
                        onClick = { onNavigateToTab(4) }
                    )
                }
            }
        }

        // Coach & Privacy Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "COACH & PRIVACY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FitLifeCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenAiCoach)
                            .padding(vertical = 8.dp)
                            .testTag("more_open_coach_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FitLifeBrandMiniBadge(
                            size = 40.dp,
                            showAiBadge = true
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("FitLife AI Coach", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "24/7 workouts, meals, triggers & urge rescue support",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "FitLife AI Coach",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = FitLifeTheme.colors.border)
                    MoreDestinationRow(
                        icon = Icons.Rounded.Security,
                        title = "Profile, Privacy & App Lock",
                        subtitle = "${if (snapshot.privacy.appLockEnabled) "App Lock Active" else "App Lock Off"} • PIN, biometrics & data controls",
                        testTag = "more_open_profile_btn",
                        onClick = { onNavigateToTab(6) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreDestinationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = FitLifeTheme.colors.accentGlow,
            border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.35f)),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FitLifeTheme.colors.accentForText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
