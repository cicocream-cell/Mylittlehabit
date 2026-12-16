package com.mylittleprogress.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidshape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckDot(
                done = habit.doneToday,
                onToggle = { onToggle(!habit.doneToday) },
                modifier = Modifier.padding(8.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (habit.doneToday) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (streak >= 2) {
                    Text(
                        "Streak $streak hari",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = onEdit,
                modifier = Modifier.semantics { contentDescription = "Ubah ${habit.name}" },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) { Text("Ubah") }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.semantics { contentDescription = "Hapus ${habit.name}" },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Hapus") }
        }
    }
}

// Tab Minggu dan Bulan

@Composable
private fun ProgressTab(vm: HabitViewModel, period: Period, modifier: Modifier = Modifier) {
    LaunchedEffect(period) { vm.setPeriod(period) }
    val state by vm.progress.collectAsStateWithLifecycle()
    val s = state
    var editDate by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    WeekBars(s.cells)
                } else {
                    MonthGrid(s.cells, onDayClick = { editDate = it })
                }
            }
        }

        HabitStatsCard(s)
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
                    "Belum ada kebiasaan untuk dicatat.",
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
private fun WeekBars(cells: List<DayCell>) {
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
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (!c.isFuture) {
                    Text(
                        "${c.done}",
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
                                .clickable(enabled = !c.isFuture) { onDayClick(c.date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${c.date.dayOfMonth}",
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Per kebiasaan", fontWeight = FontWeight.Bold)
            if (s.habitStats.isEmpty()) {
                Text("Belum ada kebiasaan.", color = MaterialTheme.colorScheme.onSurfaceors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckDot(
                done = habit.doneToday,
                onToggle = { onToggle(!habit.doneToday) },
                modifier = Modifier.padding(8.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (habit.doneToday) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (streak >= 2) {
                    Text(
                        "Streak $streak hari",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = onEdit,
                modifier = Modifier.semantics { contentDescription = "Ubah ${habit.name}" },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) { Text("Ubah") }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.semantics { contentDescription = "Hapus ${habit.name}" },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Hapus") }
        }
    }
}

// Tab Minggu dan Bulan

@Composable
private fun ProgressTab(vm: HabitViewModel, period: Period, modifier: Modifier = Modifier) {
    LaunchedEffect(period) { vm.setPeriod(period) }
    val state by vm.progress.collectAsStateWithLifecycle()
    val s = state

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                if (period == Period.WEEK) WeekBars(s.cells) else MonthGrid(s.cells)
            }
        }

        HabitStatsCard(s)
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
                    "Belum ada kebiasaan untuk dicatat.",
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
private fun WeekBars(cells: List<DayCell>) {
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
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (!c.isFuture) {
                    Text(
                        "${c.done}",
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
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Bulan: kalender, makin pekat warnanya makin banyak kebiasaan selesai pada hari itu.
@Composable
private fun MonthGrid(cells: List<DayCell>) {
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
                                .background(bg, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${c.date.dayOfMonth}",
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
        "Makin pekat warnanya, makin banyak kebiasaan yang selesai hari itu.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun HabitStatsCard(s: ProgressState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Per kebiasaan", fontWeight = FontWeight.Bold)
            if (s.habitStats.isEmpty()) {
                Text("Belum ada kebiasaan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            s.habitStats.forEach { h ->
                val ratio: Float = if (h.daysElapsed > 0) {
                    h.days.toFloat().div(h.daysElapsed.toFloat())
                } else {
                    0f
                }
                Column {
                    Row {
                        Text(h.name, modifier = Modifier.weight(1f))
                        Text(
                            "${h.days} dari ${h.daysElapsed} hari",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    SmoothProgressBar(progress = ratio)
                }
            }
        }
    }
}
