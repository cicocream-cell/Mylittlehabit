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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.DayCell
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.HabitWithToday
import java.time.LocalDate

private val Track: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant
private val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@Composable
fun HabitScreen(vm: HabitViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                "My Little Progress",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                "Small steps, meaningful progress.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf("Hari ini", "Minggu", "Bulan").forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
                }
            }

            when (tab) {
                0 -> TodayTab(vm, Modifier.weight(1f))
                1 -> ProgressTab(vm, Period.WEEK, Modifier.weight(1f))
                else -> ProgressTab(vm, Period.MONTH, Modifier.weight(1f))
            }
        }
    }
}

// Tab Hari ini

@Composable
private fun TodayTab(vm: HabitViewModel, modifier: Modifier = Modifier) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<HabitWithToday?>(null) }
    var toEdit by remember { mutableStateOf<HabitWithToday?>(null) }

    val submit = { vm.addHabit(text) { text = "" } }

    Column(modifier) {
        if (habits.isNotEmpty()) {
            Text(
                "${habits.count { it.doneToday }} dari ${habits.size} selesai hari ini",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }

        Row(verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it.take(40)
                    vm.clearError()
                },
                modifier = Modifier.weight(1f),
                label = { Text("Kebiasaan baru") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { submit() },
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("Tambah") }
        }

        MotivationCard(
            done = habits.count { it.doneToday },
            total = habits.size,
            modifier = Modifier.padding(top = 12.dp)
        )
        ReminderCard(Modifier.padding(top = 12.dp))

        if (habits.isEmpty()) {
            Text(
                "Belum ada kebiasaan. Tulis satu di atas, mulai dari yang kecil.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(habits, key = { it.id }) { habit ->
                HabitRow(
                    habit = habit,
                    streak = streaks[habit.id] ?: 0,
                    onToggle = { vm.setDone(habit.id, it) },
                    onEdit = {
                        vm.clearEditError()
                        toEdit = habit
                    },
                    onDelete = { toDelete = habit }
                )
            }
        }
    }

    toEdit?.let { habit ->
        var newName by remember(habit.id) { mutableStateOf(habit.name) }
        val editError by vm.editError.collectAsStateWithLifecycle()
        val save = { vm.renameHabit(habit.id, newName) { toEdit = null } }

        AlertDialog(
            onDismissRequest = {
                toEdit = null
                vm.clearEditError()
            },
            title = { Text("Ubah nama kebiasaan") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = {
                        newName = it.take(40)
                        vm.clearEditError()
                    },
                    singleLine = true,
                    isError = editError != null,
                    supportingText = editError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { save() })
                )
            },
            confirmButton = {
                TextButton(onClick = { save() }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    toEdit = null
                    vm.clearEditError()
                }) { Text("Batal") }
            }
        )
    }

    toDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus kebiasaan?") },
            text = { Text("'${habit.name}' dan riwayat centangnya akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteHabit(habit.id)
                    toDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun HabitRow(
    habit: HabitWithToday,
    streak: Int,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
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
