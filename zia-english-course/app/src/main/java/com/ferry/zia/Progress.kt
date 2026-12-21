package com.ferry.zia

import android.content.Context

/** Menyimpan skor kuis terbaik per step. -1 = belum dikerjakan. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("zia_progress", Context.MODE_PRIVATE)

    fun best(no: Int): Int = prefs.getInt("score_$no", -1)

    fun save(no: Int, score: Int) {
        if (score > best(no)) prefs.edit().putInt("score_$no", score).apply()
    }

    fun passed(no: Int): Boolean = best(no) >= PASS_MARK

    /** Step 1 selalu terbuka; step berikutnya terbuka jika step sebelumnya lulus. */
    fun unlocked(no: Int): Boolean = no == 1 || passed(no - 1)
}
