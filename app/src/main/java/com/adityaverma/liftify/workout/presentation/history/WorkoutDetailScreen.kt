package com.adityaverma.liftify.workout.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adityaverma.liftify.ui.components.LiftifyTextField
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
	viewModel: WorkoutDetailViewModel,
	onBackClick: () -> Unit,
	modifier: Modifier = Modifier
) {
	val uiState by viewModel.uiState.collectAsState()
	val spacing = LiftifyDesignSystem.spacing
	val dateFormatter = remember {
		DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy 'at' HH:mm", Locale.getDefault())
	}
	var showDeleteConfirmation by remember { mutableStateOf(false) }
	val workout = if (uiState.isEditing) {
		uiState.editableWorkout?.recalculateTotals()
	} else {
		uiState.workout
	}

	LaunchedEffect(uiState.isDeleted) {
		if (uiState.isDeleted) {
			onBackClick()
		}
	}

	Scaffold(
		modifier = modifier.fillMaxSize(),
		topBar = {
			TopAppBar(
				title = { 
					Text(
						text = workout?.name ?: "Workout Details",
						fontWeight = FontWeight.Bold
					) 
				},
				navigationIcon = {
					IconButton(onClick = onBackClick) {
						Icon(
							imageVector = Icons.AutoMirrored.Filled.ArrowBack,
							contentDescription = "Back"
						)
					}
				},
				actions = {
					when {
						uiState.isEditing -> {
							TextButton(
								onClick = viewModel::saveWorkout,
								enabled = !uiState.isSaving
							) {
								Text("Save")
							}
							IconButton(
								onClick = viewModel::cancelEditing,
								enabled = !uiState.isSaving
							) {
								Icon(
									imageVector = Icons.Default.Close,
									contentDescription = "Cancel editing"
								)
							}
							TextButton(
								onClick = { showDeleteConfirmation = true },
								enabled = !uiState.isSaving && !uiState.isDeleting
							) {
								Text("Delete")
							}
						}
						workout != null -> {
							TextButton(
								onClick = { showDeleteConfirmation = true },
								enabled = !uiState.isSaving && !uiState.isDeleting
							) {
								Text("Delete")
							}
							TextButton(
								onClick = viewModel::startEditing,
								enabled = !uiState.isSaving && !uiState.isDeleting
							) {
								Text("Edit")
							}
						}
					}
				},
				colors = TopAppBarDefaults.topAppBarColors(
					containerColor = MaterialTheme.colorScheme.background,
					titleContentColor = MaterialTheme.colorScheme.onBackground
				),
				windowInsets = WindowInsets.statusBars
			)
		},
		contentWindowInsets = WindowInsets(0, 0, 0, 0)
	) { padding ->
		when {
			uiState.isLoading -> {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.padding(padding),
					contentAlignment = Alignment.Center
				) {
					CircularProgressIndicator()
				}
			}

			workout == null -> {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.padding(padding),
					contentAlignment = Alignment.Center
				) {
					Text(
						text = "Workout not found.",
						style = MaterialTheme.typography.bodyLarge,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						textAlign = TextAlign.Center
					)
				}
			}

			else -> {
				LazyColumn(
					modifier = Modifier
						.fillMaxSize()
						.padding(padding),
					contentPadding = PaddingValues(spacing.md),
					verticalArrangement = Arrangement.spacedBy(spacing.md)
				) {
					item {
						WorkoutOverviewCard(
							workout = workout,
							dateFormatter = dateFormatter,
							isEditing = uiState.isEditing,
							onNameChange = viewModel::updateWorkoutName
						)
					}

					item {
						WorkoutNotesCard(
							workout = workout,
							isEditing = uiState.isEditing,
							onNotesChange = viewModel::updateWorkoutNotes
						)
					}

					items(
						items = workout.exercises,
						key = { it.exercise.id }
					) { workoutExercise ->
						WorkoutExerciseCard(
							workoutExercise = workoutExercise,
							isEditing = uiState.isEditing,
							onWeightChange = { setId, weight ->
								viewModel.updateSetWeight(workoutExercise.exercise.id, setId, weight)
							},
							onRepsChange = { setId, reps ->
								viewModel.updateSetReps(workoutExercise.exercise.id, setId, reps)
							},
							onToggleCompleted = { setId ->
								viewModel.toggleSetCompleted(workoutExercise.exercise.id, setId)
							}
						)
					}
				}
			}
		}
	}

	if (showDeleteConfirmation) {
		AlertDialog(
			onDismissRequest = { showDeleteConfirmation = false },
			title = { Text("Delete this workout?") },
			text = { Text("This workout will be permanently removed.") },
			confirmButton = {
				TextButton(
					onClick = {
						showDeleteConfirmation = false
						viewModel.deleteWorkout()
					},
					enabled = !uiState.isDeleting
				) {
					Text("Delete", color = MaterialTheme.colorScheme.error)
				}
			},
			dismissButton = {
				TextButton(
					onClick = { showDeleteConfirmation = false },
					enabled = !uiState.isDeleting
				) {
					Text("Cancel")
				}
			}
		)
	}
}

