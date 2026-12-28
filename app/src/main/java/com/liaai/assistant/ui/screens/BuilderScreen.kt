package com.liaai.assistant.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.liaai.assistant.GeneratedAppActivity
import com.liaai.assistant.core.BuilderEngine
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.GeneratedProject
import com.liaai.assistant.data.GeneratedProjectType
import com.liaai.assistant.ui.LiaPalette
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BuilderScreen(
    settings: AppSettings,
    projects: List<GeneratedProject>,
    pendingPrompt: String?,
    onClearPendingPrompt: () -> Unit,
    onProjectCreated: (GeneratedProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    var prompt by remember { mutableStateOf("") }
    var buildType by remember { mutableStateOf(GeneratedProjectType.MINI_APP) }
    var building by remember { mutableStateOf(false) }
    var activeProject by remember(projects) { mutableStateOf(projects.firstOrNull()) }
    var previewHtml by remember(activeProject) {
        mutableStateOf(activeProject?.let { BuilderEngine.readHtml(context, it.id) })
    }

    fun runBuild(input: String, type: GeneratedProjectType) {
        if (building) return
        building = true
        scope.launch {
            val (proj, html) = BuilderEngine.generate(context, input, type, settings)
            activeProject = proj
            previewHtml = html
            onProjectCreated(proj)
            building = false
            onNotify("তৈরি হয়ে গেছে: ${proj.title} (${proj.source})! এখন ‘Pin to Home Screen’ ট্যাপ করে ফোনে ইনস্টল করো।")
        }
    }

    // If triggered by voice command from HomeScreen, auto-fill and build immediately!
    LaunchedEffect(pendingPrompt) {
        if (!pendingPrompt.isNullOrBlank()) {
            prompt = pendingPrompt
            buildType = if (pendingPrompt.contains("ওয়েবসাইট", true) || pendingPrompt.contains("website", true)) {
                GeneratedProjectType.WEBSITE
            } else GeneratedProjectType.MINI_APP
            onClearPendingPrompt()
            runBuild(pendingPrompt, buildType)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LiaPalette.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("AI App & Website Builder", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "ফ্রিতে ওয়েবসাইট বা মিনি-অ্যাপ বানাও এবং হোম স্ক্রিনে ইনস্টল করো",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Prompt card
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GeneratedProjectType.entries.forEach { t ->
                        val active = buildType == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.2f) else LiaPalette.Background)
                                .border(1.dp, if (active) accent else LiaPalette.Hairline, RoundedCornerShape(10.dp))
                                .clickable { buildType = t }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (t == GeneratedProjectType.MINI_APP) "Mini-App (Installable)" else "Website",
                                fontSize = 12.sp,
                                color = if (active) accent else LiaPalette.TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text("যেমন: একটা ক্যালকুলেটর অ্যাপ বানাও / একটা দোকানের ওয়েবসাইট বানাও", color = LiaPalette.TextMuted, fontSize = 13.sp)
                    },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LiaPalette.Hairline,
                        focusedTextColor = LiaPalette.TextPrimary,
                        unfocusedTextColor = LiaPalette.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick free templates
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Smart Calculator App",
                        "My To-Do & Notes App",
                        "Online Shop Website",
                        "Study Quiz App",
                        "Birthday Wish Website",
                        "Personal Portfolio"
                    ).forEach { tpl ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LiaPalette.Background)
                                .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(8.dp))
                                .clickable { prompt = tpl }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(tpl, fontSize = 11.sp, color = LiaPalette.TextSecondary)
                        }
                    }
                }

                Button(
                    onClick = { runBuild(prompt, buildType) },
                    enabled = !building,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (building) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF0B0D10), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                        Text("Building Free...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Build Free Now", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Live WebView Preview + Pin to Home Screen (Install)
        val current = activeProject
        val html = previewHtml
        if (current != null && !html.isNullOrBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(LiaPalette.Surface)
                        .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(current.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${current.type.label} • ${current.source}", fontSize = 11.sp, color = accent)
                        }
                        IconButton(onClick = { GeneratedAppActivity.launch(context, current) }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open full screen", tint = accent)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(14.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    this.settings.javaScriptEnabled = true
                                    this.settings.domStorageEnabled = true
                                    webChromeClient = WebChromeClient()
                                    webViewClient = WebViewClient()
                                }
                            },
                            update = { wv ->
                                wv.loadDataWithBaseURL("https://lia-local.app/", html, "text/html", "UTF-8", null)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val ok = GeneratedAppActivity.pinToHomeScreen(context, current)
                                onNotify(
                                    if (ok) "হোম স্ক্রিনে ‘${current.title}’ ইনস্টল রিকোয়েস্ট পাঠানো হয়েছে!"
                                    else "এই লঞ্চারে পিন শর্টকাট সাপোর্ট না থাকলে ‘Open’ দিয়ে সরাসরি ব্যবহার করো।"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0D10)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Install Icon", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${current.title}.html")
                                    putExtra(Intent.EXTRA_TEXT, html)
                                }
                                runCatching { context.startActivity(Intent.createChooser(send, "Share HTML Code")) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiaPalette.SurfaceElevated,
                                contentColor = LiaPalette.TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("HTML", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Honest note about native APK vs installable web mini-app
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LiaPalette.SurfaceElevated)
                    .border(1.dp, LiaPalette.Hairline, RoundedCornerShape(12.dp))
                    .padding(11.dp)
            ) {
                Text(
                    text = "নোট: ফোনের ভেতরে আলাদাভাবে নেটিভ .apk কম্পাইল করতে ক্লাউড বিল্ড সার্ভার লাগে, তাই Lia ফ্রিতে সম্পূর্ণ HTML5 ওয়েবসাইট ও ইন্টারঅ্যাক্টিভ মিনি-অ্যাপ তৈরি করে আপনার হোম স্ক্রিনে অ্যাপ আইকন হিসেবে ইনস্টল করে দেয়!",
                    fontSize = 11.sp,
                    color = LiaPalette.TextSecondary,
                    lineHeight = 16.sp
                )
            }
        }

        // Saved Apps List
        if (projects.isNotEmpty()) {
            item {
                Text("Saved Apps & Websites (${projects.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            items(projects, key = { it.id }) { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LiaPalette.Surface)
                        .border(1.dp, if (activeProject?.id == p.id) accent else LiaPalette.Hairline, RoundedCornerShape(12.dp))
                        .clickable {
                            activeProject = p
                            previewHtml = BuilderEngine.readHtml(context, p.id)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("${p.type.label} • ${p.source}", fontSize = 11.sp, color = LiaPalette.TextMuted)
                    }
                    Row {
                        IconButton(onClick = { GeneratedAppActivity.launch(context, p) }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open", tint = accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            BuilderEngine.deleteHtml(context, p.id)
                            onDeleteProject(p.id)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LiaPalette.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
