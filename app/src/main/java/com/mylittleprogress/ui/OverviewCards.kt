package com.mylittleprogress.ui

import androidx.compose.foundation.background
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
    HeatmapCard(o)
    AchievementsCard(o.achievements)
}

@Composable
private fun HeatmapCard(o: OverviewState) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Aktivitas 16 minggu terakhir", fontWeight = FontWeight.Bold)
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pencapaian", fontWeight = FontWeight.Bold)
            Text(
                "${items.count { it.unlocked }} dari ${items.size} terbuka",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            items.forEach { AchievementRow(it) }
        }
    }
}

@Composable
private fun AchievementRow(a: Achievement) {
    val primary = MaterialTheme.colorScheme.primary
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(
                        if (a.unlocked) primary else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (a.unlocked) {
                    Text(
                        "\u2713",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    a.title,
                    fontWeight = FontWeight.Medium,
                    color = if (a.unlocked) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    a.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                if (a.unlocked) "Selesai" else "${a.current} / ${a.target}",
                style = MaterialTheme.typography.labelMedium,
                color = if (a.unlocked) primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!a.unlocked) {
            Spacer(Modifier.height(6.dp))
            SmoothProgressBar(progress = a.fraction, modifier = Modifier.padding(start = 38.dp))
        }
    }
}
