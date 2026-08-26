package com.adityaverma.liftify.screens.workout_tab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.adityaverma.liftify.ui.components.LiftifyPrimaryButton
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.presentation.routine.RoutineViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTabScreen(
    viewModel: RoutineViewModel,
    onStartEmptyWorkout: () -> Unit,
    onRoutineClick: (String) -> Unit,
    onPlayRoutineClick: (Routine) -> Unit,
    onCreateRoutineClick: () -> Unit,
    onRoutineSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val routines by viewModel.routines.collectAsState()
    val spacing = LiftifyDesignSystem.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Workout", 
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                actions = {
                    IconButton(onClick = onRoutineSearchClick) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search Routines")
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
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                Text(
                    text = "Quick Start",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                LiftifyPrimaryButton(
                    text = "Start Empty Workout",
                    onClick = onStartEmptyWorkout
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Routines",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onCreateRoutineClick) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create Routine",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (routines.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Text(
                                "No routines yet. Create one to get started!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LiftifyPrimaryButton(text = "Create Routine", onClick = onCreateRoutineClick)
                        }
                    }
                }
            } else {
                items(items = routines, key = { it.id }) { routine ->
                    val currentOnClick = remember(routine.id, onRoutineClick) { { onRoutineClick(routine.id) } }
                    val currentOnPlayClick = remember(routine.id, onPlayRoutineClick) { { onPlayRoutineClick(routine) } }
                    val currentOnDelete = remember(routine.id, viewModel) { { viewModel.deleteRoutine(routine.id) } }
                    val currentOnDuplicate = remember(routine.id, viewModel) { { viewModel.duplicateRoutine(routine) } }
                    
                    RoutineCard(
                        routine = routine,
                        onClick = currentOnClick,
                        onPlayClick = currentOnPlayClick,
                        onDelete = currentOnDelete,
                        onDuplicate = currentOnDuplicate
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    var showMenu by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(spacing.md).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(routine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${routine.exercises.size} exercises", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Duplicate") }, onClick = { onDuplicate(); showMenu = false })
                        DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { onDelete(); showMenu = false })
                    }
                }
                IconButton(onClick = onPlayClick) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Start", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
