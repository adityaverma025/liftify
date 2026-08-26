package com.adityaverma.liftify.workout.domain.repository

import com.adityaverma.liftify.workout.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun getExercises(): Flow<List<Exercise>>
    suspend fun getExerciseById(id: String): Exercise?
    fun searchExercises(query: String): Flow<List<Exercise>>
    fun getUniqueMuscles(): Flow<List<String>>
    fun getUniqueEquipment(): Flow<List<String>>
}
