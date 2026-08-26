package com.adityaverma.liftify.workout.domain.repository

import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.domain.model.Workout
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun getRoutines(): Flow<List<Routine>>
    suspend fun saveRoutine(routine: Routine)
    suspend fun deleteRoutine(id: String)
    
    fun getWorkouts(): Flow<List<Workout>>
    suspend fun saveWorkout(workout: Workout)
    suspend fun getWorkoutById(id: String): Workout?
    suspend fun deleteWorkout(id: String)
}
