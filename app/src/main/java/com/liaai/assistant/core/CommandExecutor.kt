package com.liaai.assistant.core

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.SmsManager
import com.liaai.assistant.data.AssistantMode
import com.liaai.assistant.data.Persona
import com.liaai.assistant.data.ScheduledTask
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CommandResult(
    val handled: Boolean,
    val reply: String = "",
    val badge: String? = null,
    val openCameraTab: Boolean = false,
    val openBuilderTab: Boolean = false,
    val builderPrompt: String? = null,
    val stopAlwaysOn: Boolean = false
)

object CommandExecutor {

    private var torchEnabled = false

    private val appAliases = mapOf(
        "whatsapp" to "com.whatsapp",
        "হোয়াটসঅ্যাপ" to "com.whatsapp",
        "youtube" to "com.google.android.youtube",
        "ইউটিউব" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "ক্রোম" to "com.android.chrome",
        "facebook" to "com.facebook.katana",
        "ফেসবুক" to "com.facebook.katana",
        "instagram" to "com.instagram.android",
        "ইনস্টাগ্রাম" to "com.instagram.android",
        "telegram" to "org.telegram.messenger",
        "টেলিগ্রাম" to "org.telegram.messenger",
        "maps" to "com.google.android.apps.maps",
        "ম্যাপ" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music",
        "স্পটিফাই" to "com.spotify.music",
        "play store" to "com.android.vending",
        "প্লে স্টোর" to "com.android.vending",
        "settings" to "com.android.settings",
        "সেটিংস" to "com.android.settings"
    )

    fun tryExecute(context: Context, rawInput: String): CommandResult {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.ROOT)

        // 1. Stop always-on
        if (containsAny(lower, "বন্ধ হও", "ঘুমাও", "stop lia", "stop jarvis", "লিয়া বন্ধ", "জার্ভিস বন্ধ")) {
            return CommandResult(
                handled = true,
                reply = "ঠিক আছে, আমি এখন রেস্ট নিচ্ছি। আবার দরকার হলে Always-On অন করে দিও!",
                badge = "Stopped",
                stopAlwaysOn = true
            )
        }

        // 2. Persona Switching (Lia <-> Jarvis)
        if (containsAny(lower, "jarvis", "জার্ভিস") &&
            containsAny(lower, "switch", "change", "বদলাও", "আসো", "ডাকো", "activate", "চালু", "call", "এবার")
        ) {
            AssistantStateHub.switchPersona(Persona.JARVIS)
            return CommandResult(handled = true, reply = "Jarvis activated. Ready for your command, sir.", badge = "Jarvis")
        }
        if (containsAny(lower, "lia", "লিয়া") &&
            containsAny(lower, "switch", "change", "বদলাও", "আসো", "ডাকো", "activate", "চালু", "call", "এবার")
        ) {
            AssistantStateHub.switchPersona(Persona.LIA)
            return CommandResult(handled = true, reply = "আমি লিয়া ফিরে এসেছি! বলো কী করবো?", badge = "Lia")
        }

        // 3. Mode Switching
        when {
            containsAny(lower, "girlfriend mode", "গার্লফ্রেন্ড মোড", "gf mode", "companion mode") -> {
                AssistantStateHub.switchMode(AssistantMode.GIRLFRIEND)
                return CommandResult(true, "গার্লফ্রেন্ড মোড চালু হয়ে গেছে! বলো জান, আজ তোমার দিন কেমন গেলো?", "Mode")
            }
            containsAny(lower, "assistant mode", "অ্যাসিস্ট্যান্ট মোড") -> {
                AssistantStateHub.switchMode(AssistantMode.ASSISTANT)
                return CommandResult(true, "Assistant mode active. Ready to execute tasks.", "Mode")
            }
            containsAny(lower, "friend mode", "ফ্রেন্ড মোড", "বন্ধু মোড") -> {
                AssistantStateHub.switchMode(AssistantMode.FRIEND)
                return CommandResult(true, "বেস্ট ফ্রেন্ড মোড অন! চলো জমে আড্ডা দিই!", "Mode")
            }
            containsAny(lower, "study mode", "স্টাডি মোড", "পড়াশোনা মোড") -> {
                AssistantStateHub.switchMode(AssistantMode.STUDY)
                return CommandResult(true, "Study Tutor mode ready. Tell me what topic we are studying!", "Mode")
            }
            containsAny(lower, "coder mode", "কোডার মোড", "coding mode") -> {
                AssistantStateHub.switchMode(AssistantMode.CODER)
                return CommandResult(true, "Coder mode engaged. Ready for debugging and architecture.", "Mode")
            }
            containsAny(lower, "fitness mode", "ফিটনেস মোড", "wellness mode") -> {
                AssistantStateHub.switchMode(AssistantMode.FITNESS)
                return CommandResult(true, "Wellness mode on! Let's stay energized and hydrated today.", "Mode")
            }
        }

