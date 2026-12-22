package com.ferry.zia

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Warna suara tiap karakter: pitch tinggi = kucing, pitch rendah = anjing. */
data class Voice(val pitch: Float = 1.0f, val rate: Float = 0.9f)

/** Pembungkus TextToSpeech bawaan Android (aksen Inggris UK). */
class Speaker(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null
    private val main = Handler(Looper.getMainLooper())
    private var seqLine: ((Int) -> Unit)? = null
    private var seqEnd: (() -> Unit)? = null

    /** 1.0 = normal; dipakai mode "pelan" pada Radio. */
    var speedFactor = 1.0f

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale.UK)
                ready = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val i = parse(utteranceId)?.first ?: return
                        main.post { seqLine?.invoke(i) }
                    }

                    override fun onDone(utteranceId: String?) = finish(utteranceId)

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(utteranceId)
                })
            }
        }
    }

    /** id = "seq:index:total" */
    private fun parse(id: String?): Pair<Int, Int>? {
        val p = id?.split(":") ?: return null
        if (p.size != 3 || p[0] != "seq") return null
        return (p[1].toIntOrNull() ?: return null) to (p[2].toIntOrNull() ?: return null)
    }

    private fun finish(id: String?) {
        val (i, n) = parse(id) ?: return
        if (i == n - 1) main.post { seqEnd?.invoke() }
    }

    private fun apply(voice: Voice, slow: Boolean) {
        tts?.setPitch(voice.pitch)
        tts?.setSpeechRate(voice.rate * (if (slow) 0.65f else 1f) * speedFactor)
    }

    fun say(text: String, slow: Boolean = false, voice: Voice = Voice()) {
        if (!ready) return
        seqLine = null
        seqEnd = null
        apply(voice, slow)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "one")
    }

    /** Memutar beberapa baris berurutan (siaran radio). onLine dipanggil saat baris dimulai. */
    fun playSequence(items: List<Pair<String, Voice>>, onLine: (Int) -> Unit, onEnd: () -> Unit) {
        if (!ready || items.isEmpty()) {
            onEnd()
            return
        }
        tts?.stop()
        seqLine = onLine
        seqEnd = onEnd
        items.forEachIndexed { i, (text, voice) ->
            apply(voice, false)
            tts?.speak(
                text,
                if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "seq:$i:${items.size}",
            )
        }
    }

    fun stop() {
        seqLine = null
        seqEnd = null
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
    }
}
