package com.adityaverma.liftify.workout.data.repository

import android.content.Context
import android.util.Log
import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import com.google.gson.*
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class MockWorkoutRepository(private val context: Context) : WorkoutRepository {
    private val TAG = "MockWorkoutRepository"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDateTime::class.java, JsonSerializer<LocalDateTime> { src, _, _ ->
            JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
        })
        .registerTypeAdapter(LocalDateTime::class.java, JsonDeserializer { json, _, _ ->
            try {
                LocalDateTime.parse(json.asString, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse date: ${json.asString}", e)
                LocalDateTime.now()
            }
        })
        .create()
    
    private val routinesFile = File(context.filesDir, "routines.json")
    private val workoutsFile = File(context.filesDir, "workouts.json")

    private val _routines = MutableStateFlow<List<Routine>>(emptyList())
    private val _workouts = MutableStateFlow<List<Workout>>(emptyList())
    
    private var isLoaded = false

    init {
        scope.launch {
            loadInitialData()
        }
    }

    private suspend fun loadInitialData() = withContext(Dispatchers.IO) {
        val routines = loadRoutinesFromFile()
        val workouts = loadWorkoutsFromFile()
        _routines.value = routines
        _workouts.value = workouts
        isLoaded = true
    }

    override fun getRoutines(): Flow<List<Routine>> = _routines.asStateFlow().map { list ->
        list.filter { !it.isDeleted }
    }

    override suspend fun saveRoutine(routine: Routine) {
        val updatedRoutine = if (routine.lastUpdated == 0L) {
            routine.copy(lastUpdated = System.currentTimeMillis())
        } else {
            routine
        }
        _routines.update { current ->
            val index = current.indexOfFirst { it.id == updatedRoutine.id }
            val newList = if (index != -1) {
                current.toMutableList().apply { set(index, updatedRoutine) }
            } else {
                current + updatedRoutine
            }
            scope.launch { saveRoutinesToFile(newList) }
            newList
        }
    }

    override suspend fun deleteRoutine(id: String) {
        _routines.update { current ->
            val index = current.indexOfFirst { it.id == id }
            val newList = if (index != -1) {
                val deleted = current[index].copy(isDeleted = true, lastUpdated = System.currentTimeMillis())
                current.toMutableList().apply { set(index, deleted) }
            } else {
                current
            }
            scope.launch { saveRoutinesToFile(newList) }
            newList
        }
    }

    override fun getWorkouts(): Flow<List<Workout>> = _workouts.asStateFlow().map { list ->
        list.filter { !it.isDeleted }
    }

    override suspend fun saveWorkout(workout: Workout) {
        val normalizedWorkout = workout.normalizeForStorage()
        _workouts.update { current ->
            val index = current.indexOfFirst { it.id == normalizedWorkout.id }
            val newList = if (index != -1) {
                current.toMutableList().apply { set(index, normalizedWorkout) }
            } else {
                current + normalizedWorkout
            }
            scope.launch { saveWorkoutsToFile(newList) }
            newList
        }
    }

    override suspend fun getWorkoutById(id: String): Workout? {
        return _workouts.value.find { it.id == id && !it.isDeleted }
    }

    override suspend fun deleteWorkout(id: String) {
        _workouts.update { current ->
            val index = current.indexOfFirst { it.id == id }
            val newList = if (index != -1) {
                val deleted = current[index].copy(isDeleted = true, lastUpdated = System.currentTimeMillis())
                current.toMutableList().apply { set(index, deleted) }
            } else {
                current
            }
            scope.launch { saveWorkoutsToFile(newList) }
            newList
        }
    }

    fun getInternalRoutines(): List<Routine> = _routines.value
    fun getInternalWorkouts(): List<Workout> = _workouts.value

    private fun loadRoutinesFromFile(): List<Routine> {
        if (!routinesFile.exists()) return emptyList()
        return try {
            val json = routinesFile.readText()
            val type = object : TypeToken<List<Routine>>() {}.type
            val list = gson.fromJson<List<Routine>>(json, type) ?: emptyList()
            list.map { routine ->
                routine.copy(
                    id = routine.id ?: UUID.randomUUID().toString(),
                    name = routine.name ?: "Unnamed Routine",
                    exercises = routine.exercises ?: emptyList(),
                    lastUpdated = if (routine.lastUpdated == 0L) System.currentTimeMillis() else routine.lastUpdated
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load routines", e)
            emptyList()
        }
    }

    private suspend fun saveRoutinesToFile(routines: List<Routine>) = withContext(Dispatchers.IO) {
        try {
            val json = gson.toJson(routines)
            routinesFile.writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save routines", e)
        }
    }

    private fun loadWorkoutsFromFile(): List<Workout> {
        if (!workoutsFile.exists()) return emptyList()
        return try {
            val json = workoutsFile.readText()
            val jsonArray = JsonParser.parseString(json).asJsonArray
            val workouts = mutableListOf<Workout>()
            
            for (element in jsonArray) {
                try {
                    val workout = gson.fromJson(element, Workout::class.java)
                    if (workout != null) {
                        workouts.add(sanitizeWorkout(workout))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse individual workout item", e)
                }
            }
            workouts
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load workouts file", e)
            emptyList()
        }
    }

    private fun sanitizeWorkout(workout: Workout): Workout {
        val exercises = workout.exercises ?: emptyList()
        var totalVolume = workout.totalVolume
        var totalSets = workout.totalSets
        
        if (totalVolume == 0.0 || totalSets == 0) {
            val completedSets = exercises.flatMap { it.sets ?: emptyList() }.filter { it.isCompleted }
            totalVolume = completedSets.sumOf { (it.weight ?: 0.0) * (it.reps ?: 0) }
            totalSets = completedSets.size
        }

        return workout.copy(
            id = workout.id ?: UUID.randomUUID().toString(),
            name = workout.name ?: "Workout",
            date = workout.date ?: LocalDateTime.now(),
            exercises = exercises,
            totalVolume = totalVolume,
            totalSets = totalSets,
            lastUpdated = if (workout.lastUpdated == 0L) System.currentTimeMillis() else workout.lastUpdated
        )
    }

    private fun Workout.normalizeForStorage(): Workout {
        val completedSets = exercises.flatMap { it.sets }.filter { it.isCompleted }
        val totalVolume = completedSets.sumOf { (it.weight ?: 0.0) * (it.reps ?: 0) }
        val totalSets = completedSets.size

        return copy(
            name = name.trim().ifBlank { "Workout" },
            totalVolume = totalVolume,
            totalSets = totalSets,
            lastUpdated = if (this.lastUpdated == 0L) System.currentTimeMillis() else this.lastUpdated
        )
    }

    private suspend fun saveWorkoutsToFile(workouts: List<Workout>) = withContext(Dispatchers.IO) {
        try {
            val json = gson.toJson(workouts)
            workoutsFile.writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save workouts", e)
        }
    }
}
