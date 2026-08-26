package com.adityaverma.liftify.health.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.health.domain.repository.HealthConnectRepository
import com.adityaverma.liftify.health.domain.repository.HealthConnectStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HealthConnectViewModel(
    private val repository: HealthConnectRepository
) : ViewModel() {

    val status: StateFlow<HealthConnectStatus> = repository.isAvailable()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HealthConnectStatus.NOT_SUPPORTED)

    private val _uiState = MutableStateFlow(HealthConnectUiState())
    val uiState = _uiState.asStateFlow()

    init {
        checkPermissions()
    }

    fun checkPermissions() {
        viewModelScope.launch {
            val required = repository.getPermissions()
            val granted = repository.getGrantedPermissions()
            
            val missing = required.filter { it !in granted }
            
            Log.d("HealthConnect", "[HC] REQUIRED = $required")
            Log.d("HealthConnect", "[HC] GRANTED  = $granted")
            Log.d("HealthConnect", "[HC] MISSING  = $missing")

            val connectionState = when {
                missing.isEmpty() -> HealthConnectionState.CONNECTED
                granted.intersect(required).isNotEmpty() -> HealthConnectionState.PARTIALLY_CONNECTED
                else -> HealthConnectionState.DISCONNECTED
            }

            _uiState.update { 
                it.copy(
                    connectionState = connectionState,
                    grantedPermissions = granted
                )
            }
            
            Log.d("HealthConnect", "[HC] Final connected state = ${connectionState == HealthConnectionState.CONNECTED}")
        }
    }

    fun getPermissions() = repository.getPermissions()

    fun openHealthConnectSettings() = repository.openHealthConnectSettings()

    fun openPlayStoreForHealthConnect() = repository.openPlayStoreForHealthConnect()
}

enum class HealthConnectionState {
    CONNECTED,
    PARTIALLY_CONNECTED,
    DISCONNECTED
}

data class HealthConnectUiState(
    val connectionState: HealthConnectionState = HealthConnectionState.DISCONNECTED,
    val grantedPermissions: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)
