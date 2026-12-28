package com.liaai.assistant.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.liaai.assistant.data.Persona

object LiaPalette {
    val Background = Color(0xFF0C0E12)
    val Surface = Color(0xFF14181F)
    val SurfaceElevated = Color(0xFF1B2029)
    val Hairline = Color(0xFF28303D)
    val TextPrimary = Color(0xFFF3F5F8)
    val TextSecondary = Color(0xFFA0A9B8)
    val TextMuted = Color(0xFF6B7485)
    val Success = Color(0xFF47C48B)
    val Warning = Color(0xFFF0B45A)
    val Danger = Color(0xFFE06C6C)
}

@Composable
fun LiaTheme(persona: Persona, content: @Composable () -> Unit) {
    val accent by animateColorAsState(
        targetValue = Color(persona.accentHex),
        animationSpec = tween(420),
        label = "accent"
    )
    val secondary by animateColorAsState(
        targetValue = Color(persona.accentSoftHex),
        animationSpec = tween(420),
        label = "secondary"
    )

    val colors = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF0B0D10),
        secondary = secondary,
        background = LiaPalette.Background,
        surface = LiaPalette.Surface,
        surfaceVariant = LiaPalette.SurfaceElevated,
        onBackground = LiaPalette.TextPrimary,
        onSurface = LiaPalette.TextPrimary,
        outline = LiaPalette.Hairline
    )

    val typo = Typography(
        headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = (-0.4).sp, color = LiaPalette.TextPrimary),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = (-0.2).sp, color = LiaPalette.TextPrimary),
        bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, color = LiaPalette.TextPrimary),
        labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.2.sp, color = LiaPalette.TextSecondary)
    )

    MaterialTheme(colorScheme = colors, typography = typo, content = content)
}
