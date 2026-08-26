package com.adityaverma.liftify.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.auth.presentation.forgotpassword.ForgotPasswordViewModel
import com.adityaverma.liftify.auth.presentation.login.LoginViewModel
import com.adityaverma.liftify.auth.presentation.register.RegisterViewModel
import com.adityaverma.liftify.profile.domain.repository.UserProfileRepository
import com.adityaverma.liftify.screens.profile.ProfileViewModel
import com.adityaverma.liftify.screens.settings.viewmodel.SettingsViewModel
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import com.adityaverma.liftify.workout.presentation.active.WorkoutViewModel

class LiftifyViewModelFactory(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val workoutRepository: WorkoutRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> {
                LoginViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(RegisterViewModel::class.java) -> {
                RegisterViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(ForgotPasswordViewModel::class.java) -> {
                ForgotPasswordViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(authRepository, userProfileRepository, settingsRepository) as T
            }
            modelClass.isAssignableFrom(WorkoutViewModel::class.java) -> {
                WorkoutViewModel(workoutRepository!!, settingsRepository, userProfileRepository, authRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
