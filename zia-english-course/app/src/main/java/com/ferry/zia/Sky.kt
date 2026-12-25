package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Tema beranda "langit biru": latar gradasi biru dengan tirai & kepingan salju samar, panel navy gelap,
 * tombol gradasi teal-biru berkilau dengan tepi bawah navy, dan font Quicksand (SIL OFL).
 */
val SkyTop = Color(0xFF1458A8)
val SkyMid = Color(0xFF1B6FC4)
val SkyBottom = Color(0xFF2A83D6)
val SkyBar = Color(0xFF0F4378)
val SkyPanel = Color(0xFF0C3A6B)
val SkyYellow = Color(0xFFF6C90E)

val QuickFont = FontFamily(
    Font(R.font.quicksand_medium, FontWeight.Normal),
    Font(R.font.quicksand_semibold, FontWeight.Medium),
    Font(R.font.quicksand_bold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold),
)

private fun DrawScope.drawSnow(c: Offset, r: Float) {
    val sw = 2.5.dp.toPx()
    for (k in 0..2) {
        val a = Math.toRadians(k * 60.0)
        val dx = (r * cos(a)).toFloat()
        val dy = (r * sin(a)).toFloat()
        drawLine(Color.White.copy(alpha = 0.22f), Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

fun Modifier.skyBackground(): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(SkyTop, SkyMid, SkyBottom)))
    val w = size.width
    val h = size.height
    val left = Path().apply { moveTo(0f, 0f); lineTo(w * 0.24f, 0f); lineTo(w * 0.13f, h * 0.5f); lineTo(0f, h * 0.55f); close() }
    val right = Path().apply { moveTo(w, 0f); lineTo(w * 0.76f, 0f); lineTo(w * 0.87f, h * 0.5f); lineTo(w, h * 0.55f); close() }
    drawPath(left, Color.White.copy(alpha = 0.06f))
    drawPath(right, Color.White.copy(alpha = 0.06f))
    drawSnow(Offset(w * 0.09f, h * 0.10f), 26.dp.toPx())
    drawSnow(Offset(w * 0.92f, h * 0.08f), 30.dp.toPx())
    drawSnow(Offset(w * 0.90f, h * 0.52f), 18.dp.toPx())
    drawSnow(Offset(w * 0.06f, h * 0.60f), 22.dp.toPx())
}

/** Tombol/kartu gradasi teal→biru dengan garis kilau di atas dan tepi bawah navy. */
@Composable
fun GlossButton(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    locked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(14.dp)
    val depth = 6.dp
    val top = if (locked) Color(0xFF5E86A8) else Color(0xFF21A8B4)
    val bottom = if (locked) Color(0xFF3F6486) else Color(0xFF1664A8)
    val edge = if (locked) Color(0xFF28435E) else Color(0xFF0D3A66)
    val click = if (onClick != null && !locked) {
        Modifier.clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
    } else Modifier
    Box(modifier.then(click), propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().padding(top = depth).background(edge, shape))
        Column(
            Modifier
                .padding(bottom = depth)
                .offset(y = if (pressed) depth else 0.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .drawBehind {
                    val y = 9.dp.toPx()
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent)),
                        Offset(size.width * 0.08f, y), Offset(size.width * 0.92f, y), strokeWidth = 1.5.dp.toPx(),
                    )
                },
            content = content,
        )
    }
}
