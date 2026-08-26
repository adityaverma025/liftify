package com.adityaverma.liftify.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.workout.domain.model.Workout
import com.adityaverma.liftify.workout.domain.pr.PersonalRecordCalculator
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import com.adityaverma.liftify.workout.domain.streak.WorkoutStreakCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class HomeViewModel(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val dashboardState: StateFlow<HomeDashboardState> = combine(
        workoutRepository.getWorkouts().distinctUntilChanged(),
        settingsRepository.getWeightUnit().distinctUntilChanged()
    ) { workouts, weightUnit ->
            val now = LocalDate.now()
            val weekStart = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
            
            val workoutsThisWeek = workouts.filter { !it.date.isBefore(weekStart) }
            val totalVolumeThisWeek = workoutsThisWeek.sumOf { it.totalVolume }
            
            val streakSummary = WorkoutStreakCalculator.calculate(workouts, now)
            val allPRs = PersonalRecordCalculator.calculate(workouts)
            val prCount = allPRs.sumOf { it.records.size }

            HomeDashboardState(
                weeklyWorkoutCount = workoutsThisWeek.size,
                weeklyVolume = totalVolumeThisWeek,
                currentStreak = streakSummary.currentStreak,
                longestStreak = streakSummary.longestStreak,
                personalRecordsCount = prCount,
                recentWorkout = workouts.maxByOrNull { it.date },
                weightUnit = weightUnit
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeDashboardState()
        )
}

data class HomeDashboardState(
    val weeklyWorkoutCount: Int = 0,
    val weeklyVolume: Double = 0.0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val personalRecordsCount: Int = 0,
    val recentWorkout: Workout? = null,
    val weightUnit: WeightUnit = WeightUnit.KG
)
