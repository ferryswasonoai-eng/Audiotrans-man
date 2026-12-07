package com.ferry.audiotransman

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class EpisodeInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationSec: Int,
    val audioUrl: String,
    val transcriptUrl: String,
    val sizeMb: Double,
)

/** kind: "l" line, "sh" shadowing line, "sec" section, "role" note, "p" pause */
data class Item(
    val kind: String,
    val t: Double,
    val speaker: String,
    val text: String,
    val sec: Double,
) {
    val isLine: Boolean get() = kind == "l" || kind == "sh"
}

fun parseCatalog(text: String, baseUrl: String): List<EpisodeInfo> {
    val arr = JSONObject(text).getJSONArray("episodes")
    val base = URL(baseUrl)
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        EpisodeInfo(
            id = o.getString("id"),
            title = o.getString("title"),
            subtitle = o.optString("subtitle", ""),
            durationSec = o.optInt("duration", 0),
            audioUrl = URL(base, o.getString("audio")).toString(),
            transcriptUrl = URL(base, o.getString("transcript")).toString(),
            sizeMb = o.optDouble("sizeMb", 0.0),
        )
    }
}

fun parseTranscript(text: String): List<Item> {
    val arr = JSONObject(text).getJSONArray("items")
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        Item(
            kind = o.getString("k"),
            t = o.optDouble("t", -1.0),
            speaker = o.optString("s", ""),
            text = o.optString("x", ""),
            sec = o.optDouble("sec", 0.0),
        )
    }
}

class Store(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("audiotransman", Context.MODE_PRIVATE)
    private val dir: File get() = File(ctx.filesDir, "episodes").apply { mkdirs() }

    var catalogUrl: String
        get() = prefs.getString("catalogUrl", DEFAULT_CATALOG_URL) ?: DEFAULT_CATALOG_URL
        set(v) {
            prefs.edit().putString("catalogUrl", v).apply()
        }

    fun audioFile(id: String) = File(dir, "$id.mp3")
    fun transcriptFile(id: String) = File(dir, "$id.json")
    fun isDownloaded(id: String) = audioFile(id).exists() && transcriptFile(id).exists()

    fun savePos(id: String, ms: Long) = prefs.edit().putLong("pos_$id", ms).apply()
    fun getPos(id: String): Long = prefs.getLong("pos_$id", 0L)

    fun saveCatalog(text: String) = prefs.edit().putString("catalogJson", text).apply()
    fun loadCatalog(): List<EpisodeInfo> {
        val text = prefs.getString("catalogJson", null) ?: return emptyList()
        return try {
            parseCatalog(text, catalogUrl)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun delete(id: String) {
        audioFile(id).delete()
        transcriptFile(id).delete()
    }

    companion object {
        const val DEFAULT_CATALOG_URL =
            "https://raw.githubusercontent.com/ferryswasonoai-eng/Audiotrans-man/main/catalog/catalog.json"
    }
}

object Net {
    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.instanceFollowRedirects = true
        return c
    }

    fun fetchText(url: String): String {
        val c = open(url)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun download(url: String, dest: File, onProgress: (Float) -> Unit) {
        val part = File(dest.path + ".part")
        val c = open(url)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            val total = c.contentLengthLong
            c.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var lastReport = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0 && done - lastReport > 200_000) {
                            lastReport = done
                            onProgress(done.toFloat() / total)
                        }
                    }
                }
            }
            if (dest.exists()) dest.delete()
            if (!part.renameTo(dest)) throw IOException("Gagal menyimpan file")
            onProgress(1f)
        } catch (e: Exception) {
            part.delete()
            throw e
        } finally {
            c.disconnect()
        }
    }
}
