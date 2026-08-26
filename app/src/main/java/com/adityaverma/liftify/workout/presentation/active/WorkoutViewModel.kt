package com.adityaverma.liftify.workout.presentation.active

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.reminder.RestTimerManager
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.util.UUID

import com.adityaverma.liftify.profile.domain.repository.UserProfileRepository
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.workout.domain.model.SetType
import kotlinx.coroutines.flow.firstOrNull

class WorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val userProfileRepository: UserProfileRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val TAG = "WorkoutViewModel"
    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var restTimerJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.getDefaultRestDuration().collect { duration ->
                _uiState.update { it.copy(defaultRestDuration = duration) }
            }
        }
    }

    fun startWorkout(name: String, exercises: List<Exercise>) {
        _uiState.update { 
            it.copy(
                name = name,
                exercises = exercises.map { exercise ->
                    WorkoutExercise(
                        exercise = exercise,
                        sets = listOf(WorkoutSet(UUID.randomUUID().toString(), null, null))
                    )
                },
                isActive = true,
                startTime = LocalDateTime.now(),
                isFinished = false,
                finishedWorkoutId = null,
                durationSeconds = 0,
                restSecondsRemaining = 0,
                isRestTimerActive = false,
                isRestTimerFinished = false
            )
        }
        startTimer()

        viewModelScope.launch {
            try {
                val workouts = workoutRepository.getWorkouts().first()
                _uiState.update { state ->
                    val updatedExercises = state.exercises.map { we ->
                        val prevSets = workouts
                            .filter { !it.isDeleted }
                            .sortedByDescending { it.date }
                            .firstOrNull { workout -> 
                                workout.exercises.any { it.exercise.id == we.exercise.id } 
                            }
                            ?.exercises
                            ?.find { it.exercise.id == we.exercise.id }
                            ?.sets ?: emptyList()
                        we.copy(previousSets = prevSets)
                    }
                    state.copy(exercises = updatedExercises)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching previous workout data", e)
            }
        }
    }

    fun addExercise(exercise: Exercise) {
        _uiState.update { state ->
            val alreadyAdded = state.exercises.any { it.exercise.id == exercise.id }
            if (alreadyAdded) return@update state
            
            val newWorkoutExercise = WorkoutExercise(
                exercise = exercise,
                sets = listOf(WorkoutSet(UUID.randomUUID().toString(), null, null))
            )
            state.copy(exercises = state.exercises + newWorkoutExercise)
        }

        viewModelScope.launch {
            try {
                val workouts = workoutRepository.getWorkouts().first()
                val prevSets = workouts
                    .filter { !it.isDeleted }
                    .sortedByDescending { it.date }
                    .firstOrNull { workout -> 
                        workout.exercises.any { it.exercise.id == exercise.id } 
                    }
                    ?.exercises
                    ?.find { it.exercise.id == exercise.id }
                    ?.sets ?: emptyList()
                
                _uiState.update { state ->
                    val updatedExercises = state.exercises.map { we ->
                        if (we.exercise.id == exercise.id) we.copy(previousSets = prevSets) else we
                    }
                    state.copy(exercises = updatedExercises)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching previous workout data for exercise", e)
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(durationSeconds = it.durationSeconds + 1) }
            }
        }
    }

    fun addSet(exerciseId: String) {
        _uiState.update { state ->
            val updatedExercises = state.exercises.map { we ->
                if (we.exercise.id == exerciseId) {
                    val lastSet = we.sets.lastOrNull()
                    val newSet = WorkoutSet(
                        id = UUID.randomUUID().toString(),
                        weight = lastSet?.weight,
                        reps = lastSet?.reps
                    )
                    we.copy(sets = we.sets + newSet)
                } else we
            }
            state.copy(exercises = updatedExercises)
        }
    }

    fun removeSet(exerciseId: String, setId: String) {
        _uiState.update { state ->
            val updatedExercises = state.exercises.map { we ->
                if (we.exercise.id == exerciseId) {
                    we.copy(sets = we.sets.filterNot { it.id == setId })
                } else we
            }
            state.copy(exercises = updatedExercises)
        }
    }

    fun removeExercise(exerciseId: String) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.filterNot { it.exercise.id == exerciseId })
        }
    }

    fun updateExerciseNotes(exerciseId: String, notes: String) {
        _uiState.update { state ->
            val updatedExercises = state.exercises.map { we ->
                if (we.exercise.id == exerciseId) we.copy(notes = notes) else we
            }
            state.copy(exercises = updatedExercises)
        }
    }

    fun updateWorkoutNotes(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun updateSet(exerciseId: String, setId: String, weight: Double?, reps: Int?) {
        _uiState.update { state ->
            val updatedExercises = state.exercises.map { we ->
                if (we.exercise.id == exerciseId) {
                    val updatedSets = we.sets.map { set ->
                        if (set.id == setId) set.copy(weight = weight, reps = reps) else set
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            state.copy(exercises = updatedExercises)
        }
    }

    fun toggleSetCompleted(exerciseId: String, setId: String) {
        _uiState.update { state ->
            val workoutExercise = state.exercises.find { it.exercise.id == exerciseId }
            val set = workoutExercise?.sets?.find { it.id == setId }
            
            if (set == null) return@update state

            // If we are marking it as completed (it was false), validate first
            if (!set.isCompleted) {
                val isBodyweight = workoutExercise.exercise.equipment.contains("Bodyweight", ignoreCase = true)
                val hasReps = (set.reps ?: 0) > 0
                val hasWeight = (set.weight ?: 0.0) > 0.0
                
                val isValid = if (isBodyweight) hasReps else hasReps && hasWeight
                
                if (!isValid) {
                    return@update state.copy(showValidationDialog = true)
                }
            }

            val updatedExercises = state.exercises.map { we ->
                if (we.exercise.id == exerciseId) {
                    val updatedSets = we.sets.map { s ->
                        if (s.id == setId) {
                            s.copy(isCompleted = !s.isCompleted)
                        } else s
                    }
                    we.copy(sets = updatedSets)
                } else we
            }
            state.copy(exercises = updatedExercises)
        }
    }

    fun dismissValidationDialog() {
        _uiState.update { it.copy(showValidationDialog = false) }
    }

    fun dismissNoCompletedSetsDialog() {
        _uiState.update { it.copy(showNoCompletedSetsDialog = false) }
    }

    fun setRestDuration(seconds: Int) {
        restTimerJob?.cancel()
        _uiState.update { 
            it.copy(
                restSecondsRemaining = seconds,
                timerInitialDuration = seconds,
                isRestTimerFinished = false,
                isRestTimerActive = false
            )
        }
    }

    fun startRestTimer(context: Context) {
        if (_uiState.value.isRestTimerActive) return
        
        restTimerJob?.cancel()
        _uiState.update { it.copy(isRestTimerActive = true, isRestTimerFinished = false) }
        
        RestTimerManager.schedule(context, _uiState.value.restSecondsRemaining)
        
        restTimerJob = viewModelScope.launch {
            while (_uiState.value.restSecondsRemaining > 0) {
                delay(1000)
                _uiState.update { it.copy(restSecondsRemaining = it.restSecondsRemaining - 1) }
            }
            if (_uiState.value.restSecondsRemaining <= 0) {
                _uiState.update { it.copy(isRestTimerActive = false, isRestTimerFinished = true) }
            }
        }
    }

    fun pauseRestTimer(context: Context) {
        restTimerJob?.cancel()
        RestTimerManager.cancel(context)
        _uiState.update { it.copy(isRestTimerActive = false) }
    }

    fun resetRestTimer(context: Context) {
        pauseRestTimer(context)
        _uiState.update { 
            it.copy(
                restSecondsRemaining = it.timerInitialDuration,
                isRestTimerActive = false,
                isRestTimerFinished = false
            )
        }
    }

    fun adjustRestTimer(context: Context, seconds: Int) {
        _uiState.update { 
            val newVal = (it.restSecondsRemaining + seconds).coerceIn(0, 600)
            if (it.isRestTimerActive) {
                RestTimerManager.schedule(context, newVal)
            }
            it.copy(restSecondsRemaining = newVal)
        }
    }

    fun setDefaultRestDuration(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultRestDuration(seconds)
        }
    }

    fun stopRestTimer(context: Context) {
        restTimerJob?.cancel()
        RestTimerManager.cancel(context)
        _uiState.update { it.copy(isRestTimerActive = false, isRestTimerFinished = false) }
    }

    fun finishWorkout(context: Context) {
        if (!_uiState.value.isActive) return

        Log.d(TAG, "[WORKOUT] Finish clicked")
        timerJob?.cancel()
        stopRestTimer(context)
        
        val currentState = _uiState.value
        
        viewModelScope.launch {
            try {
                val userId = authRepository.currentUser.firstOrNull()?.uid
                val userProfile = userId?.let { userProfileRepository.getUserProfile(it).firstOrNull() }
                val userWeight = userProfile?.currentWeightKg

                // Prepare finalized exercises: 
                // 1. Auto-complete sets that have data but weren't checked
                // 2. Add bodyweight load if applicable
                val finalizedExercises = currentState.exercises.map { we ->
                    val isBodyweight = we.exercise.equipment.contains("Bodyweight", ignoreCase = true)
                    val updatedSets = we.sets.map { set ->
                        var updatedSet = set
                        
                        // Auto-complete if it has data
                        if (!updatedSet.isCompleted) {
                            val hasData = if (isBodyweight) {
                                (updatedSet.reps ?: 0) > 0
                            } else {
                                (updatedSet.weight ?: 0.0) > 0.0 && (updatedSet.reps ?: 0) > 0
                            }
                            if (hasData) {
                                updatedSet = updatedSet.copy(isCompleted = true)
                            }
                        }
                        
                        // Add bodyweight load if it's bodyweight and weight is missing/zero
                        if (isBodyweight && updatedSet.isCompleted && (updatedSet.weight == null || updatedSet.weight == 0.0)) {
                            updatedSet = updatedSet.copy(weight = userWeight)
                        }
                        
                        updatedSet
                    }
                    we.copy(sets = updatedSets)
                }

                val completedSets = finalizedExercises.flatMap { it.sets }.filter { it.isCompleted }
                val totalSets = completedSets.size

                if (totalSets == 0) {
                    Log.d(TAG, "[WORKOUT] Workout empty, showing dialog")
                    _uiState.update { it.copy(showNoCompletedSetsDialog = true) }
                    return@launch
                }

                val totalVolume = completedSets.sumOf { (it.weight ?: 0.0) * (it.reps ?: 0) }

                val capitalizedName = currentState.name.trim().ifBlank { "Workout" }
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }

                val actualDuration = java.time.Duration.between(
                    currentState.startTime ?: LocalDateTime.now(),
                    LocalDateTime.now()
                ).seconds

                val workout = Workout(
                    id = UUID.randomUUID().toString(),
                    name = capitalizedName,
                    date = currentState.startTime ?: LocalDateTime.now(),
                    durationSeconds = actualDuration,
                    totalVolume = totalVolume,
                    totalSets = totalSets,
                    exercises = finalizedExercises,
                    notes = currentState.notes
                )
                
                workoutRepository.saveWorkout(workout)
                Log.d(TAG, "[WORKOUT] Saved workout ${workout.id}")
                
                _uiState.update { it.copy(
                    isFinished = true, 
                    finishedWorkoutId = workout.id,
                    isActive = false
                ) }
            } catch (e: Exception) {
                Log.e(TAG, "[WORKOUT] Error finishing workout", e)
                _uiState.update { it.copy(
                    isFinished = true, 
                    isActive = false
                ) }
            }
        }
    }

    fun resetState(context: Context) {
        timerJob?.cancel()
        stopRestTimer(context)
        _uiState.value = WorkoutUiState()
    }
}

data class WorkoutUiState(
    val name: String = "Workout",
    val exercises: List<WorkoutExercise> = emptyList(),
    val durationSeconds: Long = 0,
    val isActive: Boolean = false,
    val isFinished: Boolean = false,
    val finishedWorkoutId: String? = null,
    val startTime: LocalDateTime? = null,
    val notes: String? = null,
    val restSecondsRemaining: Int = 0,
    val timerInitialDuration: Int = 60,
    val isRestTimerActive: Boolean = false,
    val isRestTimerFinished: Boolean = false,
    val defaultRestDuration: Int = 60,
    val showNoCompletedSetsDialog: Boolean = false,
    val showValidationDialog: Boolean = false
)
