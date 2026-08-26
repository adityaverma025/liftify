package com.adityaverma.liftify

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class LiftifyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val weightChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Weight Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders to log your weight"
            }

            val restChannel = NotificationChannel(
                REST_TIMER_CHANNEL_ID,
                "Rest Timer",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications when your rest timer finishes"
            }

            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(weightChannel)
            notificationManager.createNotificationChannel(restChannel)
        }
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "weight_reminder_channel"
        const val REST_TIMER_CHANNEL_ID = "rest_timer_channel"
    }
}
