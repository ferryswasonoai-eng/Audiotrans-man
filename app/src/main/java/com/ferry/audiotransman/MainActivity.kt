@file:OptIn(ExperimentalMaterial3Api::class)

package com.ferry.audiotransman

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Orange = Color(0xFFE4572E)

class MainActivity : ComponentActivity() {
    private val vm: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(
                colorScheme = if (dark) {
                    darkColorScheme(primary = Orange, onPrimary = Color.White)
                } else {
                    lightColorScheme(primary = Orange, onPrimary = Color.White)
                },
            ) {
                Root(vm)
            }
        }
    }
}

@Composable
fun Root(vm: PlayerViewModel) {
    val ctx = LocalContext.current
    var screen by rememberSaveable { mutableStateOf("lib") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    BackHandler(screen == "player") { screen = "lib" }

    if (screen == "player" && vm.currentId != null) {
        PlayerScreen(vm, onBack = { screen = "lib" })
    } else {
        LibraryScreen(
            vm,
            onOpen = { ep ->
                vm.open(ep, true)
                screen = "player"
            },
            onResume = { screen = "player" },
        )
    }
}

@Composable
fun LibraryScreen(vm: PlayerViewModel, onOpen: (EpisodeInfo) -> Unit, onResume: () -> Unit) {
    var urlText by remember(vm.catalogUrl) { mutableStateOf(vm.catalogUrl) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Audiotransman", fontWeight = FontWeight.Bold) },
                actions = { TextButton(onClick = { vm.refreshCatalog() }) { Text("Perbarui") } },
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (vm.status.isNotEmpty()) {
                item { Text(vm.status, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            if (vm.currentId != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth().clickable { onResume() }) {
                        Row(
                            Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Sedang dibuka", fontSize = 12.sp, color = Orange, fontWeight = FontWeight.Bold)
                                Text(vm.title, fontWeight = FontWeight.SemiBold)
                            }
                            Text(if (vm.isPlaying) "❚❚" else "▶", fontSize = 20.sp)
                        }
                    }
                }
            }
            if (vm.episodes.isEmpty()) {
                item { Text("Belum ada episode. Sambungkan internet lalu tekan Perbarui.") }
            }
            items(vm.episodes) { ep ->
                val isDown = ep.id in vm.downloaded
                val p = vm.progress[ep.id]
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(ep.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(ep.subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${ep.durationSec / 60} menit · ${ep.sizeMb} MB",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        when {
                            p != null -> LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                            isDown -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(onClick = { onOpen(ep) }) { Text("▶ Putar") }
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = { vm.delete(ep) }) { Text("Hapus") }
                            }
                            else -> Button(onClick = { vm.download(ep) }) { Text("Unduh (offline)") }
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(top = 12.dp)) {
                    Text("Alamat katalog", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    TextButton(onClick = { vm.saveCatalogUrl(urlText) }) { Text("Simpan dan perbarui") }
                }
            }
        }
    }
}

private fun speakerColor(name: String, dark: Boolean): Color = when (name) {
    "Sarah" -> Orange
    "Mike" -> if (dark) Color(0xFF7FB6DC) else Color(0xFF1F5F8B)
    else -> Color.Gray
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun PlayerScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val listState = rememberLazyListState()
    val cur by remember {
        derivedStateOf { vm.items.indexOfLast { it.isLine && it.t * 1000 <= vm.positionMs + 50 } }
    }
    LaunchedEffect(cur, vm.autoScroll) {
        if (vm.autoScroll && cur >= 0) listState.animateScrollToItem((cur - 2).coerceAtLeast(0))
    }
    var drag by remember { mutableStateOf<Float?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.title, fontWeight = FontWeight.Bold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("←", fontSize = 22.sp) } },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Slider(
                        value = drag ?: vm.positionMs.toFloat(),
                        onValueChange = { drag = it },
                        onValueChangeFinished = {
                            drag?.let { vm.seekTo(it.toLong()) }
                            drag = null
                        },
                        valueRange = 0f..maxOf(1f, vm.durationMs.toFloat()),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmt((drag ?: vm.positionMs.toFloat()).toLong()), fontSize = 12.sp)
                        Text(fmt(vm.durationMs), fontSize = 12.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { vm.skip(-10_000) }) { Text("−10", fontSize = 18.sp) }
                        Button(onClick = { vm.togglePlay() }) {
                            Text(if (vm.isPlaying) "❚❚" else "▶", fontSize = 22.sp)
                        }
                        TextButton(onClick = { vm.skip(10_000) }) { Text("+10", fontSize = 18.sp) }
                        TextButton(onClick = { vm.cycleSpeed() }) { Text("%.2f×".format(vm.speed), fontSize = 16.sp) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = vm.hideText,
                            onClick = { vm.hideText = !vm.hideText },
                            label = { Text("Sembunyikan teks", fontSize = 12.sp) },
                        )
                        FilterChip(
                            selected = vm.loopLine,
                            onClick = { vm.toggleLoop(cur) },
                            label = { Text("Ulang baris", fontSize = 12.sp) },
                        )
                        FilterChip(
                            selected = vm.autoScroll,
                            onClick = { vm.autoScroll = !vm.autoScroll },
                            label = { Text("Auto-gulir", fontSize = 12.sp) },
                        )
                    }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = pad.calculateTopPadding() + 4.dp,
                bottom = pad.calculateBottomPadding() + 12.dp,
            ),
        ) {
            itemsIndexed(vm.items) { index, it ->
                when (it.kind) {
                    "sec" -> Text(
                        it.text,
                        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                    )
                    "role" -> Text(
                        it.text,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    "p" -> Text(
                        "⏸ Giliran Anda · ${it.sec.toInt()} dtk",
                        modifier = Modifier.padding(start = 64.dp, top = 2.dp, bottom = 2.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> {
                        val active = index == cur
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(
                                    if (active) Orange.copy(alpha = 0.16f) else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { vm.playFrom((it.t * 1000).toLong()) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Row {
                                Text(
                                    it.speaker,
                                    modifier = Modifier.width(56.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = speakerColor(it.speaker, dark),
                                )
                                val hidden = vm.hideText && !active
                                Text(
                                    (if (hidden) "• • • • •" else it.text) + if (it.kind == "sh" && !hidden) "  ↻ ulangi" else "",
                                    fontSize = 16.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
