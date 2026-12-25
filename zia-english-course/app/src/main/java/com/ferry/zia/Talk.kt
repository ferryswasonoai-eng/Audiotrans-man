package com.ferry.zia

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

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
    val cast: Cast,
)

val personas = listOf(
    Persona(
        "Mimi", "🐱", "Guru sabar · obrolan sehari-hari",
        "a patient, cheerful teacher who chats about daily life",
        "Hello! I am Mimi. How are you today?",
        Cast.Sarah,
    ),
    Persona(
        "Bruno", "🐶", "Teman santai · hobi, makanan, liburan",
        "a relaxed, energetic friend who loves talking about hobbies, food and travel",
        "Hey! I am Bruno. What do you like to do in your free time?",
        Cast.Mike,
    ),
    Persona(
        "Max", "🐕", "Role-play · pelayan kafe",
        "a friendly waiter at Paws Cafe; role-play taking the learner's order and help them order politely",
        "Welcome to Paws Cafe! My name is Max. What would you like to order?",
        Cast.George,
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
fun TalkScreen(speaker: Speaker, voice: NaturalVoice, settings: AppSettings, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var persona by remember { mutableStateOf(personas[0]) }
    val msgs = remember(persona) { mutableStateListOf(Msg("assistant", persona.greeting)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var muted by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // ---- Suara: Kokoro di HP bila paketnya ada, selain itu TTS bawaan Android ----
    var natural by remember { mutableStateOf(settings.naturalVoice) }
    var speaking by remember { mutableStateOf(false) }
    val speakJob = remember { mutableStateOf<Job?>(null) }

    fun hush() {
        speakJob.value?.cancel()
        speakJob.value = null
        speaker.stop()
        speaking = false
    }

    fun speak(text: String, p: Persona) {
        hush()
        if (muted) return
        speaking = true
        speakJob.value = scope.launch {
            var done = false
            if (natural && voice.state is VoiceState.Ready) {
                done = try {
                    voice.speak(text, p.cast)
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) { // termasuk UnsatisfiedLinkError / kehabisan memori saat memuat model
                    error = "Suara natural gagal diputar, memakai suara HP."
                    false
                }
            }
            if (!done) speaker.sayAndWait(text, charOf(p.name).voice)
            speaking = false // tidak tercapai bila dibatalkan; hush() yang mengurusnya
        }
    }

    LaunchedEffect(persona) { speak(persona.greeting, persona) }
    DisposableEffect(Unit) { onDispose { hush(); voice.unload() } }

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
        hush()
        busy = true
        error = null
        val turns = list.drop(1).map { it.role to it.text }
        scope.launch {
            runCatching { AiProxy.chat(settings.deviceId, systemPrompt(p), turns) }
                .onSuccess { raw ->
                    val (main, tip) = splitTip(raw)
                    list.add(Msg("assistant", main, tip))
                    speak(main, p)
                }
                .onFailure {
                    list.removeAt(list.lastIndex)
                    input = t
                    error = it.message ?: "Gagal terhubung ke AI."
                }
            busy = false
        }
    }

    // ---- Mic siaga: mendengarkan otomatis setiap kali giliran pengguna ----
    val ctx = LocalContext.current
    val view = LocalView.current
    val owner = LocalLifecycleOwner.current
    val currentSend by rememberUpdatedState(::send)
    val ears = remember { HandsFree(ctx.applicationContext) { currentSend(it) } }
    var micOn by remember { mutableStateOf(true) }
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var typing by remember { mutableStateOf(false) }

    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        micOn = ok
    }
    LaunchedEffect(Unit) { if (!granted && ears.available) askMic.launch(Manifest.permission.RECORD_AUDIO) }

    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_PAUSE -> { resumed = false; ears.stop() }
                Lifecycle.Event.ON_STOP -> hush()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(o)
        view.keepScreenOn = true
        onDispose {
            owner.lifecycle.removeObserver(o)
            view.keepScreenOn = false
            ears.stop()
        }
    }

    // Tidak mendengarkan saat AI berpikir/bicara (agar suaranya sendiri tidak terekam) atau saat mengetik.
    val listening = micOn && granted && resumed && ears.available && !busy && !speaking && !(typing && input.isNotBlank())
    LaunchedEffect(listening) {
        if (listening) {
            delay(250)
            ears.start()
        } else {
            ears.stop()
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("💬 Talk with AI", onBack) {
            TextButton(onClick = { muted = !muted; if (muted) hush() }) {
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
            "Percakapan diproses AI (Google Gemini) lewat server Zia. Mic aktif selama layar ini terbuka; ucapan dikenali layanan suara HP. Jangan sebut data pribadi.",
            fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp),
        )

        VoiceCard(voice, natural) { natural = it; settings.naturalVoice = it }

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
        Text(
            when {
                !ears.available -> "Pengenal suara tidak ada di HP ini. Ketik pesan saja."
                speaking -> "🔊 ${persona.name} sedang bicara. Ketuk ✋ untuk memotong."
                busy -> "⏳ ${persona.name} sedang berpikir…"
                !granted -> "Ketuk 🎤 untuk mengizinkan mikrofon."
                !micOn -> "Mic mati. Ketuk 🎤 untuk menyalakan."
                ears.partial.isNotBlank() -> "🎙️ ${ears.partial}"
                ears.problem != null -> ears.problem.orEmpty()
                listening -> "🎙️ Mendengarkan… langsung bicara saja."
                else -> "Mic dijeda."
            },
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
            color = if (listening) DuoGreenDark else DuoSub,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DuoButton(
                onClick = {
                    when {
                        speaking -> hush() // potong AI, langsung giliran pengguna
                        !granted -> askMic.launch(Manifest.permission.RECORD_AUDIO)
                        else -> micOn = !micOn
                    }
                },
                enabled = ears.available,
                kind = if (micOn && granted) DuoKind.Green else DuoKind.Outline,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) { Text(if (speaking) "✋" else "🎤", fontSize = 20.sp) }
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp).onFocusChanged { typing = it.isFocused },
                placeholder = { Text("Speak, or type here") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
            )
            DuoButton(onClick = { send(input) }, enabled = !busy && input.isNotBlank(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Text("SEND")
            }
        }
    }
}

/** TTS Android sebagai fungsi suspend: selesai saat ucapan habis. */
private suspend fun Speaker.sayAndWait(text: String, v: Voice) = suspendCancellableCoroutine { c ->
    playSequence(listOf(text to v), onLine = {}, onEnd = { if (c.isActive) c.resume(Unit) })
}

/** Unduh paket suara natural (sekali), atau pilih suara bila sudah terpasang. */
@Composable
private fun VoiceCard(voice: NaturalVoice, natural: Boolean, onNatural: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val st = voice.state
        Text(
            when (st) {
                VoiceState.Missing -> "Suara natural (seperti Audiotransman). Unduh sekali, ±113 MB."
                is VoiceState.Downloading -> "Mengunduh suara natural… ${st.pct}%"
                VoiceState.Installing -> "Memasang suara natural…"
                VoiceState.Ready -> if (natural) "Suara natural aktif" else "Suara HP aktif (lebih cepat)"
                is VoiceState.Error -> st.msg
            },
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            color = if (st is VoiceState.Error) Bad else DuoText,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        when (st) {
            VoiceState.Missing, is VoiceState.Error -> DuoButton(
                onClick = { voice.download() }, kind = DuoKind.Green,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) { Text(if (st is VoiceState.Error) "COBA LAGI" else "UNDUH") }
            VoiceState.Ready -> Switch(checked = natural, onCheckedChange = onNatural)
            else -> CircularProgressIndicator(Modifier.size(24.dp), color = DuoGreen)
        }
    }
}
