package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Home(progress: Progress, upd: UpdateController, go: (String) -> Unit) {
    val done = lessons.count { progress.passed(it.no) }
    ProvideTextStyle(TextStyle(fontFamily = QuickFont, color = Color.White)) {
        Column(Modifier.fillMaxSize().skyBackground()) {
            HomeTopBar(done, upd)
            // Langsung ke step yang sedang dikerjakan (3 item pertama = header); pengguna baru tetap mulai dari atas.
            val next = lessons.firstOrNull { !progress.passed(it.no) }?.no ?: lessons.size
            val listState = rememberLazyListState(if (next <= 2) 0 else 3 + next - 2)
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { HeaderPanel(done) }
                item { UpdateBanner(upd) }
                item {
                    Column(Modifier.padding(top = 4.dp)) {
                        Text("Kursus ${lessons.size} Step", fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                        Text("Lulus kuis (≥ $PASS_MARK dari 5) untuk membuka step berikutnya", fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                }
                items(lessons) { l ->
                    val unlocked = progress.unlocked(l.no)
                    val best = progress.best(l.no)
                    val passed = best >= PASS_MARK
                    GlossButton(Modifier.fillMaxWidth(), onClick = { go("lesson:${l.no}") }, locked = !unlocked) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(52.dp).background(Color.Black.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                                Text(if (unlocked) l.emoji else "🔒", fontSize = 26.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("STEP ${l.no}", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.75f))
                                Text(l.title, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                                Text(l.goal, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
                            }
                            if (best >= 0) {
                                Text(
                                    (if (passed) "✓ " else "") + "$best/5",
                                    color = if (passed) SkyYellow else Color.White.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
            Tray(go)
        }
    }
}

/** Satu-satunya tombol pembaruan: hanya muncul bila ada versi baru (atau sedang/ gagal mengunduh). */
@Composable
private fun HomeTopBar(done: Int, upd: UpdateController) {
    val s = upd.state
    val label: String? = when (s) {
        is UpdState.Available, UpdState.NeedPermission -> "Perbarui"
        is UpdState.Downloading -> "${s.pct}%"
        is UpdState.Error -> "Coba lagi"
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF14518F), Color(0xFF0E3F74)))).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("v${upd.versionName}", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.weight(1f))
        val pill = RoundedCornerShape(10.dp)
        if (label != null) {
            Box(
                Modifier.clip(pill).background(Brush.verticalGradient(listOf(Color(0xFFD5E3F0), Color(0xFF93AECB))))
                    .border(2.dp, Color.White.copy(alpha = 0.45f), pill)
                    .clickable(enabled = s !is UpdState.Downloading) {
                        when (s) {
                            is UpdState.Available -> upd.update()
                            UpdState.NeedPermission -> upd.afterPermission()
                            else -> upd.check()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) { Text(label, color = Color(0xFF0F2F55), fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.width(8.dp))
        }
        Row(
            Modifier.clip(pill).background(Color(0xFF0C2F57)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🏆", fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Text("$done", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HeaderPanel(done: Int) {
    val panel = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxWidth().padding(top = 22.dp)
                .background(SkyPanel.copy(alpha = 0.92f), panel)
                .border(1.dp, Color(0xFF2C6AAE), panel)
                .padding(start = 18.dp, end = 18.dp, top = 38.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Zia English Course", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(
                "Belajar bahasa Inggris dari nol, ${lessons.size} step", fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
            )
            DuoProgress(done / lessons.size.toFloat(), Modifier.fillMaxWidth(), color = SkyYellow, track = Color.White.copy(alpha = 0.18f), height = 10.dp)
        }
        val pill = RoundedCornerShape(24.dp)
        Box(
            Modifier.background(Color(0xFF08203F), pill).border(1.dp, Color(0xFF1B4C80), pill).padding(horizontal = 24.dp, vertical = 8.dp),
        ) { Text("$done / ${lessons.size}", color = SkyYellow, fontSize = 22.sp, fontWeight = FontWeight.Medium) }
    }
}

@Composable
private fun Tray(go: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF1B63B5)).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tile("📖", "Stories & Radio", Color(0xFF5B4BE8), Color(0xFF3A2BB0), Color(0xFFB7A8FF)) { go("stories") }
        Tile("🎤", "Talk with AI", Color(0xFF7BE02B), Color(0xFF3E9E0E), Color(0xFFCFF5A8)) { go("talk") }
    }
}

@Composable
private fun Tile(emoji: String, label: String, c1: Color, c2: Color, border: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(56.dp).clip(shape).background(Brush.verticalGradient(listOf(c1, c2))).border(2.dp, border, shape),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 28.sp) }
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Keterangan saja (tanpa tombol): tombol aksinya hanya satu, "Perbarui" di bar atas. */
@Composable
fun UpdateBanner(upd: UpdateController) {
    val soft = Color.White.copy(alpha = 0.85f)
    when (val s = upd.state) {
        is UpdState.Available -> Text("🚀 Versi baru ${s.info.name} tersedia. Progres belajar Anda tetap aman.", fontSize = 13.sp, color = soft)
        is UpdState.Downloading -> Column {
            Text("Mengunduh pembaruan… ${s.pct}%", fontSize = 13.sp, color = soft)
            DuoProgress(s.pct / 100f, Modifier.fillMaxWidth().padding(top = 6.dp), color = SkyYellow, track = Color.White.copy(alpha = 0.18f), height = 12.dp)
        }
        UpdState.NeedPermission -> Text(
            "Aktifkan \"Izinkan dari sumber ini\" di layar yang terbuka, kembali ke sini, lalu ketuk Perbarui.",
            fontSize = 13.sp, color = soft,
        )
        is UpdState.Error -> Text(s.msg, color = Color(0xFFFFC2C2), fontSize = 13.sp)
        else -> {}
    }
}
