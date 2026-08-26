package com.adityaverma.liftify.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.adityaverma.liftify.screens.home.HomeViewModel
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.ui.utils.UnitConverter
import com.adityaverma.liftify.workout.domain.model.Workout
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardTabScreen(
    viewModel: HomeViewModel,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.dashboardState.collectAsState()
    val isMetric = state.weightUnit == WeightUnit.KG
    val spacing = LiftifyDesignSystem.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Liftify", 
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                actions = {
                    IconButton(onClick = onHistoryClick) {
                        Icon(imageVector = Icons.Default.History, contentDescription = "History")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets.statusBars
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            item(key = "this_week_section") {
                Text(
                    text = "This Week",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    StatCard(
                        label = "Workouts",
                        value = state.weeklyWorkoutCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = "Volume",
                        value = UnitConverter.formatWeight(state.weeklyVolume, isMetric),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "progress_section") {
                Text(
                    text = "Progress",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        StatCard(
                            label = "Current Streak",
                            value = if (state.currentStreak == 1) "1 week" else "${state.currentStreak} weeks",
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Longest Streak",
                            value = if (state.longestStreak == 1) "1 week" else "${state.longestStreak} weeks",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        StatCard(
                            label = "Personal Records",
                            value = state.personalRecordsCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "recent_workout_section") {
                Text(
                    text = "Recent Workout",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                if (state.recentWorkout != null) {
                    RecentWorkoutCard(workout = state.recentWorkout!!, isMetric = isMetric)
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(modifier = Modifier.padding(spacing.md).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No workouts logged yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val spacing = LiftifyDesignSystem.spacing
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(spacing.md)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RecentWorkoutCard(workout: Workout, isMetric: Boolean) {
    val spacing = LiftifyDesignSystem.spacing
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(spacing.md)) {
            Text(workout.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(workout.date.format(dateFormatter), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(spacing.sm))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(UnitConverter.formatWeight(workout.totalVolume, isMetric), style = MaterialTheme.typography.bodyMedium)
                Text("${workout.totalSets} sets", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
