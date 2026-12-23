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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Teal = Color(0xFF0F766E)
val Mint = Color(0xFFE6F4F1)
val Good = Color(0xFF15803D)
val Bad = Color(0xFFB91C1C)
val Sun = Color(0xFFFFF3C4)

/**
 * Nunito (SIL OFL): huruf bulat geometris yang mirip gaya "Feather Bold" Duolingo.
 * Feather bersifat proprietari, jadi tidak dipakai. Bobot dibuat lebih tebal dari biasanya:
 * Normal=Medium(500), Medium=SemiBold(600), SemiBold=Bold(700), Bold=ExtraBold(800).
 */
val ZiaFont = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.Medium),
    Font(R.font.nunito_bold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.Bold),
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
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(Teal).statusBarsPadding().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onBack) { Text("← Kembali", color = Color.White) }
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(subtitle, fontSize = 12.sp, color = Color.Gray)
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
    Card(
        onClick = onClick,
        enabled = enabled,
        colors = CardDefaults.cardColors(containerColor = if (enabled) Mint else Color(0xFFF1F1F1)),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 32.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (label != null) Text(label, color = Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(subtitle, fontSize = 13.sp)
            }
            if (badge >= 0) {
                val ok = badge >= PASS_MARK
                Text(
                    (if (ok) "✓ " else "") + "$badge/$total",
                    color = if (ok) Good else Color.Gray,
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
                .background(if (highlight) Sun else Mint, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(10.dp),
        ) {
            Text(c.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text(if (hidden) "🔈 • • • • •" else text, fontSize = 17.sp)
        }
    }
}
