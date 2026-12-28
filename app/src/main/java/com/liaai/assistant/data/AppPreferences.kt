package com.liaai.assistant.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("lia_ai_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val persona = Persona.fromId(prefs.getString("persona", Persona.LIA.id))
        return AppSettings(
            persona = persona,
            mode = AssistantMode.fromId(prefs.getString("mode", AssistantMode.GIRLFRIEND.id)),
            selectedAvatarId = prefs.getString("avatar_id", persona.defaultAvatarId) ?: persona.defaultAvatarId,
            customAvatarUri = prefs.getString("custom_avatar_uri", null),
            onlineEnabled = prefs.getBoolean("online_enabled", true),
            geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
            autoReadReplies = prefs.getBoolean("auto_read_replies", true),
            speakReplies = prefs.getBoolean("speak_replies", true),
            alwaysOnEnabled = prefs.getBoolean("always_on_enabled", false),
            voiceLanguage = prefs.getString("voice_language", "bn-IN") ?: "bn-IN",
            livePulseEnabled = prefs.getBoolean("live_pulse_enabled", true)
        )
    }

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString("persona", s.persona.id)
            .putString("mode", s.mode.id)
            .putString("avatar_id", s.selectedAvatarId)
            .putString("custom_avatar_uri", s.customAvatarUri)
            .putBoolean("online_enabled", s.onlineEnabled)
            .putString("gemini_api_key", s.geminiApiKey)
            .putBoolean("auto_read_replies", s.autoReadReplies)
            .putBoolean("speak_replies", s.speakReplies)
            .putBoolean("always_on_enabled", s.alwaysOnEnabled)
            .putString("voice_language", s.voiceLanguage)
            .putBoolean("live_pulse_enabled", s.livePulseEnabled)
            .apply()
    }

    fun loadTasks(): List<ScheduledTask> {
        val raw = prefs.getString("scheduled_tasks", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ScheduledTask(
                    id = obj.getString("id"),
                    contactName = obj.getString("contactName"),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    message = obj.getString("message"),
                    triggerAtMillis = obj.getLong("triggerAtMillis"),
                    channel = obj.optString("channel", "SMS"),
                    completed = obj.optBoolean("completed", false)
                )
            }.sortedBy { it.triggerAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTasks(tasks: List<ScheduledTask>) {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("contactName", t.contactName)
                put("phoneNumber", t.phoneNumber)
                put("message", t.message)
                put("triggerAtMillis", t.triggerAtMillis)
                put("channel", t.channel)
                put("completed", t.completed)
            })
        }
        prefs.edit().putString("scheduled_tasks", arr.toString()).apply()
    }

    fun loadProjects(): List<GeneratedProject> {
        val raw = prefs.getString("generated_projects", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                GeneratedProject(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    prompt = obj.optString("prompt", ""),
                    type = runCatching { GeneratedProjectType.valueOf(obj.getString("type")) }.getOrDefault(GeneratedProjectType.MINI_APP),
                    source = obj.optString("source", "Offline Template"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProjects(list: List<GeneratedProject>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("prompt", p.prompt)
                put("type", p.type.name)
                put("source", p.source)
                put("createdAt", p.createdAt)
            })
        }
        prefs.edit().putString("generated_projects", arr.toString()).apply()
    }
}
