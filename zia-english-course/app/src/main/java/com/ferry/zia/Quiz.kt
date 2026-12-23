package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

private enum class Opt { Idle, Right, Wrong, Dim }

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
            Text(if (passed) "🎉" else "💪", fontSize = 72.sp)
            Text(if (passed) "Lulus!" else "Belum lulus", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = if (passed) DuoGreenDark else DuoRedDark)
            Text("Skor: $score / $total", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = DuoText, modifier = Modifier.padding(top = 4.dp))
            Text(
                if (passed) "Kerja bagus, lanjutkan!" else "Pelajari lagi materinya, lalu coba lagi.",
                color = DuoSub,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            )
            result(score, passed) { index = 0; score = 0; picked = -1; finished = false }
        }
        return
    }

    val q = questions[index]
    val answered = picked >= 0
    val correct = answered && picked == q.answer
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            DuoProgress((index + (if (answered) 1 else 0)) / total.toFloat(), Modifier.fillMaxWidth())
            Text(
                "PERTANYAAN ${index + 1} DARI $total", color = DuoBlue, fontWeight = FontWeight.Bold,
                fontSize = 12.sp, letterSpacing = 1.sp, modifier = Modifier.padding(top = 14.dp),
            )
            Text(q.prompt, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = DuoText, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
            q.options.forEachIndexed { i, opt ->
                val st = when {
                    !answered -> Opt.Idle
                    i == q.answer -> Opt.Right
                    i == picked -> Opt.Wrong
                    else -> Opt.Dim
                }
                OptionCard(opt, st) { if (!answered) { picked = i; if (i == q.answer) score++ } }
            }
        }
        if (answered) {
            val tint = if (correct) DuoGreenTint else DuoRedTint
            Column(Modifier.fillMaxWidth().background(tint).padding(16.dp)) {
                Text(
                    if (correct) "Benar! 🎉" else "Jawaban yang benar:",
                    color = if (correct) DuoGreenDark else DuoRedDark,
                    fontWeight = FontWeight.Bold, fontSize = 20.sp,
                )
                if (!correct) Text(q.options[q.answer], color = DuoRedDark, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                DuoButton(
                    onClick = {
                        if (index + 1 < total) { index++; picked = -1 } else { onFinish(score); finished = true }
                    },
                    kind = if (correct) DuoKind.Green else DuoKind.Red,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) { Text(if (index + 1 < total) "LANJUT" else "LIHAT HASIL") }
            }
        }
    }
}

@Composable
private fun OptionCard(text: String, st: Opt, onClick: () -> Unit) {
    val face = when (st) { Opt.Right -> DuoGreenTint; Opt.Wrong -> DuoRedTint; else -> Color.White }
    val edge = when (st) { Opt.Right -> DuoGreen; Opt.Wrong -> DuoRed; else -> DuoGray }
    val fg = when (st) { Opt.Right -> DuoGreenDark; Opt.Wrong -> DuoRedDark; Opt.Dim -> DuoSub; Opt.Idle -> DuoText }
    DuoCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = onClick, face = face, edge = edge) {
        Text(text, color = fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
    }
}
