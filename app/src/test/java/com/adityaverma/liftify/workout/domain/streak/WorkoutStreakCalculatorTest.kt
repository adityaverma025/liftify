package com.adityaverma.liftify.workout.domain.streak

import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.model.SetType
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.model.WorkoutExercise
import com.adityaverma.liftify.workout.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class WorkoutStreakCalculatorTest {

    @Test
    fun noWorkoutsReturnsZeroStreaks() {
        val summary = WorkoutStreakCalculator.calculate(
            emptyList(),
            today = LocalDateTime.of(2026, 1, 10, 12, 0).toLocalDate(),
        )

        assertSummary(summary, current = 0, longest = 0, activeWeeks = 0)
    }

    @Test
    fun firstWorkoutCountsAsOneEvenWhenItWasYesterday() {
        val today = LocalDateTime.of(2026, 1, 2, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 1, 8, 0),
            ),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 1, longest = 1, activeWeeks = 1)
    }

    @Test
    fun oneWorkoutTodayCountsAsOne() {
        val today = LocalDateTime.of(2026, 1, 2, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 2, 8, 0),
            ),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 1, longest = 1, activeWeeks = 1)
    }

    @Test
    fun consecutiveWeeksProduceMatchingCurrentAndLongestStreaks() {
        val today = LocalDateTime.of(2026, 1, 15, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 3, longest = 3, activeWeeks = 3)
    }

    @Test
    fun multipleWorkoutsInOneWeekCountAsOneActiveWeek() {
        val today = LocalDateTime.of(2026, 1, 3, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 2, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 3, 18, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 1, longest = 1, activeWeeks = 1)
    }

    @Test
    fun missedWeekBreaksTheCurrentStreak() {
        val today = LocalDateTime.of(2026, 1, 15, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 1, longest = 1, activeWeeks = 2)
    }

    @Test
    fun missedMultipleWeeksDropsCurrentStreakToZero() {
        val today = LocalDateTime.of(2026, 1, 22, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 0, longest = 2, activeWeeks = 2)
    }

    @Test
    fun longestStreakCanRemainHigherThanCurrentStreak() {
        val today = LocalDateTime.of(2026, 1, 29, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
            completedWorkout("workout-4", LocalDateTime.of(2026, 1, 29, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 1, longest = 3, activeWeeks = 4)
    }

    @Test
    fun editingWorkoutCanBreakAStreak() {
        val today = LocalDateTime.of(2026, 1, 22, 12, 0).toLocalDate()
        val originalWorkouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )
        val editedWorkouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 22, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )

        val originalSummary = WorkoutStreakCalculator.calculate(originalWorkouts, today)
        val editedSummary = WorkoutStreakCalculator.calculate(editedWorkouts, today)

        assertSummary(originalSummary, current = 3, longest = 3, activeWeeks = 3)
        assertSummary(editedSummary, current = 2, longest = 2, activeWeeks = 3)
    }

    @Test
    fun deletingWorkoutRecalculatesTheRemainingStreak() {
        val today = LocalDateTime.of(2026, 1, 15, 12, 0).toLocalDate()
        val originalWorkouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )
        val afterDelete = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
        )

        val originalSummary = WorkoutStreakCalculator.calculate(originalWorkouts, today)
        val deletedSummary = WorkoutStreakCalculator.calculate(afterDelete, today)

        assertSummary(originalSummary, current = 3, longest = 3, activeWeeks = 3)
        assertSummary(deletedSummary, current = 1, longest = 1, activeWeeks = 2)
    }

    @Test
    fun futureWorkoutDoesNotIncreaseTheStreak() {
        val today = LocalDateTime.of(2026, 1, 3, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 10, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 0, longest = 0, activeWeeks = 0)
    }

    @Test
    fun incompleteWorkoutDoesNotCountTowardTheStreak() {
        val today = LocalDateTime.of(2026, 1, 3, 12, 0).toLocalDate()
        val workouts = listOf(
            workout(
                id = "workout-1",
                date = LocalDateTime.of(2026, 1, 3, 8, 0),
                sets = listOf(
                    WorkoutSet(
                        id = "set-1",
                        weight = 100.0,
                        reps = 5,
                        isCompleted = false,
                        type = SetType.NORMAL,
                    ),
                ),
            ),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 0, longest = 0, activeWeeks = 0)
    }

    @Test
    fun unsortedWorkoutHistoryStillCalculatesCorrectly() {
        val today = LocalDateTime.of(2026, 1, 15, 12, 0).toLocalDate()
        val workouts = listOf(
            completedWorkout("workout-3", LocalDateTime.of(2026, 1, 15, 8, 0)),
            completedWorkout("workout-1", LocalDateTime.of(2026, 1, 1, 8, 0)),
            completedWorkout("workout-2", LocalDateTime.of(2026, 1, 8, 8, 0)),
        )

        val summary = WorkoutStreakCalculator.calculate(workouts, today)

        assertSummary(summary, current = 3, longest = 3, activeWeeks = 3)
    }

    private fun assertSummary(
        summary: WorkoutStreakSummary,
        current: Int,
        longest: Int,
        activeWeeks: Int,
    ) {
        assertEquals(current, summary.currentStreak)
        assertEquals(longest, summary.longestStreak)
        assertEquals(activeWeeks, summary.activeWorkoutWeeks)
    }

    private fun completedWorkout(
        id: String,
        date: LocalDateTime,
        sets: List<WorkoutSet> = listOf(
            WorkoutSet(
                id = "set-$id",
                weight = 100.0 + date.dayOfMonth,
                reps = 5 + (date.dayOfMonth % 3),
                isCompleted = true,
                type = SetType.NORMAL,
            ),
        ),
    ): Workout {
        return workout(id, date, sets)
    }

    private fun workout(
        id: String,
        date: LocalDateTime,
        sets: List<WorkoutSet>,
    ): Workout {
        return Workout(
            id = id,
            name = "Workout",
            date = date,
            durationSeconds = 0,
            totalVolume = 0.0,
            totalSets = 0,
            exercises = listOf(
                WorkoutExercise(
                    exercise = exercise,
                    sets = sets,
                ),
            ),
            notes = null,
        )
    }

    private val exercise = Exercise(
        id = "bench-press",
        name = "Bench Press",
        primaryMuscle = "Chest",
        equipment = "Barbell",
        instructions = "",
    )
}

