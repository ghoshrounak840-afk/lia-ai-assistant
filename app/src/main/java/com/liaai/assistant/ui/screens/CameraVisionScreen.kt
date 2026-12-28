package com.liaai.assistant.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.liaai.assistant.core.AiEngine
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.ui.LiaPalette
import kotlinx.coroutines.launch

@Composable
fun CameraVisionScreen(
    settings: AppSettings,
    onVisionResult: (String, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(true) }
    var analyzing by remember { mutableStateOf(false) }
    var lastObservation by remember { mutableStateOf("ক্যামেরার সামনে আসো এবং ‘Look & Describe’ বাটনে চাপ দাও — আমি দেখে বলবো তুমি কী করছো!") }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Live Camera Vision", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${settings.persona.displayName} তোমাকে ক্যামেরার মাধ্যমে দেখতে পারবে",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            IconButton(
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(LiaPalette.Surface)
                    .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = accent)
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(LiaPalette.Surface)
                .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            previewViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
                DisposableEffect(useFrontCamera, previewViewRef) {
                    val pv = previewViewRef
                    val executor = ContextCompat.getMainExecutor(context)
                    val listener = Runnable {
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also { p ->
                            if (pv != null) p.setSurfaceProvider(pv.surfaceProvider)
                        }
                        val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }
                    cameraProviderFuture.addListener(listener, executor)
                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("Camera permission needed", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10))
                    ) {
                        Text("Allow Camera")
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LiaPalette.Surface)
                .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Text(text = lastObservation, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                val bmp: Bitmap? = previewViewRef?.bitmap
                if (bmp == null) {
                    lastObservation = "ক্যামেরা ফ্রেম এখনো রেডি হয়নি — এক সেকেন্ড পর আবার চেষ্টা করো।"
                    return@Button
                }
                analyzing = true
                scope.launch {
                    val reply = AiEngine.analyzeCameraFrame(
                        context = context,
                        bitmap = bmp,
                        prompt = "দেখে বলো আমি কী করছি আর আশেপাশে কী আছে।",
                        settings = settings
                    )
                    lastObservation = reply.text
                    analyzing = false
                    onVisionResult(reply.text, reply.sourceBadge)
                }
            },
            enabled = hasCameraPermission && !analyzing,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (analyzing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF0B0D10), strokeWidth = 2.dp)
                Spacer(Modifier.size(8.dp))
                Text("Analyzing...", fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Rounded.RemoveRedEye, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Look & Describe", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
