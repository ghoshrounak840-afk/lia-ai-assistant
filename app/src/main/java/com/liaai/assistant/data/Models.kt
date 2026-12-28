package com.liaai.assistant.data

import androidx.annotation.DrawableRes
import com.liaai.assistant.R

enum class Persona(
    val id: String,
    val displayName: String,
    val banglaName: String,
    val tagline: String,
    val defaultAvatarId: String,
    val pitch: Float,
    val speechRate: Float,
    val accentHex: Long,
    val accentSoftHex: Long
) {
    LIA(
        id = "lia",
        displayName = "Lia",
        banglaName = "লিয়া",
        tagline = "Warm companion & smart mobile assistant",
        defaultAvatarId = "lia_warm",
        pitch = 1.12f,
        speechRate = 0.98f,
        accentHex = 0xFFE99B58,
        accentSoftHex = 0xFFD97C72
    ),
    JARVIS(
        id = "jarvis",
        displayName = "Jarvis",
        banglaName = "জার্ভিস",
        tagline = "Tactical AI butler & precision control",
        defaultAvatarId = "jarvis_sleek",
        pitch = 0.88f,
        speechRate = 1.02f,
        accentHex = 0xFF5DC2E3,
        accentSoftHex = 0xFF3E84B5
    );

    companion object {
        fun fromId(id: String?): Persona = entries.find { it.id == id } ?: LIA
    }
}

enum class AssistantMode(
    val id: String,
    val title: String,
    val banglaTitle: String,
    val description: String,
    val systemPromptAddOn: String
) {
    GIRLFRIEND(
        id = "girlfriend",
        title = "Companion",
        banglaTitle = "গার্লফ্রেন্ড / কেয়ারিং",
        description = "Warm, affectionate, supportive everyday talk",
        systemPromptAddOn = "Speak warmly, lovingly, playfully and caringly like a close romantic companion or caring partner. Keep replies affectionate yet respectful, natural, and concise."
    ),
    ASSISTANT(
        id = "assistant",
        title = "Assistant",
        banglaTitle = "অ্যাসিস্ট্যান্ট",
        description = "Fast, reliable phone control and task execution",
        systemPromptAddOn = "Speak crisply, politely, and efficiently like a top-tier personal executive assistant focused on completing mobile actions quickly."
    ),
    FRIEND(
        id = "friend",
        title = "Best Friend",
        banglaTitle = "বেস্ট ফ্রেন্ড",
        description = "Fun, witty, casual adda & jokes",
        systemPromptAddOn = "Talk like a fun, loyal best friend having casual adda with light humor and encouraging energy."
    ),
    STUDY(
        id = "study",
        title = "Study Tutor",
        banglaTitle = "স্টাডি টিউটর",
        description = "Clear explanations, summaries, and revision help",
        systemPromptAddOn = "Act as a patient, crystal-clear tutor. Break concepts into simple steps with easy examples."
    ),
    CODER(
        id = "coder",
        title = "Coder",
        banglaTitle = "কোডার",
        description = "Programming help, debugging, and tech tips",
        systemPromptAddOn = "Act as a pragmatic senior software engineer giving direct, clean technical guidance."
    ),
    FITNESS(
        id = "fitness",
        title = "Wellness",
        banglaTitle = "ফিটনেস ও মোটিভেশন",
        description = "Daily habits, motivation, and health reminders",
        systemPromptAddOn = "Act as an energetic yet calm wellness and motivation coach encouraging healthy routines."
    );

    companion object {
        fun fromId(id: String?): AssistantMode = entries.find { it.id == id } ?: GIRLFRIEND
    }
}

data class AvatarOption(
    val id: String,
    val label: String,
    val persona: Persona,
    val isLive: Boolean,
    @DrawableRes val resId: Int,
    val genderTag: String
)

object AvatarCatalog {
    val all = listOf(
        AvatarOption("lia_warm", "Lia Warm", Persona.LIA, false, R.drawable.avatar_lia_warm, "Female"),
        AvatarOption("lia_studio", "Lia Sunset", Persona.LIA, false, R.drawable.avatar_lia_studio, "Female"),
        AvatarOption("lia_cyber", "Lia Cyber", Persona.LIA, false, R.drawable.avatar_lia_cyber, "Female"),
        AvatarOption("lia_live", "Lia Live Orb", Persona.LIA, true, R.drawable.avatar_lia_live, "Live AI"),
        AvatarOption("jarvis_sleek", "Jarvis Sleek", Persona.JARVIS, false, R.drawable.avatar_jarvis_sleek, "Male"),
        AvatarOption("jarvis_suit", "Jarvis Butler", Persona.JARVIS, false, R.drawable.avatar_jarvis_suit, "Male"),
        AvatarOption("jarvis_live", "Jarvis Live Core", Persona.JARVIS, true, R.drawable.avatar_jarvis_live, "Live AI")
    )

    fun find(id: String?, fallbackPersona: Persona): AvatarOption {
        return all.find { it.id == id }
            ?: all.find { it.id == fallbackPersona.defaultAvatarId }
            ?: all.first()
    }
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val personaId: String = Persona.LIA.id,
    val timestamp: Long = System.currentTimeMillis(),
    val badge: String? = null
) {
    enum class Sender { USER, ASSISTANT, SYSTEM }
}

data class ScheduledTask(
    val id: String = java.util.UUID.randomUUID().toString(),
    val contactName: String,
    val phoneNumber: String,
    val message: String,
    val triggerAtMillis: Long,
    val channel: String = "SMS", // SMS or WHATSAPP
    val completed: Boolean = false
)

