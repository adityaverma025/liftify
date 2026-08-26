package com.adityaverma.liftify.workout.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WorkoutDetailViewModel(
    private val workoutRepository: WorkoutRepository,
    private val workoutId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutDetailUiState())
    val uiState: StateFlow<WorkoutDetailUiState> = _uiState.asStateFlow()

    init {
        loadWorkout()
    }

    fun startEditing() {
        _uiState.update { state ->
            val currentWorkout = state.workout ?: return@update state
            state.copy(
                editableWorkout = currentWorkout.copy(),
                isEditing = true
            )
        }
    }

    fun cancelEditing() {
        _uiState.update { state ->
            val currentWorkout = state.workout ?: return@update state.copy(isEditing = false)
            state.copy(
                editableWorkout = currentWorkout.copy(),
                isEditing = false
            )
        }
    }

    fun updateWorkoutName(name: String) {
        updateEditableWorkout { workout ->
            workout.copy(name = name)
        }
    }

    fun updateWorkoutNotes(notes: String) {
        updateEditableWorkout { workout ->
            workout.copy(notes = notes.ifBlank { null })
        }
    }

    fun updateSetWeight(exerciseId: String, setId: String, weight: Double?) {
        updateEditableWorkout { workout ->
            workout.updateSet(exerciseId, setId) { set ->
                set.copy(weight = weight)
            }
        }
    }

    fun updateSetReps(exerciseId: String, setId: String, reps: Int?) {
        updateEditableWorkout { workout ->
            workout.updateSet(exerciseId, setId) { set ->
                set.copy(reps = reps)
            }
        }
    }

    fun toggleSetCompleted(exerciseId: String, setId: String) {
        updateEditableWorkout { workout ->
            workout.updateSet(exerciseId, setId) { set ->
                set.copy(isCompleted = !set.isCompleted)
            }
        }
    }

    fun saveWorkout() {
        val workoutToSave = _uiState.value.editableWorkout ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                workoutRepository.saveWorkout(workoutToSave)
                val savedWorkout = workoutRepository.getWorkoutById(workoutToSave.id) ?: workoutToSave
                _uiState.update {
                    it.copy(
                        workout = savedWorkout,
                        editableWorkout = null,
                        isEditing = false,
                        isSaving = false,
                        isLoading = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun deleteWorkout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            try {
                workoutRepository.deleteWorkout(workoutId)
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        isDeleted = true,
                        workout = null,
                        editableWorkout = null,
                        isEditing = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isDeleting = false) }
            }
        }
    }

    private fun loadWorkout() {
        viewModelScope.launch {
            val workout = workoutRepository.getWorkoutById(workoutId)
            _uiState.update {
                it.copy(
                    workout = workout,
                    editableWorkout = workout?.copy(),
                    isLoading = false,
                    isEditing = false,
                    isSaving = false
                )
            }
        }
    }

    private fun updateEditableWorkout(transform: (Workout) -> Workout) {
        _uiState.update { state ->
            val currentWorkout = state.editableWorkout ?: return@update state
            state.copy(editableWorkout = transform(currentWorkout))
        }
    }
}

data class WorkoutDetailUiState(
    val workout: Workout? = null,
    val editableWorkout: Workout? = null,
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false
)

private fun Workout.updateSet(
    exerciseId: String,
    setId: String,
    transform: (WorkoutSet) -> WorkoutSet
): Workout {
    return copy(
        exercises = exercises.map { workoutExercise ->
            if (workoutExercise.exercise.id != exerciseId) {
                workoutExercise
            } else {
                workoutExercise.copy(
                    sets = workoutExercise.sets.map { set ->
                        if (set.id == setId) transform(set) else set
                    }
                )
            }
        }
    )
}



