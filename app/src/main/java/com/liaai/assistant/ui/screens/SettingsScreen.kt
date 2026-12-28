package com.liaai.assistant.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liaai.assistant.core.CommandExecutor
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.ui.LiaPalette

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var apiKeyDraft by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Setup & Permissions", style = MaterialTheme.typography.headlineMedium)
                Text("অনলাইন + অফলাইন AI এবং মোবাইল কন্ট্রোল সেটআপ", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Core toggles
        item {
            SectionCard {
                ToggleRow(
                    title = "Online AI Mode (Hybrid)",
                    subtitle = "Internet না থাকলে স্বয়ংক্রিয়ভাবে অফলাইন AI চলবে",
                    checked = settings.onlineEnabled,
                    accent = accent
                ) { v -> onUpdate { it.copy(onlineEnabled = v) } }

                ToggleRow(
                    title = "Speak Replies Aloud (TTS)",
                    subtitle = "Lia & Jarvis আলাদা ভয়েস টোনে কথা বলবে",
                    checked = settings.speakReplies,
                    accent = accent
                ) { v -> onUpdate { it.copy(speakReplies = v) } }

                ToggleRow(
                    title = "Auto-Read Incoming Replies",
                    subtitle = "WhatsApp/SMS রিপ্লাই এলে পড়ে শোনাবে",
                    checked = settings.autoReadReplies,
                    accent = accent
                ) { v -> onUpdate { it.copy(autoReadReplies = v) } }
            }
        }

        // Voice Language Selector (14 Languages)
        item {
            SectionCard {
                Text("Speaking & Voice Language (14 Modes)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("বাংলা, हिन्दी, English, اردو, मराठी, தமிழ், తెలుగు, العربية ও আরও অনেক", fontSize = 11.sp, color = LiaPalette.TextMuted)
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.liaai.assistant.data.SpeakingLanguage.entries.forEach { lang ->
                        val active = settings.voiceLanguage == lang.tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.2f) else LiaPalette.Background)
                                .border(1.dp, if (active) accent else LiaPalette.Hairline, RoundedCornerShape(10.dp))
                                .clickable { onUpdate { it.copy(voiceLanguage = lang.tag) } }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                fontSize = 12.sp,
                                color = if (active) accent else LiaPalette.TextSecondary,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Gemini API Key
        item {
            SectionCard {
                Text("Gemini API Key (Optional Online Brain)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    "এটি না দিলেও অ্যাপটি অফলাইনে সম্পূর্ণ কাজ করবে। Camera Vision ও গভীর কথোপকথনের জন্য নিজের key দাও।",
                    fontSize = 11.sp,
                    color = LiaPalette.TextSecondary
                )
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    placeholder = { Text("AIza...", color = LiaPalette.TextMuted) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LiaPalette.Hairline,
                        focusedTextColor = LiaPalette.TextPrimary,
                        unfocusedTextColor = LiaPalette.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdate { it.copy(geminiApiKey = apiKeyDraft.trim()) } },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save API Key", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Permission shortcuts
        item {
            SectionCard {
                Text("Special Android Permissions", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                ActionRow("Accessibility Service", "WhatsApp সেন্ড ও অ্যাপ কন্ট্রোলের জন্য") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                }
                ActionRow("Notification Reply Reader", "মেসেজ রিপ্লাই পড়ে শোনানোর জন্য") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                }
                ActionRow("Keep Running in Background", "Battery Optimization বন্ধ রাখো") {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }
                }
                ActionRow("Exact Alarm Permission", "রাত ১২টায় সঠিক সময়ে মেসেজ পাঠাতে") {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
                    }
                }
                ActionRow("Internet Quick Panel", "Wi-Fi ও Mobile Data কন্ট্রোল") {
                    CommandExecutor.openConnectivityPanel(context)
                }
            }
        }

        // Transparent Android Security Notice
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LiaPalette.SurfaceElevated)
                    .border(1.dp, LiaPalette.Warning.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Android OS Security Notes", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = LiaPalette.Warning)
                Text(
                    "• ফোনের PIN/Password লক ভয়েস দিয়ে খোলা Android OS ব্লক করে; তবে ফোন লক থাকলেও Lia & Jarvis লক স্ক্রিনের উপরে চালু থেকে কথা বলবে।\n" +
                        "• Android 10+ এ সরাসরি মোবাইল ডেটা টগল বন্ধ থাকে; তাই অ্যাপটি ইন্টারনেট Quick Panel খুলে দেয়।\n" +
                        "• অ্যাপ ইনস্টল করতে Play Store খুলে দেয় যাতে তুমি নিরাপদে কনফার্ম করতে পারো।",
                    fontSize = 12.sp,
                    color = LiaPalette.TextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LiaPalette.Surface)
            .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(subtitle, fontSize = 11.sp, color = LiaPalette.TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color(0xFF0B0D10))
        )
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(LiaPalette.Background)
            .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 11.sp, color = LiaPalette.TextMuted)
        }
        Text("Open", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}
