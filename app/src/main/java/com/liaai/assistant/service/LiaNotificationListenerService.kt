package com.liaai.assistant.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.liaai.assistant.core.AssistantStateHub
import com.liaai.assistant.core.VoiceEngine
import com.liaai.assistant.data.ChatMessage

class LiaNotificationListenerService : NotificationListenerService() {

    private var voiceEngine: VoiceEngine? = null
    private val supportedApps = setOf(
        "com.whatsapp",
        "com.facebook.orca",
        "org.telegram.messenger",
        "com.google.android.apps.messaging",
        "com.android.mms"
    )

    override fun onCreate() {
        super.onCreate()
        AssistantStateHub.init(this)
        voiceEngine = VoiceEngine(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName !in supportedApps) return
        val extras = sbn.notification.extras ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (sender.isBlank() || body.isBlank()) return
        if (body.contains("checking for new messages", ignoreCase = true)) return

        val summary = "$sender লিখেছেন: $body"
        AssistantStateHub.setLastIncomingReply(summary)
        val settings = AssistantStateHub.settings.value
        if (settings.autoReadReplies) {
            AssistantStateHub.addMessage(ChatMessage.Sender.SYSTEM, "নতুন রিপ্লাই — $summary", badge = "Reply")
            voiceEngine?.speak(summary, settings.persona, settings.voiceLanguage)
        }
    }

    override fun onDestroy() {
        voiceEngine?.shutdown()
        super.onDestroy()
    }
}
