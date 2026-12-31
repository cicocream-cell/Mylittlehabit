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
import java.util.Locale
import java.time.format.DateTimeFormatter
import com.mylittleprogress.DayCell
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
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
    val primary = MaterialTheme.colorScheme.primary
    val idLocale = remember { Locale.forLanguageTag("id-ID") }
    val monthFmt = remember(idLocale) { DateTimeFormatter.ofPattern("MMM", idLocale) }
    val detailFmt = remember(idLocale) { DateTimeFormatter.ofPattern("EEE, d MMM", idLocale) }
    var expanded by remember { mutableStateOf(true) }
    var selectedCell by remember { mutableStateOf<DayCell?>(null) }

    val weeks = remember(o.heat) { o.heat.chunked(7) }
    val monthLabels = remember(weeks, monthFmt) {
        var lastMonth = -1
        weeks.map { week ->
            val first = week.firstOrNull()?.date
            if (first != null && first.monthValue != lastMonth) {
                lastMonth = first.monthValue
                first.format(monthFmt)
            } else {
                ""
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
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
                Spacer(Modifier.height(6.dp))

                // Label bulan di atas grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Spacer(Modifier.width(26.dp))
                    monthLabels.forEach { label ->
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Label hari di kiri + grid kotak interaktif
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(26.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Sen", "", "Rab", "", "Jum", "", "Min").forEach { dayText ->
                            Text(
                                dayText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                    weeks.forEach { week ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            week.forEach { c ->
                                val filled = !c.isFuture && c.fraction > 0f
                                val bg = if (filled) {
                                    primary.copy(alpha = 0.25f + c.fraction * 0.75f)
                                } else {
                                    track.copy(alpha = if (c.isFuture) 0.35f else 1f)
                                }
                                val isSelected = selectedCell?.date == c.date
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .background(bg, RoundedCornerShape(3.dp))
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = !c.isFuture) {
                                            selectedCell = if (isSelected) null else c
                                        }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Legenda warna ringkas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val picked = selectedCell
                    Text(
                        if (picked != null) {
                            val pct = if (picked.total > 0) (picked.done * 100 / picked.total) else 0
                            "${picked.date.format(detailFmt)} · $pct% (${picked.done}/${picked.total})"
                        } else {
                            "Ketuk kotak untuk detail hari"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (picked != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (picked != null) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Sedikit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(0f, 0.3f, 0.6f, 0.85f, 1f).forEach { level ->
                            val swatch = if (level == 0f) track else primary.copy(alpha = 0.25f + level * 0.75f)
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(swatch, RoundedCornerShape(2.dp))
                            )
                        }
                        Text(
                            "Penuh",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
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
        modifier = Modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BadgeArt(a.title, a.unlocked, Modifier.size(160.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (a.unlocked) "${a.description}\n\n${line}"
                        else "${a.description}\n\nProgres: ${a.current} dari ${a.target}"
                    )
                }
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
    }
}
