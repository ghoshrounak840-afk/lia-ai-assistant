package com.liaai.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.AssistantMode
import com.liaai.assistant.data.AvatarCatalog
import com.liaai.assistant.data.ChatMessage
import com.liaai.assistant.data.Persona
import com.liaai.assistant.ui.LiaPalette
import com.liaai.assistant.ui.components.LiveAvatarOrb

@Composable
fun HomeScreen(
    settings: AppSettings,
    messages: List<ChatMessage>,
    isListening: Boolean,
    isSpeaking: Boolean,
    liveTranscript: String,
    statusText: String,
    onSwitchPersona: (Persona) -> Unit,
    onSwitchMode: (AssistantMode) -> Unit,
    onSwitchLanguage: (com.liaai.assistant.data.SpeakingLanguage) -> Unit,
    onToggleAlwaysOn: () -> Unit,
    onSendCommand: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val avatar = remember(settings.selectedAvatarId, settings.persona) {
        AvatarCatalog.find(settings.selectedAvatarId, settings.persona)
    }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background)
    ) {
        // Top Bar: Dual Persona Switcher + Always-On status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(LiaPalette.Surface)
                    .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(50))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Persona.entries.forEach { p ->
                    val selected = settings.persona == p
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color(p.accentHex) else Color.Transparent)
                            .clickable { onSwitchPersona(p) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = p.displayName,
                            color = if (selected) Color(0xFF0B0D10) else LiaPalette.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Online / Offline & Always-On pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (settings.alwaysOnEnabled) accent.copy(alpha = 0.16f) else LiaPalette.Surface)
                    .border(
                        1.dp,
                        if (settings.alwaysOnEnabled) accent else LiaPalette.Hairline,
                        RoundedCornerShape(50)
                    )
                    .clickable { onToggleAlwaysOn() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (settings.alwaysOnEnabled) LiaPalette.Success else LiaPalette.TextMuted)
                )
                Text(
                    text = if (settings.alwaysOnEnabled) "ON" else "OFF",
                    color = if (settings.alwaysOnEnabled) accent else LiaPalette.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                Text(
                    text = if (settings.onlineEnabled) "• Hybrid" else "• Offline",
                    color = LiaPalette.TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        // Scrollable chat + avatar hero
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LiveAvatarOrb(
                        avatar = avatar,
                        customAvatarUri = settings.customAvatarUri,
                        accentColor = accent,
                        secondaryColor = secondary,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        livePulse = settings.livePulseEnabled,
                        size = 138.dp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (settings.persona == Persona.LIA) "লিয়া • ${settings.mode.banglaTitle}" else "Jarvis • ${settings.mode.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LiaPalette.TextPrimary
                    )
                    Text(
                        text = if (liveTranscript.isNotBlank()) "“$liveTranscript”" else statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isListening || isSpeaking) accent else LiaPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    // Mode Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistantMode.entries.forEach { m ->
                            val active = settings.mode == m
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) accent.copy(alpha = 0.18f) else LiaPalette.Surface)
                                    .border(
                                        1.dp,
                                        if (active) accent else LiaPalette.Hairline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSwitchMode(m) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = m.title,
                                    color = if (active) accent else LiaPalette.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Speaking Language Mode Chips (বাংলা, हिन्दी, English, اردو, मराठी, தமிழ்...)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.liaai.assistant.data.SpeakingLanguage.entries.forEach { lang ->
                            val active = settings.voiceLanguage == lang.tag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) secondary.copy(alpha = 0.22f) else LiaPalette.SurfaceElevated)
                                    .border(
                                        1.dp,
                                        if (active) secondary else LiaPalette.Hairline,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { onSwitchLanguage(lang) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = lang.shortLabel,
                                    color = if (active) LiaPalette.TextPrimary else LiaPalette.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Quick Voice Actions Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickChip(Icons.Rounded.MusicNote, "Play Song") { onSendCommand("ইউটিউবে একটা বাংলা গান চালাও") }
                        QuickChip(Icons.Rounded.Wifi, "Internet Panel") { onSendCommand("ইন্টারনেট অন করো") }
                        QuickChip(Icons.Rounded.CameraAlt, "See Me") { onOpenCamera() }
                        QuickChip(Icons.Rounded.ScheduleSend, "12 AM Msg") { onOpenSchedule() }
                        QuickChip(Icons.Rounded.FlashlightOn, "Torch") { onSendCommand("টর্চ অন করো") }
                        QuickChip(Icons.Rounded.AutoAwesome, "Switch AI") {
                            onSwitchPersona(if (settings.persona == Persona.LIA) Persona.JARVIS else Persona.LIA)
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(msg = msg, accent = accent)
            }
        }

        // Bottom Voice + Text Input Dock
        Surface(
            color = LiaPalette.Surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, LiaPalette.Hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (settings.alwaysOnEnabled) accent else LiaPalette.SurfaceElevated)
                        .border(1.dp, if (settings.alwaysOnEnabled) accent else LiaPalette.Hairline, CircleShape)
                        .clickable { onToggleAlwaysOn() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isSpeaking -> Icons.Rounded.GraphicEq
                            settings.alwaysOnEnabled -> Icons.Rounded.Mic
                            else -> Icons.Rounded.MicOff
                        },
                        contentDescription = "Toggle always-on voice",
                        tint = if (settings.alwaysOnEnabled) Color(0xFF0B0D10) else LiaPalette.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = if (settings.persona == Persona.LIA) "লিয়াকে বলো বা লেখো..." else "Command Jarvis...",
                            color = LiaPalette.TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LiaPalette.Hairline,
                        focusedContainerColor = LiaPalette.Background,
                        unfocusedContainerColor = LiaPalette.Background,
                        focusedTextColor = LiaPalette.TextPrimary,
                        unfocusedTextColor = LiaPalette.TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        val trimmed = draft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendCommand(trimmed)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (draft.isNotBlank()) 1f else 0.25f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = "Send",
                        tint = Color(0xFF0B0D10),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(LiaPalette.SurfaceElevated)
            .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
        Text(label, fontSize = 12.sp, color = LiaPalette.TextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage, accent: Color) {
    val isUser = msg.sender == ChatMessage.Sender.USER
    val isSystem = msg.sender == ChatMessage.Sender.SYSTEM
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(
                    when {
                        isUser -> accent.copy(alpha = 0.2f)
                        isSystem -> LiaPalette.SurfaceElevated
                        else -> LiaPalette.Surface
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) accent.copy(alpha = 0.45f) else LiaPalette.Hairline,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            if (!msg.badge.isNullOrBlank()) {
                Text(
                    text = msg.badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = LiaPalette.TextPrimary
            )
        }
    }
}
