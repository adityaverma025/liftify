@file:Suppress("unused")

package com.adityaverma.liftify.workout.domain.streak

import com.adityaverma.liftify.workout.domain.model.Workout
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

object WorkoutStreakCalculator {

    fun calculate(
        workouts: List<Workout>,
        today: LocalDate = LocalDate.now()
    ): WorkoutStreakSummary {
        val weekFields = WeekFields.of(Locale.getDefault())
        val activeWeeks = workouts
            .asSequence()
            .filter { it.isCompletedWorkout() }
            .map { it.date.toLocalDate() }
            .filter { !it.isAfter(today) }
            .map { it.with(weekFields.dayOfWeek(), 1L) } // Use 1L to avoid ambiguous call if needed
            .distinct()
            .sorted()
            .toList()

        if (activeWeeks.isEmpty()) {
            return WorkoutStreakSummary(
                currentStreak = 0,
                longestStreak = 0,
                activeWorkoutWeeks = 0
            )
        }

        val currentStreak = calculateCurrentStreak(activeWeeks, today, weekFields)
        val longestStreak = calculateLongestStreak(activeWeeks)

        return WorkoutStreakSummary(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            activeWorkoutWeeks = activeWeeks.size
        )
    }

    private fun calculateCurrentStreak(activeWeeks: List<LocalDate>, today: LocalDate, weekFields: WeekFields): Int {
        val currentWeekStart = today.with(weekFields.dayOfWeek(), 1L)
        val lastWeekStart = currentWeekStart.minusWeeks(1)
        
        val startWeek = when {
            currentWeekStart in activeWeeks -> currentWeekStart
            lastWeekStart in activeWeeks -> lastWeekStart
            else -> return 0
        }

        var streak = 0
        var cursor = startWeek
        val activeWeekSet = activeWeeks.toHashSet()

        while (cursor in activeWeekSet) {
            streak++
            cursor = cursor.minusWeeks(1)
        }

        return streak
    }

    private fun calculateLongestStreak(activeWeeks: List<LocalDate>): Int {
        var longest = 1
        var current = 1

        for (index in 1 until activeWeeks.size) {
            if (activeWeeks[index] == activeWeeks[index - 1].plusWeeks(1)) {
                current++
            } else {
                current = 1
            }
            if (current > longest) {
                longest = current
            }
        }

        return longest
    }

    private fun Workout.isCompletedWorkout(): Boolean {
        return exercises.any { workoutExercise ->
            workoutExercise.sets.any { it.isCompleted }
        }
    }
}


