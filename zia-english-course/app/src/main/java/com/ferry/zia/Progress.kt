package com.ferry.zia

import android.content.Context

/** Menyimpan skor kuis terbaik. -1 = belum dikerjakan. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("zia_progress", Context.MODE_PRIVATE)

    fun get(key: String): Int = prefs.getInt(key, -1)

    fun put(key: String, score: Int) {
        if (score > get(key)) prefs.edit().putInt(key, score).apply()
    }

    fun best(no: Int): Int = get("score_$no")

    fun save(no: Int, score: Int) = put("score_$no", score)

    fun passed(no: Int): Boolean = best(no) >= PASS_MARK

    /** Step 1 selalu terbuka; step berikutnya terbuka jika step sebelumnya lulus. */
    fun unlocked(no: Int): Boolean = no == 1 || passed(no - 1)
}

/** ID acak per instalasi, dikirim ke proxy AI hanya untuk pembatasan laju (bukan data pribadi). */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("zia_settings", Context.MODE_PRIVATE)

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: java.util.UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }

    /** Pakai suara Kokoro bila paketnya terpasang; false = TTS bawaan HP (lebih cepat). */
    var naturalVoice: Boolean
        get() = prefs.getBoolean("natural_voice", true)
        set(v) = prefs.edit().putBoolean("natural_voice", v).apply()
}
