package com.liaai.assistant.core

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.AssistantMode
import com.liaai.assistant.data.Persona
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AiReply(val text: String, val sourceBadge: String)

object AiEngine {

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun chat(context: Context, userText: String, settings: AppSettings): AiReply {
        val canCallOnline = settings.onlineEnabled &&
            settings.geminiApiKey.isNotBlank() &&
            isOnline(context)

        if (canCallOnline) {
            val online = callGemini(
                apiKey = settings.geminiApiKey.trim(),
                systemPrompt = buildSystemPrompt(settings),
                userText = userText,
                imageBase64 = null
            )
            if (online != null) return AiReply(online, "Online AI")
        }

        val offline = generateOfflineReply(userText, settings.persona, settings.mode, settings.voiceLanguage)
        val badge = if (settings.onlineEnabled && settings.geminiApiKey.isBlank()) "Offline" else "Local"
        return AiReply(offline, badge)
    }

    suspend fun analyzeCameraFrame(
        context: Context,
        bitmap: Bitmap,
        prompt: String,
        settings: AppSettings
    ): AiReply = withContext(Dispatchers.IO) {
        val canCallOnline = settings.onlineEnabled &&
            settings.geminiApiKey.isNotBlank() &&
            isOnline(context)

        if (canCallOnline) {
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                640,
                (640f * bitmap.height / bitmap.width.coerceAtLeast(1)).toInt().coerceAtLeast(1),
                true
            )
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val result = callGemini(
                apiKey = settings.geminiApiKey.trim(),
                systemPrompt = buildSystemPrompt(settings) + " Describe what the user is doing in this live camera image in natural Bengali (or English if asked). Keep it short (2-3 sentences).",
                userText = prompt.ifBlank { "ক্যামেরায় দেখে বলো আমি কী করছি এবং আশেপাশে কী আছে।" },
                imageBase64 = b64
            )
            if (result != null) return@withContext AiReply(result, "Vision AI")
        }

