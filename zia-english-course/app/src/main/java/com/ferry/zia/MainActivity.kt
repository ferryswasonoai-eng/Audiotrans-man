package com.ferry.zia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Teal = Color(0xFF0F766E)
private val Mint = Color(0xFFE6F4F1)
private val Good = Color(0xFF15803D)
private val Bad = Color(0xFFB91C1C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Teal)) {
                Surface(Modifier.fillMaxSize()) { App() }
            }
        }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val progress = remember { Progress(ctx) }
    val speaker = remember { Speaker(ctx) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }

    var open by rememberSaveable { mutableStateOf(0) } // 0 = beranda
    var tick by remember { mutableStateOf(0) }          // paksa recompose setelah skor tersimpan

    if (open == 0) {
        key(tick) { Home(progress) { open = it } }
    } else {
        BackHandler { open = 0 }
        LessonScreen(
            lesson = lessons[open - 1],
            speaker = speaker,
            onFinish = { score -> progress.save(open, score); tick++ },
            onBack = { open = 0 },
            onNext = { open = if (open < lessons.size) open + 1 else 0 },
        )
    }
}

// ---------- Beranda: 5 step ----------

@Composable
fun Home(progress: Progress, onOpen: (Int) -> Unit) {
    val done = lessons.count { progress.passed(it.no) }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(Teal).statusBarsPadding().padding(20.dp),
        ) {
            Text("Zia English Course", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Belajar bahasa Inggris dari nol, 5 step", color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { done / lessons.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
            Text("$done / ${lessons.size} step selesai", color = Color.White, modifier = Modifier.padding(top = 6.dp))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(lessons) { l ->
                val unlocked = progress.unlocked(l.no)
                val best = progress.best(l.no)
                Card(
                    onClick = { if (unlocked) onOpen(l.no) },
                    enabled = unlocked,
                    colors = CardDefaults.cardColors(containerColor = if (unlocked) Mint else Color(0xFFF1F1F1)),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (unlocked) l.emoji else "🔒", fontSize = 32.sp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Step ${l.no}", color = Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(l.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(l.goal, fontSize = 13.sp)
                        }
                        if (best >= 0) {
                            Text(
                                (if (best >= PASS_MARK) "✓ " else "") + "$best/5",
                                color = if (best >= PASS_MARK) Good else Color.Gray,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Lulus step = minimal $PASS_MARK dari 5 benar di kuis. Step berikutnya terbuka setelah lulus.",
                    fontSize = 12.sp, color = Color.Gray,
                )
            }
        }
    }
}

// ---------- Step: Vocabulary / Dialogue / Quiz ----------

@Composable
fun LessonScreen(
    lesson: Lesson,
    speaker: Speaker,
    onFinish: (Int) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    var tab by rememberSaveable(lesson.no) { mutableStateOf(0) }
    val tabs = listOf("Vocabulary", "Dialogue", "Quiz")
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Teal).statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("← Kembali", color = Color.White) }
            Text("Step ${lesson.no}: ${lesson.title}", color = Color.White, fontWeight = FontWeight.Bold)
        }
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> VocabTab(lesson, speaker)
            1 -> DialogueTab(lesson, speaker)
            else -> QuizTab(lesson, onFinish, onNext, onBack)
        }
    }
}

@Composable
fun VocabTab(lesson: Lesson, speaker: Speaker) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Ketuk kartu untuk mendengar kata. 🐢 = pelan, 🔊 = contoh kalimat.", fontSize = 12.sp, color = Color.Gray) }
        items(lesson.vocab) { v ->
            Card(
                onClick = { speaker.say(v.word) },
                colors = CardDefaults.cardColors(containerColor = Mint),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(v.word, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(v.meaning, color = Teal)
                        Text("“${v.example}”", fontSize = 13.sp, color = Color.DarkGray)
                    }
                    TextButton(onClick = { speaker.say(v.word, slow = true) }) { Text("🐢", fontSize = 22.sp) }
                    TextButton(onClick = { speaker.say(v.example) }) { Text("🔊", fontSize = 22.sp) }
                }
            }
        }
    }
}

@Composable
fun DialogueTab(lesson: Lesson, speaker: Speaker) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Ketuk tiap baris untuk mendengar. Ulangi keras-keras (shadowing).", fontSize = 12.sp, color = Color.Gray)
        }
        items(lesson.dialogue) { line ->
            val mine = line.speaker == "Zia"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                Column(
                    Modifier
                        .widthIn(max = 300.dp)
                        .background(if (mine) Teal else Mint, RoundedCornerShape(14.dp))
                        .clickable { speaker.say(line.text) }
                        .padding(12.dp),
                ) {
                    Text(line.speaker, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (mine) Color.White else Teal)
                    Text(line.text, fontSize = 17.sp, color = if (mine) Color.White else Color.Black)
                }
            }
        }
    }
}

@Composable
fun QuizTab(lesson: Lesson, onFinish: (Int) -> Unit, onNext: () -> Unit, onBack: () -> Unit) {
    var index by rememberSaveable(lesson.no) { mutableStateOf(0) }
    var score by rememberSaveable(lesson.no) { mutableStateOf(0) }
    var picked by rememberSaveable(lesson.no) { mutableStateOf(-1) }
    var finished by rememberSaveable(lesson.no) { mutableStateOf(false) }
    val total = lesson.quiz.size

    if (finished) {
        val passed = score >= PASS_MARK
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(if (passed) "🎉" else "💪", fontSize = 56.sp)
            Text("Skor: $score / $total", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                if (passed) "Lulus! Step berikutnya terbuka." else "Belum lulus. Ulangi Vocabulary & Dialogue, lalu coba lagi.",
                modifier = Modifier.padding(vertical = 12.dp),
            )
            if (passed) {
                Button(onClick = onNext) { Text(if (lesson.no < lessons.size) "Lanjut ke Step ${lesson.no + 1}" else "Selesai 🎓") }
            }
            OutlinedButton(onClick = { index = 0; score = 0; picked = -1; finished = false }, modifier = Modifier.padding(top = 8.dp)) {
                Text("Ulangi kuis")
            }
            TextButton(onClick = onBack) { Text("Kembali ke daftar step") }
        }
        return
    }

    val q = lesson.quiz[index]
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Pertanyaan ${index + 1} dari $total", color = Teal, fontWeight = FontWeight.Bold)
        Text(q.prompt, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 14.dp))
        q.options.forEachIndexed { i, opt ->
            val answered = picked >= 0
            val color = when {
                !answered -> Teal
                i == q.answer -> Good
                i == picked -> Bad
                else -> Color.Gray
            }
            OutlinedButton(
                onClick = { if (!answered) { picked = i; if (i == q.answer) score++ } },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                border = BorderStroke(2.dp, color),
            ) { Text(opt, color = color, fontSize = 16.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        }
        if (picked >= 0) {
            Text(
                if (picked == q.answer) "✓ Benar!" else "✗ Jawaban benar: ${q.options[q.answer]}",
                color = if (picked == q.answer) Good else Bad,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp),
            )
            Button(
                onClick = {
                    if (index + 1 < total) { index++; picked = -1 } else { onFinish(score); finished = true }
                },
                modifier = Modifier.padding(top = 10.dp),
            ) { Text(if (index + 1 < total) "Lanjut" else "Lihat hasil") }
        }
    }
}
