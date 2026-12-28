package com.liaai.assistant.core

import android.content.Context
import com.liaai.assistant.data.AppSettings
import com.liaai.assistant.data.GeneratedProject
import com.liaai.assistant.data.GeneratedProjectType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

object BuilderEngine {

    private const val FOLDER = "builder_apps"

    fun projectsDir(context: Context): File =
        File(context.filesDir, FOLDER).apply { if (!exists()) mkdirs() }

    fun saveHtml(context: Context, id: String, html: String): File {
        val file = File(projectsDir(context), "$id.html")
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    fun readHtml(context: Context, id: String): String? {
        val file = File(projectsDir(context), "$id.html")
        return if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    fun deleteHtml(context: Context, id: String) {
        runCatching { File(projectsDir(context), "$id.html").delete() }
    }

    suspend fun generate(
        context: Context,
        prompt: String,
        type: GeneratedProjectType,
        settings: AppSettings
    ): Pair<GeneratedProject, String> = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim().ifBlank {
            if (type == GeneratedProjectType.MINI_APP) "Smart Calculator Mini App" else "Modern Personal Website"
        }
        var source = "Offline Template"
        var html: String? = null

        val canCallOnline = settings.onlineEnabled &&
            settings.geminiApiKey.isNotBlank() &&
            AiEngine.isOnline(context)

        if (canCallOnline) {
            html = callGeminiForHtml(settings.geminiApiKey.trim(), cleanPrompt, type)
            if (html != null) source = "Online AI"
        }

        if (html == null) {
            html = buildOfflineHtml(cleanPrompt, type)
        }

        val id = UUID.randomUUID().toString()
        val title = inferTitle(cleanPrompt, type)
        val project = GeneratedProject(
            id = id,
            title = title,
            prompt = cleanPrompt,
            type = type,
            source = source
        )
        saveHtml(context, id, html)
        project to html
    }

    private suspend fun callGeminiForHtml(
        apiKey: String,
        prompt: String,
        type: GeneratedProjectType
    ): String? = withContext(Dispatchers.IO) {
        try {
            val endpoint = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
            )
            val kind = if (type == GeneratedProjectType.MINI_APP) {
                "a mobile-first interactive web mini-app (with clean working JavaScript logic)"
            } else {
                "a modern responsive mobile-friendly website"
            }
            val instruction = """
                Build $kind as a SINGLE self-contained HTML5 file with inline CSS and inline JavaScript (no external CDNs, no external images).
                Use a refined modern dark aesthetic (#0d1015 background, crisp cards, amber or cyan accents, smooth touch-friendly buttons, >=14px readable text).
                User request: $prompt
                Return ONLY the complete HTML code starting with <!DOCTYPE html> and ending with </html>. No markdown fences.
            """.trimIndent()

            val body = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", instruction))
                        )
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.7)
                        .put("maxOutputTokens", 2800)
                )

            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val text = JSONObject(raw)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text", "")
                    ?.trim()
                    .orEmpty()
                val stripped = text
                    .removePrefix("```html")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                if (stripped.contains("<html", ignoreCase = true) && stripped.contains("</html>", ignoreCase = true)) {
                    stripped
                } else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun inferTitle(prompt: String, type: GeneratedProjectType): String {
        val lower = prompt.lowercase(Locale.ROOT)
        return when {
            lower.contains("calc") || lower.contains("ক্যালকুলেটর") -> "Smart Calculator"
            lower.contains("todo") || lower.contains("task") || lower.contains("টাস্ক") || lower.contains("নোট") -> "Quick Tasks App"
            lower.contains("shop") || lower.contains("store") || lower.contains("দোকান") -> "Online Shop"
            lower.contains("birthday") || lower.contains("জন্মদিন") -> "Birthday Card"
            lower.contains("portfolio") || lower.contains("পোর্টফোলিও") -> "My Portfolio"
            lower.contains("quiz") || lower.contains("কুইজ") -> "Study Quiz App"
            else -> {
                val short = prompt.take(22).trim()
                if (short.isNotEmpty()) short else if (type == GeneratedProjectType.MINI_APP) "Lia Mini App" else "Lia Website"
            }
        }
    }

    private fun buildOfflineHtml(prompt: String, type: GeneratedProjectType): String {
        val lower = prompt.lowercase(Locale.ROOT)
        return when {
            lower.contains("calc") || lower.contains("ক্যালকুলেটর") -> calculatorTemplate()
            lower.contains("todo") || lower.contains("task") || lower.contains("নোট") || lower.contains("note") -> todoTemplate(prompt)
            lower.contains("quiz") || lower.contains("কুইজ") -> quizTemplate()
            lower.contains("birthday") || lower.contains("জন্মদিন") -> birthdayTemplate(prompt)
            lower.contains("shop") || lower.contains("store") || lower.contains("দোকান") || lower.contains("restaurant") || lower.contains("খাবার") -> shopTemplate(prompt)
            else -> portfolioWebsiteTemplate(prompt, type)
        }
    }

    private fun escapeHtml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun calculatorTemplate() = """
        <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Smart Calculator</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;background:#0c0e12;color:#f3f5f8;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:16px}
        .card{width:100%;max-width:340px;background:#14181f;border:1px solid #28303d;border-radius:24px;padding:18px}
        .disp{background:#0c0e12;border:1px solid #28303d;border-radius:16px;padding:18px 14px;text-align:right;font-size:32px;font-weight:600;min-height:74px;word-break:break-all;margin-bottom:14px;color:#e99b58}
        .grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}
        button{padding:18px 0;border:none;border-radius:14px;background:#1b2029;color:#f3f5f8;font-size:19px;font-weight:600;cursor:pointer}
        button.op{background:#252e3c;color:#5dc2e3}
        button.eq{background:#e99b58;color:#0b0d10;grid-column:span 2}
        button.clr{background:#3a2024;color:#f08686}
        button:active{transform:scale(0.95)}
        </style></head><body>
        <div class="card"><div class="disp" id="d">0</div>
        <div class="grid">
          <button class="clr" onclick="clr()">C</button><button class="op" onclick="add('%')">%</button><button class="op" onclick="del()">⌫</button><button class="op" onclick="add('/')">÷</button>
          <button onclick="add('7')">7</button><button onclick="add('8')">8</button><button onclick="add('9')">9</button><button class="op" onclick="add('*')">×</button>
          <button onclick="add('4')">4</button><button onclick="add('5')">5</button><button onclick="add('6')">6</button><button class="op" onclick="add('-')">−</button>
          <button onclick="add('1')">1</button><button onclick="add('2')">2</button><button onclick="add('3')">3</button><button class="op" onclick="add('+')">+</button>
          <button onclick="add('0')">0</button><button onclick="add('.')">.</button><button class="eq" onclick="eq()">=</button>
        </div></div>
        <script>
        let exp='';const d=document.getElementById('d');
        function add(v){exp+=v;d.textContent=exp}
        function clr(){exp='';d.textContent='0'}
        function del(){exp=exp.slice(0,-1);d.textContent=exp||'0'}
        function eq(){try{exp=String(Function('"use strict";return ('+exp+')')());d.textContent=exp}catch(e){d.textContent='Error';exp=''}}
        </script></body></html>
    """.trimIndent()

    private fun todoTemplate(prompt: String) = """
        <!DOCTYPE html><html lang="bn"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Quick Tasks</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;background:#0c0e12;color:#f3f5f8;padding:20px;max-width:480px;margin:auto}
        h1{margin:0 0 4px;font-size:24px}p{margin:0 0 16px;color:#a0a9b8;font-size:13px}
        .row{display:flex;gap:8px;margin-bottom:14px}
        input{flex:1;padding:12px 14px;border-radius:12px;border:1px solid #28303d;background:#14181f;color:#fff;font-size:14px}
        button{padding:12px 16px;border:none;border-radius:12px;background:#e99b58;color:#0b0d10;font-weight:700;cursor:pointer}
        .item{display:flex;align-items:center;justify-content:space-between;padding:12px 14px;border-radius:12px;background:#14181f;border:1px solid #28303d;margin-bottom:8px}
        .done{text-decoration:line-through;color:#6b7485}
        .del{background:transparent;color:#e06c6c;padding:4px 8px}
        </style></head><body>
        <h1>My Tasks &amp; Notes</h1><p>${escapeHtml(prompt)}</p>
        <div class="row"><input id="inp" placeholder="নতুন কাজ লেখো..."><button onclick="addTask()">Add</button></div>
        <div id="list"></div>
        <script>
        let items=JSON.parse(localStorage.getItem('lia_tasks')||'[{"t":"Built free by Lia & Jarvis AI","d":false}]');
        function render(){localStorage.setItem('lia_tasks',JSON.stringify(items));document.getElementById('list').innerHTML=items.map((x,i)=>'<div class="item"><span onclick="tog('+i+')" class="'+(x.d?'done':'')+'">'+x.t+'</span><button class="del" onclick="rem('+i+')">✕</button></div>').join('')}
        function addTask(){const v=document.getElementById('inp').value.trim();if(!v)return;items.unshift({t:v,d:false});document.getElementById('inp').value='';render()}
        function tog(i){items[i].d=!items[i].d;render()}
        function rem(i){items.splice(i,1);render()}
        render();
        </script></body></html>
    """.trimIndent()

    private fun quizTemplate() = """
        <!DOCTYPE html><html lang="bn"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Study Quiz App</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;background:#0c0e12;color:#f3f5f8;padding:20px;display:flex;justify-content:center}
        .card{width:100%;max-width:420px;background:#14181f;border:1px solid #28303d;border-radius:20px;padding:20px}
        h2{margin:0 0 12px;font-size:20px}.opt{width:100%;text-align:left;padding:12px 14px;margin:8px 0;border-radius:12px;border:1px solid #28303d;background:#1b2029;color:#f3f5f8;font-size:14px;cursor:pointer}
        .opt:hover{border-color:#5dc2e3}.score{color:#e99b58;font-size:13px;font-weight:600;margin-bottom:8px}
        </style></head><body><div class="card" id="app"></div>
        <script>
        const qs=[{q:"পৃথিবীর বৃহত্তম মহাসাগর কোনটি?",o:["আটলান্টিক","প্রশান্ত","ভারত"],a:1},{q:"Android অ্যাপ তৈরির প্রধান ভাষা কোনটি?",o:["Kotlin","CSS","SQL"],a:0},{q:"সূর্যের সবচেয়ে কাছের গ্রহ?",o:["শুক্র","বুধ","মঙ্গল"],a:1}];
        let i=0,s=0;
        function draw(){const el=document.getElementById('app');if(i>=qs.length){el.innerHTML='<h2>Quiz Complete! 🎉</h2><p>Score: '+s+'/'+qs.length+'</p><button class="opt" onclick="i=0;s=0;draw()">Play Again</button>';return}
        el.innerHTML='<div class="score">Question '+(i+1)+'/'+qs.length+' • Score '+s+'</div><h2>'+qs[i].q+'</h2>'+qs[i].o.map((x,k)=>'<button class="opt" onclick="ans('+k+')">'+x+'</button>').join('')}
        function ans(k){if(k===qs[i].a)s++;i++;draw()}draw();
        </script></body></html>
    """.trimIndent()

    private fun birthdayTemplate(prompt: String) = """
        <!DOCTYPE html><html lang="bn"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Happy Birthday!</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;min-height:100vh;background:radial-gradient(circle at top,#241c17,#0c0e12);color:#f3f5f8;display:flex;align-items:center;justify-content:center;padding:24px;text-align:center}
        .card{max-width:380px;background:#14181f;border:1px solid #e99b58;border-radius:26px;padding:30px 22px}
        .big{font-size:46px}h1{color:#e99b58;margin:10px 0}p{color:#a0a9b8;line-height:1.6}
        button{margin-top:16px;padding:12px 24px;border:none;border-radius:99px;background:#e99b58;color:#0b0d10;font-weight:700;cursor:pointer}
        </style></head><body><div class="card">
        <div class="big">🎂🎉</div><h1>শুভ জন্মদিন!</h1>
        <p>${escapeHtml(prompt)}</p>
        <button onclick="alert('অনেক অনেক ভালোবাসা ও শুভকামনা! ✨')">Send Love</button>
        </div></body></html>
    """.trimIndent()

    private fun shopTemplate(prompt: String) = """
        <!DOCTYPE html><html lang="bn"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Online Shop</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;background:#0c0e12;color:#f3f5f8;padding:18px}
        .hero{background:#14181f;border:1px solid #28303d;border-radius:20px;padding:20px;margin-bottom:14px}
        .hero h1{margin:0;font-size:24px;color:#e99b58}.hero p{margin:6px 0 0;color:#a0a9b8;font-size:13px}
        .grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}
        .p{background:#14181f;border:1px solid #28303d;border-radius:16px;padding:14px}
        .price{color:#5dc2e3;font-weight:700;margin:6px 0}
        button{width:100%;padding:9px;border:none;border-radius:10px;background:#e99b58;color:#0b0d10;font-weight:600;cursor:pointer}
        </style></head><body>
        <div class="hero"><h1>My Smart Store</h1><p>${escapeHtml(prompt)}</p></div>
        <div class="grid">
          <div class="p"><div><b>Featured Item 1</b></div><div class="price">₹499</div><button onclick="alert('Added to cart!')">Order</button></div>
          <div class="p"><div><b>Featured Item 2</b></div><div class="price">₹799</div><button onclick="alert('Added to cart!')">Order</button></div>
          <div class="p"><div><b>Combo Pack</b></div><div class="price">₹1,199</div><button onclick="alert('Added to cart!')">Order</button></div>
          <div class="p"><div><b>Gift Special</b></div><div class="price">₹999</div><button onclick="alert('Added to cart!')">Order</button></div>
        </div></body></html>
    """.trimIndent()

    private fun portfolioWebsiteTemplate(prompt: String, type: GeneratedProjectType) = """
        <!DOCTYPE html><html lang="bn"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <title>Built by Lia &amp; Jarvis</title>
        <style>
        *{box-sizing:border-box;font-family:system-ui,sans-serif}
        body{margin:0;background:#0c0e12;color:#f3f5f8;padding:20px;line-height:1.55}
        .hero{background:#14181f;border:1px solid #28303d;border-radius:24px;padding:28px 20px;margin-bottom:14px}
        .tag{color:#5dc2e3;font-size:12px;font-weight:700;letter-spacing:0.6px;text-transform:uppercase}
        h1{margin:8px 0;font-size:28px}p{color:#a0a9b8;margin:6px 0}
        .cta{display:inline-block;margin-top:14px;padding:12px 20px;border-radius:99px;background:#e99b58;color:#0b0d10;font-weight:700;border:none;cursor:pointer}
        .grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}
        .card{background:#14181f;border:1px solid #28303d;border-radius:16px;padding:16px}
        .card b{color:#f3f5f8}
        </style></head><body>
        <div class="hero">
          <div class="tag">${if (type == GeneratedProjectType.MINI_APP) "Interactive Mini-App" else "Modern Website"} • Free Build</div>
          <h1>${escapeHtml(prompt.take(36))}</h1>
          <p>তৈরি করা হয়েছে Lia &amp; Jarvis AI দিয়ে — কোনো খরচ ছাড়াই! Online Gemini API Key চালু করলে আরও কাস্টম ডিজাইন ও ফিচার জেনারেট হবে।</p>
          <button class="cta" onclick="this.textContent='Activated! ✨'">Get Started</button>
        </div>
        <div class="grid">
          <div class="card"><b>Fast</b><p>লাইটওয়েট ও মোবাইলে ঝটপট চলে।</p></div>
          <div class="card"><b>Offline Ready</b><p>ইন্টারনেট ছাড়াও ফোনে ওপেন হয়।</p></div>
          <div class="card"><b>Installable</b><p>হোম স্ক্রিনে অ্যাপ আইকন হিসেবে পিন করো।</p></div>
          <div class="card"><b>Free Forever</b><p>শেয়ার ও এডিট করা একদম ফ্রি।</p></div>
        </div></body></html>
    """.trimIndent()
}