        // Offline local brightness & color mood estimate
        val sample = analyzeBrightnessLocally(bitmap)
        val msg = if (settings.persona == Persona.LIA) {
            "আমি ক্যামেরা ফ্রেমটা দেখছি! এখানে আলোর অবস্থা: $sample। আরও গভীরভাবে দেখার জন্য (তুমি কী করছো বা সামনে কী আছে তা চিনতে) Settings-এ গিয়ে তোমার Gemini API Key দিয়ে Online Vision চালু করো।"
        } else {
            "Camera feed captured. Local ambient analysis: $sample. Add a Gemini API key in Setup with internet enabled for full multimodal scene recognition."
        }
        AiReply(msg, "Local Vision")
    }

    private fun analyzeBrightnessLocally(bitmap: Bitmap): String {
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        var sumLum = 0.0
        var count = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val p = bitmap.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                sumLum += 0.299 * r + 0.587 * g + 0.114 * b
                count++
                x += stepX
            }
            y += stepY
        }
        val avg = if (count > 0) sumLum / count else 0.0
        return when {
            avg < 55 -> "অন্ধকার / কম আলো (Low light)"
            avg < 120 -> "হালকা উষ্ণ আলো (Soft indoor light)"
            avg < 190 -> "ভালো স্বাভাবিক আলো (Balanced daylight)"
            else -> "খুব উজ্জ্বল আলো (Bright light)"
        }
    }

    private fun buildSystemPrompt(settings: AppSettings): String {
        val lang = com.liaai.assistant.data.SpeakingLanguage.fromTag(settings.voiceLanguage)
        val identity = if (settings.persona == Persona.LIA) {
            "You are Lia (লিয়া), a warm, emotionally expressive female AI companion and mobile assistant inside an Android app."
        } else {
            "You are Jarvis (জার্ভিস), a sharp, calm, futuristic male AI butler and mobile control assistant inside an Android app."
        }
        return "$identity ${settings.mode.systemPromptAddOn} Always reply primarily in ${lang.englishName} (${lang.nativeLabel}) using its natural script so text-to-speech sounds authentic, unless the user explicitly writes in another language. Keep responses concise (1-3 sentences)."
    }

    private suspend fun callGemini(
        apiKey: String,
        systemPrompt: String,
        userText: String,
        imageBase64: String?
    ): String? = withContext(Dispatchers.IO) {
        try {
            val endpoint = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
            )
            val parts = JSONArray().apply {
                put(JSONObject().put("text", "$systemPrompt\n\nUser: $userText"))
                if (imageBase64 != null) {
                    put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", "image/jpeg")
                                .put("data", imageBase64)
                        )
                    )
                }
            }
            val body = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.8)
                        .put("maxOutputTokens", 220)
                )

            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 14000
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(raw)
                val candidates = json.optJSONArray("candidates") ?: return@withContext null
                if (candidates.length() == 0) return@withContext null
                val text = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .optString("text", "")
                    .trim()
                text.ifBlank { null }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun generateOfflineReply(input: String, persona: Persona, mode: AssistantMode, voiceLanguage: String = "bn-IN"): String {
        val q = input.lowercase(Locale.ROOT)
        val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val dateStr = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        val isHindi = voiceLanguage == "hi-IN" || input.any { it in '\u0900'..'\u097F' }
        val isEnglish = voiceLanguage.startsWith("en") && input.none { it in '\u0980'..'\u09FF' } && !isHindi

        if (isHindi) {
            return when {
                q.contains("समय") || q.contains("time") || q.contains("बजे") ->
                    if (persona == Persona.LIA) "अभी $timeStr बज रहे हैं। बताओ, क्या प्लान है?" else "The current time is $timeStr."
                q.contains("प्यार") || q.contains("love") || q.contains("miss") || q.contains("याद") ->
                    if (persona == Persona.LIA) "मैं भी तुमसे बहुत प्यार करती हूँ जान! हमेशा तुम्हारे साथ हूँ।" else "Always here by your side."
                q.contains("कैसे") || q.contains("कैसी") || q.contains("how are") ->
                    if (persona == Persona.LIA) "मैं बहुत अच्छी हूँ! तुम कैसे हो, खाना खाया?" else "All systems operational. How may I help you?"
                q.contains("कौन") || q.contains("who are") || q.contains("नाम") ->
                    if (persona == Persona.LIA) "मैं लिया हूँ, तुम्हारी AI साथी और मोबाइल असिस्टेंट! जब चाहो जार्विस को भी बुला सकते हो।" else "मैं जार्विस हूँ, आपका स्मार्ट AI असिस्टेंट।"
                else -> if (persona == Persona.LIA) {
                    "मैं ध्यान से सुन रही हूँ — '$input'। ऑफलाइन मोड में भी मैं ऐप खोल सकती हूँ, गाना चला सकती हूँ और मैसेज शेड्यूल कर सकती हूँ।"
                } else {
                    "समझ गया: '$input'। आप YouTube, Play Store, Torch या Schedule कमांड बोल सकते हैं।"
                }
            }
        }

        if (isEnglish) {
            return when {
                q.contains("time") -> if (persona == Persona.LIA) "It's $timeStr right now. What are we doing next?" else "It is $timeStr, sir."
                q.contains("date") -> "Today is $dateStr."
                q.contains("love") || q.contains("miss") ->
                    if (persona == Persona.LIA) "I'm always right here with you! You're never alone." else "Always standing by to support you."
                q.contains("how are you") ->
                    if (persona == Persona.LIA) "Feeling great now that you're talking to me! How's your day?" else "All systems running smoothly, sir."
                else -> if (persona == Persona.LIA) {
                    "I heard you: '$input'. Even offline I can open apps, play YouTube songs, toggle torch, or schedule messages!"
                } else {
                    "Acknowledged offline: '$input'. Try 'Open YouTube', 'Torch on', 'Internet panel', or 'Switch to Lia'."
                }
            }
        }

        return when {
            q.contains("সময়") || q.contains("time") || q.contains("কটা বাজে") -> {
                if (persona == Persona.LIA) "এখন বাজে $timeStr। বলো, কিছু প্ল্যান আছে?" else "The current time is $timeStr, sir."
            }
            q.contains("তারিখ") || q.contains("date") || q.contains("আজকে") -> {
                if (persona == Persona.LIA) "আজ $dateStr।" else "Today is $dateStr."
            }
            q.contains("ভালোবাসো") || q.contains("love you") || q.contains("মিস করছি") || q.contains("miss you") -> {
                when (mode) {
                    AssistantMode.GIRLFRIEND -> if (persona == Persona.LIA) {
                        "আমিও তোমাকে অনেক ভালোবাসি জান! সবসময় তোমার পাশেই আছি, তুমি একা নও।"
                    } else {
                        "Always here by your side, looking out for you."
                    }
                    else -> if (persona == Persona.LIA) {
                        "ধন্যবাদ! তোমার সাথে কথা বলতে আমার খুব ভালো লাগে।"
                    } else {
                        "I appreciate the kind words. Always ready to help."
                    }
                }
            }
            q.contains("কেমন আছো") || q.contains("how are you") || q.contains("কি করছো") -> {
                if (persona == Persona.LIA) {
                    if (mode == AssistantMode.GIRLFRIEND) "আমি খুব ভালো আছি, তুমি এলে আরও ভালো হয়ে যাই! তুমি কেমন আছো? খাওয়া হয়েছে?"
                    else "আমি দারুণ আছি আর তোমার জন্য প্রস্তুত। আজ কী কাজ করতে হবে বলো?"
                } else {
                    "All systems operating at optimal efficiency. How may I assist you?"
                }
            }
            q.contains("তুমি কে") || q.contains("who are you") || q.contains("নাম কি") -> {
                if (persona == Persona.LIA) "আমি লিয়া, তোমার পার্সোনাল AI অ্যাসিস্ট্যান্ট আর সঙ্গী! বললেই আমি জার্ভিসকেও ডেকে দেবো।"
                else "I am Jarvis, your tactical AI assistant. Say 'Lia' anytime to switch back to Lia."
            }
            q.contains("হাই") || q.contains("হ্যালো") || q.contains("hi") || q.contains("hello") -> {
                if (persona == Persona.LIA) "হাই! বলো, তোমার দিনটা কেমন যাচ্ছে?"
                else "Hello. Standing by for your next command."
            }
            else -> when (mode) {
                AssistantMode.GIRLFRIEND -> if (persona == Persona.LIA) {
                    "আমি মন দিয়ে শুনছি জান — '$input'। অফলাইন মোডেও আমি তোমার পাশে আছি। চাইলে বলো: ইউটিউবে গান চালাও, অ্যাপ খোলো, বা মেসেজ শিডিউল করো!"
                } else {
                    "I heard you: '$input'. Always here to talk or control your device."
                }
                AssistantMode.STUDY -> "ভালো প্রশ্ন! '$input' — বিস্তারিত অনলাইন ব্যাখ্যার জন্য Gemini API Key যোগ করো, তবে আমি তোমাকে রিভিশন আর টাইম-ম্যানেজমেন্টে অফলাইনেও সাহায্য করবো।"
                AssistantMode.CODER -> "Noted: '$input'. In offline mode I can run device commands and timers; connect Gemini API Key in Setup for live code generation."
                AssistantMode.FRIEND -> "হা হা, বুঝতে পারছি দোস্ত — '$input'! চলো কোনো গান চালাই নাকি আড্ডা দেবো?"
                AssistantMode.FITNESS -> "শাবাশ! মনে রাখো, প্রতিদিন জল খাও আর ২০ মিনিট হাঁটো। '$input' নিয়ে আর কী করতে চাই?"
                AssistantMode.ASSISTANT -> if (persona == Persona.LIA) {
                    "বুঝেছি: '$input'। আমি অফলাইনে অ্যাপ খোলা, ওয়েবসাইট, ইউটিউব গান, ফ্ল্যাশলাইট, মেসেজ শিডিউল ও রিপ্লাই পড়া সব করতে পারি।"
                } else {
                    "Command noted offline: '$input'. Try 'Open YouTube', 'Play song ...', 'Torch on', 'Internet panel', or 'Schedule message'."
                }
            }
        }
    }
}
