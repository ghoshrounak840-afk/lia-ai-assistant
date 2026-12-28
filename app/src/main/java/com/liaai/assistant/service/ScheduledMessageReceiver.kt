package com.liaai.assistant.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.liaai.assistant.LiaApp
import com.liaai.assistant.MainActivity
import com.liaai.assistant.R
import com.liaai.assistant.core.AssistantStateHub
import com.liaai.assistant.core.CommandExecutor
import com.liaai.assistant.data.ChatMessage

class ScheduledMessageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AssistantStateHub.init(context)
        val taskId = intent.getStringExtra("task_id").orEmpty()
        val contact = intent.getStringExtra("contact_name") ?: "Friend"
        val phone = intent.getStringExtra("phone_number").orEmpty()
        val message = intent.getStringExtra("message") ?: "Hello!"
        val channel = intent.getStringExtra("channel") ?: "SMS"

        var sentDirectly = false
        if (channel == "SMS" && phone.isNotBlank()) {
            sentDirectly = CommandExecutor.sendSmsDirect(context, phone, message)
        } else {
            CommandExecutor.openWhatsAppChat(context, phone, message)
        }

        if (taskId.isNotBlank()) {
            AssistantStateHub.markTaskCompleted(taskId)
        }

        val status = if (sentDirectly) {
            "শিডিউল SMS পাঠানো হয়েছে ($contact): $message"
        } else {
            "শিডিউল মেসেজ প্রস্তুত ($contact): $message — ট্যাপ করে পাঠাও।"
        }
        AssistantStateHub.addMessage(ChatMessage.Sender.SYSTEM, status, badge = "Scheduled")

        val openPi = PendingIntent.getActivity(
            context,
            taskId.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(context, LiaApp.CHANNEL_SCHEDULED)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Scheduled message for $contact")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(taskId.hashCode().coerceAtLeast(2000), notif)
    }
}