        // 3b. Speaking Language Switching (Bangla, Hindi, English, Urdu, Tamil, Arabic, etc.)
        val matchedLang = com.liaai.assistant.data.SpeakingLanguage.entries.firstOrNull { lang ->
            lang.voiceAliases.any { alias -> lower.contains(alias.lowercase(Locale.ROOT)) } &&
                containsAny(lower, "কথা বলো", "বলো", "speak", "talk", "language", "ভাষা", "মোড", "mode", "switch", "change", "বদলাও", "में बोलो", "बोलो")
        }
        if (matchedLang != null) {
            AssistantStateHub.updateSettings { it.copy(voiceLanguage = matchedLang.tag) }
            val p = AssistantStateHub.settings.value.persona
            val greeting = if (p == Persona.LIA) matchedLang.greetingLia else matchedLang.greetingJarvis
            return CommandResult(true, greeting, matchedLang.shortLabel)
        }

        // 3c. Free AI Website & Mini-App Builder ("ওয়েবসাইট বানাও" / "অ্যাপ বানাও" / "build app")
        if (containsAny(lower, "বানাও", "বানিয়ে দাও", "তৈরি করো", "build ", "create ", "make a ", "बनाओ") &&
            containsAny(lower, "app", "অ্যাপ", "website", "ওয়েবসাইট", "site", "web", "page", "calculator", "ক্যালকুলেটর", "todo", "quiz", "एप्प", "ऐप", "वेबसाइट")
        ) {
            return CommandResult(
                handled = true,
                reply = "একদম! আমি ফ্রিতে তোমার জন্য তৈরি করে দিচ্ছি এবং হোম স্ক্রিনে ইনস্টল করার অপশন খুলে দিচ্ছি।",
                badge = "Builder",
                openBuilderTab = true,
                builderPrompt = text
            )
        }

        // 4. Camera Vision ("দেখো আমি কি করছি" / "ক্যামেরা খোলো")
        if (containsAny(lower, "ক্যামেরা", "দেখো আমি", "camera", "what am i doing", "look at me", "vision")) {
            return CommandResult(
                handled = true,
                reply = "ক্যামেরা ভিশন খুলছি — আমি দেখছি তুমি কী করছো!",
                badge = "Vision",
                openCameraTab = true
            )
        }

        // 5. Lock-screen unlock request (Honest OS security explanation)
        if (containsAny(lower, "লক খোলো", "unlock", "পাসওয়ার্ড খোলো", "আনলক")) {
            return CommandResult(
                handled = true,
                reply = "Android সিকিউরিটি নিয়মের কারণে কোনো অ্যাপ ভয়েস দিয়ে PIN বা ফোনের লক বাইপাস করতে পারে না। তবে ফোন লক থাকলেও আমি লক স্ক্রিনের উপরেই চালু থাকবো, কথা বলবো এবং নিরাপদ কাজগুলো করে দেবো!",
                badge = "OS Security"
            )
        }

        // 6. Last incoming reply readout
        if (containsAny(lower, "রিপ্লাই", "reply", "লাস্ট মেসেজ", "কি মেসেজ এলো")) {
            val last = AssistantStateHub.lastIncomingReply.value
            return if (last != null) {
                CommandResult(true, "সর্বশেষ রিপ্লাই: $last", "Reply")
            } else {
                CommandResult(true, "এখনো কোনো নতুন রিপ্লাই আসেনি। Notification Reader চালু থাকলে মেসেজ এলেই আমি পড়ে শোনাবো।", "Reply")
            }
        }

