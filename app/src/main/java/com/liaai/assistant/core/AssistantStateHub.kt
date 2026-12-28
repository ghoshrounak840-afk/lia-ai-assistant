package com.liaai.assistant.core

import android.content.Context
import com.liaai.assistant.data.AppPreferences
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.AssistantMode
import com.liaai.assistant.data.ChatMessage
import com.liaai.assistant.data.Persona
import com.liaai.assistant.data.ScheduledTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object AssistantStateHub {
    private var prefs: AppPreferences? = null

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _tasks = MutableStateFlow<List<ScheduledTask>>(emptyList())
    val tasks: StateFlow<List<ScheduledTask>> = _tasks.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _statusText = MutableStateFlow("Ready • প্রস্তুত")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _pendingWhatsAppSend = MutableStateFlow(false)
    val pendingWhatsAppSend: StateFlow<Boolean> = _pendingWhatsAppSend.asStateFlow()

    private val _lastIncomingReply = MutableStateFlow<String?>(null)
    val lastIncomingReply: StateFlow<String?> = _lastIncomingReply.asStateFlow()

    private val _projects = MutableStateFlow<List<com.liaai.assistant.data.GeneratedProject>>(emptyList())
    val projects: StateFlow<List<com.liaai.assistant.data.GeneratedProject>> = _projects.asStateFlow()

    private val _pendingBuilderPrompt = MutableStateFlow<String?>(null)
    val pendingBuilderPrompt: StateFlow<String?> = _pendingBuilderPrompt.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = AppPreferences(context.applicationContext)
        prefs = appPrefs
        val loaded = appPrefs.loadSettings()
        _settings.value = loaded
        _tasks.value = appPrefs.loadTasks()
        _projects.value = appPrefs.loadProjects()
        if (_messages.value.isEmpty()) {
            _messages.value = listOf(
                ChatMessage(
                    sender = ChatMessage.Sender.ASSISTANT,
                    personaId = loaded.persona.id,
                    text = if (loaded.persona == Persona.LIA) {
                        "হাই! আমি লিয়া — আমি অনলাইনে ও অফলাইনে দুটোতেই আছি। বলো, আজ কী করবো? তুমি চাইলে আমাকে দিয়ে অ্যাপ খুলতে, গান চালাতে, মেসেজ শিডিউল করতে, ওয়েবসাইট/মিনি-অ্যাপ বানাতে অথবা জার্ভিসকে ডাকতে পারো।"
                    } else {
                        "Greetings. I am Jarvis, online and standing by. Voice automation, scheduling, app building, and camera vision are ready at your command."
                    },
                    badge = if (loaded.onlineEnabled) "Hybrid" else "Offline"
                )
            )
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.saveSettings(next)
    }

    fun switchPersona(persona: Persona) {
        updateSettings { s ->
            val keepCustom = if (s.selectedAvatarId.startsWith(persona.id)) s.selectedAvatarId else persona.defaultAvatarId
            s.copy(persona = persona, selectedAvatarId = keepCustom, customAvatarUri = null)
        }
        val msg = if (persona == Persona.LIA) {
            "আমি লিয়া চলে এসেছি! বলো জান, কী করতে হবে?"
        } else {
            "Jarvis active. All mobile systems and voice controls are standing by, sir."
        }
        addMessage(ChatMessage.Sender.ASSISTANT, msg, badge = persona.displayName)
    }

    fun switchMode(mode: AssistantMode) {
        updateSettings { it.copy(mode = mode) }
    }

    fun addMessage(sender: ChatMessage.Sender, text: String, badge: String? = null) {
        val personaId = _settings.value.persona.id
        _messages.update { list ->
            (list + ChatMessage(sender = sender, text = text, personaId = personaId, badge = badge)).takeLast(80)
        }
    }

    fun upsertTask(task: ScheduledTask) {
        val updated = (_tasks.value.filterNot { it.id == task.id } + task).sortedBy { it.triggerAtMillis }
        _tasks.value = updated
        prefs?.saveTasks(updated)
    }

    fun removeTask(taskId: String) {
        val updated = _tasks.value.filterNot { it.id == taskId }
        _tasks.value = updated
        prefs?.saveTasks(updated)
    }

    fun markTaskCompleted(taskId: String) {
        val updated = _tasks.value.map { if (it.id == taskId) it.copy(completed = true) else it }
        _tasks.value = updated
        prefs?.saveTasks(updated)
    }

    fun upsertProject(project: com.liaai.assistant.data.GeneratedProject) {
        val updated = (listOf(project) + _projects.value.filterNot { it.id == project.id }).sortedByDescending { it.createdAt }
        _projects.value = updated
        prefs?.saveProjects(updated)
    }

    fun removeProject(projectId: String) {
        val updated = _projects.value.filterNot { it.id == projectId }
        _projects.value = updated
        prefs?.saveProjects(updated)
    }

    fun setPendingBuilderPrompt(prompt: String?) { _pendingBuilderPrompt.value = prompt }
    fun setListening(value: Boolean) { _isListening.value = value }
    fun setSpeaking(value: Boolean) { _isSpeaking.value = value }
    fun setLiveTranscript(text: String) { _liveTranscript.value = text }
    fun setStatusText(text: String) { _statusText.value = text }
    fun setPendingWhatsAppSend(value: Boolean) { _pendingWhatsAppSend.value = value }
    fun setLastIncomingReply(text: String?) { _lastIncomingReply.value = text }
}
