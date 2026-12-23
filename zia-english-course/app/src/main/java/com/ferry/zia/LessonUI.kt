package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        TopBar("Step ${lesson.no}: ${lesson.title}", onBack)
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> VocabTab(lesson, speaker)
            1 -> DialogueTab(lesson, speaker)
            else -> QuizRunner("lesson_${lesson.no}", lesson.quiz, onFinish) { _, passed, retry ->
                if (passed) {
                    Button(onClick = onNext) { Text(if (lesson.no < lessons.size) "Lanjut ke Step ${lesson.no + 1}" else "Selesai 🎓") }
                }
                OutlinedButton(onClick = retry, modifier = Modifier.padding(top = 8.dp)) { Text("Ulangi kuis") }
                TextButton(onClick = onBack) { Text("Kembali ke daftar step") }
            }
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
    var playing by remember(lesson.no) { mutableStateOf(false) }
    var cur by remember(lesson.no) { mutableStateOf(-1) }
    val listState = rememberLazyListState()
    DisposableEffect(lesson.no) { onDispose { speaker.stop() } }
    // Transkrip bergulir mengikuti audio.
    LaunchedEffect(cur) { if (cur >= 0) listState.animateScrollToItem(cur + 1) } // +1: item pertama = tombol putar

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                Button(onClick = {
                    if (playing) {
                        speaker.stop(); playing = false; cur = -1
                    } else {
                        playing = true
                        speaker.playSequence(
                            lesson.dialogue.map { it.text to charOf(it.speaker).voice },
                            onLine = { cur = it },
                            onEnd = { playing = false; cur = -1 },
                        )
                    }
                }) { Text(if (playing) "⏹ Berhenti" else "▶ Putar seluruh dialog") }
                Text(
                    "Teks ikut bergulir dan menyala saat dibacakan. Ketuk baris untuk mengulang satu kalimat.",
                    fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        itemsIndexed(lesson.dialogue) { i, line ->
            val mine = line.speaker == "Zia"
            val active = cur == i
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                Column(
                    Modifier
                        .widthIn(max = 300.dp)
                        .background(
                            when {
                                active -> Sun
                                mine -> Teal
                                else -> Mint
                            },
                            RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            speaker.stop(); playing = false; cur = -1
                            speaker.say(line.text, voice = charOf(line.speaker).voice)
                        }
                        .padding(12.dp),
                ) {
                    val onDark = mine && !active
                    Text(line.speaker, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (onDark) Color.White else Teal)
                    Text(line.text, fontSize = 17.sp, color = if (onDark) Color.White else Color.Black)
                }
            }
        }
    }
}
