package com.mylittleprogress.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.OverviewState

/** Lingkaran berwarna gelar dengan nomor urut gelar (1 sampai 9) di tengahnya. */
@Composable
fun RankBadge(info: RankInfo, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .background(Color(info.color), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "${info.level}",
            fontSize = (size.value * 0.46f).sp,
            fontWeight = FontWeight.Bold,
            color = Color(info.onColor)
        )
    }
}

/** Penanda kecil di bawah judul aplikasi. Diketuk untuk membuka tab Progres. */
@Composable
fun RankChip(info: RankInfo, onClick: () -> Unit) {
    Row(
        modifier = Modifier.pressScale(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RankBadge(info, 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            "${info.title} \u00B7 ${Ranks.format(info.points)} poin",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun RankCard(o: OverviewState) {
    val context = LocalContext.current
    val info = remember(o) { Ranks.rankFor(Ranks.points(o)) }
    LaunchedEffect(info.step) { RankStore.updatePeak(context, info.step) }
    val peak = maxOf(RankStore.peakStep(context), info.step)
    var showList by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(info, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "Gelar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        info.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        "${Ranks.format(info.points)} poin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            SmoothProgressBar(info.fraction, Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                "${Ranks.format(info.pointsToNext)} poin lagi ke ${info.nextLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (peak > info.step) {
                Text(
                    "Gelar tertinggi: ${Ranks.stepTitle(peak)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                TextButton(onClick = { showList = true }) { Text("Daftar gelar") }
                TextButton(onClick = { ShareCard.shareRank(context, info) }) { Text("Bagikan") }
            }
        }
    }

    if (showList) RankListDialog(info) { showList = false }
}

@Composable
private fun RankListDialog(current: RankInfo, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
        title = { Text("Daftar gelar") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Ranks.tiers.forEachIndexed { i, t ->
                    val isCurrent = i + 1 == current.level
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color(t.color), CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            t.name,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            "${Ranks.format(t.minPoints)} poin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Cara mendapat poin", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Setiap centang: 10 poin\n" +
                        "Setiap hari sempurna (semua kebiasaan tuntas): 20 poin\n" +
                        "Streak terbaik: 15 poin per hari\n" +
                        "Setiap pencapaian terbuka: 100 poin\n" +
                        "Setiap bangkit lagi: 50 poin",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Tiap gelar punya tiga tingkat (III, II, I). Gelar tertinggi, Mitos, naik satu bintang tiap 5.000 poin. Poin dihitung dari datamu di HP ini. Bagikan kartu gelarmu untuk saling menantang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

/**
 * Menampilkan kartu "Naik gelar!" saat tingkat gelar bertambah.
 * Gelar yang sudah dicapai sebelum fitur ini ada dianggap sudah dirayakan.
 */
@Composable
fun RankUpCelebration(vm: HabitViewModel) {
    val context = LocalContext.current
    val state by vm.overview.collectAsStateWithLifecycle()
    var celebrated by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state) {
        val o = state ?: return@LaunchedEffect
        if (celebrated == null) {
            val stored = RankStore.celebratedStep(context)
            if (stored < 0) {
                val now = Ranks.rankFor(Ranks.points(o)).step
                RankStore.setCelebrated(context, now)
                RankStore.updatePeak(context, now)
                celebrated = now
            } else {
                celebrated = stored
            }
        }
    }

    val o = state
    val c = celebrated
    if (o == null || c == null) return
    val info = Ranks.rankFor(Ranks.points(o))
    if (info.step <= c) return

    RankUpDialog(info) {
        RankStore.setCelebrated(context, info.step)
        RankStore.updatePeak(context, info.step)
        celebrated = info.step
    }
}

@Composable
private fun RankUpDialog(info: RankInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val line = remember(info.step) {
        listOf(
            "Kerja kerasmu terbayar. ${info.title} kini milikmu.",
            "Gelar baru dengan ${Ranks.format(info.points)} poin. Tantang temanmu untuk menyainginya.",
            "Naik satu tingkat lagi. Terus konsisten untuk gelar berikutnya."
        ).random()
    }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(info.step) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        shown = true
    }
    val pop by animateFloatAsState(
        targetValue = if (shown) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "rankPop"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RankBadge(info, 88.dp, Modifier.scale(pop))
                Spacer(Modifier.height(16.dp))
                Text(
                    "Naik gelar!",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    info.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Lanjut")
                }
                TextButton(
                    onClick = { ShareCard.shareRank(context, info) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bagikan kartu gelar")
                }
            }
        }
    }
}
