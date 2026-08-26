package com.adityaverma.liftify.screens.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.auth.domain.repository.LiftifyUser
import com.adityaverma.liftify.health.domain.repository.HealthConnectRepository
import com.adityaverma.liftify.health.domain.repository.HealthConnectStatus
import com.adityaverma.liftify.reminder.WeightReminderManager
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.ui.theme.LiftifyAppearance
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val healthConnectRepository: HealthConnectRepository
) : ViewModel() {

    val appearance: StateFlow<LiftifyAppearance> = settingsRepository.getAppearance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiftifyAppearance.SYSTEM)

    val currentUser: StateFlow<LiftifyUser?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weightUnit: StateFlow<WeightUnit> = settingsRepository.getWeightUnit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeightUnit.KG)

    val heightUnit: StateFlow<HeightUnit> = settingsRepository.getHeightUnit()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HeightUnit.CM)

    val isWeightReminderEnabled: StateFlow<Boolean> = settingsRepository.isWeightReminderEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val weightReminderTime: StateFlow<LocalTime> = settingsRepository.getWeightReminderTime()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalTime.of(7, 0))

    val healthConnectStatus: StateFlow<HealthConnectStatus> = healthConnectRepository.isAvailable()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HealthConnectStatus.NOT_SUPPORTED)

    private val _isHealthConnectConnected = MutableStateFlow(false)
    val isHealthConnectConnected = _isHealthConnectConnected.asStateFlow()

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        checkHealthConnectConnection()
    }

    fun checkHealthConnectConnection() {
        viewModelScope.launch {
            _isHealthConnectConnected.value = healthConnectRepository.hasAllPermissions()
        }
    }

    fun setAppearance(appearance: LiftifyAppearance) {
        viewModelScope.launch {
            settingsRepository.setAppearance(appearance)
        }
    }

    fun setWeightUnit(unit: WeightUnit) {
        viewModelScope.launch {
            settingsRepository.setWeightUnit(unit)
        }
    }

    fun setHeightUnit(unit: HeightUnit) {
        viewModelScope.launch {
            settingsRepository.setHeightUnit(unit)
        }
    }

    fun setWeightReminderEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWeightReminderEnabled(enabled)
            if (enabled) {
                WeightReminderManager.schedule(context, weightReminderTime.value)
            } else {
                WeightReminderManager.cancel(context)
            }
        }
    }

    fun setWeightReminderTime(context: Context, time: LocalTime) {
        viewModelScope.launch {
            settingsRepository.setWeightReminderTime(time)
            if (isWeightReminderEnabled.value) {
                WeightReminderManager.schedule(context, time)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    fun deleteAccount() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.deleteAccount()
            _uiState.update { it.copy(isLoading = false) }
            result.onFailure { error ->
                _uiState.update { it.copy(error = error.message ?: "Failed to delete account") }
                if (error.message?.contains("recent", ignoreCase = true) == true) {
                    _uiState.update { it.copy(requiresReauth = true) }
                }
            }
        }
    }

    fun reauthenticateAndDelete(password: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val reauthResult = authRepository.reauthenticate(password)
            reauthResult.onSuccess {
                val deleteResult = authRepository.deleteAccount()
                _uiState.update { it.copy(isLoading = false) }
                deleteResult.onFailure { error ->
                    _uiState.update { it.copy(error = error.message ?: "Failed to delete account after re-authentication") }
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, error = "Re-authentication failed: ${error.message}") }
            }
        }
    }

    fun clearReauthFlag() {
        _uiState.update { it.copy(requiresReauth = false) }
    }
}

data class SettingsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val requiresReauth: Boolean = false
)
