package com.ferry.zia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warna lama dipetakan ke palet baru agar layar lain ikut berganti.
val Teal = DuoBlue          // label, balon pesan pengguna
val Mint = Color(0xFFF1F1F1) // balon pesan lawan bicara
val Good = DuoGreenDark
val Bad = DuoRedDark
val Sun = DuoYellowTint

/**
 * Nunito (SIL OFL): huruf bulat geometris mirip "Feather Bold" Duolingo (font aslinya proprietari, tidak dibundel).
 * Semua bobot digeser satu-dua tingkat lebih tebal: Normal=SemiBold(600), Medium=Bold(700),
 * SemiBold=ExtraBold(800), Bold=Black(900).
 */
val ZiaFont = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.Normal),
    Font(R.font.nunito_bold, FontWeight.Medium),
    Font(R.font.nunito_extrabold, FontWeight.SemiBold),
    Font(R.font.nunito_black, FontWeight.Bold),
)

fun ziaTypography(): Typography {
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.copy(fontFamily = ZiaFont),
        displayMedium = b.displayMedium.copy(fontFamily = ZiaFont),
        displaySmall = b.displaySmall.copy(fontFamily = ZiaFont),
        headlineLarge = b.headlineLarge.copy(fontFamily = ZiaFont),
        headlineMedium = b.headlineMedium.copy(fontFamily = ZiaFont),
        headlineSmall = b.headlineSmall.copy(fontFamily = ZiaFont),
        titleLarge = b.titleLarge.copy(fontFamily = ZiaFont),
        titleMedium = b.titleMedium.copy(fontFamily = ZiaFont),
        titleSmall = b.titleSmall.copy(fontFamily = ZiaFont),
        bodyLarge = b.bodyLarge.copy(fontFamily = ZiaFont),
        bodyMedium = b.bodyMedium.copy(fontFamily = ZiaFont),
        bodySmall = b.bodySmall.copy(fontFamily = ZiaFont),
        labelLarge = b.labelLarge.copy(fontFamily = ZiaFont),
        labelMedium = b.labelMedium.copy(fontFamily = ZiaFont),
        labelSmall = b.labelSmall.copy(fontFamily = ZiaFont),
    )
}

@Composable
fun ZiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = DuoGreen, onPrimary = Color.White,
            secondary = DuoBlue, background = Color.White, surface = Color.White,
            onBackground = DuoText, onSurface = DuoText,
        ),
        typography = ziaTypography(),
        content = content,
    )
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←", color = DuoSub, fontWeight = FontWeight.Bold, fontSize = 22.sp) }
            Text(
                title, color = DuoText, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            actions()
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(DuoGray))
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = DuoText)
        Text(subtitle, fontSize = 13.sp, color = DuoSub)
    }
}

/** Kartu daftar umum (step, cerita, radio). */
@Composable
fun ItemCard(
    emoji: String,
    title: String,
    subtitle: String,
    label: String? = null,
    badge: Int = -1,
    total: Int = 5,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val passed = badge >= PASS_MARK
    DuoCard(
        Modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = enabled,
        face = if (enabled) Color.White else Color(0xFFF7F7F7),
        edge = if (passed) DuoGreen else DuoGray,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).background(if (enabled) DuoBlueTint else DuoGray, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(emoji, fontSize = 28.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (label != null) Text(label.uppercase(), color = if (enabled) DuoGreenDark else DuoSub, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (enabled) DuoText else DuoSub)
                Text(subtitle, fontSize = 13.sp, color = DuoSub)
            }
            if (badge >= 0) {
                Text(
                    (if (passed) "✓ " else "") + "$badge/$total",
                    color = if (passed) DuoGreenDark else DuoSub,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Balon ucapan karakter. hidden = teks disembunyikan (latihan mendengarkan). */
@Composable
fun Bubble(who: String, text: String, hidden: Boolean = false, highlight: Boolean = false, onClick: () -> Unit) {
    val c = charOf(who)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(c.emoji, fontSize = 30.sp)
        Spacer(Modifier.width(8.dp))
        Column(
            Modifier
                .weight(1f, fill = false)
                .background(if (highlight) DuoYellowTint else Color.White, RoundedCornerShape(16.dp))
                .border(2.dp, if (highlight) DuoYellow else DuoGray, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(12.dp),
        ) {
            Text(c.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DuoBlue)
            Text(if (hidden) "🔈 • • • • •" else text, fontSize = 17.sp, color = DuoText)
        }
    }
}
