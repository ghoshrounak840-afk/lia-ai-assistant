package com.liaai.assistant.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liaai.assistant.data.AvatarOption
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiveAvatarOrb(
    avatar: AvatarOption,
    customAvatarUri: String?,
    accentColor: Color,
    secondaryColor: Color,
    isListening: Boolean,
    isSpeaking: Boolean,
    livePulse: Boolean,
    size: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customBitmap = remember(customAvatarUri) {
        if (customAvatarUri.isNullOrBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(customAvatarUri))?.use {
                BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        }.getOrNull()
    }

    val transition = rememberInfiniteTransition(label = "avatarPulse")
    val breath by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking) 1.07f else if (isListening) 1.045f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 520 else if (isListening) 950 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 4500 else if (isListening) 7000 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val ringSize = size + 38.dp
    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        if (livePulse || isListening || isSpeaking || avatar.isLive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseR = this.size.minDimension / 2f - 8f
                val alphaGlow = if (isSpeaking) 0.50f else if (isListening) 0.36f else 0.18f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = alphaGlow), Color.Transparent),
                        center = center,
                        radius = baseR * 1.05f
                    ),
                    radius = baseR * 1.05f,
                    center = center
                )

                // Outer rotating orbital arc
                drawArc(
                    color = accentColor.copy(alpha = if (isSpeaking || isListening) 0.9f else 0.45f),
                    startAngle = rotation,
                    sweepAngle = if (isSpeaking) 140f else 90f,
                    useCenter = false,
                    style = Stroke(width = if (isSpeaking) 4.5f else 3f)
                )
                drawArc(
                    color = secondaryColor.copy(alpha = if (isSpeaking || isListening) 0.75f else 0.3f),
                    startAngle = rotation + 180f,
                    sweepAngle = if (isListening) 110f else 75f,
                    useCenter = false,
                    style = Stroke(width = 2.5f)
                )

                // Orbiting sparkle dots
                val rad = Math.toRadians(rotation.toDouble())
                val dotPos = Offset(
                    center.x + (baseR * cos(rad)).toFloat(),
                    center.y + (baseR * sin(rad)).toFloat()
                )
                drawCircle(color = accentColor, radius = if (isSpeaking) 5.5f else 4f, center = dotPos)
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .scale(if (livePulse || isSpeaking || isListening) breath else 1f)
                .clip(CircleShape)
                .background(Color(0xFF14181F))
                .border(
                    width = if (isListening || isSpeaking) 2.5.dp else 1.5.dp,
                    brush = Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = "Selected avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = avatar.resId),
                    contentDescription = avatar.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
