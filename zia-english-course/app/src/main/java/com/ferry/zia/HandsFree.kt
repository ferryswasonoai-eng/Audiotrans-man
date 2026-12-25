package com.ferry.zia

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Mic siaga: SpeechRecognizer berhenti sendiri setelah hening, jadi dimulai ulang terus
 * selama [start] aktif. Semua fungsi dipanggil dari main thread.
 */
class HandsFree(private val ctx: Context, private val onSaid: (String) -> Unit) {
    val available: Boolean = SpeechRecognizer.isRecognitionAvailable(ctx)

    var partial by mutableStateOf("")
        private set
    var problem by mutableStateOf<String?>(null)
        private set

    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var active = false
    private val begin = Runnable { listenNow() }

    fun start() {
        if (active || !available) return
        active = true
        problem = null
        again(0)
    }

    fun stop() {
        active = false
        partial = ""
        main.removeCallbacks(begin)
        // destroy (bukan hanya cancel) supaya hasil yang terlambat tidak ikut terkirim dan mic benar-benar lepas
        rec?.destroy()
        rec = null
    }

    private fun again(ms: Long) {
        main.removeCallbacks(begin)
        if (active) main.postDelayed(begin, ms)
    }

    private fun listenNow() {
        if (!active) return
        val r = rec ?: SpeechRecognizer.createSpeechRecognizer(ctx).also {
            it.setRecognitionListener(listener)
            rec = it
        }
        r.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                // beri waktu berpikir untuk pemula sebelum ucapan dianggap selesai
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L),
        )
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { problem = null }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(b: Bundle?) {
            if (active) first(b)?.let { partial = it }
        }

        override fun onResults(b: Bundle?) {
            if (!active) return
            val said = first(b)
            partial = ""
            if (said != null) onSaid(said)
            again(300) // batal otomatis bila layar memanggil stop() karena AI mulai menjawab
        }

        override fun onError(error: Int) {
            if (!active) return
            partial = ""
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> again(300)
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    problem = "Izin mikrofon belum diberikan."
                    stop()
                }
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> {
                    problem = "Pengenal suara butuh internet. Mencoba lagi…"
                    again(3_000)
                }
                else -> { // sibuk / klien / bahasa belum siap: buat ulang pengenalnya
                    rec?.destroy()
                    rec = null
                    if (error != SpeechRecognizer.ERROR_RECOGNIZER_BUSY && error != SpeechRecognizer.ERROR_CLIENT) {
                        problem = "Pengenal suara bermasalah (kode $error). Mencoba lagi…"
                    }
                    again(1_500)
                }
            }
        }
    }

    private fun first(b: Bundle?): String? =
        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }
}
