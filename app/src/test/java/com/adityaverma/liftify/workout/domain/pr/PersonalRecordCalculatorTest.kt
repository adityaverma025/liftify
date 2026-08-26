package com.adityaverma.liftify.workout.domain.pr

import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.model.SetType
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class PersonalRecordCalculatorTest {

    @Test
    fun calculatesPrsFromCompletedSetsOnly() {
        val workouts = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
                benchSets = listOf(
                    set("set-1", weight = 100.0, reps = 5, completed = true),
                    set("set-2", weight = 110.0, reps = 3, completed = true),
                    set("set-3", weight = 200.0, reps = 1, completed = false)
                )
            ),
            workout(
                id = "workout-2",
                date = LocalDateTime.of(2026, 1, 3, 8, 0),
                benchSets = listOf(
                    set("set-4", weight = 120.0, reps = 2, completed = true)
                )
            ),
            workout(
                id = "workout-3",
                date = LocalDateTime.of(2026, 1, 4, 8, 0),
                squatSets = listOf(
                    set("set-5", weight = 140.0, reps = 4, completed = true)
                )
            )
        )

        val bench = PersonalRecordCalculator.calculateForExercise(workouts, benchExercise.id)
        val squat = PersonalRecordCalculator.calculateForExercise(workouts, squatExercise.id)

        assertNotNull(bench)
        assertNotNull(squat)

        assertEquals(benchExercise.id, bench?.exerciseId)
        assertEquals(4, bench?.records?.size)
        assertEquals(120.0, recordValue(bench, PersonalRecordType.MAX_WEIGHT), 0.0001)
        assertEquals(5.0, recordValue(bench, PersonalRecordType.REP_COUNT), 0.0001)
        assertEquals(500.0, recordValue(bench, PersonalRecordType.SET_VOLUME), 0.0001)
        assertEquals(128.0, recordValue(bench, PersonalRecordType.ESTIMATED_ONE_RM), 0.0001)

        assertEquals(squatExercise.id, squat?.exerciseId)
        assertEquals(4, squat?.records?.size)
        assertEquals(140.0, recordValue(squat, PersonalRecordType.MAX_WEIGHT), 0.0001)
        assertEquals(4.0, recordValue(squat, PersonalRecordType.REP_COUNT), 0.0001)
        assertEquals(560.0, recordValue(squat, PersonalRecordType.SET_VOLUME), 0.0001)
        assertEquals(158.6666666667, recordValue(squat, PersonalRecordType.ESTIMATED_ONE_RM), 0.0001)
    }

    @Test
    fun recalculatesFromRemainingHistoryAfterEditOrDelete() {
        val originalWorkouts = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
                benchSets = listOf(
                    set("set-1", weight = 100.0, reps = 5, completed = true)
                )
            ),
            workout(
                id = "workout-2",
                date = LocalDateTime.of(2026, 1, 2, 8, 0),
                benchSets = listOf(
                    set("set-2", weight = 120.0, reps = 3, completed = true)
                )
            )
        )

        val afterDelete = listOf(originalWorkouts.first())
        val afterEdit = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
                benchSets = listOf(
                    set("set-1", weight = 100.0, reps = 5, completed = true)
                )
            ),
            workout(
                id = "workout-2",
                date = LocalDateTime.of(2026, 1, 2, 8, 0),
                benchSets = listOf(
                    set("set-2", weight = 115.0, reps = 3, completed = true)
                )
            )
        )

        assertEquals(120.0, recordValue(PersonalRecordCalculator.calculateForExercise(originalWorkouts, benchExercise.id), PersonalRecordType.MAX_WEIGHT), 0.0001)
        assertEquals(100.0, recordValue(PersonalRecordCalculator.calculateForExercise(afterDelete, benchExercise.id), PersonalRecordType.MAX_WEIGHT), 0.0001)
        assertEquals(115.0, recordValue(PersonalRecordCalculator.calculateForExercise(afterEdit, benchExercise.id), PersonalRecordType.MAX_WEIGHT), 0.0001)
    }

    @Test
    fun doesNotCreateFalsePrsForInvalidOrIncompleteData() {
        val workouts = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
                benchSets = listOf(
                    set("set-1", weight = null, reps = null, completed = false),
                    set("set-2", weight = 100.0, reps = 0, completed = true)
                )
            )
        )

        val bench = PersonalRecordCalculator.calculateForExercise(workouts, benchExercise.id)
        assertNotNull(bench)
        assertEquals(1, bench?.records?.size)
        assertEquals(PersonalRecordType.MAX_WEIGHT, bench?.records?.first()?.type)
        assertNull(bench?.recordFor(PersonalRecordType.REP_COUNT))
        assertNull(bench?.recordFor(PersonalRecordType.SET_VOLUME))
        assertNull(bench?.recordFor(PersonalRecordType.ESTIMATED_ONE_RM))
    }

    @Test
    fun separatesDifferentExerciseIdsEvenWithSameName() {
        val workouts = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
                benchSets = listOf(
                    set("set-1", weight = 100.0, reps = 5, completed = true)
                ),
                alternateBenchSets = listOf(
                    set("set-2", weight = 80.0, reps = 8, completed = true)
                )
            )
        )

        val records = PersonalRecordCalculator.calculate(workouts)
        assertEquals(2, records.size)
        assertEquals(setOf(benchExercise.id, alternateBenchExercise.id), records.map { it.exerciseId }.toSet())
    }

    private fun recordValue(
        summary: ExercisePersonalRecords?,
        type: PersonalRecordType
    ): Double {
        return summary?.recordFor(type)?.value ?: error("Missing record for $type")
    }

    private fun workout(
        id: String,
        date: LocalDateTime,
        benchSets: List<WorkoutSet> = emptyList(),
        squatSets: List<WorkoutSet> = emptyList(),
        alternateBenchSets: List<WorkoutSet> = emptyList()
    ): Workout {
        val exercises = buildList {
            if (benchSets.isNotEmpty()) {
                add(WorkoutExercise(benchExercise, benchSets))
            }
            if (squatSets.isNotEmpty()) {
                add(WorkoutExercise(squatExercise, squatSets))
            }
            if (alternateBenchSets.isNotEmpty()) {
                add(WorkoutExercise(alternateBenchExercise, alternateBenchSets))
            }
        }

        return Workout(
            id = id,
            name = "Workout",
            date = date,
            durationSeconds = 0,
            totalVolume = 0.0,
            totalSets = 0,
            exercises = exercises,
            notes = null
        )
    }

    private fun set(
        id: String,
        weight: Double?,
        reps: Int?,
        completed: Boolean
    ): WorkoutSet {
        return WorkoutSet(
            id = id,
            weight = weight,
            reps = reps,
            isCompleted = completed,
            type = SetType.NORMAL
        )
    }

    private val benchExercise = Exercise(
        id = "bench-press",
        name = "Bench Press",
        primaryMuscle = "Chest",
        equipment = "Barbell",
        instructions = ""
    )

    private val squatExercise = Exercise(
        id = "back-squat",
        name = "Back Squat",
        primaryMuscle = "Quadriceps",
        equipment = "Barbell",
        instructions = ""
    )

    private val alternateBenchExercise = Exercise(
        id = "bench-press-alternate",
        name = "Bench Press",
        primaryMuscle = "Chest",
        equipment = "Barbell",
        instructions = ""
    )
}



