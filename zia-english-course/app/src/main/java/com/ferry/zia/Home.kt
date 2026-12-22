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
        Column(Modifier.fillMaxWidth().background(Teal).statusBarsPadding().padding(20.dp)) {
            Text("Zia English Course", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Belajar bahasa Inggris dari nol, ${lessons.size} step", color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { done / lessons.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$done / ${lessons.size} step selesai", color = Color.White, modifier = Modifier.weight(1f))
                Text("v${upd.versionName}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { UpdateBanner(upd) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureCard("📖📻", "Stories & Radio", "Cerita interaktif & siaran radio", Modifier.weight(1f)) { go("stories") }
                    FeatureCard("💬🎤", "Talk with AI", "Ngobrol suara dengan Mimi & Bruno", Modifier.weight(1f)) { go("talk") }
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
private fun FeatureCard(emoji: String, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE9D6))) {
        Column(Modifier.padding(14.dp)) {
            Text(emoji, fontSize = 28.sp)
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(subtitle, fontSize = 12.sp)
        }
    }
}

@Composable
fun UpdateBanner(upd: UpdateController) {
    when (val s = upd.state) {
        UpdState.Idle -> TextButton(onClick = { upd.check() }) { Text("⟳ Cek pembaruan") }
        UpdState.Checking -> Text("Memeriksa pembaruan…", fontSize = 13.sp, color = Color.Gray)
        UpdState.UpToDate -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✓ Aplikasi sudah versi terbaru", fontSize = 13.sp, color = Good, modifier = Modifier.weight(1f))
            TextButton(onClick = { upd.check() }) { Text("Cek lagi") }
        }
        is UpdState.Available -> Card(colors = CardDefaults.cardColors(containerColor = Sun)) {
            Column(Modifier.padding(14.dp)) {
                Text("🚀 Versi baru ${s.info.name} tersedia", fontWeight = FontWeight.Bold)
                Text("Data & progres belajar Anda tetap aman.", fontSize = 12.sp)
                Button(onClick = { upd.update() }, modifier = Modifier.padding(top = 8.dp)) { Text("Perbarui sekarang") }
            }
        }
        is UpdState.Downloading -> Column {
            Text("Mengunduh pembaruan… ${s.pct}%", fontSize = 13.sp)
            LinearProgressIndicator(progress = { s.pct / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
        UpdState.NeedPermission -> Card(colors = CardDefaults.cardColors(containerColor = Sun)) {
            Column(Modifier.padding(14.dp)) {
                Text("Izinkan Zia memasang aplikasi", fontWeight = FontWeight.Bold)
                Text("Aktifkan \"Izinkan dari sumber ini\" di layar yang terbuka, kembali ke sini, lalu tekan tombol di bawah.", fontSize = 12.sp)
                Button(onClick = { upd.afterPermission(); upd.check() }, modifier = Modifier.padding(top = 8.dp)) { Text("Sudah diizinkan, cek lagi") }
            }
        }
        is UpdState.Error -> Column {
            Text(s.msg, color = Bad, fontSize = 13.sp)
            TextButton(onClick = { upd.check() }) { Text("Coba lagi") }
        }
    }
}
