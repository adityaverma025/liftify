package com.adityaverma.liftify.workout.data.repository

import android.util.Log
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SyncWorkoutRepository(
    private val localRepository: WorkoutRepository,
    private val firestoreRepository: FirestoreWorkoutRepository,
    private val authRepository: AuthRepository
) : WorkoutRepository {
    private val TAG = "SyncWorkoutRepository"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    init {
        scope.launch {
            authRepository.currentUser
                .distinctUntilChanged { old, new -> old?.uid == new?.uid }
                .collectLatest { user ->
                    if (user != null) {
                        Log.d(TAG, "User logged in: ${user.uid}, triggering sync")
                        syncWithCloud(user.uid)
                    } else {
                        Log.d(TAG, "No user logged in")
                    }
                }
        }
    }

    override fun getRoutines(): Flow<List<Routine>> {
        return combine(
            localRepository.getRoutines(),
            authRepository.currentUser.distinctUntilChanged()
        ) { routines, user ->
            // Filter local routines: show anonymous or current user's
            routines.filter { it.userId == null || it.userId == user?.uid }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    override suspend fun saveRoutine(routine: Routine) {
        val user = authRepository.currentUser.first()
        val updatedRoutine = routine.copy(
            userId = user?.uid ?: routine.userId,
            lastUpdated = System.currentTimeMillis()
        )
        Log.d(TAG, "[WORKOUT] Saving routine locally: ${updatedRoutine.id}")
        localRepository.saveRoutine(updatedRoutine)
        
        if (user != null) {
            scope.launch {
                Log.d(TAG, "[WORKOUT] Cloud sync started for routine: ${updatedRoutine.id}")
                try {
                    firestoreRepository.saveRoutine(user.uid, updatedRoutine)
                    Log.d(TAG, "[WORKOUT] Cloud sync succeeded for routine: ${updatedRoutine.id}")
                } catch (e: Exception) {
                    Log.e(TAG, "[WORKOUT] Cloud sync failed for routine: ${updatedRoutine.id}", e)
                }
            }
        }
    }

    override suspend fun deleteRoutine(id: String) {
        Log.d(TAG, "[WORKOUT] Deleting routine: $id")
        localRepository.deleteRoutine(id)
        
        val user = authRepository.currentUser.first()
        if (user != null) {
            scope.launch {
                try {
                    // Fetch from internal to include marked-as-deleted
                    val routine = (localRepository as? MockWorkoutRepository)?.getInternalRoutines()?.find { it.id == id }
                    
                    if (routine != null) {
                        firestoreRepository.saveRoutine(user.uid, routine)
                        Log.d(TAG, "[WORKOUT] Cloud sync succeeded for deleted routine: $id")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "[WORKOUT] Cloud sync failed for deleted routine: $id", e)
                }
            }
        }
    }

    override fun getWorkouts(): Flow<List<Workout>> {
        return combine(
            localRepository.getWorkouts(),
            authRepository.currentUser.distinctUntilChanged()
        ) { workouts, user ->
            // Filter local workouts: show anonymous or current user's
            workouts.filter { it.userId == null || it.userId == user?.uid }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    override suspend fun saveWorkout(workout: Workout) {
        val user = authRepository.currentUser.first()
        val updatedWorkout = workout.copy(
            userId = user?.uid ?: workout.userId,
            lastUpdated = System.currentTimeMillis()
        )
        Log.d(TAG, "[WORKOUT] Saving workout locally: ${updatedWorkout.id}")
        localRepository.saveWorkout(updatedWorkout)
        
        if (user != null) {
            scope.launch {
                Log.d(TAG, "[WORKOUT] Cloud sync started for workout: ${updatedWorkout.id}")
                try {
                    firestoreRepository.saveWorkout(user.uid, updatedWorkout)
                    Log.d(TAG, "[WORKOUT] Cloud sync succeeded for workout: ${updatedWorkout.id}")
                } catch (e: Exception) {
                    Log.e(TAG, "[WORKOUT] Cloud sync failed for workout: ${updatedWorkout.id}", e)
                }
            }
        }
    }

    override suspend fun getWorkoutById(id: String): Workout? {
        return localRepository.getWorkoutById(id)
    }

    override suspend fun deleteWorkout(id: String) {
        Log.d(TAG, "[WORKOUT] Deleting workout: $id")
        localRepository.deleteWorkout(id)
        
        val user = authRepository.currentUser.first()
        if (user != null) {
            scope.launch {
                try {
                    val workout = (localRepository as? MockWorkoutRepository)?.getInternalWorkouts()?.find { it.id == id }
                    if (workout != null) {
                        firestoreRepository.saveWorkout(user.uid, workout)
                        Log.d(TAG, "[WORKOUT] Cloud sync succeeded for deleted workout: $id")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "[WORKOUT] Cloud sync failed for deleted workout: $id", e)
                }
            }
        }
    }

    private suspend fun syncWithCloud(userId: String) {
        try {
            Log.d(TAG, "[SYNC] Starting sync for user: $userId")
            
            // 0. Migrate Anonymous Data
            val allRoutines = (localRepository as? MockWorkoutRepository)?.getInternalRoutines() ?: emptyList()
            val anonymousRoutines = allRoutines.filter { it.userId == null }
            if (anonymousRoutines.isNotEmpty()) {
                Log.d(TAG, "[SYNC] Migrating ${anonymousRoutines.size} anonymous routines to user $userId")
                anonymousRoutines.forEach {
                    val migrated = it.copy(userId = userId, lastUpdated = System.currentTimeMillis())
                    localRepository.saveRoutine(migrated)
                    firestoreRepository.saveRoutine(userId, migrated)
                }
            }

            val allWorkouts = (localRepository as? MockWorkoutRepository)?.getInternalWorkouts() ?: emptyList()
            val anonymousWorkouts = allWorkouts.filter { it.userId == null }
            if (anonymousWorkouts.isNotEmpty()) {
                Log.d(TAG, "[SYNC] Migrating ${anonymousWorkouts.size} anonymous workouts to user $userId")
                anonymousWorkouts.forEach {
                    val migrated = it.copy(userId = userId, lastUpdated = System.currentTimeMillis())
                    localRepository.saveWorkout(migrated)
                    firestoreRepository.saveWorkout(userId, migrated)
                }
            }

            // 1. Sync Routines
            Log.d(TAG, "[SYNC] Fetching cloud routines...")
            val cloudRoutines = firestoreRepository.getRoutines(userId)
            val allLocalRoutines = (localRepository as? MockWorkoutRepository)?.getInternalRoutines() ?: emptyList()
            val userLocalRoutines = allLocalRoutines.filter { it.userId == userId }
            
            Log.d(TAG, "[SYNC] Routines: ${cloudRoutines.size} cloud, ${userLocalRoutines.size} local")
            
            cloudRoutines.forEach { cloudRoutine ->
                val localRoutine = userLocalRoutines.find { it.id == cloudRoutine.id }
                if (localRoutine == null || cloudRoutine.lastUpdated > localRoutine.lastUpdated) {
                    Log.d(TAG, "[SYNC] Updating local routine from cloud: ${cloudRoutine.id} (isDeleted=${cloudRoutine.isDeleted})")
                    localRepository.saveRoutine(cloudRoutine)
                }
            }
            
            // Re-fetch local routines after cloud-to-local sync to get the latest state for uploading
            val updatedLocalRoutines = (localRepository as? MockWorkoutRepository)?.getInternalRoutines() ?: emptyList()
            val userLocalRoutinesForUpload = updatedLocalRoutines.filter { it.userId == userId }

            userLocalRoutinesForUpload.forEach { localRoutine ->
                val cloudRoutine = cloudRoutines.find { it.id == localRoutine.id }
                if (cloudRoutine == null || localRoutine.lastUpdated > cloudRoutine.lastUpdated) {
                    Log.d(TAG, "[SYNC] Uploading local routine to cloud: ${localRoutine.id} (isDeleted=${localRoutine.isDeleted})")
                    firestoreRepository.saveRoutine(userId, localRoutine)
                }
            }

            // 2. Sync Workouts
            Log.d(TAG, "[SYNC] Fetching cloud workouts...")
            val cloudWorkouts = firestoreRepository.getWorkouts(userId)
            val allLocalWorkouts = (localRepository as? MockWorkoutRepository)?.getInternalWorkouts() ?: emptyList()
            val userLocalWorkouts = allLocalWorkouts.filter { it.userId == userId }
            
            Log.d(TAG, "[SYNC] Workouts: ${cloudWorkouts.size} cloud, ${userLocalWorkouts.size} local")
            
            cloudWorkouts.forEach { cloudWorkout ->
                val localWorkout = userLocalWorkouts.find { it.id == cloudWorkout.id }
                if (localWorkout == null || cloudWorkout.lastUpdated > localWorkout.lastUpdated) {
                    Log.d(TAG, "[SYNC] Updating local workout from cloud: ${cloudWorkout.id} (isDeleted=${cloudWorkout.isDeleted})")
                    localRepository.saveWorkout(cloudWorkout)
                }
            }
            
            // Re-fetch local workouts after cloud-to-local sync
            val updatedLocalWorkouts = (localRepository as? MockWorkoutRepository)?.getInternalWorkouts() ?: emptyList()
            val userLocalWorkoutsForUpload = updatedLocalWorkouts.filter { it.userId == userId }

            userLocalWorkoutsForUpload.forEach { localWorkout ->
                val cloudWorkout = cloudWorkouts.find { it.id == localWorkout.id }
                if (cloudWorkout == null || localWorkout.lastUpdated > cloudWorkout.lastUpdated) {
                    Log.d(TAG, "[SYNC] Uploading local workout to cloud: ${localWorkout.id} (isDeleted=${localWorkout.isDeleted})")
                    firestoreRepository.saveWorkout(userId, localWorkout)
                }
            }
            
            Log.d(TAG, "[SYNC] completed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "[SYNC] error", e)
        }
    }
}
