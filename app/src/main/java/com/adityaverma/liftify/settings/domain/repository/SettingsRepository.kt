package com.adityaverma.liftify.settings.domain.repository

import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.ui.theme.LiftifyAppearance
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getAppearance(): Flow<LiftifyAppearance>
    suspend fun setAppearance(appearance: LiftifyAppearance)

    fun getWeightUnit(): Flow<WeightUnit>
    suspend fun setWeightUnit(unit: WeightUnit)

    fun getHeightUnit(): Flow<HeightUnit>
    suspend fun setHeightUnit(unit: HeightUnit)

    fun getDefaultRestDuration(): Flow<Int>
    suspend fun setDefaultRestDuration(seconds: Int)

    fun isWeightReminderEnabled(): Flow<Boolean>
    suspend fun setWeightReminderEnabled(enabled: Boolean)

    fun getWeightReminderTime(): Flow<java.time.LocalTime>
    suspend fun setWeightReminderTime(time: java.time.LocalTime)
}
