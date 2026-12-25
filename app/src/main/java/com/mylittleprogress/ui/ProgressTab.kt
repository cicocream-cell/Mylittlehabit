package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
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
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.PALETTE_SIZE
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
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

private enum class ProgressSection(val title: String, val subtitle: String) {
    ANALYSIS("Analisis & Grafik", "Insight, perbandingan kebiasaan, dan kategori"),
    ACHIEVEMENTS("Gelar & Riwayat", "Peringkat, lencana pencapaian, dan heatmap 16 minggu")
}

@Composable
internal fun ProgressTab(
    vm: HabitViewModel,
    period: Period,
    modifier: Modifier = Modifier,
    openAchievementsTick: Int = 0
) {
    LaunchedEffect(period) { vm.setPeriod(period) }
    val state by vm.progress.collectAsStateWithLifecycle()
    val s = state
    val categoryColors by vm.categoryColors.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editDate by remember { mutableStateOf<LocalDate?>(null) }
    val reflectionDates = remember(editDate, s?.cells) {
        context.applicationContext
            .getSharedPreferences("daily_reflections", Context.MODE_PRIVATE)
            .all.filterValues { (it as? String)?.isNotBlank() == true }
            .keys
    }
    val frozenDates = remember(editDate, s?.cells) {
        StreakFreezeStore.allDates(context)
    }
    var activeSection by rememberSaveable { mutableStateOf<ProgressSection?>(null) }
    LaunchedEffect(openAchievementsTick) {
        if (openAchievementsTick > 0) activeSection = ProgressSection.ACHIEVEMENTS
    }

    Crossfade(targetState = activeSection, label = "progressNav", modifier = modifier) { section ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tunggu data periode yang benar, supaya tidak berkedip dari tab sebelumnya.
            if (s == null || s.period != period) return@Column

            if (section == null) {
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
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        if (period == Period.WEEK) {
                            WeekBars(
                                cells = s.cells,
                                reflectionDates = reflectionDates,
                                frozenDates = frozenDates,
                                onDayClick = { editDate = it }
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Ketuk hari untuk mengubah centang atau catatan refleksi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            DayIndicatorLegend()
                        } else {
                            MonthGrid(
                                cells = s.cells,
                                reflectionDates = reflectionDates,
                                frozenDates = frozenDates,
                                onDayClick = { editDate = it }
                            )
                        }
                    }
                }

                ProgressMenuCard(onOpen = { activeSection = it })
            } else {
                TextButton(onClick = { activeSection = null }) {
                    Text("\u2039  Kembali", fontWeight = FontWeight.Medium)
                }
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                when (section) {
                    ProgressSection.ANALYSIS -> {
                        InsightCard(s)
                        WeeklyTrendCard()
                        DayOfWeekPatternCard()
                        HabitStatsCard(s)
                        CategoryStatsCard(s.habitStats, categoryColors)
                        ReviewCard(s)
                    }
                    ProgressSection.ACHIEVEMENTS -> {
                        OverviewCards(vm)
                    }
                }
            }
        }
    }

    val chosenDate = editDate
    if (chosenDate != null) {
        DayEditorDialog(date = chosenDate, onClose = { editDate = null })
    }
}

