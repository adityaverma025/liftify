@file:Suppress("unused")

package com.adityaverma.liftify.workout.domain.pr

import java.time.LocalDateTime

enum class PersonalRecordType {
    MAX_WEIGHT,
    REP_COUNT,
    SET_VOLUME,
    ESTIMATED_ONE_RM
}

data class PersonalRecord(
    val exerciseId: String,
    val exerciseName: String,
    val type: PersonalRecordType,
    val value: Double,
    val workoutId: String,
    val workoutName: String,
    val workoutDate: LocalDateTime,
    val setId: String,
    val weight: Double,
    val reps: Int
)

data class ExercisePersonalRecords(
    val exerciseId: String,
    val exerciseName: String,
    val records: List<PersonalRecord>
) {
    fun recordFor(type: PersonalRecordType): PersonalRecord? {
        return records.firstOrNull { it.type == type }
    }
}


