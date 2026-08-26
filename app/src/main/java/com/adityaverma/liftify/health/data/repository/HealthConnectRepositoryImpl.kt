package com.adityaverma.liftify.health.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.adityaverma.liftify.health.domain.repository.HealthConnectRepository
import com.adityaverma.liftify.health.domain.repository.HealthConnectStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class HealthConnectRepositoryImpl(private val context: Context) : HealthConnectRepository {

    private val providerPackageName = "com.google.android.apps.healthdata"

    private var _healthConnectClient: HealthConnectClient? = null
    private fun getHealthConnectClient(): HealthConnectClient? {
        if (_healthConnectClient != null) return _healthConnectClient

        val status = HealthConnectClient.getSdkStatus(context)
        if (status == HealthConnectClient.SDK_AVAILABLE) {
            try {
                _healthConnectClient = HealthConnectClient.getOrCreate(context)
                Log.d("HealthConnect", "[HC] HealthConnectClient created successfully")
            } catch (e: Exception) {
                Log.e("HealthConnect", "[HC] Failed to create HealthConnectClient: ${e.message}", e)
            }
        } else {
            Log.d("HealthConnect", "[HC] Client not created because SDK status is $status")
        }
        return _healthConnectClient
    }

    override fun isAvailable(): Flow<HealthConnectStatus> = flow {
        val status = HealthConnectClient.getSdkStatus(context)
        Log.d("HealthConnect", "[HC] SDK Status: $status")
        emit(when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE -> HealthConnectStatus.NOT_SUPPORTED
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.PROVIDER_UPDATE_REQUIRED
            else -> HealthConnectStatus.NOT_INSTALLED
        })
    }

    override suspend fun getGrantedPermissions(): Set<String> {
        return try {
            val client = getHealthConnectClient()
            if (client == null) {
                Log.d("HealthConnect", "[HC] Client is NULL (SDK not available or creation failed)")
                return emptySet()
            }
            val granted = client.permissionController.getGrantedPermissions()
            Log.d("HealthConnect", "[HC] SDK returned granted permissions: $granted")
            granted
        } catch (e: Exception) {
            Log.e("HealthConnect", "[HC] Exception getting granted permissions: ${e.javaClass.simpleName}", e)
            emptySet()
        }
    }

    override suspend fun hasAllPermissions(): Boolean {
        val granted = getGrantedPermissions()
        val required = getPermissions()
        Log.d("HealthConnect", "[HC] Required permissions = $required")
        Log.d("HealthConnect", "[HC] Granted permissions = $granted")
        val allGranted = granted.containsAll(required)
        Log.d("HealthConnect", "[HC] All required permissions granted = $allGranted")
        return allGranted
    }

    override fun getPermissions(): Set<String> {
        return setOf(
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getWritePermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class)
        )
    }

    override fun openHealthConnectSettings() {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    override fun openPlayStoreForHealthConnect() {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("market://details?id=$providerPackageName&url=healthconnect%3A%2F%2Fonboarding")
            setPackage("com.android.vending")
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
