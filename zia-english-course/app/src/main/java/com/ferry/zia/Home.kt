package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Home(progress: Progress, upd: UpdateController, go: (String) -> Unit) {
    val done = lessons.count { progress.passed(it.no) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(Color.White).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp)) {
            Text("Zia English Course", color = DuoGreen, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Belajar bahasa Inggris dari nol, ${lessons.size} step", color = DuoSub, fontSize = 14.sp)
            Spacer(Modifier.height(14.dp))
            DuoProgress(done / lessons.size.toFloat(), Modifier.fillMaxWidth())
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$done / ${lessons.size} step selesai", color = DuoText, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text("v${upd.versionName}", color = DuoSub, fontSize = 12.sp)
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(DuoGray))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { UpdateBanner(upd) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
                    FeatureCard("📖📻", "Stories & Radio", "Cerita interaktif & siaran radio", DuoBlueTint, DuoBlue, Modifier.weight(1f).fillMaxHeight()) { go("stories") }
                    FeatureCard("💬🎤", "Talk with AI", "Ngobrol suara dengan Mimi & Bruno", DuoYellowTint, DuoYellow, Modifier.weight(1f).fillMaxHeight()) { go("talk") }
                }
            }
            item { SectionTitle("Kursus ${lessons.size} Step", "Lulus kuis (≥ $PASS_MARK dari 5) untuk membuka step berikutnya") }
            items(lessons) { l ->
                val unlocked = progress.unlocked(l.no)
                ItemCard(
                    emoji = if (unlocked) l.emoji else "🔒",
                    title = l.title,
                    subtitle = l.goal,
                    label = "Step ${l.no}",
                    badge = progress.best(l.no),
                    enabled = unlocked,
                ) { go("lesson:${l.no}") }
            }
        }
    }
}

@Composable
private fun FeatureCard(emoji: String, title: String, subtitle: String, face: Color, edge: Color, modifier: Modifier, onClick: () -> Unit) {
    DuoCard(modifier, onClick = onClick, face = face, edge = edge) {
        Column(Modifier.padding(14.dp)) {
            Text(emoji, fontSize = 28.sp)
            Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = DuoText)
            Text(subtitle, fontSize = 12.sp, color = DuoSub)
        }
    }
}

@Composable
fun UpdateBanner(upd: UpdateController) {
    when (val s = upd.state) {
        UpdState.Idle -> TextButton(onClick = { upd.check() }) { Text("⟳ Cek pembaruan", color = DuoBlue, fontWeight = FontWeight.Bold) }
        UpdState.Checking -> Text("Memeriksa pembaruan…", fontSize = 13.sp, color = Color.Gray)
        UpdState.UpToDate -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✓ Aplikasi sudah versi terbaru", fontSize = 13.sp, color = Good, modifier = Modifier.weight(1f))
            TextButton(onClick = { upd.check() }) { Text("Cek lagi") }
        }
        is UpdState.Available -> DuoCard(Modifier.fillMaxWidth(), face = DuoYellowTint, edge = DuoYellow) {
            Column(Modifier.padding(14.dp)) {
                Text("🚀 Versi baru ${s.info.name} tersedia", fontWeight = FontWeight.Bold)
                Text("Data & progres belajar Anda tetap aman.", fontSize = 12.sp)
                DuoButton(onClick = { upd.update() }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("PERBARUI SEKARANG") }
            }
        }
        is UpdState.Downloading -> Column {
            Text("Mengunduh pembaruan… ${s.pct}%", fontSize = 13.sp)
            DuoProgress(s.pct / 100f, Modifier.fillMaxWidth().padding(top = 6.dp), height = 12.dp)
        }
        UpdState.NeedPermission -> DuoCard(Modifier.fillMaxWidth(), face = DuoYellowTint, edge = DuoYellow) {
            Column(Modifier.padding(14.dp)) {
                Text("Izinkan Zia memasang aplikasi", fontWeight = FontWeight.Bold)
                Text("Aktifkan \"Izinkan dari sumber ini\" di layar yang terbuka, kembali ke sini, lalu tekan tombol di bawah.", fontSize = 12.sp)
                DuoButton(onClick = { upd.afterPermission(); upd.check() }, kind = DuoKind.Blue, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("SUDAH DIIZINKAN, CEK LAGI") }
            }
        }
        is UpdState.Error -> Column {
            Text(s.msg, color = Bad, fontSize = 13.sp)
            TextButton(onClick = { upd.check() }) { Text("Coba lagi") }
        }
    }
}
