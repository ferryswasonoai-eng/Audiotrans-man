package com.ferry.audiotransman

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var episodes by mutableStateOf<List<EpisodeInfo>>(emptyList())
        private set
    var downloaded by mutableStateOf<Set<String>>(emptySet())
        private set
    var progress by mutableStateOf<Map<String, Float>>(emptyMap())
        private set
    var status by mutableStateOf("")
        private set
    var catalogUrl by mutableStateOf(store.catalogUrl)
        private set

    var currentId by mutableStateOf<String?>(null)
        private set
    var title by mutableStateOf("")
        private set
    var items by mutableStateOf<List<Item>>(emptyList())
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableStateOf(0L)
        private set
    var durationMs by mutableStateOf(0L)
        private set
    var speed by mutableStateOf(1f)
        private set
    var hideText by mutableStateOf(false)
    var autoScroll by mutableStateOf(true)
    var loopLine by mutableStateOf(false)
        private set

    private var controller: MediaController? = null
    private var pendingOpen: Pair<EpisodeInfo, Boolean>? = null
    private var loopStart = 0L
    private var loopEnd = 0L
    private var busy = false
    private val speeds = listOf(1f, 0.85f, 0.75f, 1.15f, 1.3f)

    init {
        episodes = store.loadCatalog()
        syncDownloaded()
        connect()
        refreshCatalog()
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(200)
                val c = controller ?: continue
                isPlaying = c.isPlaying
                positionMs = c.currentPosition
                if (c.duration > 0) durationMs = c.duration
                speed = c.playbackParameters.speed
                if (loopLine && loopEnd > loopStart && positionMs >= loopEnd) c.seekTo(loopStart)
                tick++
                if (isPlaying && tick % 10 == 0) currentId?.let { store.savePos(it, positionMs) }
            }
        }
    }

    private fun syncDownloaded() {
        downloaded = episodes.filter { store.isDownloaded(it.id) }.map { it.id }.toSet()
    }

    private fun connect() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }
                })
                pendingOpen?.let { (ep, play) ->
                    pendingOpen = null
                    open(ep, play)
                } ?: c.currentMediaItem?.mediaId?.let { id ->
                    episodes.find { it.id == id }?.takeIf { store.isDownloaded(id) }?.let { open(it, false) }
                }
            } catch (e: Exception) {
                status = "Pemutar gagal terhubung: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    fun refreshCatalog() {
        viewModelScope.launch(Dispatchers.IO) {
            val url = store.catalogUrl
            try {
                val text = Net.fetchText(url)
                val list = parseCatalog(text, url)
                store.saveCatalog(text)
                withContext(Dispatchers.Main) {
                    episodes = list
                    syncDownloaded()
                    status = "Katalog diperbarui: ${list.size} episode"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    status = "Tidak bisa memuat katalog (${e.message}). Memakai daftar tersimpan."
                }
            }
        }
    }

    fun saveCatalogUrl(url: String) {
        val u = url.trim()
        if (u.isEmpty()) return
        store.catalogUrl = u
        catalogUrl = u
        refreshCatalog()
    }

    fun download(ep: EpisodeInfo) {
        if (busy) {
            status = "Tunggu unduhan sebelumnya selesai."
            return
        }
        busy = true
        progress = progress + (ep.id to 0f)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Net.download(ep.transcriptUrl, store.transcriptFile(ep.id)) { }
                Net.download(ep.audioUrl, store.audioFile(ep.id)) { p ->
                    progress = progress + (ep.id to p)
                }
                withContext(Dispatchers.Main) {
                    syncDownloaded()
                    status = "${ep.title} siap diputar offline."
                }
            } catch (e: Exception) {
                store.delete(ep.id)
                withContext(Dispatchers.Main) { status = "Gagal mengunduh ${ep.title}: ${e.message}" }
            } finally {
                withContext(Dispatchers.Main) {
                    progress = progress - ep.id
                    busy = false
                }
            }
        }
    }

    fun delete(ep: EpisodeInfo) {
        if (currentId == ep.id) {
            controller?.stop()
            controller?.clearMediaItems()
            currentId = null
            items = emptyList()
        }
        store.delete(ep.id)
        syncDownloaded()
    }

    fun open(ep: EpisodeInfo, autoplay: Boolean) {
        val c = controller
        if (c == null) {
            pendingOpen = ep to autoplay
            return
        }
        if (currentId != ep.id || items.isEmpty()) {
            items = parseTranscript(store.transcriptFile(ep.id).readText())
            loopLine = false
        }
        currentId = ep.id
        title = ep.title
        durationMs = ep.durationSec * 1000L
        if (c.currentMediaItem?.mediaId != ep.id) {
            val mi = MediaItem.Builder()
                .setMediaId(ep.id)
                .setUri(Uri.fromFile(store.audioFile(ep.id)))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("${ep.title}: ${ep.subtitle}")
                        .setArtist("Everyday English Talk")
                        .build(),
                )
                .build()
            c.setMediaItem(mi, store.getPos(ep.id))
            c.prepare()
        }
        if (autoplay) c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
            c.play()
        }
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceIn(0L, maxOf(durationMs, 1L)))
        positionMs = ms
    }

    fun skip(deltaMs: Long) {
        val c = controller ?: return
        seekTo(c.currentPosition + deltaMs)
    }

    fun playFrom(ms: Long) {
        seekTo(ms)
        controller?.play()
    }

    fun cycleSpeed() {
        val c = controller ?: return
        val i = speeds.indexOfFirst { kotlin.math.abs(it - speed) < 0.01f }
        c.setPlaybackSpeed(speeds[(i + 1) % speeds.size])
    }

    fun toggleLoop(currentIndex: Int) {
        if (loopLine) {
            loopLine = false
            return
        }
        if (currentIndex < 0) return
        val line = items[currentIndex]
        val next = items.drop(currentIndex + 1).firstOrNull { it.isLine }
        loopStart = (line.t * 1000).toLong()
        loopEnd = if (next != null) (next.t * 1000).toLong() else durationMs
        loopLine = true
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }
}
