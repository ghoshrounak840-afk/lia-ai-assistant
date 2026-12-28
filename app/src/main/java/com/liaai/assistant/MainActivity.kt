package com.liaai.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.liaai.assistant.core.AiEngine
import com.liaai.assistant.core.AssistantStateHub
import com.liaai.assistant.core.CommandExecutor
import com.liaai.assistant.core.TaskScheduler
import com.liaai.assistant.core.VoiceEngine
import com.liaai.assistant.data.AppTab
import com.liaai.assistant.data.ChatMessage
import com.liaai.assistant.service.AssistantForegroundService
import com.liaai.assistant.ui.LiaPalette
import com.liaai.assistant.ui.LiaTheme
import com.liaai.assistant.ui.screens.AvatarsScreen
import com.liaai.assistant.ui.screens.CameraVisionScreen
import com.liaai.assistant.ui.screens.HomeScreen
import com.liaai.assistant.ui.screens.ScheduleScreen
import com.liaai.assistant.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var voiceEngine: VoiceEngine? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AssistantStateHub.init(this)

        // Show over lock screen so Lia & Jarvis can stay interactive while locked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        voiceEngine = VoiceEngine(this)

        setContent {
            val settings by AssistantStateHub.settings.collectAsState()
            val messages by AssistantStateHub.messages.collectAsState()
            val tasks by AssistantStateHub.tasks.collectAsState()
            val isListening by AssistantStateHub.isListening.collectAsState()
            val isSpeaking by AssistantStateHub.isSpeaking.collectAsState()
            val liveTranscript by AssistantStateHub.liveTranscript.collectAsState()
            val statusText by AssistantStateHub.statusText.collectAsState()
            val lastReply by AssistantStateHub.lastIncomingReply.collectAsState()
            val projects by AssistantStateHub.projects.collectAsState()
            val pendingBuilderPrompt by AssistantStateHub.pendingBuilderPrompt.collectAsState()

            var currentTab by remember { mutableStateOf(AppTab.HOME) }
            val scope = rememberCoroutineScope()

            val micPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                if (result[Manifest.permission.RECORD_AUDIO] == true) {
                    AssistantForegroundService.start(this)
                }
            }

            fun toggleAlwaysOn() {
                if (settings.alwaysOnEnabled) {
                    AssistantForegroundService.stop(this)
                } else {
                    val hasMic = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        AssistantForegroundService.start(this)
                    } else {
                        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            perms.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        micPermissionLauncher.launch(perms.toTypedArray())
                    }
                }
            }

            fun handleUserInput(input: String) {
                AssistantStateHub.addMessage(ChatMessage.Sender.USER, input)
                val cmd = CommandExecutor.tryExecute(this, input)
                if (cmd.handled) {
                    AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, cmd.reply, badge = cmd.badge)
                    if (settings.speakReplies) {
                        voiceEngine?.speak(cmd.reply, AssistantStateHub.settings.value.persona, settings.voiceLanguage)
                    }
                    if (cmd.openCameraTab) currentTab = AppTab.CAMERA
                    if (cmd.openBuilderTab) {
                        AssistantStateHub.setPendingBuilderPrompt(cmd.builderPrompt ?: input)
                        currentTab = AppTab.BUILDER
                    }
                    if (cmd.stopAlwaysOn && settings.alwaysOnEnabled) AssistantForegroundService.stop(this)
                    return
                }
                scope.launch {
                    val reply = AiEngine.chat(this@MainActivity, input, AssistantStateHub.settings.value)
                    AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, reply.text, badge = reply.sourceBadge)
                    if (settings.speakReplies) {
                        voiceEngine?.speak(reply.text, AssistantStateHub.settings.value.persona, settings.voiceLanguage)
                    }
                }
            }

            LiaTheme(persona = settings.persona) {
                Scaffold(
                    containerColor = LiaPalette.Background,
                    bottomBar = {
                        BottomNavBar(currentTab = currentTab, onSelect = { currentTab = it })
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                settings = settings,
                                messages = messages,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                liveTranscript = liveTranscript,
                                statusText = statusText,
                                onSwitchPersona = { p ->
                                    AssistantStateHub.switchPersona(p)
                                    if (settings.speakReplies) {
                                        voiceEngine?.speak(
                                            if (p.id == "lia") "আমি লিয়া চলে এসেছি!" else "Jarvis active and standing by.",
                                            p,
                                            settings.voiceLanguage
                                        )
                                    }
                                },
                                onSwitchMode = { AssistantStateHub.switchMode(it) },
                                onSwitchLanguage = { lang ->
                                    AssistantStateHub.updateSettings { it.copy(voiceLanguage = lang.tag) }
                                    val p = AssistantStateHub.settings.value.persona
                                    val greeting = if (p.id == "lia") lang.greetingLia else lang.greetingJarvis
                                    AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, greeting, badge = lang.shortLabel)
                                    if (settings.speakReplies) {
                                        voiceEngine?.speak(greeting, p, lang.tag)
                                    }
                                },
                                onToggleAlwaysOn = ::toggleAlwaysOn,
                                onSendCommand = ::handleUserInput,
                                onOpenCamera = { currentTab = AppTab.CAMERA },
                                onOpenSchedule = { currentTab = AppTab.SCHEDULE }
                            )
                            AppTab.BUILDER -> com.liaai.assistant.ui.screens.BuilderScreen(
                                settings = settings,
                                projects = projects,
                                pendingPrompt = pendingBuilderPrompt,
                                onClearPendingPrompt = { AssistantStateHub.setPendingBuilderPrompt(null) },
                                onProjectCreated = { proj -> AssistantStateHub.upsertProject(proj) },
                                onDeleteProject = { id -> AssistantStateHub.removeProject(id) },
                                onNotify = { msg ->
                                    AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, msg, badge = "Builder")
                                    if (settings.speakReplies) {
                                        voiceEngine?.speak(msg, settings.persona, settings.voiceLanguage)
                                    }
                                }
                            )
                            AppTab.AVATARS -> AvatarsScreen(
                                settings = settings,
                                onSelectAvatar = { option ->
                                    AssistantStateHub.updateSettings {
                                        it.copy(
                                            persona = option.persona,
                                            selectedAvatarId = option.id,
                                            customAvatarUri = null
                                        )
                                    }
                                },
                                onPickCustomUri = { uri ->
                                    AssistantStateHub.updateSettings { it.copy(customAvatarUri = uri) }
                                },
                                onToggleLivePulse = { enabled ->
                                    AssistantStateHub.updateSettings { it.copy(livePulseEnabled = enabled) }
                                }
                            )
                            AppTab.CAMERA -> CameraVisionScreen(
                                settings = settings,
                                onVisionResult = { text, badge ->
                                    AssistantStateHub.addMessage(ChatMessage.Sender.ASSISTANT, text, badge = badge)
                                    if (settings.speakReplies) {
                                        voiceEngine?.speak(text, settings.persona, settings.voiceLanguage)
                                    }
                                }
                            )
                            AppTab.SCHEDULE -> ScheduleScreen(
                                tasks = tasks,
                                lastIncomingReply = lastReply,
                                onScheduleTask = { task ->
                                    AssistantStateHub.upsertTask(task)
                                    TaskScheduler.schedule(this@MainActivity, task)
                                    AssistantStateHub.addMessage(
                                        ChatMessage.Sender.SYSTEM,
                                        "শিডিউল সেট হয়েছে: ${task.contactName}-কে ${task.channel} মেসেজ পাঠানো হবে।",
                                        badge = "Scheduled"
                                    )
                                },
                                onDeleteTask = { id ->
                                    TaskScheduler.cancel(this@MainActivity, id)
                                    AssistantStateHub.removeTask(id)
                                }
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onUpdate = { transform -> AssistantStateHub.updateSettings(transform) }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        voiceEngine?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun BottomNavBar(currentTab: AppTab, onSelect: (AppTab) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val items = listOf(
        AppTab.HOME to Icons.Rounded.GraphicEq,
        AppTab.BUILDER to androidx.compose.material.icons.Icons.Rounded.Build,
        AppTab.AVATARS to Icons.Rounded.Face,
        AppTab.CAMERA to Icons.Rounded.CameraAlt,
        AppTab.SCHEDULE to Icons.Rounded.ScheduleSend,
        AppTab.SETTINGS to Icons.Rounded.Tune
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LiaPalette.Surface)
            .border(0.5.dp, LiaPalette.Hairline)
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (tab, icon) ->
            val selected = tab == currentTab
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) accent else LiaPalette.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = tab.label,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) accent else LiaPalette.TextMuted
                )
            }
        }
    }
}
