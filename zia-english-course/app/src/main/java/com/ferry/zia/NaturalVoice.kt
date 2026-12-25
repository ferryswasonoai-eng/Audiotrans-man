package com.ferry.zia

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.zip.ZipInputStream

const val VOICE_URL =
    "https://github.com/ferryswasonoai-eng/Audiotrans-man/releases/download/zia-voice/kokoro-v1_0-int8-en.zip"

/** Isi yang harus utuh; cocok dengan rilis kokoro-int8-multi-lang-v1_0 dari sherpa-onnx. */
private val VOICE_SHA = mapOf(
    "model.int8.onnx" to "75635ea3b85a32d00094dcdd61a258aba87c160f7c264c304a7b3ae9d734195e",
    "voices.bin" to "1c5a5b983d3d50d8586d437a51f3faa2da7919ce76a013c081e65671a3447c29",
)

/** Suara Kokoro v1.0 yang sama dengan pemeran Audiotransman. */
enum class Cast(val sid: Int, val lexicon: String) {
    Sarah(3, "us"), // af_heart
    Mike(16, "us"), // am_michael
    Emma(21, "gb"), // bf_emma
    George(26, "gb"), // bm_george
}

sealed interface VoiceState {
    data object Missing : VoiceState
    data class Downloading(val pct: Int) : VoiceState
    data object Installing : VoiceState
    data object Ready : VoiceState
    data class Error(val msg: String) : VoiceState
}

/** Potong teks per kalimat supaya kalimat pertama bisa diputar selagi sisanya diproses. */
fun splitSentences(text: String): List<String> =
    text.replace(Regex("\\s+"), " ").trim()
        .split(Regex("(?<=[.!?])\\s+"))
        .filter { s -> s.any { it.isLetterOrDigit() } }

/** TTS neural Kokoro yang berjalan di HP (sherpa-onnx). Tidak ada teks yang dikirim ke server suara. */
class NaturalVoice(ctx: Context, private val scope: CoroutineScope) {
    private val root = File(ctx.filesDir, "voice")
    private val dir = File(root, "kokoro-v1_0")
    private val part = File(root, "pack.zip.part")

    var state: VoiceState by mutableStateOf(if (dir.isDirectory) VoiceState.Ready else VoiceState.Missing)
        private set

    // Model native tidak aman dipakai paralel: muat, hasilkan, dan lepaskan selalu di satu thread ini.
    private val engineThread = Executors.newSingleThreadExecutor { Thread(it, "kokoro") }.asCoroutineDispatcher()
    private var tts: OfflineTts? = null
    private var ttsLexicon = ""

    fun download() {
        if (state is VoiceState.Downloading || state is VoiceState.Installing || state is VoiceState.Ready) return
        state = VoiceState.Downloading(0)
        scope.launch {
            state = try {
                withContext(Dispatchers.IO) {
                    root.mkdirs()
                    fetch { pct -> scope.launch { if (state is VoiceState.Downloading) state = VoiceState.Downloading(pct) } }
                }
                state = VoiceState.Installing
                withContext(Dispatchers.IO) { install() }
                VoiceState.Ready
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                VoiceState.Error("Gagal mengunduh suara: ${e.message ?: "koneksi terputus"}")
            }
        }
    }