enum class AppTab(val label: String) {
    HOME("Voice"),
    BUILDER("Build"),
    AVATARS("Avatars"),
    CAMERA("Vision"),
    SCHEDULE("Tasks"),
    SETTINGS("Setup")
}

enum class GeneratedProjectType(val label: String) {
    MINI_APP("Mini-App"),
    WEBSITE("Website")
}

data class GeneratedProject(
    val id: String,
    val title: String,
    val prompt: String,
    val type: GeneratedProjectType,
    val source: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class SpeakingLanguage(
    val tag: String,
    val nativeLabel: String,
    val shortLabel: String,
    val englishName: String,
    val greetingLia: String,
    val greetingJarvis: String,
    val voiceAliases: List<String>
) {
    BN_IN(
        "bn-IN", "বাংলা (IN)", "বাংলা", "Bengali (India)",
        "হাই জান! এখন আমি বাংলায় কথা বলছি — বলো কী করবো?",
        "আমি জার্ভিস, বাংলায় প্রস্তুত আছি।",
        listOf("বাংলা", "bengali", "bangla")
    ),
    BN_BD(
        "bn-BD", "বাংলা (BD)", "বাংলা BD", "Bengali (Bangladesh)",
        "হ্যালো! আমি তোমার সাথে বাংলায় কথা বলছি।",
        "জার্ভিস অনলাইন, বাংলায় কমান্ড দিন।",
        listOf("বাংলাদেশ", "bangladesh")
    ),
    HI_IN(
        "hi-IN", "हिन्दी", "हिन्दी", "Hindi",
        "हाय जान! अब मैं हिंदी में बात कर रही हूँ, बताओ क्या करना है?",
        "नमस्ते, मैं जार्विस हूँ। हिंदी में आदेश दें।",
        listOf("হিন্দি", "hindi", "हिन्दी", "हिंदी")
    ),
    EN_IN(
        "en-IN", "English (IN)", "English", "English (India)",
        "Hey! I'm speaking in English now. What can I do for you?",
        "Jarvis online. Ready for your command, sir.",
        listOf("ইংরেজি", "english", "ingreji")
    ),
    EN_US(
        "en-US", "English (US)", "US Eng", "English (US)",
        "Hi! Switched to US English mode. How is your day going?",
        "Jarvis standing by in US English.",
        listOf("us english", "american")
    ),
    UR_PK(
        "ur-PK", "اردو", "اردو", "Urdu",
        "ہیلو! اب میں اردو میں بات کر رہی ہوں۔",
        "میں جاروس ہوں، اردو میں حکم دیں۔",
        listOf("উর্দু", "urdu", "اردو")
    ),
    MR_IN(
        "mr-IN", "मराठी", "मराठी", "Marathi",
        "नमस्कार! मी आता मराठीत बोलत आहे.",
        "जार्विस तयार आहे, सांगा काय करू?",
        listOf("মারাঠি", "marathi", "मराठी")
    ),
    TA_IN(
        "ta-IN", "தமிழ்", "தமிழ்", "Tamil",
        "வணக்கம்! நான் இப்போது தமிழில் பேசுகிறேன்.",
        "ஜார்விஸ் தயாராக உள்ளது.",
        listOf("তামিল", "tamil", "தமிழ்")
    ),
    TE_IN(
        "te-IN", "తెలుగు", "తెలుగు", "Telugu",
        "హలో! నేను ఇప్పుడు తెలుగులో మాట్లాడుతున్నాను.",
        "జార్విస్ సిద్ధంగా ఉన్నాడు.",
        listOf("তেলুগু", "telugu", "తెలుగు")
    ),
    AR_SA(
        "ar-SA", "العربية", "العربية", "Arabic",
        "مرحباً! أنا أتحدث الآن باللغة العربية.",
        "جارفيس جاهز للأوامر باللغة العربية.",
        listOf("আরবি", "arabic", "العربية")
    ),
    JA_JP(
        "ja-JP", "日本語", "日本語", "Japanese",
        "こんにちは！日本語モードに切り替えました。",
        "ジャービスです。日本語でどうぞ。",
        listOf("জাপানি", "japanese", "日本語")
    ),
    KO_KR(
        "ko-KR", "한국어", "한국어", "Korean",
        "안녕하세요! 이제 한국어로 대화할게요.",
        "자비스 대기 중입니다.",
        listOf("কোরিয়ান", "korean", "한국어")
    ),
    ES_ES(
        "es-ES", "Español", "Español", "Spanish",
        "¡Hola! Ahora hablo en español contigo.",
        "Jarvis activo en español.",
        listOf("স্প্যানিশ", "spanish", "español")
    ),
    FR_FR(
        "fr-FR", "Français", "Français", "French",
        "Salut ! Je parle maintenant en français.",
        "Jarvis opérationnel en français.",
        listOf("ফ্রেঞ্চ", "french", "français")
    );

    companion object {
        fun fromTag(tag: String?): SpeakingLanguage = entries.find { it.tag == tag } ?: BN_IN
    }
}

data class AppSettings(
    val persona: Persona = Persona.LIA,
    val mode: AssistantMode = AssistantMode.GIRLFRIEND,
    val selectedAvatarId: String = Persona.LIA.defaultAvatarId,
    val customAvatarUri: String? = null,
    val onlineEnabled: Boolean = true,
    val geminiApiKey: String = "",
    val autoReadReplies: Boolean = true,
    val speakReplies: Boolean = true,
    val alwaysOnEnabled: Boolean = false,
    val voiceLanguage: String = SpeakingLanguage.BN_IN.tag,
    val livePulseEnabled: Boolean = true
)
