package com.adityaverma.liftify.workout.presentation.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class RoutineViewModel(
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val routines: StateFlow<List<Routine>> = combine(
        workoutRepository.getRoutines(),
        _searchQuery
    ) { routines, query ->
        if (query.isBlank()) {
            routines
        } else {
            routines.filter { it.name.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun saveRoutine(id: String?, name: String, exercises: List<Exercise>) {
        viewModelScope.launch {
            val routine = Routine(
                id = id ?: UUID.randomUUID().toString(),
                name = name,
                exercises = exercises
            )
            workoutRepository.saveRoutine(routine)
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            workoutRepository.deleteRoutine(id)
        }
    }

    fun duplicateRoutine(routine: Routine) {
        viewModelScope.launch {
            val newRoutine = routine.copy(
                id = UUID.randomUUID().toString(),
                name = "${routine.name} (Copy)"
            )
            workoutRepository.saveRoutine(newRoutine)
        }
    }
}
