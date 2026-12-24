package com.mylittleprogress.ui

import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.Achievement
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.OverviewState

// Dua kartu di bawah tab Progres: heatmap 16 minggu dan daftar pencapaian.
@Composable
fun OverviewCards(vm: HabitViewModel) {
    val state by vm.overview.collectAsStateWithLifecycle()
    val o = state ?: return
    SettingsLabel("Gelar dan pencapaian")
    RankCard(o)
    AchievementsCard(o.achievements)
    SettingsLabel("Riwayat")
    HeatmapCard(o)
}

@Composable
private fun HeatmapCard(o: OverviewState) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    var expanded by remember { mutableStateOf(true) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Aktivitas 16 minggu terakhir",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Sembunyikan" else "Tampilkan")
                }
            }
            if (expanded) {
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                o.heat.chunked(7).forEach { week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        week.forEach { c ->
                            val filled = !c.isFuture && c.fraction > 0f
                            val bg = if (filled) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + c.fraction * 0.75f)
                            } else {
                                track.copy(alpha = if (c.isFuture) 0.45f else 1f)
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .background(bg, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Tiap kotak satu hari, dari Senin di atas. Makin pekat, makin banyak kebiasaan yang selesai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            }
            Spacer(Modifier.height(10.dp))
            Row {
                StatBlock("${o.perfectDays}", "hari sempurna", Modifier.weight(1f))
                StatBlock("${o.bestStreak}", "streak terbaik", Modifier.weight(1f))
                StatBlock("${o.totalChecks}", "total centang", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AchievementsCard(items: List<Achievement>) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Achievement?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val visible = if (expanded) items else items.take(6)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp).animateContentSize()) {
            Text("Pencapaian", fontWeight = FontWeight.Bold)
            Text(
                "${items.count { it.unlocked }} dari ${items.size} terbuka. Ketuk lencana untuk detailnya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                visible.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth()) {
                        rowItems.forEach { a ->
                            BadgeItem(a, Modifier.weight(1f)) { selected = a }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (items.size > 6) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (expanded) "Tampilkan lebih sedikit" else "Lihat semua (${items.size})")
                }
            }
        }
    }

    selected?.let { a ->
        val line = remember(a.title) { celebrationLine(context, a.title) }
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Tutup") } },
            dismissButton = {
                if (a.unlocked) {
                    TextButton(onClick = { ShareCard.share(context, a, line) }) {
                        Text("Bagikan")
                    }
                }
            },
            title = { Text(a.title) },
            text = {
                Text(
                    if (a.unlocked) "${a.description}\n\n${line}"
                    else "${a.description}\n\nProgres: ${a.current} dari ${a.target}"
                )
            }
        )
    }
}

private fun badgeUnit(a: Achievement): String = when {
    a.title == "Langkah pertama" -> "langkah pertama"
    a.title.startsWith("Streak") -> "hari streak"
    a.title.startsWith("Bangkit") -> "kali bangkit"
    a.title.contains("sempurna") -> "hari sempurna"
    else -> "centang"
}

@Composable
private fun BadgeItem(a: Achievement, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val progress by animateFloatAsState(
        targetValue = a.fraction,
        animationSpec = tween(600),
        label = "badgeRing"
    )
    Column(
        modifier = modifier.pressScale(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            if (a.unlocked) {
                Box(Modifier.fillMaxSize().background(primary, CircleShape))
            } else {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 4.dp
                )
            }
            Text(
                "${a.target}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (a.unlocked) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            badgeUnit(a),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            color = if (a.unlocked) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
                    text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BadgeArt(a.title, a.unlocked, Modifier.size(160.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (a.unlocked) "${a.description}\n\n${line}"
                        else "${a.description}\n\nProgres: ${a.current} dari ${a.target}"
                    )
                }
            }