    /** Unduhan yang terputus dilanjutkan dari bagian yang sudah ada. */
    private fun fetch(onPct: (Int) -> Unit) {
        val have = part.length()
        val conn = URL(VOICE_URL).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.setRequestProperty("User-Agent", "ZiaEnglishCourse")
            if (have > 0) conn.setRequestProperty("Range", "bytes=$have-")
            val code = conn.responseCode
            if (code == 416) { // potongan lama tidak cocok lagi dengan berkas di server
                part.delete()
                throw IOException("unduhan lama rusak, coba lagi")
            }
            if (code !in 200..299) throw IOException("HTTP $code")
            val resume = code == 206
            var read = if (resume) have else 0L
            val length = conn.contentLengthLong
            val total = if (length > 0) read + length else -1L
            var last = -1
            conn.inputStream.use { input ->
                FileOutputStream(part, resume).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        read += n
                        val pct = if (total > 0) (read * 100 / total).toInt() else 0
                        if (pct != last) { last = pct; onPct(pct) }
                    }
                }
            }
            if (total > 0 && read != total) throw IOException("unduhan belum lengkap")
        } finally {
            conn.disconnect()
        }
    }

    private fun install() {
        val tmp = File(root, "tmp").apply { deleteRecursively(); mkdirs() }
        try {
            val base = tmp.canonicalPath + File.separator
            ZipInputStream(part.inputStream().buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val f = File(tmp, e.name)
                    if (!f.canonicalPath.startsWith(base)) throw IOException("isi paket tidak valid")
                    if (e.isDirectory) { f.mkdirs(); continue }
                    f.parentFile?.mkdirs()
                    val want = VOICE_SHA[e.name]
                    val md = MessageDigest.getInstance("SHA-256")
                    f.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = zip.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            if (want != null) md.update(buf, 0, n)
                        }
                    }
                    if (want != null && md.digest().joinToString("") { "%02x".format(it) } != want) {
                        throw IOException("paket suara rusak")
                    }
                }
            }
            if (VOICE_SHA.keys.any { !File(tmp, it).exists() }) throw IOException("paket suara tidak lengkap")
            dir.deleteRecursively()
            if (!tmp.renameTo(dir)) throw IOException("gagal menyimpan suara")
        } finally {
            tmp.deleteRecursively()
            part.delete()
        }
    }

    private fun engine(lexicon: String): OfflineTts {
        tts?.let { if (ttsLexicon == lexicon) return it }
        tts?.free()
        tts = null
        fun p(n: String) = File(dir, n).path
        return OfflineTts(
            config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    kokoro = OfflineTtsKokoroModelConfig(
                        model = p("model.int8.onnx"),
                        voices = p("voices.bin"),
                        tokens = p("tokens.txt"),
                        dataDir = p("espeak-ng-data"),
                        lexicon = p("lexicon-$lexicon-en.txt"),
                    ),
                    numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4),
                ),
            ),
        ).also { tts = it; ttsLexicon = lexicon }
    }

    /** Selesai saat audio habis diputar. Batalkan coroutine untuk memotong. */
    suspend fun speak(text: String, cast: Cast) = coroutineScope {
        val audio = Channel<FloatArray>(Channel.UNLIMITED)
        launch(engineThread) {
            val e = engine(cast.lexicon)
            for (s in splitSentences(text)) {
                ensureActive()
                audio.send(e.generate(s, cast.sid, 1.0f).samples)
            }
            audio.close()
        }
        withContext(Dispatchers.IO) {
            val track = newTrack()
            try {
                var written = 0
                suspend fun put(x: FloatArray) {
                    val pcm = ShortArray(x.size) { (x[it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }
                    var i = 0
                    while (i < pcm.size) {
                        ensureActive()
                        val n = track.write(pcm, i, minOf(2400, pcm.size - i))
                        if (n <= 0) throw IOException("AudioTrack $n")
                        i += n
                    }
                    written += pcm.size
                }
                track.play()
                for (x in audio) put(x)
                put(FloatArray(RATE / 4)) // ekor hening agar kata terakhir tidak terpotong
                // Tunggu sampai audio benar-benar terdengar habis; berhenti bila posisi macet.
                var pos = -1
                var stuck = 0
                while (stuck < 30) {
                    val now = track.playbackHeadPosition
                    if (now >= written - RATE / 5) break
                    if (now == pos) stuck++ else stuck = 0
                    pos = now
                    delay(50)
                }
            } finally {
                runCatching { track.pause(); track.flush() }
                track.release()
            }
        }
    }

    private fun newTrack(): AudioTrack {
        val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        return AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
            AudioFormat.Builder()
                .setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build(),
            maxOf(min, 4800),
            AudioTrack.MODE_STREAM,
            android.media.AudioManager.AUDIO_SESSION_ID_GENERATE,
        )
    }

    /** Lepaskan model dari RAM (dimuat ulang saat dipakai lagi). */
    fun unload() {
        engineThread.executor.execute {
            tts?.free()
            tts = null
        }
    }

    private companion object {
        const val RATE = 24_000 // laju sampel Kokoro
    }
}
