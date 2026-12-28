package com.liaai.assistant.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import com.liaai.assistant.LiaApp
import com.liaai.assistant.MainActivity
import com.liaai.assistant.R
import com.liaai.assistant.core.AiEngine
import com.liaai.assistant.core.AssistantStateHub
import com.liaai.assistant.core.CommandExecutor
import com.liaai.assistant.core.VoiceEngine
import com.liaai.assistant.data.ChatMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AssistantForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var voiceEngine: VoiceEngine? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isActive = false
    private var isListeningNow = false

    override fun onCreate() {
        super.onCreate()
        AssistantStateHub.init(this)
        voiceEngine = VoiceEngine(this) {
            if (isActive) {
                mainHandler.postDelayed({ startListeningCycle() }, 450)
            }
        }
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LiaAI::AlwaysOnWakeLock").apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlwaysOn()
                return START_NOT_STICKY
            }
            else -> {
                startForeground(NOTIF_ID, buildNotification())
                wakeLock?.acquire(10 * 60 * 60 * 1000L) // Keep CPU ready while enabled (up to 10h)
                isActive = true
                AssistantStateHub.updateSettings { it.copy(alwaysOnEnabled = true) }
                AssistantStateHub.setStatusText("Always-On active • শুনছি...")
                mainHandler.postDelayed({ startListeningCycle() }, 300)
                return START_STICKY
            }
        }
    }

    private fun startListeningCycle() {
        if (!isActive || isListeningNow || AssistantStateHub.isSpeaking.value) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            AssistantStateHub.setStatusText("Speech recognizer unavailable")
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListeningNow = true
                        AssistantStateHub.setListening(true)
                        AssistantStateHub.setStatusText("Listening • কথা বলো...")
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListeningNow = false
                        AssistantStateHub.setListening(false)
                    }

                    override fun onError(error: Int) {
                        isListeningNow = false
                        AssistantStateHub.setListening(false)
                        if (isActive) {
                            mainHandler.postDelayed({ startListeningCycle() }, 900)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListeningNow = false
                        AssistantStateHub.setListening(false)
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                        AssistantStateHub.setLiveTranscript("")
                        if (!spoken.isNullOrBlank()) {
                            handleSpokenText(spoken)
                        } else if (isActive) {
                            mainHandler.postDelayed({ startListeningCycle() }, 600)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        AssistantStateHub.setLiveTranscript(partial)
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val lang = AssistantStateHub.settings.value.voiceLanguage
            val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer?.startListening(recIntent)
        } catch (_: Exception) {
            isListeningNow = false
            AssistantStateHub.setListening(false)
            if (isActive) {
                mainHandler.postDelayed({ startListeningCycle() }, 1500)
            }
        }
    }

    private fun handleSpokenText(spoken: String) {
        AssistantStateHub.addMessage(ChatMessage.Sender.USER, spoken, badge = "Voice")
        val cmd = CommandExecutor.tryExecute(this, spoken)
        val settings = AssistantStateHub.settings.value
        if (cmd.handled) {
            AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, cmd.reply, badge = cmd.badge)
            if (cmd.stopAlwaysOn) {
                voiceEngine?.speak(cmd.reply, settings.persona, settings.voiceLanguage)
                mainHandler.postDelayed({ stopAlwaysOn() }, 2200)
                return
            }
            if (settings.speakReplies) {
                voiceEngine?.speak(cmd.reply, settings.persona, settings.voiceLanguage)
            } else {
                mainHandler.postDelayed({ startListeningCycle() }, 700)
            }
            updateNotification()
            return
        }

        scope.launch {
            val ai = AiEngine.chat(this@AssistantForegroundService, spoken, settings)
            AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, ai.text, badge = ai.sourceBadge)
            if (settings.speakReplies) {
                voiceEngine?.speak(ai.text, settings.persona, settings.voiceLanguage)
            } else if (isActive) {
                mainHandler.postDelayed({ startListeningCycle() }, 700)
            }
        }
    }

    private fun stopAlwaysOn() {
        isActive = false
        isListeningNow = false
        mainHandler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        AssistantStateHub.setListening(false)
        AssistantStateHub.setLiveTranscript("")
        AssistantStateHub.updateSettings { it.copy(alwaysOnEnabled = false) }
        AssistantStateHub.setStatusText("Paused • বন্ধ আছে")
        if (wakeLock?.isHeld == true) wakeLock?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val nm = getSystemService(android.app.NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val persona = AssistantStateHub.settings.value.persona
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AssistantForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, LiaApp.CHANNEL_ALWAYS_ON)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${persona.displayName} is Always-On")
            .setContentText("Listening in ${AssistantStateHub.settings.value.mode.title} mode • Tap to open")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        voiceEngine?.shutdown()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        AssistantStateHub.setListening(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.liaai.assistant.ACTION_START_ALWAYS_ON"
        const val ACTION_STOP = "com.liaai.assistant.ACTION_STOP_ALWAYS_ON"
        private const val NOTIF_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, AssistantForegroundService::class.java).apply { action = ACTION_START }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AssistantForegroundService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
