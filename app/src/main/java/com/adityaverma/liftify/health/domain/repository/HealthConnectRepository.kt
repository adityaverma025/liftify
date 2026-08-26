package com.adityaverma.liftify.health.domain.repository

import kotlinx.coroutines.flow.Flow

interface HealthConnectRepository {
    fun isAvailable(): Flow<HealthConnectStatus>
    suspend fun getGrantedPermissions(): Set<String>
    suspend fun hasAllPermissions(): Boolean
    fun getPermissions(): Set<String>
    fun openHealthConnectSettings()
    fun openPlayStoreForHealthConnect()
}

enum class HealthConnectStatus {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_SUPPORTED,
    PROVIDER_UPDATE_REQUIRED
}