        // 7. Flashlight / Torch
        if (containsAny(lower, "flashlight", "torch", "টর্চ", "ফ্ল্যাশলাইট", "লাইট")) {
            val turnOn = !containsAny(lower, "off", "বন্ধ", "নিভাও")
            return toggleTorch(context, turnOn)
        }

        // 8. Internet / Mobile Data / Wi-Fi panel (Android 10+ legal quick panel)
        if (containsAny(lower, "internet", "ইন্টারনেট", "mobile data", "মোবাইল ডেটা", "ডেটা অন", "wifi", "ওয়াইফাই")) {
            openConnectivityPanel(context)
            return CommandResult(
                handled = true,
                reply = "Android 10+ সিকিউরিটি নিয়মের কারণে অ্যাপ সরাসরি মোবাইল ডেটা টগল করতে পারে না, তাই আমি ইন্টারনেট কন্ট্রোল প্যানেল খুলে দিয়েছি — এক ট্যাপে অন করে নাও!",
                badge = "Network"
            )
        }

        // 9. Volume control
        if (containsAny(lower, "volume up", "ভলিউম বাড়াও", "আওয়াজ বাড়াও")) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            return CommandResult(true, "ভলিউম বাড়িয়ে দিলাম।", "Volume")
        }
        if (containsAny(lower, "volume down", "ভলিউম কমাও", "আওয়াজ কমাও")) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            return CommandResult(true, "ভলিউম কমিয়ে দিলাম।", "Volume")
        }

        // 10. Play song on YouTube
        if (containsAny(lower, "youtube", "ইউটিউব", "গান", "song", "play ") &&
            containsAny(lower, "play", "চালাও", "গান", "বাজাও", "song")
        ) {
            val query = text
                .replace(Regex("(?i)(ইউটিউবে|ইউটিউব|on youtube|youtube|play|song|গান|চালাও|বাজাও|একটা|একটি)"), "")
                .trim()
                .ifBlank { "Bangla trending songs" }
            playOnYouTube(context, query)
            return CommandResult(true, "ইউটিউবে '$query' চালাচ্ছি!", "YouTube")
        }

        // 11. Install app via Play Store
        if (containsAny(lower, "install", "ইনস্টল")) {
            val appName = text
                .replace(Regex("(?i)(install|ইনস্টল|করো|করে দাও|app|অ্যাপ|টা|টি)"), "")
                .trim()
                .ifBlank { "WhatsApp" }
            openPlayStoreSearch(context, appName)
            return CommandResult(
                true,
                "Play Store-এ '$appName' খুলে দিয়েছি। Android নিয়ম অনুযায়ী কনফার্ম করতে Install বাটনে ট্যাপ করো।",
                "Play Store"
            )
        }

        // 12. Scheduled message (e.g., "রাত ১২টায় রাহুলকে মেসেজ পাঠাও ...")
        if (containsAny(lower, "রাত ১২", "রাত বারো", "12 am", "midnight", "১২টায়", "শিডিউল", "schedule")) {
            val trigger = if (containsAny(lower, "১২", "12 am", "midnight", "বারো")) {
                TaskScheduler.nextOccurrenceMillis(0, 0)
            } else {
                System.currentTimeMillis() + 60_000L
            }
            val contact = extractContact(text) ?: "Friend"
            val msgText = extractMessageBody(text) ?: "Hey! মনে করে মেসেজ করলাম।"
            val task = ScheduledTask(
                contactName = contact,
                phoneNumber = "",
                message = msgText,
                triggerAtMillis = trigger,
                channel = "WHATSAPP"
            )
            AssistantStateHub.upsertTask(task)
            TaskScheduler.schedule(context, task)
            val timeFmt = SimpleDateFormat("hh:mm a, d MMM", Locale.getDefault()).format(Date(trigger))
            return CommandResult(
                true,
                "শিডিউল সেট হয়ে গেছে! $timeFmt সময়ে $contact-কে মেসেজ পাঠাবো: \"$msgText\"। রিপ্লাই এলে আমি পড়ে শোনাবো।",
                "Scheduled"
            )
        }

        // 13. Open website
        val urlMatch = Regex("""(?i)\b([a-z0-9-]+\.(com|in|org|net|io|bd|co))\b""").find(lower)
        if (urlMatch != null || containsAny(lower, "ওয়েবসাইট", "website")) {
            val domain = urlMatch?.value ?: "google.com"
            openUrl(context, "https://$domain")
            return CommandResult(true, "$domain ওয়েবসাইট খুলে দিচ্ছি।", "Browser")
        }

        // 14. Open any installed app
        if (containsAny(lower, "open", "খোলো", "খুলে দাও", "launch")) {
            val target = text
                .replace(Regex("(?i)(open|launch|খোলো|খুলে দাও|অ্যাপ|app|টা|টি|এই|ওই)"), "")
                .trim()
            if (target.isNotBlank()) {
                val opened = openAppByName(context, target)
                if (opened != null) {
                    return CommandResult(true, "$opened খুলে দিয়েছি!", "App")
                }
            }
        }

        return CommandResult(handled = false)
    }

    private fun toggleTorch(context: Context, enable: Boolean): CommandResult {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull() ?: return CommandResult(true, "ফ্ল্যাশলাইট পাওয়া যায়নি।", "Torch")
            cm.setTorchMode(cameraId, enable)
            torchEnabled = enable
            CommandResult(true, if (enable) "ফ্ল্যাশলাইট অন করে দিয়েছি।" else "ফ্ল্যাশলাইট বন্ধ করে দিয়েছি।", "Torch")
        } catch (_: Exception) {
            CommandResult(true, "ফ্ল্যাশলাইট কন্ট্রোল করতে ক্যামেরা পারমিশন দাও।", "Torch")
        }
    }

    fun openConnectivityPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
    }

    fun playOnYouTube(context: Context, query: String) {
        val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=${URLEncoder.encode(query, "UTF-8")}")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(searchIntent) }.onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun openPlayStoreSearch(context: Context, query: String) {
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://search?q=${URLEncoder.encode(query, "UTF-8")}&c=apps")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=${URLEncoder.encode(query, "UTF-8")}&c=apps")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(market) }.onFailure { runCatching { context.startActivity(web) } }
    }

    fun openUrl(context: Context, url: String) {
        val normalized = if (url.startsWith("http")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAppByName(context: Context, name: String): String? {
        val pm = context.packageManager
        val lower = name.lowercase(Locale.ROOT)
        // Check known aliases first
        appAliases.entries.firstOrNull { lower.contains(it.key) }?.let { (alias, pkg) ->
            pm.getLaunchIntentForPackage(pkg)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return alias.replaceFirstChar { c -> c.uppercase() }
            }
        }
        // Scan all installed launchable apps
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        val match = apps.firstOrNull { ri ->
            ri.loadLabel(pm).toString().lowercase(Locale.ROOT).contains(lower)
        } ?: return null

        val pkg = match.activityInfo.packageName
        pm.getLaunchIntentForPackage(pkg)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return match.loadLabel(pm).toString()
        }
        return null
    }

    fun sendSmsDirect(context: Context, phone: String, message: String): Boolean {
        if (phone.isBlank()) return false
        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(phone, null, message, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openWhatsAppChat(context: Context, phone: String, message: String) {
        val clean = phone.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (clean.isNotEmpty()) {
            Uri.parse("https://api.whatsapp.com/send?phone=$clean&text=$encoded")
        } else {
            Uri.parse("whatsapp://send?text=$encoded")
        }
        AssistantStateHub.setPendingWhatsAppSend(true)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun extractContact(text: String): String? {
        val m = Regex("([A-Za-zঅ-হ]+)(কে|\\s+কে)").find(text)
        return m?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractMessageBody(text: String): String? {
        val m = Regex("(?:মেসেজ পাঠাও|মেসেজ দাও|বলে দিও|message)\\s+(.+)$", RegexOption.IGNORE_CASE).find(text)
        return m?.groupValues?.getOrNull(1)?.trim()
    }

    private fun containsAny(text: String, vararg keys: String): Boolean =
        keys.any { text.contains(it.lowercase(Locale.ROOT)) }
}
