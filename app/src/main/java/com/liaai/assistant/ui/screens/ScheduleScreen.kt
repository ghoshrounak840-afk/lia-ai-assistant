package com.liaai.assistant.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liaai.assistant.core.TaskScheduler
import com.liaai.assistant.data.ScheduledTask
import com.liaai.assistant.ui.LiaPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScheduleScreen(
    tasks: List<ScheduledTask>,
    lastIncomingReply: String?,
    onScheduleTask: (ScheduledTask) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var contactName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var hour24 by remember { mutableIntStateOf(0) } // Default midnight 12:00 AM
    var minute by remember { mutableIntStateOf(0) }
    var channel by remember { mutableStateOf("WHATSAPP") }

    val fmt = remember { SimpleDateFormat("hh:mm a • d MMM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Scheduled Messages", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "নির্দিষ্ট সময়ে মেসেজ পাঠাও ও রিপ্লাই শুনে নাও",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (!lastIncomingReply.isNullOrBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text("LATEST INCOMING REPLY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                    Spacer(Modifier.height(3.dp))
                    Text(lastIncomingReply, fontSize = 13.sp, color = LiaPalette.TextPrimary)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(LiaPalette.Surface)
                    .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Friend Name (বন্ধুর নাম)") },
                    singleLine = true,
                    colors = fieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number (e.g. +919876543210)") },
                    singleLine = true,
                    colors = fieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (কী লিখবে)") },
                    colors = fieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick time presets
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeChip("12:00 AM", hour24 == 0 && minute == 0, accent) { hour24 = 0; minute = 0 }
                    TimeChip("8:00 AM", hour24 == 8 && minute == 0, accent) { hour24 = 8; minute = 0 }
                    TimeChip("10:00 PM", hour24 == 22 && minute == 0, accent) { hour24 = 22; minute = 0 }
                }

                // Channel selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeChip("WhatsApp", channel == "WHATSAPP", accent) { channel = "WHATSAPP" }
                    TimeChip("Direct SMS", channel == "SMS", accent) { channel = "SMS" }
                }

                Button(
                    onClick = {
                        if (contactName.isBlank() || message.isBlank()) return@Button
                        val task = ScheduledTask(
                            contactName = contactName.trim(),
                            phoneNumber = phoneNumber.trim(),
                            message = message.trim(),
                            triggerAtMillis = TaskScheduler.nextOccurrenceMillis(hour24, minute),
                            channel = channel
                        )
                        onScheduleTask(task)
                        contactName = ""
                        phoneNumber = ""
                        message = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Schedule Message", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        items(tasks, key = { it.id }) { t ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LiaPalette.Surface)
                    .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${t.contactName} • ${t.channel}",
                        fontWeight = FontWeight.SemiBold,
                        color = if (t.completed) LiaPalette.TextMuted else LiaPalette.TextPrimary
                    )
                    Text(t.message, fontSize = 13.sp, color = LiaPalette.TextSecondary)
                    Text(
                        if (t.completed) "Completed" else fmt.format(Date(t.triggerAtMillis)),
                        fontSize = 11.sp,
                        color = if (t.completed) LiaPalette.Success else accent
                    )
                }
                IconButton(onClick = { onDeleteTask(t.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LiaPalette.TextMuted)
                }
            }
        }
    }
}

@Composable
private fun TimeChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.2f) else LiaPalette.Background)
            .border(1.dp, if (active) accent else LiaPalette.Hairline, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (active) accent else LiaPalette.TextSecondary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun fieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = LiaPalette.Hairline,
    focusedLabelColor = accent,
    unfocusedLabelColor = LiaPalette.TextMuted,
    focusedTextColor = LiaPalette.TextPrimary,
    unfocusedTextColor = LiaPalette.TextPrimary
)