@Composable
private fun SummaryCard(s: ProgressState) {
    val targetFraction = if (s.possibleTotal > 0) (s.percent / 100f).coerceIn(0f, 1f) else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "donutSweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        if (s.possibleTotal == 0) {
            Text(
                "Belum ada kebiasaan. Tambahkan di tab Hari ini, lalu kemajuanmu muncul di sini.",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 11.dp.toPx()
                        val pad = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        if (animatedSweep > 0f) {
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Text(
                        "${s.percent}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val mood = when {
                        s.percent >= 80 -> "Konsistensi luar biasa"
                        s.percent >= 50 -> "Ritme berjalan baik"
                        s.percent > 0 -> "Awal yang bagus"
                        else -> "Siap dimulai hari ini"
                    }
                    Text(
                        mood,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${s.doneTotal} dari ${s.possibleTotal} centang selesai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressMenuCard(onOpen: (ProgressSection) -> Unit) {
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth()) {
            ProgressSection.entries.forEachIndexed { idx, section ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(section) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(bg, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
                            if (section == ProgressSection.ANALYSIS) {
                                // Mini bar chart icon
                                drawLine(fg, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.20f, h * 0.52f), stroke.width, StrokeCap.Round)
                                drawLine(fg, Offset(w * 0.50f, h * 0.80f), Offset(w * 0.50f, h * 0.22f), stroke.width, StrokeCap.Round)
                                drawLine(fg, Offset(w * 0.80f, h * 0.80f), Offset(w * 0.80f, h * 0.38f), stroke.width, StrokeCap.Round)
                            } else {
                                // Trophy / medal circle + ribbon lines
                                drawCircle(fg, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.38f), style = stroke)
                                drawLine(fg, Offset(w * 0.38f, h * 0.62f), Offset(w * 0.30f, h * 0.88f), stroke.width, StrokeCap.Round)
                                drawLine(fg, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.70f, h * 0.88f), stroke.width, StrokeCap.Round)
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            section.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "\u203A",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                if (idx < ProgressSection.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

// Minggu: satu batang per hari, tinggi mengikuti jumlah kebiasaan selesai.
@Composable
private fun WeekBars(
    cells: List<DayCell>,
    reflectionDates: Set<String>,
    frozenDates: Set<String>,
    onDayClick: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val trackBg = Track.copy(alpha = 0.5f)
    val primary = MaterialTheme.colorScheme.primary
    val maxBarHeight = 100.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        cells.forEach { c ->
            val isToday = c.date == today
            val pct = if (!c.isFuture && c.total > 0) (c.done * 100 / c.total) else 0
            val fillHeight = if (c.isFuture || c.fraction == 0f) {
                0.dp
            } else {
                (maxBarHeight * c.fraction).coerceAtLeast(8.dp)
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
                if (!c.isFuture && c.total > 0) {
                    Text(
                        "$pct%",
                        modifier = Modifier.clearAndSetSemantics { },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }
                // Latar batang penuh (100%) agar mudah melihat seberapa dekat ke target harian.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxBarHeight)
                        .background(
                            if (c.isFuture) trackBg.copy(alpha = 0.25f) else trackBg,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (fillHeight > 0.dp) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(fillHeight)
                                .background(
                                    if (pct == 100) primary else primary.copy(alpha = 0.8f),
                                    RoundedCornerShape(8.dp)
                                )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val dateKey = c.date.toString()
                val hasReflection = dateKey in reflectionDates
                val hasFrozen = dateKey in frozenDates
                Text(
                    dayLabels[c.date.dayOfWeek.value - 1],
                    modifier = Modifier.clearAndSetSemantics { },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.height(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasReflection) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .background(primary, CircleShape)
                        )
                    }
                    if (hasFrozen) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

// Bulan: kalender, makin pekat warnanya makin banyak kebiasaan selesai pada hari itu.
@Composable
private fun MonthGrid(
    cells: List<DayCell>,
    reflectionDates: Set<String>,
    frozenDates: Set<String>,
    onDayClick: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val primary = MaterialTheme.colorScheme.primary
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
                        val isToday = c.date == today
                        val filled = !c.isFuture && c.fraction > 0f
                        val bg = if (filled) {
                            primary.copy(alpha = 0.25f + c.fraction.times(0.75f))
                        } else {
                            Track.copy(alpha = if (c.isFuture) 0.35f else 1f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bg, RoundedCornerShape(8.dp))
                                .then(
                                    if (isToday) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = if (filled && c.fraction > 0.55f) MaterialTheme.colorScheme.onSurface
                                            else primary,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    enabled = !c.isFuture,
                                    role = Role.Button,
                                    onClickLabel = "Ubah centang hari ini"
                                ) { onDayClick(c.date) }
                                .semantics { contentDescription = c.a11yLabel() },
                            contentAlignment = Alignment.Center
                        ) {
                            val dateKey = c.date.toString()
                            val hasReflection = dateKey in reflectionDates
                            val hasFrozen = dateKey in frozenDates
                            val darkFill = filled && c.fraction > 0.55f
                            Text(
                                "${c.date.dayOfMonth}",
                                modifier = Modifier.clearAndSetSemantics { },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    darkFill -> MaterialTheme.colorScheme.onPrimary
                                    c.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (hasReflection || hasFrozen) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (hasReflection) {
                                        Box(
                                            Modifier
                                                .size(4.dp)
                                                .background(
                                                    if (darkFill) MaterialTheme.colorScheme.onPrimary else primary,
                                                    CircleShape
                                                )
                                        )
                                    }
                                    if (hasFrozen) {
                                        Box(
                                            Modifier
                                                .size(4.dp)
                                                .background(
                                                    if (darkFill) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                                    else MaterialTheme.colorScheme.secondary,
                                                    CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Ketuk tanggal untuk edit",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                val swatch = if (level == 0f) Track else primary.copy(alpha = 0.25f + level * 0.75f)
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
    Spacer(Modifier.height(6.dp))
    DayIndicatorLegend()
}

@Composable
private fun DayIndicatorLegend() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Text(
                "Refleksi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
            )
            Text(
                "Istirahat",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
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
                val pct = if (h.daysElapsed > 0) (h.days * 100 / h.daysElapsed) else 0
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
                            "$pct%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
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

private data class WeeklyPoint(val start: LocalDate, val label: String, val percent: Int?)

private fun isScheduledOn(mask: Int, d: LocalDate): Boolean =
    mask and (1 shl (d.dayOfWeek.value - 1)) != 0

private fun rangePercent(
    start: LocalDate,
    end: LocalDate,
    habits: List<HabitInfo>,
    done: Set<HabitDate>
): Int? {
    var due = 0
    var checked = 0
    for (h in habits) {
        val created = Instant.ofEpochMilli(h.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
        var d = if (created.isAfter(start)) created else start
        while (!d.isAfter(end)) {
            if (isScheduledOn(h.daysMask, d)) {
                due++
                if (HabitDate(h.id, d.toString()) in done) checked++
            }
            d = d.plusDays(1)
        }
    }
    return if (due == 0) null else checked * 100 / due
}

@Composable
private fun WeeklyTrendCard() {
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
                percent = rangePercent(start, end, habits, done)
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
                    drawCircle(color = primary, radius = if (isCurrent) 4.5.dp.toPx() else 3.5.dp.toPx(), center = pt)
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
private fun DayOfWeekPatternCard() {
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
                if (isScheduledOn(h.daysMask, d)) {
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
