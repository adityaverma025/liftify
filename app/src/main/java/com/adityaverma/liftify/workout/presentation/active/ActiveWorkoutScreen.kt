package com.adityaverma.liftify.workout.presentation.active

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.adityaverma.liftify.ui.components.LiftifyPrimaryButton
import com.adityaverma.liftify.ui.components.LiftifyTextField
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet

@Composable
fun ActiveWorkoutScreen(
    viewModel: WorkoutViewModel,
    onFinishWorkout: (String) -> Unit,
    onAddExerciseClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val spacing = LiftifyDesignSystem.spacing
    var showRestTimerPanel by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.isActive) {
        onBackClick()
    }

    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) {
            if (uiState.finishedWorkoutId != null) {
                onFinishWorkout(uiState.finishedWorkoutId!!)
            } else {
                onBackClick()
                viewModel.resetState(context)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.padding(end = spacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Text(
                        text = uiState.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { showRestTimerPanel = true }) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Rest Timer",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier.widthIn(min = 80.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = formatDuration(uiState.durationSeconds),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (uiState.isRestTimerActive || uiState.isRestTimerFinished) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.sm)
                            .background(
                                if (uiState.isRestTimerFinished) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.shapes.small
                            )
                            .padding(spacing.sm)
                            .clickable { showRestTimerPanel = true },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.isRestTimerFinished) "Rest Complete!" else "Rest Timer: ${uiState.restSecondsRemaining}s",
                            color = if (uiState.isRestTimerFinished) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(spacing.sm))
                        IconButton(
                            onClick = { viewModel.stopRestTimer(context) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = if (uiState.isRestTimerFinished) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding().padding(spacing.md)) {
                LiftifyPrimaryButton(
                    text = "Finish Workout",
                    enabled = uiState.exercises.isNotEmpty(),
                    onClick = { viewModel.finishWorkout(context) }
                )
            }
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
            items(uiState.exercises) { workoutExercise ->
                ExerciseLoggingCard(
                    workoutExercise = workoutExercise,
                    onAddSet = { viewModel.addSet(workoutExercise.exercise.id) },
                    onUpdateSet = { setId, weight, reps ->
                        viewModel.updateSet(workoutExercise.exercise.id, setId, weight, reps)
                    },
                    onToggleComplete = { setId ->
                        viewModel.toggleSetCompleted(workoutExercise.exercise.id, setId)
                    },
                    onRemoveSet = { setId ->
                        viewModel.removeSet(workoutExercise.exercise.id, setId)
                    },
                    onRemoveExercise = { viewModel.removeExercise(workoutExercise.exercise.id) },
                    onNotesChange = { notes ->
                        viewModel.updateExerciseNotes(workoutExercise.exercise.id, notes)
                    }
                )
            }
            
            item {
                TextButton(
                    onClick = onAddExerciseClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(text = "Add Exercise")
                }
            }

            item {
                LiftifyTextField(
                    value = uiState.notes ?: "",
                    onValueChange = viewModel::updateWorkoutNotes,
                    label = "Workout Notes",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showRestTimerPanel) {
        AlertDialog(
            onDismissRequest = { showRestTimerPanel = false },
            confirmButton = {
                TextButton(onClick = { showRestTimerPanel = false }) {
                    Text("Done")
                }
            },
            title = { Text("Rest Timer", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Text(
                        text = if (uiState.isRestTimerFinished) "00:00" else String.format(java.util.Locale.getDefault(), "%02d:%02d", uiState.restSecondsRemaining / 60, uiState.restSecondsRemaining % 60),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.isRestTimerFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    
                    if (uiState.isRestTimerFinished) {
                        Text("Rest Complete!", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.adjustRestTimer(context, -15) }) {
                            Text("-15s", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.width(spacing.lg))
                        TextButton(onClick = { viewModel.adjustRestTimer(context, 15) }) {
                            Text("+15s", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        val presets = listOf(30, 60, 90, 120, 180, 300)
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            presets.take(3).forEach { seconds ->
                                OutlinedButton(
                                    onClick = { viewModel.setRestDuration(seconds) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("${seconds}s")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            presets.drop(3).forEach { seconds ->
                                OutlinedButton(
                                    onClick = { viewModel.setRestDuration(seconds) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(if (seconds >= 60) "${seconds / 60}m" else "${seconds}s")
                                }
                            }
                        }
                    }

                    if (uiState.isRestTimerActive) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Button(
                                onClick = { viewModel.pauseRestTimer(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Pause")
                            }
                            Button(
                                onClick = { viewModel.resetRestTimer(context) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Reset")
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Button(
                                onClick = { viewModel.startRestTimer(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (uiState.restSecondsRemaining > 0 && !uiState.isRestTimerFinished) "Resume" else "Start")
                            }
                            OutlinedButton(
                                onClick = { viewModel.resetRestTimer(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reset")
                            }
                        }
                    }

                    TextButton(
                        onClick = { viewModel.setDefaultRestDuration(uiState.restSecondsRemaining.coerceAtLeast(15)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Set current as default (${uiState.defaultRestDuration}s current)")
                    }
                }
            }
        )
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text("Discard Workout?") },
            text = { Text("Your current workout has not been finished. Are you sure you want to discard it?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirmation = false
                        viewModel.resetState(context)
                        onBackClick()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard Workout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) {
                    Text("Continue Workout")
                }
            }
        )
    }

    if (uiState.showNoCompletedSetsDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissNoCompletedSetsDialog,
            title = { Text("No completed sets") },
            text = { Text("Complete at least one set before finishing your workout.") },
            confirmButton = {
                TextButton(onClick = viewModel::dismissNoCompletedSetsDialog) {
                    Text("OK")
                }
            }
        )
    }

    if (uiState.showValidationDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissValidationDialog,
            title = { Text("Complete the set") },
            text = { Text("Please enter the weight and reps before completing this set.") },
            confirmButton = {
                TextButton(onClick = viewModel::dismissValidationDialog) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun ExerciseLoggingCard(
    workoutExercise: WorkoutExercise,
    onAddSet: () -> Unit,
    onUpdateSet: (String, Double?, Int?) -> Unit,
    onToggleComplete: (String) -> Unit,
    onRemoveSet: (String) -> Unit,
    onRemoveExercise: () -> Unit,
    onNotesChange: (String) -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    val isBodyweight = workoutExercise.exercise.equipment.contains("Bodyweight", ignoreCase = true)
    var showMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = workoutExercise.exercise.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Exercise Menu")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Remove Exercise", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            onRemoveExercise()
                            showMenu = false
                        },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.Delete, 
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            ) 
                        }
                    )
                }
            }
        }

        LiftifyTextField(
            value = workoutExercise.notes ?: "",
            onValueChange = onNotesChange,
            label = "Exercise Notes",
            modifier = Modifier.fillMaxWidth().padding(bottom = spacing.sm)
        )

        // Table Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "SET", modifier = Modifier.width(40.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            Text(text = "PREVIOUS", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            if (!isBodyweight) {
                Text(text = "KG", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
            Text(text = "REPS", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.size(40.dp))
        }

        workoutExercise.sets.forEachIndexed { index, set ->
            key(set.id) {
                val previousSet = workoutExercise.previousSets.getOrNull(index)
                val previousText = if (previousSet != null) {
                    if (isBodyweight) "${previousSet.reps} reps"
                    else "${formatWeight(previousSet.weight)} kg × ${previousSet.reps}"
                } else {
                    "—"
                }
                SetRow(
                    index = index + 1,
                    set = set,
                    isBodyweight = isBodyweight,
                    previousText = previousText,
                    onUpdate = { weight, reps -> onUpdateSet(set.id, weight, reps) },
                    onToggleComplete = { onToggleComplete(set.id) },
                    onRemove = { onRemoveSet(set.id) }
                )
            }
        }

        TextButton(
            onClick = onAddSet,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "+ Add Set")
        }
    }
}

@Composable
private fun SetRow(
    index: Int,
    set: WorkoutSet,
    isBodyweight: Boolean,
    previousText: String,
    onUpdate: (Double?, Int?) -> Unit,
    onToggleComplete: () -> Unit,
    onRemove: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    var showMenu by remember { mutableStateOf(false) }
    val backgroundColor = if (set.isCompleted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(backgroundColor, MaterialTheme.shapes.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                modifier = Modifier.clickable { showMenu = true }.padding(spacing.xxs),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Remove Set", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        onRemove()
                        showMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                )
            }
        }
        Text(
            text = previousText,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        
        if (!isBodyweight) {
            WorkoutSetField(
                value = formatWeight(set.weight),
                onValueChange = { onUpdate(it.toDoubleOrNull(), set.reps) },
                modifier = Modifier.weight(1f)
            )
        }
        
        WorkoutSetField(
            value = set.reps?.toString() ?: "",
            onValueChange = { onUpdate(set.weight, it.toIntOrNull()) },
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onToggleComplete,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Complete Set",
                tint = if (set.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun WorkoutSetField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var textState by remember(value) { mutableStateOf(value) }

    BasicTextField(
        value = textState,
        onValueChange = { 
            textState = it
            onValueChange(it)
        },
        modifier = modifier
            .padding(horizontal = 2.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), MaterialTheme.shapes.small)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            fontSize = MaterialTheme.typography.bodyLarge.fontSize
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    Text(
                        text = "0",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    )
                }
                innerTextField()
            }
        }
    )
}

private fun formatWeight(weight: Double?): String {
    if (weight == null) return ""
    return if (weight % 1.0 == 0.0) {
        weight.toInt().toString()
    } else {
        weight.toString()
    }
}

private fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val locale = java.util.Locale.getDefault()
    return if (h > 0) {
        String.format(locale, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(locale, "%02d:%02d", m, s)
    }
}
