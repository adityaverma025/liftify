package com.adityaverma.liftify.workout.presentation.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.workout.domain.model.Exercise

@Composable
fun ExerciseListScreen(
    viewModel: ExerciseViewModel,
    onExerciseClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onCreateExerciseClick: () -> Unit,
    onInfoClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val exercises by viewModel.exercises.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedMuscle by viewModel.selectedMuscle.collectAsState()
    val selectedEquipment by viewModel.selectedEquipment.collectAsState()
    val muscles by viewModel.muscles.collectAsState()
    val equipmentTypes by viewModel.equipmentTypes.collectAsState()
    
    val spacing = LiftifyDesignSystem.spacing
    val listState = rememberLazyListState()

    var showMuscleMenu by remember { mutableStateOf(false) }
    var showEquipmentMenu by remember { mutableStateOf(false) }

    // Scroll to top only when filters change, NOT when navigating back
    val filterKey = remember(searchQuery, selectedMuscle, selectedEquipment) { 
        "$searchQuery-$selectedMuscle-$selectedEquipment" 
    }
    
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    
    LaunchedEffect(filterKey) {
        if (filterKey != lastFilterKey) {
            if (exercises.isNotEmpty()) {
                listState.scrollToItem(0)
            }
            lastFilterKey = filterKey
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = spacing.md, vertical = spacing.sm)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBackClick) {
                        Text("Cancel", color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "Add Exercise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onCreateExerciseClick) {
                        Text("Create", color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(spacing.sm))

                // Search Bar
                TextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search exercise") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(spacing.md),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(spacing.sm))

                // Filter Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        FilterButton(
                            label = selectedEquipment ?: "All Equipment",
                            onClick = { showEquipmentMenu = true }
                        )
                        DropdownMenu(
                            expanded = showEquipmentMenu,
                            onDismissRequest = { showEquipmentMenu = false },
                            modifier = Modifier.fillMaxWidth(0.45f)
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Equipment") },
                                onClick = {
                                    viewModel.onEquipmentSelect(null)
                                    showEquipmentMenu = false
                                }
                            )
                            equipmentTypes.forEach { equipment ->
                                DropdownMenuItem(
                                    text = { Text(equipment) },
                                    onClick = {
                                        viewModel.onEquipmentSelect(equipment)
                                        showEquipmentMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        FilterButton(
                            label = selectedMuscle ?: "All Muscles",
                            onClick = { showMuscleMenu = true }
                        )
                        DropdownMenu(
                            expanded = showMuscleMenu,
                            onDismissRequest = { showMuscleMenu = false },
                            modifier = Modifier.fillMaxWidth(0.45f)
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Muscles") },
                                onClick = {
                                    viewModel.onMuscleSelect(null)
                                    showMuscleMenu = false
                                }
                            )
                            muscles.forEach { muscle ->
                                DropdownMenuItem(
                                    text = { Text(muscle) },
                                    onClick = {
                                        viewModel.onMuscleSelect(muscle)
                                        showMuscleMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            state = listState,
            contentPadding = PaddingValues(bottom = spacing.md)
        ) {
            // All Exercises Section Header if not searching/filtering
            if (searchQuery.isBlank() && selectedMuscle == null && selectedEquipment == null) {
                if (exercises.isNotEmpty()) {
                    item {
                        Text(
                            text = "All Exercises",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm)
                        )
                    }
                }
            }

            if (exercises.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxSize()
                            .padding(spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No exercises found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = exercises,
                    key = { it.id }
                ) { exercise ->
                    val currentOnExerciseClick = remember(exercise.id, onExerciseClick) {
                        { onExerciseClick(exercise.id) }
                    }
                    val currentOnInfoClick = remember(exercise.id, onInfoClick) {
                        { onInfoClick(exercise.id) }
                    }

                    ExerciseItem(
                        exercise = exercise,
                        onClick = currentOnExerciseClick,
                        onInfoClick = currentOnInfoClick
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = spacing.md),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterButton(
    label: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExerciseItem(
    exercise: Exercise,
    onClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${exercise.primaryMuscle} • ${exercise.equipment}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Info",
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier
                .size(24.dp)
                .clickable { onInfoClick() }
        )
    }
}
