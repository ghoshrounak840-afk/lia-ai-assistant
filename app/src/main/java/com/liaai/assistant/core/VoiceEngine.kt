package com.liaai.assistant.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.liaai.assistant.data.Persona
import java.util.Locale
import java.util.UUID

class VoiceEngine(context: Context, private val onDone: (() -> Unit)? = null) {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        AssistantStateHub.setSpeaking(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        AssistantStateHub.setSpeaking(false)
                        onDone?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        AssistantStateHub.setSpeaking(false)
                        onDone?.invoke()
                    }
                })
            }
        }
    }

    fun speak(text: String, persona: Persona, preferredLocaleTag: String) {
        if (!ready || text.isBlank()) {
            onDone?.invoke()
            return
        }
        val engine = tts ?: return
        val targetLocale = detectLocale(text, preferredLocaleTag)
        val res = engine.setLanguage(targetLocale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = Locale.forLanguageTag(preferredLocaleTag)
            val fbRes = engine.setLanguage(fallback)
            if (fbRes == TextToSpeech.LANG_MISSING_DATA || fbRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
        engine.setPitch(persona.pitch)
        engine.setSpeechRate(persona.speechRate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    private fun detectLocale(text: String, preferredLocaleTag: String): Locale {
        return when {
            text.any { it in '\u0980'..'\u09FF' } ->
                Locale.forLanguageTag(if (preferredLocaleTag.startsWith("bn")) preferredLocaleTag else "bn-IN")
            text.any { it in '\u0900'..'\u097F' } ->
                Locale.forLanguageTag(if (preferredLocaleTag == "mr-IN") "mr-IN" else "hi-IN")
            text.any { it in '\u0600'..'\u06FF' } ->
                Locale.forLanguageTag(if (preferredLocaleTag == "ur-PK") "ur-PK" else "ar-SA")
            text.any { it in '\u0B80'..'\u0BFF' } -> Locale.forLanguageTag("ta-IN")
            text.any { it in '\u0C00'..'\u0C7F' } -> Locale.forLanguageTag("te-IN")
            text.any { it in '\u3040'..'\u30FF' } -> Locale.JAPANESE
            text.any { it in '\uAC00'..'\uD7AF' } -> Locale.KOREAN
            else -> Locale.forLanguageTag(preferredLocaleTag)
        }
    }

    fun stop() {
        tts?.stop()
        AssistantStateHub.setSpeaking(false)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        AssistantStateHub.setSpeaking(false)
    }
}
