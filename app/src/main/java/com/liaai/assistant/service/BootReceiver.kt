package com.liaai.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.liaai.assistant.core.TaskScheduler
import com.liaai.assistant.data.AppPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = AppPreferences(context)
        val now = System.currentTimeMillis()
        prefs.loadTasks()
            .filter { !it.completed && it.triggerAtMillis > now }
            .forEach { TaskScheduler.schedule(context, it) }
    }
}