@Composable
private fun WorkoutOverviewCard(
	workout: Workout,
	dateFormatter: DateTimeFormatter,
	isEditing: Boolean,
	onNameChange: (String) -> Unit
) {
	val spacing = LiftifyDesignSystem.spacing

	Card(
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
	) {
		Column(
			modifier = Modifier.padding(spacing.md),
			verticalArrangement = Arrangement.spacedBy(spacing.md)
		) {
			if (isEditing) {
				LiftifyTextField(
					value = workout.name,
					onValueChange = onNameChange,
					label = "Workout Name",
					modifier = Modifier.fillMaxWidth()
				)
			} else {
				Text(
					text = workout.name,
					style = MaterialTheme.typography.titleLarge,
					fontWeight = FontWeight.Bold,
					color = MaterialTheme.colorScheme.onSurface
				)
			}

			Text(
				text = workout.date.format(dateFormatter),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween
			) {
				DetailMetric(label = "Duration", value = formatDuration(workout.durationSeconds))
				DetailMetric(label = "Total Sets", value = workout.totalSets.toString())
				DetailMetric(label = "Total Volume", value = "${formatNumber(workout.totalVolume)} kg")
			}
		}
	}
}

@Composable
private fun WorkoutNotesCard(
	workout: Workout,
	isEditing: Boolean,
	onNotesChange: (String) -> Unit
) {
	val spacing = LiftifyDesignSystem.spacing
	val notes = workout.notes

	if (!isEditing && notes.isNullOrBlank()) return

	Card(
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
	) {
		Column(
			modifier = Modifier.padding(spacing.md),
			verticalArrangement = Arrangement.spacedBy(spacing.sm)
		) {
			Text(
				text = "Workout Notes",
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface
			)

			if (isEditing) {
				LiftifyTextField(
					value = notes.orEmpty(),
					onValueChange = onNotesChange,
					label = "Notes",
					modifier = Modifier.fillMaxWidth(),
					singleLine = false
				)
			} else {
				Text(
					text = notes.orEmpty(),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}

@Composable
private fun WorkoutExerciseCard(
	workoutExercise: WorkoutExercise,
	isEditing: Boolean,
	onWeightChange: (String, Double?) -> Unit,
	onRepsChange: (String, Int?) -> Unit,
	onToggleCompleted: (String) -> Unit
) {
	val spacing = LiftifyDesignSystem.spacing

	Card(
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
	) {
		Column(
			modifier = Modifier.padding(spacing.md),
			verticalArrangement = Arrangement.spacedBy(spacing.sm)
		) {
			Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
				Text(
					text = workoutExercise.exercise.name,
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.Bold,
					color = MaterialTheme.colorScheme.onSurface
				)
				if (workoutExercise.notes?.isNotBlank() == true) {
					Text(
						text = workoutExercise.notes,
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(spacing.sm),
				verticalAlignment = Alignment.CenterVertically
			) {
				Text(
					text = "#",
					modifier = Modifier.size(32.dp),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center
				)
				Text(
					text = "Weight",
					modifier = Modifier.width(96.dp),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center
				)
				Text(
					text = "Reps",
					modifier = Modifier.width(96.dp),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center
				)
				Text(
					text = "Done",
					modifier = Modifier.size(56.dp),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center
				)
			}

			workoutExercise.sets.forEachIndexed { index, set ->
				WorkoutSetRow(
					index = index + 1,
					set = set,
					isEditing = isEditing,
					onWeightChange = { weight -> onWeightChange(set.id, weight) },
					onRepsChange = { reps -> onRepsChange(set.id, reps) },
					onToggleCompleted = { onToggleCompleted(set.id) }
				)
			}
		}
	}
}

@Composable
private fun WorkoutSetRow(
	index: Int,
	set: WorkoutSet,
	isEditing: Boolean,
	onWeightChange: (Double?) -> Unit,
	onRepsChange: (Int?) -> Unit,
	onToggleCompleted: () -> Unit
) {
	val spacing = LiftifyDesignSystem.spacing
	val backgroundColor = if (set.isCompleted) {
		MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
	} else {
		MaterialTheme.colorScheme.surface
	}

	Row(
		modifier = Modifier
			.fillMaxWidth()
			.background(backgroundColor, MaterialTheme.shapes.small)
			.padding(vertical = spacing.xs),
		horizontalArrangement = Arrangement.spacedBy(spacing.sm),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			text = index.toString(),
			modifier = Modifier.size(32.dp),
			style = MaterialTheme.typography.bodyMedium,
			fontWeight = FontWeight.SemiBold,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center
		)

		if (isEditing) {
			OutlinedTextField(
				value = set.weight?.toString().orEmpty(),
				onValueChange = { onWeightChange(it.toDoubleOrNull()) },
				modifier = Modifier.width(96.dp),
				placeholder = { Text("kg") },
				singleLine = true,
				keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
			)
			OutlinedTextField(
				value = set.reps?.toString().orEmpty(),
				onValueChange = { onRepsChange(it.toIntOrNull()) },
				modifier = Modifier.width(96.dp),
				placeholder = { Text("reps") },
				singleLine = true,
				keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
			)
			Box(
				modifier = Modifier.size(56.dp),
				contentAlignment = Alignment.Center
			) {
				Checkbox(
					checked = set.isCompleted,
					onCheckedChange = { onToggleCompleted() }
				)
			}
		} else {
			Text(
				text = formatWeight(set.weight),
				modifier = Modifier.width(96.dp),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurface,
				textAlign = TextAlign.Center
			)
			Text(
				text = set.reps?.toString() ?: "—",
				modifier = Modifier.width(96.dp),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurface,
				textAlign = TextAlign.Center
			)
			Box(
				modifier = Modifier.size(56.dp),
				contentAlignment = Alignment.Center
			) {
				if (set.isCompleted) {
					Icon(
						imageVector = Icons.Default.Check,
						contentDescription = "Completed",
						tint = MaterialTheme.colorScheme.primary
					)
				} else {
					Text(
						text = "—",
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		}
	}
}

@Composable
private fun DetailMetric(label: String, value: String) {
	Column(horizontalAlignment = Alignment.CenterHorizontally) {
		Text(
			text = label,
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Text(
			text = value,
			style = MaterialTheme.typography.bodyLarge,
			fontWeight = FontWeight.SemiBold,
			color = MaterialTheme.colorScheme.onSurface
		)
	}
}

private fun Workout.recalculateTotals(): Workout {
	val completedSets = exercises.flatMap { it.sets }.filter { it.isCompleted }
	return copy(
		totalSets = completedSets.size,
		totalVolume = completedSets.sumOf { (it.weight ?: 0.0) * (it.reps ?: 0) }
	)
}

private fun formatDuration(seconds: Long): String {
	val hours = seconds / 3600
	val minutes = (seconds % 3600) / 60
	val remainingSeconds = seconds % 60
	return when {
		hours > 0 -> String.format(Locale.getDefault(), "%dh %dm", hours, minutes)
		minutes > 0 -> String.format(Locale.getDefault(), "%dm %ds", minutes, remainingSeconds)
		else -> String.format(Locale.getDefault(), "%ds", remainingSeconds)
	}
}

private fun formatNumber(value: Double): String {
	return if (value % 1.0 == 0.0) {
		value.toInt().toString()
	} else {
		value.toString()
	}
}

private fun formatWeight(weight: Double?): String {
	return if (weight == null) {
		"—"
	} else {
		"${formatNumber(weight)} kg"
	}
}
