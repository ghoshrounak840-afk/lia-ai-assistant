package com.liaai.assistant.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.AvatarCatalog
import com.liaai.assistant.data.AvatarOption
import com.liaai.assistant.ui.LiaPalette

@Composable
fun AvatarsScreen(
    settings: AppSettings,
    onSelectAvatar: (AvatarOption) -> Unit,
    onPickCustomUri: (String) -> Unit,
    onToggleLivePulse: (Boolean) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickCustomUri(uri.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Avatar Gallery", style = MaterialTheme.typography.headlineMedium)
        Text(
            "মেয়ে ও ছেলে অ্যাসিস্ট্যান্ট ছবি + লাইভ অ্যানিমেটেড অবতার",
            style = MaterialTheme.typography.labelMedium,
            color = LiaPalette.TextSecondary
        )
        Spacer(Modifier.height(12.dp))

        // Live animation toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LiaPalette.Surface)
                .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column {
                    Text("Live Animated Pulse", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Breathing glow & voice ring", color = LiaPalette.TextMuted, fontSize = 11.sp)
                }
            }
            Switch(
                checked = settings.livePulseEnabled,
                onCheckedChange = onToggleLivePulse,
                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color(0xFF0B0D10))
            )
        }

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(AvatarCatalog.all, key = { it.id }) { option ->
                val selected = settings.customAvatarUri == null && settings.selectedAvatarId == option.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.92f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(LiaPalette.Surface)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color(option.persona.accentHex) else LiaPalette.Hairline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectAvatar(option) }
                ) {
                    Image(
                        painter = painterResource(id = option.resId),
                        contentDescription = option.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Bottom label scrim
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color(0xB80C0E12))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(option.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${option.genderTag} • ${option.persona.displayName}",
                                color = Color(option.persona.accentHex),
                                fontSize = 10.sp
                            )
                        }
                        if (selected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = Color(option.persona.accentHex),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { photoPicker.launch("image/*") },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Upload Photo from Gallery", fontWeight = FontWeight.SemiBold)
        }
    }
}
