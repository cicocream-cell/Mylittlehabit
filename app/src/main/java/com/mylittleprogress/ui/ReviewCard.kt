package com.mylittleprogress.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.mylittleprogress.HabitStats
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.AppDatabase
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Tulisan evaluasi. Disimpan terpisah dari catatan harian.
object ReviewStore {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reviews", Context.MODE_PRIVATE)

    fun get(c: Context, key: String): String = prefs(c).getString(key, "") ?: ""

    fun put(c: Context, key: String, text: String) {
        prefs(c).edit().apply {
            if (text.isEmpty()) remove(key) else putString(key, text)
        }.apply()
    }

    fun allEntries(c: Context): Map<String, String> =
        prefs(c).all
            .mapNotNull { (k, v) ->
                val str = v as? String
                if (!str.isNullOrBlank()) k to str else null
            }
            .toMap()

    fun toJson(c: Context): JSONObject {
        val json = JSONObject()
        for ((key, value) in prefs(c).all.entries.sortedBy { it.key }) json.put(key, value)
        return json
    }

    fun restore(c: Context, json: JSONObject) {
        val editor = prefs(c).edit().clear()
        for (key in json.keys()) editor.putString(key, json.optString(key))
        editor.apply()
    }
}

// Skor tetap 1..5 agar riwayat lama tetap cocok.
private val moods = listOf("😞" to "Berat", "😕" to "Kurang", "😐" to "Cukup", "🙂" to "Baik", "🤩" to "Hebat")
private val suggestions = listOf("Lebih konsisten", "Mulai lebih pagi", "Kurangi target", "Pertahankan ritme")

private data class HistoryEntry(
    val isWeek: Boolean,
    val date: LocalDate,
    val rating: Int?,
    val note: String
)

private fun parseHistory(entries: Map<String, String>, currentKey: String): List<HistoryEntry> =
    entries.entries
        .groupBy { it.key.substringBefore('|') }
        .mapNotNull { (periodKey, rows) ->
            val isWeek = periodKey.startsWith("W-")
            if (periodKey == currentKey || (!isWeek && !periodKey.startsWith("M-"))) return@mapNotNull null
            val date = runCatching { LocalDate.parse(periodKey.drop(2)) }.getOrNull() ?: return@mapNotNull null
            val fields = rows.associate { it.key.substringAfter('|') to it.value }
            val rating = fields["rating"]?.toIntOrNull()?.takeIf { it in 1..5 }
            val note = listOfNotNull(fields["plan"], fields["good"], fields["change"]).joinToString(" · ")
            if (rating == null && note.isBlank()) null else HistoryEntry(isWeek, date, rating, note)
        }
        .sortedByDescending { it.date }

