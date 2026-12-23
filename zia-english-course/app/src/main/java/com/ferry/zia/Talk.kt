package com.ferry.zia

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

// ---------- Klien proxy AI (Cloudflare Worker -> Gemini; tidak ada API key di app) ----------

const val PROXY_URL = "https://zia-ai-proxy.ferry-swasono.workers.dev/chat"

object AiProxy {
    suspend fun chat(deviceId: String, system: String, turns: List<Pair<String, String>>): String =
        withContext(Dispatchers.IO) {
            val msgs = JSONArray()
            turns.forEach { (role, text) -> msgs.put(JSONObject().put("role", role).put("content", text)) }
            val body = JSONObject().put("system", system).put("messages", msgs)

            val conn = URL(PROXY_URL).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15_000
                conn.readTimeout = 60_000
                conn.doOutput = true
                conn.setRequestProperty("content-type", "application/json")
                conn.setRequestProperty("x-device-id", deviceId)
                conn.outputStream.use { it.write(body.toString().toByteArray()) }

                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val err = runCatching { JSONObject(text).getString("error") }.getOrDefault("")
                    throw IOException(
                        when {
                            err == "not_configured" -> "Server AI belum diaktifkan oleh pemilik app."
                            code == 429 -> "Terlalu banyak permintaan. Tunggu sebentar lalu coba lagi."
                            code == 502 -> "Layanan AI sedang bermasalah. Coba lagi nanti."
                            else -> "Gagal ($code). Coba lagi."
                        },
                    )
                }
                JSONObject(text).getString("reply").trim()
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
fun splitTip(rawReply: String): Pair<String, String?> {
    // Hapus markdown (*woof*, **bold**) agar tidak dibacakan "asterisk" oleh TTS.
    val raw = rawReply.replace("*", "").replace("_", " ")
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
    val listState = rememberLazyListState()

    DisposableEffect(Unit) { onDispose { speaker.stop() } }
    LaunchedEffect(persona) { speaker.say(persona.greeting, voice = charOf(persona.name).voice) }
    // Transkrip bergulir otomatis ke pesan terbaru (dan indikator mengetik).
    LaunchedEffect(msgs.size, busy) {
        val last = msgs.size - 1 + (if (busy) 1 else 0)
        if (last >= 0) listState.animateScrollToItem(last)
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || busy) return
        val p = persona
        val list = msgs
        list.add(Msg("user", t))
        input = ""
        busy = true
        error = null
        val turns = list.drop(1).map { it.role to it.text }
        scope.launch {
            runCatching { AiProxy.chat(settings.deviceId, systemPrompt(p), turns) }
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

    Column(Modifier.fillMaxSize()) {
        TopBar("💬 Talk with AI", onBack) {
            TextButton(onClick = { muted = !muted; if (muted) speaker.stop() }) {
                Text(if (muted) "🔇" else "🔊", fontSize = 20.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            personas.forEach { p ->
                val sel = p == persona
                DuoButton(
                    onClick = { if (!busy) persona = p },
                    modifier = Modifier.weight(1f),
                    kind = if (sel) DuoKind.Blue else DuoKind.Outline,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                ) { Text("${p.emoji} ${p.name}") }
            }
        }
        Text(persona.blurb, fontSize = 13.sp, color = DuoSub, modifier = Modifier.padding(horizontal = 16.dp))
        Text(
            "Percakapan diproses AI (Google Gemini) lewat server Zia. Jangan kirim data pribadi.",
            fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp),
        )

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
                            .background(if (mine) DuoBlue else Color.White, RoundedCornerShape(16.dp))
                            .border(2.dp, if (mine) DuoBlueDark else DuoGray, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                    ) {
                        if (!mine) Text("${persona.emoji} ${persona.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DuoBlue)
                        Text(m.text, fontSize = 16.sp, color = if (mine) Color.White else DuoText)
                    }
                    if (m.tip != null) {
                        Text(
                            "💡 ${m.tip}", fontSize = 13.sp,
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .padding(top = 4.dp)
                                .background(DuoYellowTint, RoundedCornerShape(12.dp))
                                .border(2.dp, DuoYellow, RoundedCornerShape(12.dp))
                                .padding(8.dp),
                        )
                    }
                }
            }
            if (busy) item { Text("${persona.name} sedang mengetik…", fontSize = 12.sp, color = Color.Gray) }
        }

        error?.let { Text(it, color = Bad, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DuoButton(onClick = { listen() }, enabled = !busy, kind = DuoKind.Blue, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Text("🎤", fontSize = 20.sp)
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                placeholder = { Text("Type or tap 🎤 to speak") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
            )
            DuoButton(onClick = { send(input) }, enabled = !busy && input.isNotBlank(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Text("SEND")
            }
        }
    }
}
