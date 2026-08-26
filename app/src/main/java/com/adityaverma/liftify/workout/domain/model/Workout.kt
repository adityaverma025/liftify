package com.adityaverma.liftify.workout.domain.model

import java.time.LocalDateTime

data class Workout(
    val id: String,
    val name: String,
    val date: LocalDateTime,
    val durationSeconds: Long,
    val totalVolume: Double,
    val totalSets: Int,
    val exercises: List<WorkoutExercise>,
    val notes: String? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
    val userId: String? = null,
    val isDeleted: Boolean = false
)

data class WorkoutExercise(
    val exercise: Exercise,
    val sets: List<WorkoutSet>,
    val notes: String? = null,
    val previousSets: List<WorkoutSet> = emptyList()
)

data class WorkoutSet(
    val id: String,
    val weight: Double?,
    val reps: Int?,
    val isCompleted: Boolean = false,
    val type: SetType = SetType.NORMAL
)

enum class SetType {
    NORMAL, WARMUP, DROPSET, FAILURE
}

data class Routine(
    val id: String,
    val name: String,
    val exercises: List<Exercise>,
    val lastPerformed: LocalDateTime? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
    val userId: String? = null,
    val isDeleted: Boolean = false
)