private fun periodLabel(e: HistoryEntry): String {
    val locale = Locale("id", "ID")
    val pattern = if (e.isWeek) "d MMM yyyy" else "MMMM yyyy"
    val prefix = if (e.isWeek) "Minggu " else ""
    return prefix + e.date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
fun ReviewCard(s: ProgressState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).habitDao() }
    val allHabits by remember { dao.observeHabitInfos() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    // Kebiasaan yang diarsipkan tidak ikut dinilai, sama seperti ringkasan di tab Progres.
    val archived = com.mylittleprogress.HabitArchiveStore.archivedIds
    val habits = remember(allHabits, archived) { allHabits.filter { it.id !in archived } }
    val completions by remember { dao.observeAllCompletions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val week = s.period == Period.WEEK
    val start = s.cells.first().date
    val end = s.cells.last().date
    val today = LocalDate.now()
    val done = remember(completions) { completions.toSet() }
    val frozenTick by com.mylittleprogress.StreakFreezeStore.changes.collectAsStateWithLifecycle()
    val frozen = remember(frozenTick) { com.mylittleprogress.StreakFreezeStore.allDates(context) }
    val previousStart = if (week) start.minusWeeks(1) else start.minusMonths(1)
    val now = remember(start, end, today, habits, done, frozen) {
        HabitStats.rangePercent(start, if (end.isAfter(today)) today else end, habits, done, frozen)
    }
    val before = remember(previousStart, start, habits, done, frozen) {
        HabitStats.rangePercent(previousStart, start.minusDays(1), habits, done, frozen)
    }
    val unit = if (week) "minggu" else "bulan"
    val key = (if (week) "W-" else "M-") + start
    val percent = now ?: s.percent
    val best = s.habitStats
        .filter { it.daysElapsed > 0 && it.days > 0 }
        .maxByOrNull { it.days.toFloat() / it.daysElapsed }

    var rating by remember(key) {
        mutableStateOf(ReviewStore.get(context, "$key|rating").toIntOrNull()?.takeIf { it in 1..5 })
    }
    // Catatan bulanan lama (good/change) digabung ke satu kolom.
    var note by remember(key) {
        mutableStateOf(
            ReviewStore.get(context, "$key|plan").ifEmpty {
                listOf("good", "change")
                    .map { ReviewStore.get(context, "$key|$it") }
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            }
        )
    }
    var writing by remember(key) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var showHistory by remember(key) { mutableStateOf(false) }
    val history = remember(key, showHistory) { parseHistory(ReviewStore.allEntries(context), key) }

    fun saveNote(value: String) {
        note = value.take(300)
        ReviewStore.put(context, "$key|plan", note)
        ReviewStore.put(context, "$key|good", "")
        ReviewStore.put(context, "$key|change", "")
    }

    val colors = MaterialTheme.colorScheme
    val muted = colors.onSurfaceVariant

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ringkasan: satu angka besar, satu bar, satu kalimat.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Evaluasi $unit ini", style = MaterialTheme.typography.labelLarge, color = muted)
                Text(
                    "$percent%",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                val progress by animateFloatAsState(
                    targetValue = percent.coerceIn(0, 100) / 100f,
                    animationSpec = tween(500),
                    label = "reviewBar"
                )
                Box(
                    Modifier.fillMaxWidth().height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress).fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colors.primary)
                    )
                }
                val comparison = when {
                    now == null || before == null -> "Belum ada pembanding dari $unit lalu"
                    now > before -> "▲ Naik ${now - before} poin dari $unit lalu"
                    now < before -> "▼ Turun ${before - now} poin dari $unit lalu"
                    else -> "Sama dengan $unit lalu"
                }
                Text(comparison, style = MaterialTheme.typography.bodySmall, color = muted)
                best?.let {
                    Text("⭐ Paling konsisten: ${it.name}", style = MaterialTheme.typography.bodyMedium)
                }
                if (!week) {
                    val streak = remember(start, end, habits, done, frozen) {
                        HabitStats.longestStreakInRange(start, end, habits, done, frozen)
                    }
                    Text("🔥 Streak terpanjang: $streak hari", style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Nilai sekali ketuk.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Rasanya bagaimana?" + (rating?.let { " ${moods[it - 1].second}" } ?: ""),
                    style = MaterialTheme.typography.titleSmall
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    moods.forEachIndexed { i, (emoji, label) ->
                        val score = i + 1
                        val isSelected = rating == score
                        val bounce = remember { Animatable(1f) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) colors.primaryContainer else colors.surfaceVariant)
                                .clickable {
                                    rating = if (isSelected) null else score
                                    ReviewStore.put(context, "$key|rating", rating?.toString() ?: "")
                                    scope.launch {
                                        bounce.snapTo(0.6f)
                                        bounce.animateTo(
                                            1f,
                                            spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                                .semantics {
                                    contentDescription = label
                                    selected = isSelected
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                emoji,
                                fontSize = if (isSelected) 26.sp else 20.sp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = bounce.value
                                    scaleY = bounce.value
                                    rotationZ = (1f - bounce.value) * 30f
                                }
                            )
                        }
                    }
                }
            }

            // Satu fokus saja, bisa diisi lewat saran.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { saveNote(it) },
                    label = { Text("Fokus $unit depan") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                        .onFocusChanged { writing = it.isFocused }
                )
                if (writing) {
                    Button(
                        onClick = { focusManager.clearFocus() },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Selesai") }
                }
                if (note.isEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { text ->
                            Text(
                                text,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.surfaceVariant)
                                    .clickable { saveNote(text) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { showHistory = !showHistory }, enabled = history.isNotEmpty()) {
                    Text(if (showHistory) "Tutup riwayat" else "Riwayat (${history.size})")
                }
                TextButton(onClick = {
                    val text = buildString {
                        appendLine("Progres $unit ini (${s.title}): $percent%")
                        appendLine("${s.doneTotal} dari ${s.possibleTotal} centang selesai.")
                        rating?.let { appendLine("Rasanya: ${moods[it - 1].first} ${moods[it - 1].second}") }
                        best?.let { appendLine("Paling konsisten: ${it.name}") }
                        if (note.isNotBlank()) appendLine("Fokus $unit depan: $note")
                        append("— My Little Progress")
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, "Bagikan ringkasan"))
                }) { Text("Bagikan") }
            }

            if (showHistory) {
                history.take(8).forEach { e ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            periodLabel(e) + (e.rating?.let { "  ${moods[it - 1].first}" } ?: ""),
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (e.note.isNotBlank()) {
                            Text(e.note, style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
            }
        }
    }
}
