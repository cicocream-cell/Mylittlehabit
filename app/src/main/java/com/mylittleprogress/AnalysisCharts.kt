package com.mylittleprogress.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.HabitStats
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.HabitDate
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private data class WeeklyPoint(val start: LocalDate, val label: String, val percent: Int?)

@Composable
internal fun WeeklyTrendCard() {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).habitDao() }
    val habits by remember { dao.observeHabitInfos() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val completions by remember { dao.observeAllCompletions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val today = remember { LocalDate.now() }
    val done = remember(completions) { completions.toSet() }
    val formatter = remember { DateTimeFormatter.ofPattern("d/M") }

    val points = remember(today, habits, done) {
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (7 downTo 0).map { offset ->
            val start = thisMonday.minusWeeks(offset.toLong())
            val rawEnd = start.plusDays(6)
            val end = if (rawEnd.isAfter(today)) today else rawEnd
            WeeklyPoint(
                start = start,
                label = start.format(formatter),
                percent = HabitStats.rangePercent(start, end, habits, done)
            )
        }
    }

    val validValues = points.mapNotNull { it.percent }
    if (validValues.isEmpty()) return
    val average = validValues.average().toInt()
    val primary = MaterialTheme.colorScheme.primary
    val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tren 8 minggu", fontWeight = FontWeight.Bold)
                Text(
                    "Rata-rata $average%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { idx, p ->
                    val isCurrent = idx == points.lastIndex
                    Text(
                        p.percent?.let { "$it%" } ?: "–",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val n = points.size
                val slotW = size.width / n
                val topPad = 8.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                listOf(0f, 0.5f, 1f).forEach { level ->
                    val y = topPad + chartH * (1f - level)
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexedNotNull { idx, p ->
                    val pct = p.percent ?: return@mapIndexedNotNull null
                    val x = slotW * idx + slotW / 2f
                    val y = topPad + chartH * (1f - (pct.coerceIn(0, 100) / 100f))
                    Offset(x, y) to (idx == n - 1)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().first.x, coords.first().first.y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].first.x, coords[i].first.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().first.x, topPad + chartH)
                        lineTo(coords.first().first.x, topPad + chartH)
                        close()
                    }
                    drawPath(path = fillPath, color = primary.copy(alpha = 0.14f))
                    drawPath(
                        path = linePath,
                        color = primary,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { (pt, isCurrent) ->
                    if (isCurrent) {
                        drawCircle(color = primary.copy(alpha = 0.22f), radius = 7.dp.toPx(), center = pt)
                    }
                    drawCircle(
                        color = primary,
                        radius = if (isCurrent) 4.5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { idx, p ->
                    val isCurrent = idx == points.lastIndex
                    Text(
                        p.label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun DayOfWeekPatternCard() {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).habitDao() }
    val habits by remember { dao.observeHabitInfos() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val completions by remember { dao.observeAllCompletions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val today = remember { LocalDate.now() }
    val done = remember(completions) { completions.toSet() }
    val fullNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    val stats = remember(today, habits, done) {
        val due = IntArray(7)
        val checked = IntArray(7)
        val start = today.minusDays(27)
        for (h in habits) {
            val created = Instant.ofEpochMilli(h.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            var d = if (created.isAfter(start)) created else start
            while (!d.isAfter(today)) {
                if (HabitStats.isScheduledOn(h.daysMask, d)) {
                    val idx = d.dayOfWeek.value - 1
                    due[idx]++
                    if (HabitDate(h.id, d.toString()) in done) checked[idx]++
                }
                d = d.plusDays(1)
            }
        }
        (0..6).map { idx -> if (due[idx] == 0) null else checked[idx] * 100 / due[idx] }
    }

    val maxPct = stats.filterNotNull().maxOrNull() ?: return
    val bestIdx = stats.indexOfFirst { it == maxPct }
    val primary = MaterialTheme.colorScheme.primary
    val trackBg = Track.copy(alpha = 0.5f)
    val maxBarHeight = 76.dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pola hari (4 minggu)", fontWeight = FontWeight.Bold)
                if (bestIdx >= 0 && maxPct > 0) {
                    Text(
                        "Terkuat: ${fullNames[bestIdx]}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                stats.forEachIndexed { idx, pct ->
                    val isBest = idx == bestIdx && maxPct > 0
                    val value = pct ?: 0
                    val fillH = if (pct == null || value == 0) 0.dp else (maxBarHeight * (value / 100f)).coerceAtLeast(6.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            pct?.let { "$it%" } ?: "–",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBest) primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(maxBarHeight)
                                .background(trackBg, RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (fillH > 0.dp) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(fillH)
                                        .background(
                                            if (isBest) primary else primary.copy(alpha = 0.62f),
                                            RoundedCornerShape(7.dp)
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            dayLabels[idx],
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBest) primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
