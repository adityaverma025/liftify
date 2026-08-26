package com.adityaverma.liftify.workout.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val workouts: StateFlow<List<Workout>> = workoutRepository.getWorkouts()
        .map { list -> list.sortedByDescending { it.date } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val weightUnit: StateFlow<WeightUnit> = settingsRepository.getWeightUnit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeightUnit.KG)
}
