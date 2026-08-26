package com.adityaverma.liftify.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object WeightReminderManager {
    private const val REQUEST_CODE = 2001

    fun schedule(context: Context, time: LocalTime) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WeightReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = LocalDateTime.now()
        var scheduleTime = LocalDateTime.of(LocalDate.now(), time)

        if (scheduleTime.isBefore(now)) {
            scheduleTime = scheduleTime.plusDays(1)
        }

        val triggerAt = scheduleTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
            Log.d("WeightReminderManager", "Scheduled weight reminder for $scheduleTime")
        } catch (e: SecurityException) {
            Log.e("WeightReminderManager", "Failed to schedule exact alarm", e)
            // Fallback to inexact if permission is missing
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WeightReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        Log.d("WeightReminderManager", "Cancelled weight reminder")
    }

    fun reschedule(context: Context) {
        val prefs = context.getSharedPreferences("liftify_settings", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("weight_reminder_enabled", false)
        if (enabled) {
            val timeStr = prefs.getString("weight_reminder_time", "07:00:00")
            val time = try { LocalTime.parse(timeStr) } catch (e: Exception) { LocalTime.of(7, 0) }
            schedule(context, time)
        }
    }
}
