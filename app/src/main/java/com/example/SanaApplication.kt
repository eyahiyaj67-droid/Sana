package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class SanaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_WAKE_WORD,
                "Sana Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background wake-word service for hands-free 'Hey Sana' activation"
                setShowBadge(false)
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Sana Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for Sana assistant reminders and alarms"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
            manager?.createNotificationChannel(reminderChannel)
        }
    }

    companion object {
        const val CHANNEL_WAKE_WORD = "sana_wake_word_channel"
        const val CHANNEL_REMINDERS = "sana_reminders_channel"
    }
}
