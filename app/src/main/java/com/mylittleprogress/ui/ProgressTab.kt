package com.mylittleprogress.ui

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.DayCell
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.PALETTE_SIZE
import java.time.LocalDate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

// Tab Minggu dan Bulan

@Composable
internal fun ProgressTab(vm: HabitViewModel, period: Period, modifier: Modifier = Modifier) {
    LaunchedEffect(period) { vm.setPeriod(period) }
    val state by vm.progress.collectAsStateWithLifecycle()
    val s = state
    val categoryColors by vm.categoryColors.collectAsStateWithLifecycle()
    var editDate by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Tunggu data periode yang benar, supaya tidak berkedip dari tab sebelumnya.
        if (s == null || s.period != period) return@Column

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { vm.previousPeriod() },
                modifier = Modifier.semantics { contentDescription = "Periode sebelumnya" }
            ) { Text("\u2039") }
            Text(
                s.title,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(
                onClick = { vm.nextPeriod() },
                enabled = s.canGoNext,
                modifier = Modifier.semantics { contentDescription = "Periode berikutnya" }
            ) { Text("\u203A") }
        }

        SummaryCard(s)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                if (period == Period.WEEK) {
                    WeekBars(s.cells, onDayClick = { editDate = it })
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Ketuk hari untuk mengubah centang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MonthGrid(s.cells, onDayClick = { editDate = it })
                }
            }
        }

        SettingsLabel("Analisis")
        InsightCard(s)
        HabitStatsCard(s)
        CategoryStatsCard(s.habitStats, categoryColors)
        ReviewCard(s)

        OverviewCards(vm)
    }

    val chosenDate = editDate
    if (chosenDate != null) {
        DayEditorDialog(date = chosenDate, onClose = { editDate = null })
    }
}

@Composable
private fun SummaryCard(s: ProgressState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (s.possibleTotal == 0) {
                Text(
                    "Belum ada kebiasaan. Tambahkan di tab Hari ini, lalu kemajuanmu muncul di sini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "${s.percent}%",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${s.doneTotal} dari ${s.possibleTotal} centang terselesaikan",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Minggu: satu batang per hari, tinggi mengikuti jumlah kebiasaan selesai.
@Composable
private fun WeekBars(cells: List<DayCell>, onDayClick: (LocalDate) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        cells.forEach { c ->
            val barHeight = if (c.isFuture || c.fraction == 0f) {
                4.dp
            } else {
                c.fraction.times(92f).dp.coerceAtLeast(8.dp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        enabled = !c.isFuture,
                        role = Role.Button,
                        onClickLabel = "Ubah centang hari ini"
                    ) { onDayClick(c.date) }
                    .semantics { contentDescription = c.a11yLabel() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (!c.isFuture) {
                    Text(
                        "${c.done}",
                        modifier = Modifier.clearAndSetSemantics { },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .background(
                            if (c.fraction > 0f && !c.isFuture) MaterialTheme.colorScheme.primary else Track,
                            RoundedCornerShape(6.dp)
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    dayLabels[c.date.dayOfWeek.value - 1],
                    modifier = Modifier.clearAndSetSemantics { },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Bulan: kalender, makin pekat warnanya makin banyak kebiasaan selesai pada hari itu.
@Composable
private fun MonthGrid(cells: List<DayCell>, onDayClick: (LocalDate) -> Unit) {
    val leading = cells.first().date.dayOfWeek.value - 1
    val slots: List<DayCell?> = List(leading) { null } + cells

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        dayLabels.forEach {
            Text(
                it,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(6.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slots.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until 7) {
                    val c = week.getOrNull(i)
                    if (c == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val filled = !c.isFuture && c.fraction > 0f
                        val bg = if (filled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + c.fraction.times(0.75f))
                        } else {
                            Track.copy(alpha = if (c.isFuture) 0.45f else 1f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bg, RoundedCornerShape(8.dp))
                                .clickable(
                                    enabled = !c.isFuture,
                                    role = Role.Button,
                                    onClickLabel = "Ubah centang hari ini"
                                ) { onDayClick(c.date) }
                                .semantics { contentDescription = c.a11yLabel() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${c.date.dayOfMonth}",
                                modifier = Modifier.clearAndSetSemantics { },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (filled && c.fraction > 0.55f) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Makin pekat warnanya, makin banyak kebiasaan yang selesai. Ketuk tanggal untuk mengubah centang hari itu.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun HabitStatsCard(s: ProgressState) {
    val limit = 3
    var expanded by remember { mutableStateOf(false) }
    val total = s.habitStats.size
    val shown = if (expanded) s.habitStats else s.habitStats.take(limit)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Per kebiasaan", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (total > limit) {
                    Text(
                        "$total kebiasaan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (total == 0) {
                Text("Belum ada kebiasaan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            shown.forEach { h ->
                val ratio: Float = if (h.daysElapsed > 0) {
                    h.days.toFloat().div(h.daysElapsed.toFloat())
                } else {
                    0f
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            h.name,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${h.days}/${h.daysElapsed} hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    SmoothProgressBar(progress = ratio)
                }
            }
            if (total > limit) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (expanded) "Tampilkan lebih sedikit" else "Lihat semua ($total)")
                }
            }
        }
    }
}

@Composable
private fun InsightCard(s: ProgressState) {
    val activeStats = s.habitStats.filter { it.daysElapsed > 0 }
    val bestHabit = activeStats.maxByOrNull { it.days.toFloat() / it.daysElapsed }
    val worstHabit = if (activeStats.size >= 2) {
        activeStats.minByOrNull { it.days.toFloat() / it.daysElapsed }?.takeIf { lowest ->
            val bestRate = bestHabit?.let { it.days.toFloat() / it.daysElapsed } ?: 0f
            lowest.days.toFloat() / lowest.daysElapsed < bestRate
        }
    } else null

    val dayNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    val bestDay = s.cells
        .filter { !it.isFuture && it.total > 0 }
        .groupBy { it.date.dayOfWeek.value - 1 }
        .mapValues { (_, list) -> list.map { it.fraction }.average() }
        .maxByOrNull { it.value }
        ?.takeIf { it.value > 0.0 }

    if (bestHabit == null && bestDay == null) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Insight periode ini", fontWeight = FontWeight.Bold)
            bestHabit?.let { h ->
                val pct = h.days * 100 / h.daysElapsed
                InsightRow(
                    label = "Paling konsisten",
                    value = "${h.name} · $pct% (${h.days}/${h.daysElapsed} hari)"
                )
            }
            worstHabit?.let { h ->
                val pct = h.days * 100 / h.daysElapsed
                InsightRow(
                    label = "Perlu perhatian",
                    value = "${h.name} · $pct% (${h.days}/${h.daysElapsed} hari)"
                )
            }
            bestDay?.let { (idx, avg) ->
                val pct = (avg * 100).toInt()
                InsightRow(
                    label = "Hari paling produktif",
                    value = "${dayNames[idx]} · rata-rata $pct%"
                )
            }
        }
    }
}

@Composable
private fun InsightRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
