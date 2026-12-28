package com.liaai.assistant.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.liaai.assistant.data.ScheduledTask
import com.liaai.assistant.service.ScheduledMessageReceiver
import java.util.Calendar

object TaskScheduler {

    fun schedule(context: Context, task: ScheduledTask): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduledMessageReceiver::class.java).apply {
            action = "com.liaai.assistant.ACTION_SEND_SCHEDULED"
            putExtra("task_id", task.id)
            putExtra("contact_name", task.contactName)
            putExtra("phone_number", task.phoneNumber)
            putExtra("message", task.message)
            putExtra("channel", task.channel)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.triggerAtMillis, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.triggerAtMillis, pi)
            }
            true
        } catch (_: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, task.triggerAtMillis, pi)
            true
        }
    }

    fun cancel(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduledMessageReceiver::class.java).apply {
            action = "com.liaai.assistant.ACTION_SEND_SCHEDULED"
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
        }
    }

    fun nextOccurrenceMillis(hour24: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }
}
