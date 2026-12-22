package com.ferry.zia

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

// ---------- Klien API (Claude Messages API, memakai API key milik user) ----------

object Claude {
    suspend fun chat(apiKey: String, model: String, system: String, turns: List<Pair<String, String>>): String =
        withContext(Dispatchers.IO) {
            val msgs = JSONArray()
            turns.forEach { (role, text) -> msgs.put(JSONObject().put("role", role).put("content", text)) }
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 300)
                .put("system", system)
                .put("messages", msgs)

            val conn = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15_000
                conn.readTimeout = 60_000
                conn.doOutput = true
                conn.setRequestProperty("content-type", "application/json")
                conn.setRequestProperty("x-api-key", apiKey)
                conn.setRequestProperty("anthropic-version", "2023-06-01")
                conn.outputStream.use { it.write(body.toString().toByteArray()) }

                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching { JSONObject(text).getJSONObject("error").getString("message") }
                        .getOrDefault(text.take(200))
                    throw IOException(
                        when (code) {
                            401 -> "API key tidak valid (401). Periksa kembali key Anda."
                            404 -> "Model tidak ditemukan (404). Cek nama model di pengaturan."
                            429 -> "Terlalu banyak permintaan atau kuota habis (429)."
                            else -> "Error $code: $detail"
                        },
                    )
                }
                val content = JSONObject(text).getJSONArray("content")
                buildString {
                    for (i in 0 until content.length()) {
                        val b = content.getJSONObject(i)
                        if (b.optString("type") == "text") append(b.getString("text"))
                    }
                }.trim()
            } finally {
                conn.disconnect()
            }
        }
}

// ---------- Persona ----------

data class Persona(
    val name: String,
    val emoji: String,
    val blurb: String,
    val role: String,
    val greeting: String,
)

val personas = listOf(
    Persona(
        "Mimi", "🐱", "Guru sabar · obrolan sehari-hari",
        "a patient, cheerful teacher who chats about daily life",
        "Hello! I am Mimi. How are you today?",
    ),
    Persona(
        "Bruno", "🐶", "Teman santai · hobi, makanan, liburan",
        "a relaxed, energetic friend who loves talking about hobbies, food and travel",
        "Hey! I am Bruno. What do you like to do in your free time?",
    ),
    Persona(
        "Max", "🐕", "Role-play · pelayan kafe",
        "a friendly waiter at Paws Cafe; role-play taking the learner's order and help them order politely",
        "Welcome to Paws Cafe! My name is Max. What would you like to order?",
    ),
)

fun systemPrompt(p: Persona): String = """
You are ${p.name}, ${p.role}. You are a talking ${if (p.emoji == "🐱") "cat" else "dog"} helping an Indonesian adult beginner (CEFR A1-A2) practise spoken English.
Your first message to the learner was: "${p.greeting}"
Rules:
- Reply in simple English only, maximum 2-3 short sentences.
- Always end with one easy follow-up question.
- If the learner made a grammar or vocabulary mistake, add a NEW line after your reply that starts with "Tip:" and gives the corrected sentence in one short line.
- No emojis, no markdown, no lists: your text is read aloud.
- Stay in character. If the learner writes in Indonesian, answer in simple English and gently encourage them to try English.
""".trimIndent()

/** Pisahkan balasan dan baris "Tip:" (koreksi). Hanya balasan yang dibacakan. */
fun splitTip(raw: String): Pair<String, String?> {
    val i = raw.indexOf("Tip:", ignoreCase = true)
    if (i < 0) return raw.trim() to null
    val main = raw.substring(0, i).trim()
    val tip = raw.substring(i + 4).trim()
    return if (main.isEmpty()) tip to null else main to tip
}

data class Msg(val role: String, val text: String, val tip: String? = null)

// ---------- Layar ----------

