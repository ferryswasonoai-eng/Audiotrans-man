package com.ferry.zia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kuis pilihan ganda generik. [result] menggambar tombol aksi di layar hasil. */
@Composable
fun QuizRunner(
    key: String,
    questions: List<Question>,
    onFinish: (Int) -> Unit,
    result: @Composable ColumnScope.(score: Int, passed: Boolean, retry: () -> Unit) -> Unit,
) {
    var index by rememberSaveable(key) { mutableStateOf(0) }
    var score by rememberSaveable(key) { mutableStateOf(0) }
    var picked by rememberSaveable(key) { mutableStateOf(-1) }
    var finished by rememberSaveable(key) { mutableStateOf(false) }
    val total = questions.size

    if (finished) {
        val passed = score >= PASS_MARK
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(if (passed) "🎉" else "💪", fontSize = 56.sp)
            Text("Skor: $score / $total", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                if (passed) "Lulus! Kerja bagus." else "Belum lulus. Pelajari lagi materinya, lalu coba lagi.",
                modifier = Modifier.padding(vertical = 12.dp),
            )
            result(score, passed) { index = 0; score = 0; picked = -1; finished = false }
        }
        return
    }

    val q = questions[index]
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
