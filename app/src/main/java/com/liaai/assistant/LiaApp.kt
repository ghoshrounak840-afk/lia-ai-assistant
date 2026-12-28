package com.liaai.assistant

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.liaai.assistant.core.AssistantStateHub

class LiaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        AssistantStateHub.init(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val serviceChannel = NotificationChannel(
                CHANNEL_ALWAYS_ON,
                "Always-On Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Lia & Jarvis ready for voice commands"
                setShowBadge(false)
            }
            val alertChannel = NotificationChannel(
                CHANNEL_SCHEDULED,
                "Scheduled Messages & Replies",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for scheduled messages and incoming replies"
            }
            nm.createNotificationChannel(serviceChannel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    companion object {
        const val CHANNEL_ALWAYS_ON = "lia_always_on_channel"
        const val CHANNEL_SCHEDULED = "lia_scheduled_channel"
    }
}
