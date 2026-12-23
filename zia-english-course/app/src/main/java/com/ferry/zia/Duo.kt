package com.ferry.zia

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Gaya visual "gamified" ala aplikasi belajar bahasa populer: tombol tebal dengan bayangan solid di bawah,
 * kartu berbingkai tebal, progres bulat penuh, warna cerah. Ini gaya umum (bukan aset berhak cipta);
 * font Nunito (SIL OFL) dipakai sebagai pengganti font proprietari.
 */
val DuoGreen = Color(0xFF58CC02)
val DuoGreenDark = Color(0xFF58A700)
val DuoGreenTint = Color(0xFFD7FFB8)
val DuoBlue = Color(0xFF1CB0F6)
val DuoBlueDark = Color(0xFF1899D6)
val DuoBlueTint = Color(0xFFDDF4FF)
val DuoRed = Color(0xFFFF4B4B)
val DuoRedDark = Color(0xFFEA2B2B)
val DuoRedTint = Color(0xFFFFDFE0)
val DuoYellow = Color(0xFFFFC800)
val DuoYellowTint = Color(0xFFFFF4CC)
val DuoGray = Color(0xFFE5E5E5)
val DuoGrayDark = Color(0xFFCECECE)
val DuoText = Color(0xFF4B4B4B)
val DuoSub = Color(0xFF777777)

enum class DuoKind { Green, Blue, Red, Outline }

/** Tombol tebal 3D: menekan menurunkan permukaan tombol ke atas bayangannya. */
@Composable
fun DuoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: DuoKind = DuoKind.Green,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val face: Color
    val edge: Color
    val fg: Color
    when {
        !enabled -> { face = DuoGray; edge = DuoGrayDark; fg = Color(0xFFAFAFAF) }
        kind == DuoKind.Blue -> { face = DuoBlue; edge = DuoBlueDark; fg = Color.White }
        kind == DuoKind.Red -> { face = DuoRed; edge = DuoRedDark; fg = Color.White }
        kind == DuoKind.Outline -> { face = Color.White; edge = DuoGray; fg = DuoBlue }
        else -> { face = DuoGreen; edge = DuoGreenDark; fg = Color.White }
    }
    val shape = RoundedCornerShape(16.dp)
    val depth = 4.dp
    Box(
        modifier.clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        propagateMinConstraints = true,
    ) {
        Box(Modifier.matchParentSize().padding(top = depth).background(edge, shape))
        Row(
            Modifier
                .padding(bottom = depth)
                .offset(y = if (pressed && enabled) depth else 0.dp)
                .background(face, shape)
                .then(if (kind == DuoKind.Outline && enabled) Modifier.border(2.dp, DuoGray, shape) else Modifier)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides fg) {
                ProvideTextStyle(TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.4.sp)) {
                    content()
                }
            }
        }
    }
}

/** Kartu berbingkai tebal dengan tepi bawah lebih tebal; bisa diketuk. */
@Composable
fun DuoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    face: Color = Color.White,
    edge: Color = DuoGray,
    content: @Composable ColumnScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(18.dp)
    val depth = 4.dp
    val click = if (onClick != null) {
        Modifier.clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else Modifier
    Box(modifier.then(click), propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().padding(top = depth).background(edge, shape))
        Column(
            Modifier
                .padding(bottom = depth)
                .offset(y = if (pressed && enabled && onClick != null) depth else 0.dp)
                .background(face, shape)
                .border(2.dp, edge, shape),
            content = content,
        )
    }
}

/** Bilah progres bulat penuh. */
@Composable
fun DuoProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = DuoGreen,
    track: Color = DuoGray,
    height: Dp = 16.dp,
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    val shape = RoundedCornerShape(height)
    Box(modifier.height(height).clip(shape).background(track)) {
        if (f > 0.001f) Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(shape).background(color))
    }
}
