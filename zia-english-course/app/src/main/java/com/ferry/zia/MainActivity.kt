package com.ferry.zia

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZiaTheme {
                Surface(Modifier.fillMaxSize()) { App() }
            }
        }
    }
}

/**
 * Rute: home | lesson:N | stories | story:ID | radio:ID | talk
 */
@Composable
fun App() {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val progress = remember { Progress(ctx) }
    val settings = remember { AppSettings(ctx) }
    val speaker = remember { Speaker(ctx) }
    val voice = remember { NaturalVoice(ctx, scope) }
    val upd = remember { UpdateController(ctx, scope) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    LaunchedEffect(Unit) { upd.check() } // cek pembaruan otomatis saat app dibuka

    var route by rememberSaveable { mutableStateOf("home") }
    var tick by remember { mutableStateOf(0) } // paksa recompose daftar setelah skor tersimpan

    // Status bar: navy di beranda (latar biru), putih di layar lain.
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window ?: return@SideEffect
        val home = route == "home"
        w.statusBarColor = if (home) 0xFF0F4378.toInt() else android.graphics.Color.WHITE
        WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !home
    }

    BackHandler(enabled = route != "home") {
        speaker.stop()
        route = if (route.startsWith("story:") || route.startsWith("radio:")) "stories" else "home"
    }

    when {
        route == "home" -> key(tick) { Home(progress, upd) { route = it } }

        route.startsWith("lesson:") -> {
            val no = route.removePrefix("lesson:").toInt()
            LessonScreen(
                lesson = lessons[no - 1],
                speaker = speaker,
                onFinish = { score -> progress.save(no, score); tick++ },
                onBack = { route = "home" },
                onNext = { route = if (no < lessons.size) "lesson:${no + 1}" else "home" },
            )
        }

        route == "stories" -> key(tick) {
            StoriesHome(progress, go = { route = it }, onBack = { route = "home" })
        }

        route.startsWith("story:") -> {
            val s = stories.first { it.id == route.removePrefix("story:") }
            StoryScreen(s, speaker, progress, onBack = { tick++; route = "stories" })
        }

        route.startsWith("radio:") -> {
            val r = radioShows.first { it.id == route.removePrefix("radio:") }
            RadioScreen(r, speaker, progress, onBack = { tick++; route = "stories" })
        }

        route == "talk" -> TalkScreen(speaker, voice, settings, onBack = { route = "home" })

        else -> route = "home"
    }
}
