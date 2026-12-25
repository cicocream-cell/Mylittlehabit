package com.mylittleprogress.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

private data class ReviewHistoryEntry(
    val periodKey: String,
    val isWeek: Boolean,
    val date: LocalDate,
    val rating: Int?,
    val notes: List<Pair<String, String>>
)

private fun scheduled(mask: Int, d: LocalDate) = mask and (1 shl (d.dayOfWeek.value - 1)) != 0

// Persentase centang pada satu rentang; null bila tidak ada jadwal.
private fun percentOf(
    start: LocalDate, end: LocalDate, habits: List<HabitInfo>, done: Set<HabitDate>
): Int? {
    var due = 0
    var checked = 0
    for (h in habits) {
        val created = Instant.ofEpochMilli(h.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
        var d = if (created.isAfter(start)) created else start
        while (!d.isAfter(end)) {
            if (scheduled(h.daysMask, d)) {
                due++
                if (HabitDate(h.id, d.toString()) in done) checked++
            }
            d = d.plusDays(1)
        }
    }
    return if (due == 0) null else checked * 100 / due
}

// Centang terjadwal berturut-turut paling panjang di dalam satu rentang.
private fun longestStreak(
    start: LocalDate, end: LocalDate, habits: List<HabitInfo>, done: Set<HabitDate>
): Int {
    var best = 0
    for (h in habits) {
        var run = 0
        var d = start
        while (!d.isAfter(end)) {
            if (scheduled(h.daysMask, d)) {
                run = if (HabitDate(h.id, d.toString()) in done) run + 1 else 0
                if (run > best) best = run
            }
            d = d.plusDays(1)
        }
    }
    return best
}

private fun parseReviewHistory(entries: Map<String, String>, currentKey: String): List<ReviewHistoryEntry> {
    val grouped = mutableMapOf<String, MutableMap<String, String>>()
    for ((rawKey, value) in entries) {
        val sep = rawKey.indexOf('|')
        if (sep <= 0) continue
        val periodKey = rawKey.substring(0, sep)
        val field = rawKey.substring(sep + 1)
        if (periodKey == currentKey) continue
        grouped.getOrPut(periodKey) { mutableMapOf() }[field] = value
    }

    val fieldLabels = mapOf(
        "plan" to "Rencana berikutnya",
        "good" to "Yang membaik",
        "change" to "Yang mau diubah"
    )

    return grouped.mapNotNull { (periodKey, fields) ->
        val isWeek = periodKey.startsWith("W-")
        val isMonth = periodKey.startsWith("M-")
        if (!isWeek && !isMonth) return@mapNotNull null
        val date = runCatching { LocalDate.parse(periodKey.drop(2)) }.getOrNull() ?: return@mapNotNull null
        val rating = fields["rating"]?.toIntOrNull()?.takeIf { it in 1..5 }
        val notes = fields.entries
            .filter { it.key != "rating" && it.value.isNotBlank() }
            .map { (fieldLabels[it.key] ?: "Catatan") to it.value }
        if (rating == null && notes.isEmpty()) return@mapNotNull null
        ReviewHistoryEntry(
            periodKey = periodKey,
            isWeek = isWeek,
            date = date,
            rating = rating,
            notes = notes
        )
    }.sortedByDescending { it.date }
}

private fun formatPeriodLabel(entry: ReviewHistoryEntry): String {
    val locale = Locale("id", "ID")
    return if (entry.isWeek) {
        "Minggu ${entry.date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))}"
    } else {
        "Bulan ${entry.date.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))}"
    }
}

@Composable
fun ReviewCard(s: ProgressState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).habitDao() }
    val habits by remember { dao.observeHabitInfos() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val completions by remember { dao.observeAllCompletions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val week = s.period == Period.WEEK
    val start = s.cells.first().date
    val end = s.cells.last().date
    val today = LocalDate.now()
    val done = remember(completions) { completions.toSet() }

    val previousStart = if (week) start.minusWeeks(1) else start.minusMonths(1)
    val now = remember(start, end, today, habits, done) {
        percentOf(start, if (end.isAfter(today)) today else end, habits, done)
    }
    val before = remember(previousStart, start, habits, done) {
        percentOf(previousStart, start.minusDays(1), habits, done)
    }
    val unit = if (week) "minggu" else "bulan"
    val unitCap = if (week) "Minggu" else "Bulan"
    val key = (if (week) "W-" else "M-") + start

    var rating by remember(key) {
        mutableStateOf(ReviewStore.get(context, "$key|rating").toIntOrNull()?.takeIf { it in 1..5 })
    }
    var showHistory by remember(key) { mutableStateOf(false) }
    val history = remember(key, showHistory) {
        parseReviewHistory(ReviewStore.allEntries(context), currentKey = key)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (week) "Evaluasi mingguan" else "Evaluasi bulanan",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                if (now != null && before != null) {
                    val diff = now - before
                    val badgeBg = when {
                        diff > 0 -> MaterialTheme.colorScheme.primaryContainer
                        diff < 0 -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val badgeFg = when {
                        diff > 0 -> MaterialTheme.colorScheme.onPrimaryContainer
                        diff < 0 -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val badgeText = when {
                        diff > 0 -> "+$diff poin"
                        diff < 0 -> "$diff poin"
                        else -> "Stabil"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }
                }
            }

            if (now != null && before != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComparisonBarRow(
                        label = "$unitCap lalu",
                        percent = before,
                        isCurrent = false
                    )
                    ComparisonBarRow(
                        label = "$unitCap ini",
                        percent = now,
                        isCurrent = true
                    )
                }
            } else {
                Text(
                    "Belum ada data pembanding dari $unit sebelumnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!week) {
                val streak = remember(start, end, habits, done) {
                    longestStreak(start, end, habits, done)
                }
                Text(
                    "Streak terpanjang bulan ini: $streak hari",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Nilai $unit ini",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { score ->
                        val selected = rating == score
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                                .border(
                                    width = if (selected) 0.dp else 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    val next = if (selected) null else score
                                    rating = next
                                    ReviewStore.put(context, "$key|rating", next?.toString() ?: "")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$score",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (week) {
                ReviewField("$key|plan", "Rencana untuk minggu berikutnya")
            } else {
                ReviewField("$key|good", "Apa yang membaik?")
                ReviewField("$key|change", "Apa yang mau diubah?")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (history.isNotEmpty()) {
                    TextButton(onClick = { showHistory = !showHistory }) {
                        Text(
                            if (showHistory) "Tutup riwayat"
                            else "Riwayat evaluasi (${history.size})"
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                TextButton(
                    onClick = {
                        val activeStats = s.habitStats.filter { it.daysElapsed > 0 }
                        val best = activeStats.maxByOrNull { it.days.toFloat() / it.daysElapsed }
                        val text = buildString {
                            appendLine("Progres $unit ini (${s.title}): ${s.percent}%")
                            appendLine("${s.doneTotal} dari ${s.possibleTotal} centang selesai.")
                            if (now != null && before != null) {
                                val d = now - before
                                when {
                                    d > 0 -> appendLine("Naik $d poin dari $unit sebelumnya.")
                                    d < 0 -> appendLine("Turun ${-d} poin dari $unit sebelumnya.")
                                    else -> appendLine("Sama dengan $unit sebelumnya.")
                                }
                            }
                            if (rating != null) {
                                appendLine("Skor evaluasi: $rating/5")
                            }
                            if (best != null && best.days > 0) {
                                appendLine("Paling konsisten: ${best.name} (${best.days}/${best.daysElapsed})")
                            }
                            append("— My Little Progress")
                        }
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(send, "Bagikan ringkasan"))
                    }
                ) {
                    Text("Bagikan ringkasan")
                }
            }

            if (showHistory && history.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    history.take(8).forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    formatPeriodLabel(entry),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                entry.rating?.let { r ->
                                    Text(
                                        "Skor $r/5",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            entry.notes.forEach { (label, body) ->
                                Text(
                                    "$label: $body",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    percent: Int,
    isCurrent: Boolean
) {
    val target = (percent.coerceIn(0, 100) / 100f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 500),
        label = "reviewBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                "$percent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isCurrent) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                    )
            )
        }
    }
}

// Tersimpan otomatis saat diketik.
@Composable
private fun ReviewField(key: String, label: String) {
    val context = LocalContext.current
    var text by remember(key) { mutableStateOf(ReviewStore.get(context, key)) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it.take(300)
                ReviewStore.put(context, key, text)
            },
            label = { Text(label) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Tersimpan otomatis",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
            Text(
                "${text.length}/300",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}
