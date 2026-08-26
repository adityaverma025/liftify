@file:Suppress("unused")

package com.adityaverma.liftify.workout.domain.pr

import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import java.time.LocalDateTime

object PersonalRecordCalculator {

    fun calculate(workouts: List<Workout>): List<ExercisePersonalRecords> {
        val candidatesByExercise = workouts
            .flatMap { workout ->
                workout.exercises.flatMap { workoutExercise ->
                    workoutExercise.sets.mapIndexed { setIndex, set ->
                        toCandidates(workout, workoutExercise, set, setIndex)
                    }.flatten()
                }
            }
            .groupBy { it.exerciseId }

        return candidatesByExercise.entries
            .mapNotNull { (exerciseKey, candidates) ->
                val records = PersonalRecordType.entries.mapNotNull { type ->
                    candidates
                        .filter { it.type == type }
                        .maxWithOrNull(CandidateComparator)
                        ?.toRecord()
                }

                if (records.isEmpty()) {
                    null
                } else {
                    val latestCandidate = candidates.maxWithOrNull(CandidateComparator)
                    ExercisePersonalRecords(
                        exerciseId = exerciseKey,
                        exerciseName = latestCandidate?.exerciseName ?: candidates.first().exerciseName,
                        records = records
                    )
                }
            }
            .sortedBy { it.exerciseName.lowercase() }
    }

    fun calculateForExercise(workouts: List<Workout>, exerciseId: String): ExercisePersonalRecords? {
        return calculate(workouts).firstOrNull { it.exerciseId == exerciseId }
    }

    private fun toCandidates(
        workout: Workout,
        workoutExercise: WorkoutExercise,
        set: WorkoutSet,
        setIndex: Int
    ): List<PersonalRecordCandidate> {
        if (!set.isCompleted) return emptyList()

        val weight = set.weight?.takeIf { it > 0.0 }
        val reps = set.reps?.takeIf { it > 0 }
        val base = PersonalRecordCandidate(
            exerciseId = workoutExercise.exercise.id,
            exerciseName = workoutExercise.exercise.name,
            workoutId = workout.id,
            workoutName = workout.name,
            workoutDate = workout.date,
            setId = set.id,
            setIndex = setIndex,
            weight = weight,
            reps = reps,
            type = null,
            value = null
        )

        val candidates = mutableListOf<PersonalRecordCandidate>()

        if (weight != null) {
            candidates += base.copy(
                type = PersonalRecordType.MAX_WEIGHT,
                value = weight
            )
        }

        if (reps != null) {
            candidates += base.copy(
                type = PersonalRecordType.REP_COUNT,
                value = reps.toDouble()
            )
        }

        if (weight != null && reps != null) {
            val setVolume = weight * reps
            candidates += base.copy(
                type = PersonalRecordType.SET_VOLUME,
                value = setVolume
            )
            candidates += base.copy(
                type = PersonalRecordType.ESTIMATED_ONE_RM,
                value = estimateOneRepMax(weight, reps)
            )
        }

        return candidates
    }

    private fun estimateOneRepMax(weight: Double, reps: Int): Double {
        return weight * (1.0 + reps / 30.0)
    }

    private fun PersonalRecordCandidate.toRecord(): PersonalRecord {
        return PersonalRecord(
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            type = type ?: error("Record type is required"),
            value = value ?: error("Record value is required"),
            workoutId = workoutId,
            workoutName = workoutName,
            workoutDate = workoutDate,
            setId = setId,
            weight = weight ?: 0.0,
            reps = reps ?: 0
        )
    }

    private data class PersonalRecordCandidate(
        val exerciseId: String,
        val exerciseName: String,
        val workoutId: String,
        val workoutName: String,
        val workoutDate: LocalDateTime,
        val setId: String,
        val setIndex: Int,
        val weight: Double?,
        val reps: Int?,
        val type: PersonalRecordType?,
        val value: Double?
    )

    private object CandidateComparator : Comparator<PersonalRecordCandidate> {
        override fun compare(
            left: PersonalRecordCandidate,
            right: PersonalRecordCandidate
        ): Int {
            val valueComparison = compareValues(left.value, right.value)
            if (valueComparison != 0) return valueComparison

            val dateComparison = compareValues(left.workoutDate, right.workoutDate)
            if (dateComparison != 0) return dateComparison

            val workoutComparison = compareValues(left.workoutId, right.workoutId)
            if (workoutComparison != 0) return workoutComparison

            return compareValues(left.setIndex, right.setIndex)
        }
    }
}



