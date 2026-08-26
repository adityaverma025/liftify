package com.adityaverma.liftify.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.auth.domain.repository.LiftifyUser
import com.adityaverma.liftify.profile.domain.model.UserProfile
import com.adityaverma.liftify.profile.domain.repository.UserProfileRepository
import com.adityaverma.liftify.profile.domain.model.WeightEntry
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import android.net.Uri
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val currentUser: StateFlow<LiftifyUser?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val userProfile: StateFlow<UserProfile?> = currentUser.flatMapLatest { user ->
        if (user != null) {
            profileRepository.getUserProfile(user.uid).onEach { profile ->
                if (profile == null && user.name != null) {
                    // Auto-create profile with Google name if none exists
                    viewModelScope.launch {
                        profileRepository.saveUserProfile(UserProfile(userId = user.uid, name = user.name))
                    }
                }
            }
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weightUnit: StateFlow<WeightUnit> = settingsRepository.getWeightUnit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeightUnit.KG)

    val heightUnit: StateFlow<HeightUnit> = settingsRepository.getHeightUnit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HeightUnit.CM)

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    fun updateProfile(name: String?, heightCm: Double?, weightKg: Double?, photoUri: Uri? = null) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val currentProfile = userProfile.value ?: UserProfile(user.uid)
            
            var photoUrl = currentProfile.photoUrl
            if (photoUri != null) {
                photoUrl = profileRepository.uploadProfilePhoto(user.uid, photoUri)
            }

            val updatedHistory = if (weightKg != null && weightKg != currentProfile.currentWeightKg) {
                currentProfile.weightHistory + WeightEntry(LocalDateTime.now(), weightKg)
            } else {
                currentProfile.weightHistory
            }

            val updatedProfile = currentProfile.copy(
                name = name ?: currentProfile.name,
                heightCm = heightCm ?: currentProfile.heightCm,
                currentWeightKg = weightKg ?: currentProfile.currentWeightKg,
                weightHistory = updatedHistory,
                photoUrl = photoUrl ?: currentProfile.photoUrl,
                lastUpdated = System.currentTimeMillis()
            )
            profileRepository.saveUserProfile(updatedProfile)
        }
    }

    fun logWeight(weightKg: Double) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            profileRepository.updateWeight(user.uid, weightKg)
        }
    }
}
