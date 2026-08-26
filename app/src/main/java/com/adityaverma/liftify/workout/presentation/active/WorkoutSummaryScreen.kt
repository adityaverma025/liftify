package com.adityaverma.liftify.workout.presentation.active

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adityaverma.liftify.ui.components.LiftifyPrimaryButton
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.pr.PersonalRecord
import com.adityaverma.liftify.workout.domain.pr.PersonalRecordCalculator
import com.adityaverma.liftify.workout.domain.pr.PersonalRecordType
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import com.adityaverma.liftify.workout.domain.streak.WorkoutStreakCalculator
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WorkoutSummaryScreen(
    workoutId: String,
    workoutRepository: WorkoutRepository,
    onDoneClick: () -> Unit
) {
    var workout by remember { mutableStateOf<Workout?>(null) }
    val workouts by workoutRepository.getWorkouts().collectAsState(initial = emptyList())
    val spacing = LiftifyDesignSystem.spacing
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy 'at' HH:mm", Locale.getDefault())
    }

    LaunchedEffect(workoutId) {
        workout = workoutRepository.getWorkoutById(workoutId)
    }

    val workoutNumber = remember(workout, workouts) {
        workout?.let { currentWorkout ->
            val index = workouts.sortedBy { it.date }.indexOfFirst { it.id == currentWorkout.id }
            when {
                index >= 0 -> index + 1
                workouts.isNotEmpty() -> workouts.size
                else -> 1
            }
        } ?: 1
    }

    val completionTitle = if (workoutNumber == 1) {
        "Congratulations! You've completed your first workout!"
    } else {
        "Workout Complete"
    }

    val newPRs = remember(workout, workouts) {
        if (workout == null) emptyList<PersonalRecord>()
        else {
            val allPRs = PersonalRecordCalculator.calculate(workouts)
            allPRs.flatMap { it.records }.filter { it.workoutId == workout?.id }
        }
    }

    val streak = remember(workout, workouts) {
        if (workout == null) 0
        else WorkoutStreakCalculator.calculate(workouts, workout!!.date.toLocalDate()).currentStreak
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding().padding(spacing.md)) {
                LiftifyPrimaryButton(text = "Done", onClick = onDoneClick)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp).padding(bottom = spacing.md),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    
                    Text(
                        text = completionTitle,
                        style = if (workoutNumber == 1) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(spacing.sm))

                    Text(
                        text = "Workout #$workoutNumber",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            workout?.let { w ->
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        WorkoutDateTimeDetail(value = w.date.format(dateFormatter))
                        
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    SummaryStat(label = "Duration", value = formatDurationSummary(w.durationSeconds))
                                    SummaryStat(label = "Exercises", value = w.exercises.size.toString())
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    SummaryStat(label = "Sets", value = w.totalSets.toString())
                                    SummaryStat(label = "Volume", value = "${formatVolume(w.totalVolume)} kg")
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    SummaryStat(
                                        label = "Current Streak", 
                                        value = if (streak == 1) "1 week" else "$streak weeks"
                                    )
                                }
                            }
                        }
                    }
                }

                if (newPRs.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Text(
                                text = "New Personal Records!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            newPRs.forEach { pr ->
                                PRItem(pr = pr)
                                Spacer(modifier = Modifier.height(spacing.xs))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PRItem(pr: PersonalRecord) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.padding(LiftifyDesignSystem.spacing.md).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(pr.exerciseName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(formatPRType(pr.type), style = MaterialTheme.typography.labelSmall)
            }
            Text(
                text = "${formatValue(pr.value, pr.type)} ${if (pr.type == PersonalRecordType.REP_COUNT) "reps" else "kg"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatPRType(type: PersonalRecordType): String = when (type) {
    PersonalRecordType.MAX_WEIGHT -> "Max Weight"
    PersonalRecordType.REP_COUNT -> "Max Reps"
    PersonalRecordType.SET_VOLUME -> "Best Set Volume"
    PersonalRecordType.ESTIMATED_ONE_RM -> "Estimated 1RM"
}

private fun formatValue(value: Double, type: PersonalRecordType): String {
    return if (type == PersonalRecordType.REP_COUNT) value.toInt().toString()
    else if (value % 1.0 == 0.0) value.toInt().toString()
    else value.toString()
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WorkoutDateTimeDetail(value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Workout Date/Time",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatDurationSummary(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

private fun formatVolume(volume: Double): String {
    return if (volume % 1.0 == 0.0) {
        volume.toInt().toString()
    } else {
        volume.toString()
    }
}

