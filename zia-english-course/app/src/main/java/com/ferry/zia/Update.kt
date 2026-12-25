package com.ferry.zia

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val code: Long, val name: String, val apkUrl: String)

sealed interface UpdState {
    data object Idle : UpdState
    data object Checking : UpdState
    data object UpToDate : UpdState
    data class Available(val info: UpdateInfo) : UpdState
    data class Downloading(val pct: Int) : UpdState
    data object NeedPermission : UpdState
    data class Error(val msg: String) : UpdState
}

/**
 * Update dari dalam app: membaca version.json di GitHub Release "zia-latest",
 * mengunduh APK, lalu membuka installer Android. Data aplikasi tetap (tidak perlu uninstall)
 * karena APK selalu ditandatangani dengan keystore yang sama.
 */
class UpdateController(private val ctx: Context, private val scope: CoroutineScope) {
    var state: UpdState by mutableStateOf<UpdState>(UpdState.Idle)
        private set

    val versionName: String = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    private val versionCode: Long =
        PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))

    fun check() {
        if (state is UpdState.Checking || state is UpdState.Downloading) return
        state = UpdState.Checking
        scope.launch {
            state = try {
                val info = withContext(Dispatchers.IO) { fetchInfo() }
                if (info.code > versionCode) UpdState.Available(info) else UpdState.UpToDate
            } catch (e: Exception) {
                UpdState.Error("Gagal memeriksa pembaruan: ${e.message ?: "tidak ada koneksi"}")
            }
        }
    }

    private var pendingInfo: UpdateInfo? = null

    fun update() {
        val info = (state as? UpdState.Available)?.info ?: return
        pendingInfo = info
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            state = UpdState.NeedPermission
            return
        }
        state = UpdState.Downloading(0)
        scope.launch {
            try {
                val file = File(ctx.cacheDir, "updates/zia.apk")
                withContext(Dispatchers.IO) {
                    file.parentFile?.mkdirs()
                    download(info.apkUrl, file) { pct -> if ((state as? UpdState.Downloading)?.pct != pct) state = UpdState.Downloading(pct) }
                }
                install(file)
                state = UpdState.Available(info)
            } catch (e: Exception) {
                state = UpdState.Error("Gagal mengunduh: ${e.message ?: "koneksi terputus"}")
            }
        }
    }

    /** Dipanggil saat user kembali dari layar izin "pasang aplikasi tidak dikenal". */
    fun afterPermission() {
        val info = pendingInfo ?: return
        if (state is UpdState.NeedPermission && ctx.packageManager.canRequestPackageInstalls()) {
            state = UpdState.Available(info)
            update()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            setRequestProperty("User-Agent", "ZiaEnglishCourse")
        }

    private fun fetchInfo(): UpdateInfo {
        val conn = open(VERSION_URL)
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return UpdateInfo(j.getLong("versionCode"), j.getString("versionName"), j.getString("apk"))
        } finally {
            conn.disconnect()
        }
    }

    private fun download(url: String, out: File, onPct: (Int) -> Unit) {
        val conn = open(url)
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                out.outputStream().use { o ->
                    val buf = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        read += n
                        if (total > 0) onPct((read * 100 / total).toInt())
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun install(file: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    companion object {
        const val VERSION_URL =
            "https://github.com/ferryswasonoai-eng/Audiotrans-man/releases/download/zia-latest/version.json"
    }
}
