package com.adityaverma.liftify.workout.data.repository

import android.util.Log
import com.adityaverma.liftify.workout.domain.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date

class FirestoreWorkoutRepository(private val db: FirebaseFirestore) {
    private val TAG = "FirestoreWorkoutRepo"

    suspend fun saveWorkout(userId: String, workout: Workout) {
        try {
            val workoutMap = workout.toFirestoreMap()
            db.collection("users").document(userId)
                .collection("workouts").document(workout.id)
                .set(workoutMap, SetOptions.merge())
                .await()
            Log.d(TAG, "Successfully saved workout ${workout.id} to Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving workout to Firestore", e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: String) {
        try {
            db.collection("users").document(userId)
                .collection("workouts").document(workoutId)
                .delete()
                .await()
            Log.d(TAG, "Successfully deleted workout $workoutId from Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting workout from Firestore", e)
        }
    }

    suspend fun getWorkouts(userId: String): List<Workout> {
        return try {
            Log.d(TAG, "Fetching workouts from Firestore for user: $userId")
            val snapshot = db.collection("users").document(userId)
                .collection("workouts")
                .get()
                .await()
            val workouts = snapshot.documents.mapNotNull { it.toWorkout() }
            Log.d(TAG, "Fetched ${workouts.size} workouts from Firestore")
            workouts
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching workouts from Firestore", e)
            emptyList()
        }
    }

    suspend fun saveRoutine(userId: String, routine: Routine) {
        try {
            val routineMap = routine.toFirestoreMap()
            db.collection("users").document(userId)
                .collection("routines").document(routine.id)
                .set(routineMap, SetOptions.merge())
                .await()
            Log.d(TAG, "Successfully saved routine ${routine.id} to Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving routine to Firestore", e)
        }
    }

    suspend fun deleteRoutine(userId: String, routineId: String) {
        try {
            db.collection("users").document(userId)
                .collection("routines").document(routineId)
                .delete()
                .await()
            Log.d(TAG, "Successfully deleted routine $routineId from Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting routine from Firestore", e)
        }
    }

    suspend fun getRoutines(userId: String): List<Routine> {
        return try {
            Log.d(TAG, "Fetching routines from Firestore for user: $userId")
            val snapshot = db.collection("users").document(userId)
                .collection("routines")
                .get()
                .await()
            val routines = snapshot.documents.mapNotNull { it.toRoutine() }
            Log.d(TAG, "Fetched ${routines.size} routines from Firestore")
            routines
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching routines from Firestore", e)
            emptyList()
        }
    }

    // Helper functions for mapping
    private fun Workout.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "date" to date.toTimestamp(),
        "durationSeconds" to durationSeconds,
        "totalVolume" to totalVolume,
        "totalSets" to totalSets,
        "exercises" to exercises.map { it.toFirestoreMap() },
        "notes" to notes,
        "lastUpdated" to lastUpdated,
        "userId" to userId,
        "isDeleted" to isDeleted
    )

    private fun WorkoutExercise.toFirestoreMap(): Map<String, Any?> = mapOf(
        "exercise" to exercise.toFirestoreMap(),
        "sets" to sets.map { it.toFirestoreMap() },
        "notes" to notes
    )

    private fun Exercise.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "primaryMuscle" to primaryMuscle,
        "equipment" to equipment,
        "instructions" to instructions
    )