@Composable
fun TalkScreen(speaker: Speaker, settings: AppSettings, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var persona by remember { mutableStateOf(personas[0]) }
    val msgs = remember(persona) { mutableStateListOf(Msg("assistant", persona.greeting)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var muted by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var hasKey by remember { mutableStateOf(settings.apiKey.isNotBlank()) }
    val listState = rememberLazyListState()

    DisposableEffect(Unit) { onDispose { speaker.stop() } }
    LaunchedEffect(persona) { speaker.say(persona.greeting, voice = charOf(persona.name).voice) }
    LaunchedEffect(msgs.size, busy) {
        val n = listState.layoutInfo.totalItemsCount
        if (n > 0) listState.animateScrollToItem(n - 1)
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || busy) return
        if (settings.apiKey.isBlank()) { showKey = true; return }
        val p = persona
        val list = msgs
        list.add(Msg("user", t))
        input = ""
        busy = true
        error = null
        val turns = list.drop(1).map { it.role to it.text }
        scope.launch {
            runCatching { Claude.chat(settings.apiKey, settings.model, systemPrompt(p), turns) }
                .onSuccess { raw ->
                    val (main, tip) = splitTip(raw)
                    list.add(Msg("assistant", main, tip))
                    if (!muted) speaker.say(main, voice = charOf(p.name).voice)
                }
                .onFailure {
                    list.removeAt(list.lastIndex)
                    input = t
                    error = it.message ?: "Gagal terhubung ke AI."
                }
            busy = false
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (r.resultCode == Activity.RESULT_OK && !said.isNullOrBlank()) send(said)
    }

    fun listen() {
        speaker.stop()
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-GB")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak English…")
        try {
            micLauncher.launch(i)
        } catch (e: ActivityNotFoundException) {
            error = "Pengenal suara (Google) tidak ditemukan di HP ini. Ketik pesan saja."
        }
    }

    if (showKey) {
        var key by remember { mutableStateOf(settings.apiKey) }
        var model by remember { mutableStateOf(settings.model) }
        AlertDialog(
            onDismissRequest = { showKey = false },
            title = { Text("Pengaturan AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Fitur ini memakai API key Anthropic milik Anda sendiri. Key hanya disimpan di HP ini; " +
                            "percakapan dikirim ke Anthropic dan biaya masuk ke akun Anda.",
                        fontSize = 12.sp,
                    )
                    OutlinedTextField(
                        value = key, onValueChange = { key = it }, singleLine = true,
                        label = { Text("API key (sk-ant-…)") },
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        value = model, onValueChange = { model = it }, singleLine = true,
                        label = { Text("Model") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.apiKey = key
                    settings.model = model
                    hasKey = settings.apiKey.isNotBlank()
                    showKey = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showKey = false }) { Text("Batal") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("💬 Talk with AI", onBack) {
            TextButton(onClick = { muted = !muted; if (muted) speaker.stop() }) {
                Text(if (muted) "🔇" else "🔊", fontSize = 20.sp)
            }
            TextButton(onClick = { showKey = true }) { Text("⚙", color = Color.White, fontSize = 20.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            personas.forEach { p ->
                val sel = p == persona
                Button(
                    onClick = { if (!busy) persona = p },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = if (sel) ButtonDefaults.buttonColors()
                    else ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Teal),
                ) { Text("${p.emoji} ${p.name}") }
            }
        }
        Text(persona.blurb, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp))

        if (!hasKey) {
            Card(
                Modifier.padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = Sun),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Masukkan API key Anthropic untuk mulai ngobrol.", fontWeight = FontWeight.Bold)
                    Button(onClick = { showKey = true }, modifier = Modifier.padding(top = 6.dp)) { Text("Atur API key") }
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(msgs.toList()) { m ->
                val mine = m.role == "user"
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    Column(
                        Modifier
                            .widthIn(max = 300.dp)
                            .background(if (mine) Teal else Mint, RoundedCornerShape(14.dp))
                            .padding(10.dp),
                    ) {
                        if (!mine) Text("${persona.emoji} ${persona.name}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Teal)
                        Text(m.text, fontSize = 16.sp, color = if (mine) Color.White else Color.Black)
                    }
                    if (m.tip != null) {
                        Text(
                            "💡 ${m.tip}", fontSize = 13.sp,
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .padding(top = 4.dp)
                                .background(Sun, RoundedCornerShape(10.dp))
                                .padding(8.dp),
                        )
                    }
                }
            }
            if (busy) item { Text("${persona.name} sedang mengetik…", fontSize = 12.sp, color = Color.Gray) }
        }

        error?.let { Text(it, color = Bad, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { listen() }, enabled = !busy, contentPadding = PaddingValues(horizontal = 14.dp)) {
                Text("🎤", fontSize = 20.sp)
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                placeholder = { Text("Type or tap 🎤 to speak") },
                maxLines = 3,
            )
            Button(onClick = { send(input) }, enabled = !busy && input.isNotBlank(), contentPadding = PaddingValues(horizontal = 14.dp)) {
                Text("Send")
            }
        }
    }
}
