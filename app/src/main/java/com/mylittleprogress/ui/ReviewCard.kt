package com.mylittleprogress.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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

// Tulisan evaluasi. Disimpan terpisah dari catatan harian.
object ReviewStore {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reviews", Context.MODE_PRIVATE)

    fun get(c: Context, key: String): String = prefs(c).getString(key, "") ?: ""

    fun put(c: Context, key: String, text: String) {
        prefs(c).edit().putString(key, text).apply()
    }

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
    val done = completions.toSet()

    val previousStart = if (week) start.minusWeeks(1) else start.minusMonths(1)
    val now = percentOf(start, if (end.isAfter(today)) today else end, habits, done)
    val before = percentOf(previousStart, start.minusDays(1), habits, done)
    val unit = if (week) "minggu" else "bulan"
    val key = (if (week) "W-" else "M-") + start

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(if (week) "Evaluasi mingguan" else "Evaluasi bulanan", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (now != null && before != null) {
                val diff = now - before
                Text(
                    when {
                        diff > 0 -> "Naik $diff poin dari $unit sebelumnya ($before% → $now%)."
                        diff < 0 -> "Turun ${-diff} poin dari $unit sebelumnya ($before% → $now%)."
                        else -> "Sama dengan $unit sebelumnya ($now%)."
                    }
                )
            } else {
                Text("Belum ada pembanding dari $unit sebelumnya.")
            }

            val best = s.habitStats.maxByOrNull { it.days.toFloat() / it.daysElapsed }
            val worst = s.habitStats.minByOrNull { it.days.toFloat() / it.daysElapsed }
            if (best != null && best.days > 0) {
                Text("Paling konsisten: ${best.name} (${best.days}/${best.daysElapsed})")
            }
            if (worst != null && worst.days < worst.daysElapsed) {
                Text("Paling sering bolong: ${worst.name} (${worst.days}/${worst.daysElapsed})")
            }
            if (!week) {
                Text("Streak terpanjang bulan ini: ${longestStreak(start, end, habits, done)} hari")
            }

            if (week) {
                ReviewField("$key|plan", "Rencana untuk minggu berikutnya")
            } else {
                ReviewField("$key|good", "Apa yang membaik?")
                ReviewField("$key|change", "Apa yang mau diubah?")
            }

            TextButton(
                onClick = {
                    val label = if (week) "minggu" else "bulan"
                    val text = buildString {
                        appendLine("Progres $label ini (${s.title}): ${s.percent}%")
                        appendLine("${s.doneTotal} dari ${s.possibleTotal} centang selesai.")
                        if (now != null && before != null) {
                            val d = now - before
                            when {
                                d > 0 -> appendLine("Naik $d poin dari $unit sebelumnya.")
                                d < 0 -> appendLine("Turun ${-d} poin dari $unit sebelumnya.")
                                else -> appendLine("Sama dengan $unit sebelumnya.")
                            }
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
                },
                modifier = Modifier.padding(top = 4.dp)
            ) { Text("Bagikan ringkasan") }
        }
    }
}

// Tersimpan otomatis saat diketik.
@Composable
private fun ReviewField(key: String, label: String) {
    val context = LocalContext.current
    var text by remember(key) { mutableStateOf(ReviewStore.get(context, key)) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.take(300)
            ReviewStore.put(context, key, text)
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}
