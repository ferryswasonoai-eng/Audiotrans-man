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

/** Pengaturan fitur Talk with AI. API key hanya disimpan di HP ini. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("zia_settings", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(v) = prefs.edit().putString("api_key", v.trim()).apply()

    var model: String
        get() = prefs.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) = prefs.edit().putString("model", v.trim().ifEmpty { DEFAULT_MODEL }).apply()

    companion object {
        const val DEFAULT_MODEL = "claude-haiku-5-5"
    }
}
