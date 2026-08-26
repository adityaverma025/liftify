package com.adityaverma.liftify.settings.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.ui.theme.LiftifyAppearance
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class SharedPreferencesSettingsRepository(context: Context) : SettingsRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("liftify_settings", Context.MODE_PRIVATE)

    override fun getAppearance(): Flow<LiftifyAppearance> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "appearance") {
                trySend(getAppearanceValue())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(getAppearanceValue())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setAppearance(appearance: LiftifyAppearance) {
        prefs.edit().putString("appearance", appearance.name).apply()
    }

    override fun getWeightUnit(): Flow<WeightUnit> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "weight_unit") {
                trySend(getWeightUnitValue())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(getWeightUnitValue())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString("weight_unit", unit.name).apply()
    }

    override fun getHeightUnit(): Flow<HeightUnit> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "height_unit") {
                trySend(getHeightUnitValue())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(getHeightUnitValue())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setHeightUnit(unit: HeightUnit) {
        prefs.edit().putString("height_unit", unit.name).apply()
    }

    override fun getDefaultRestDuration(): Flow<Int> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "default_rest_duration") {
                trySend(prefs.getInt("default_rest_duration", 60))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(prefs.getInt("default_rest_duration", 60))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setDefaultRestDuration(seconds: Int) {
        prefs.edit().putInt("default_rest_duration", seconds).apply()
    }

    override fun isWeightReminderEnabled(): Flow<Boolean> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "weight_reminder_enabled") {
                trySend(prefs.getBoolean("weight_reminder_enabled", false))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(prefs.getBoolean("weight_reminder_enabled", false))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setWeightReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("weight_reminder_enabled", enabled).apply()
    }

    override fun getWeightReminderTime(): Flow<LocalTime> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "weight_reminder_time") {
                trySend(getWeightReminderTimeValue())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(getWeightReminderTimeValue())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun setWeightReminderTime(time: LocalTime) {
        prefs.edit().putString("weight_reminder_time", time.format(DateTimeFormatter.ISO_LOCAL_TIME)).apply()
    }

    private fun getWeightReminderTimeValue(): LocalTime {
        val timeStr = prefs.getString("weight_reminder_time", "07:00:00")
        return try {
            LocalTime.parse(timeStr)
        } catch (e: Exception) {
            LocalTime.of(7, 0)
        }
    }

    private fun getAppearanceValue(): LiftifyAppearance {
        val name = prefs.getString("appearance", LiftifyAppearance.SYSTEM.name)
        return try {
            LiftifyAppearance.valueOf(name!!)
        } catch (e: Exception) {
            LiftifyAppearance.SYSTEM
        }
    }

    private fun getWeightUnitValue(): WeightUnit {
        val name = prefs.getString("weight_unit", WeightUnit.KG.name)
        return try {
            WeightUnit.valueOf(name!!)
        } catch (e: Exception) {
            WeightUnit.KG
        }
    }

    private fun getHeightUnitValue(): HeightUnit {
        val name = prefs.getString("height_unit", HeightUnit.CM.name)
        return try {
            HeightUnit.valueOf(name!!)
        } catch (e: Exception) {
            HeightUnit.CM
        }
    }
}