    private fun WorkoutSet.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "weight" to weight,
        "reps" to reps,
        "isCompleted" to isCompleted,
        "type" to type.name
    )

    private fun Routine.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "exercises" to exercises.map { it.toFirestoreMap() },
        "lastPerformed" to lastPerformed?.toTimestamp(),
        "lastUpdated" to lastUpdated,
        "userId" to userId,
        "isDeleted" to isDeleted
    )

    private fun com.google.firebase.firestore.DocumentSnapshot.toWorkout(): Workout? {
        return try {
            val data = data ?: return null
            val exercisesRaw = data["exercises"] as? List<*>
            val exerciseList = exercisesRaw?.mapNotNull { item ->
                try {
                    (item as? Map<*, *>)?.let { map ->
                        @Suppress("UNCHECKED_CAST")
                        (map as Map<String, Any?>).toWorkoutExercise()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error mapping WorkoutExercise in workout ${this.id}", e)
                    null
                }
            } ?: emptyList()

            Workout(
                id = data["id"] as? String ?: this.id,
                name = data["name"] as? String ?: "Workout",
                date = (data["date"] as? Timestamp)?.toLocalDateTime() ?: LocalDateTime.now(),
                durationSeconds = (data["durationSeconds"] as? Number)?.toLong() ?: 0L,
                totalVolume = (data["totalVolume"] as? Number)?.toDouble() ?: 0.0,
                totalSets = (data["totalSets"] as? Number)?.toInt() ?: 0,
                exercises = exerciseList,
                notes = data["notes"] as? String,
                lastUpdated = (data["lastUpdated"] as? Number)?.toLong() ?: 0L,
                userId = data["userId"] as? String,
                isDeleted = data["isDeleted"] as? Boolean ?: false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error mapping document to Workout: ${this.id}", e)
            null
        }
    }

    private fun Map<String, Any?>.toWorkoutExercise(): WorkoutExercise {
        val exerciseRaw = this["exercise"] as Map<*, *>
        val setsRaw = this["sets"] as? List<*>
        
        @Suppress("UNCHECKED_CAST")
        val exercise = (exerciseRaw as Map<String, Any?>).toExercise()
        
        val setList = setsRaw?.mapNotNull { item ->
            (item as? Map<*, *>)?.let { map ->
                @Suppress("UNCHECKED_CAST")
                (map as Map<String, Any?>).toWorkoutSet()
            }
        } ?: emptyList()

        return WorkoutExercise(
            exercise = exercise,
            sets = setList,
            notes = this["notes"] as? String
        )
    }

    private fun Map<String, Any?>.toExercise(): Exercise {
        return Exercise(
            id = this["id"] as String,
            name = this["name"] as String,
            primaryMuscle = this["primaryMuscle"] as? String ?: this["muscleGroup"] as? String ?: "Unknown",
            equipment = this["equipment"] as? String ?: "Other",
            instructions = this["instructions"] as? String ?: ""
        )
    }

    private fun Map<String, Any?>.toWorkoutSet(): WorkoutSet {
        return WorkoutSet(
            id = this["id"] as String,
            weight = (this["weight"] as? Number)?.toDouble(),
            reps = (this["reps"] as? Number)?.toInt(),
            isCompleted = this["isCompleted"] as Boolean,
            type = SetType.valueOf(this["type"] as String)
        )
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toRoutine(): Routine? {
        return try {
            val data = data ?: return null
            val exercisesRaw = data["exercises"] as? List<*>
            val exerciseList = exercisesRaw?.mapNotNull { item ->
                try {
                    (item as? Map<*, *>)?.let { map ->
                        @Suppress("UNCHECKED_CAST")
                        (map as Map<String, Any?>).toExercise()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error mapping Exercise in routine ${this.id}", e)
                    null
                }
            } ?: emptyList()

            Routine(
                id = data["id"] as? String ?: this.id,
                name = data["name"] as? String ?: "Routine",
                exercises = exerciseList,
                lastPerformed = (data["lastPerformed"] as? Timestamp)?.toLocalDateTime(),
                lastUpdated = (data["lastUpdated"] as? Number)?.toLong() ?: 0L,
                userId = data["userId"] as? String,
                isDeleted = data["isDeleted"] as? Boolean ?: false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error mapping document to Routine: ${this.id}", e)
            null
        }
    }

    private fun LocalDateTime.toTimestamp(): Timestamp {
        val instant = this.toInstant(ZoneOffset.UTC)
        return Timestamp(Date.from(instant))
    }

    private fun Timestamp.toLocalDateTime(): LocalDateTime {
        return LocalDateTime.ofInstant(this.toDate().toInstant(), ZoneOffset.UTC)
    }
}
