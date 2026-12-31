package com.mylittleprogress.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mylittleprogress.HabitStat
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState

private val dayNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

private fun rate(h: HabitStat) = (h.days.toFloat() / h.daysElapsed).coerceIn(0f, 1f)

/** Analisis dalam bahasa sehari-hari: hanya angka nyata dan satu saran. */
@Composable
internal fun SimpleAnalysis(s: ProgressState) {
    val habits = s.habitStats.filter { it.daysElapsed > 0 }.sortedBy { rate(it) }
    val whenText = when {
        s.canGoNext -> "pada ${s.title}"
        s.period == Period.WEEK -> "minggu ini"
        else -> "bulan ini"
    }
    if (s.possibleTotal == 0 || habits.isEmpty()) {
        ReportCard { Text("Belum ada data $whenText. Centang kebiasaanmu dulu, lalu lihat lagi di sini.") }
        return
    }

    ReportCard(color = MaterialTheme.colorScheme.primary) {
        Text("Yang sudah kamu kerjakan $whenText", style = MaterialTheme.typography.bodyMedium)
        Text(
            "${s.doneTotal} dari ${s.possibleTotal} tugas",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Bar(s.percent / 100f, MaterialTheme.colorScheme.onPrimary)
    }

    ReportCard {
        Title("Tiap kebiasaan")
        var showAll by rememberSaveable { mutableStateOf(false) }
        val shown = if (showAll) habits else habits.take(5)
        shown.forEach { h ->
            val color = if (rate(h) < 0.5f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        h.name,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "${h.days}/${h.daysElapsed} hari",
                        style = MaterialTheme.typography.labelMedium,
                        color = color
                    )
                }
                Bar(rate(h), color)
            }
        }
        if (habits.size > 5) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) "Tampilkan lebih sedikit" else "Lihat semua (${habits.size})")
            }
        }
    }

    val days = s.cells
        .filter { !it.isFuture && it.total > 0 }
        .groupBy { it.date.dayOfWeek.value - 1 }
        .mapValues { (_, list) -> list.sumOf { it.done }.toFloat() / list.sumOf { it.total } }
    val best = days.maxByOrNull { it.value }
    val worst = days.minByOrNull { it.value }
    if (best != null && worst != null && best.value > worst.value) {
        ReportCard {
            Title("Hari kamu")
            Text("Paling lancar: ${dayNames[best.key]}")
            Text("Paling berat: ${dayNames[worst.key]}")
        }
    }

    val weakest = habits.first()
    val advice = when {
        rate(weakest) < 0.5f -> "Buat \u201C${weakest.name}\u201D lebih ringan. Cukup mulai 2 menit saja."
        rate(weakest) < 0.8f -> "Pilih jam tetap untuk \u201C${weakest.name}\u201D dan pasang pengingatnya."
        else -> "Semua berjalan baik. Pertahankan, tidak perlu menambah apa-apa dulu."
    }
    ReportCard(color = MaterialTheme.colorScheme.secondaryContainer) {
        Title("Coba ini berikutnya")
        Text(advice)
    }
}

@Composable
private fun ReportCard(
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
        contentColor = when (color) {
            MaterialTheme.colorScheme.primary -> MaterialTheme.colorScheme.onPrimary
            MaterialTheme.colorScheme.secondaryContainer -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Bar(value: Float, color: Color) {
    LinearProgressIndicator(
        progress = { value },
        modifier = Modifier.fillMaxWidth().height(6.dp),
        color = color,
        trackColor = color.copy(alpha = 0.2f)
    )
}
