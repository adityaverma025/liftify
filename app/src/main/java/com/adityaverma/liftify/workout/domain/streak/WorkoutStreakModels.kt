@file:Suppress("unused")

package com.adityaverma.liftify.workout.domain.streak

data class WorkoutStreakSummary(
    val currentStreak: Int, // Weeks
    val longestStreak: Int, // Weeks
    val activeWorkoutWeeks: Int
)

