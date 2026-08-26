package com.adityaverma.liftify.workout.presentation.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.repository.ExerciseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flatMapLatest

class ExerciseViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedMuscle = MutableStateFlow<String?>(null)
    val selectedMuscle = _selectedMuscle.asStateFlow()

    private val _selectedEquipment = MutableStateFlow<String?>(null)
    val selectedEquipment = _selectedEquipment.asStateFlow()

    val muscles: StateFlow<List<String>> = exerciseRepository.getUniqueMuscles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equipmentTypes: StateFlow<List<String>> = exerciseRepository.getUniqueEquipment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val exercises: StateFlow<List<Exercise>> = _searchQuery
        .flatMapLatest { query ->
            exerciseRepository.searchExercises(query)
        }
        .combine(_selectedMuscle) { exercises, muscle ->
            if (muscle == null) exercises else exercises.filter { it.primaryMuscle == muscle }
        }
        .combine(_selectedEquipment) { exercises, equipment ->
            if (equipment == null) exercises else exercises.filter { it.equipment == equipment }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onMuscleSelect(muscle: String?) {
        _selectedMuscle.value = muscle
    }

    fun onEquipmentSelect(equipment: String?) {
        _selectedEquipment.value = equipment
    }
}
