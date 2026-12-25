package com.mylittleprogress.ui

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.mylittleprogress.data.AppDatabase
import java.time.YearMonth
import com.mylittleprogress.widget.HabitWidgetProvider
import com.mylittleprogress.StreakFreezeStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Switch
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.recordAmount
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Menyimpan catatan refleksi singkat per tanggal di SharedPreferences. */
private object DailyReflection {
    private const val PREFS = "daily_reflections"

    fun load(context: Context, date: LocalDate): String =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(date.toString(), "") ?: ""

    fun save(context: Context, date: LocalDate, text: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val trimmed = text.trim()
        prefs.edit().apply {
            if (trimmed.isEmpty()) remove(date.toString())
            else putString(date.toString(), trimmed)
        }.apply()
    }
}

@Composable
fun DayEditorDialog(date: LocalDate, onClose: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val dao = remember { db.habitDao() }
    val scope = rememberCoroutineScope()
    var reflection by remember(date) { mutableStateOf(DailyReflection.load(context, date)) }
    var frozen by remember(date) { mutableStateOf(StreakFreezeStore.isFrozen(context, date)) }
    var freezeMsg by remember(date) { mutableStateOf<String?>(null) }
    val usedFreeze = StreakFreezeStore.countInMonth(context, YearMonth.from(date))

    val habitsFlow = remember(date) { dao.observeHabits(date.toString()) }
    val habits by habitsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val infoFlow = remember { dao.observeHabitDays("0000-01-01", "9999-12-31") }
    val infos by infoFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val createdByName = HashMap<String, LocalDate>()
    for (info in infos) {
        createdByName[info.name] = Instant.ofEpochMilli(info.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }
    val visible = habits.filter { h ->
        val created = createdByName[h.name]
        created == null || !created.isAfter(date)
    }

    val toggle: (HabitWithToday) -> Unit = { h ->
        scope.launch {
            try {
                if (h.targetValue > 0) {
                    // Kebiasaan bertarget: centang mengisi penuh, batal centang mengosongkan.
                    db.withTransaction {
                        dao.recordAmount(
                            h.id, date.toString(),
                            if (h.doneToday) 0 else h.targetValue, h.targetValue
                        )
                    }
                } else if (h.doneToday) {
                    dao.deleteCompletion(h.id, date.toString())
                } else {
                    dao.insertCompletion(CompletionEntity(h.id, date.toString()))
                }
            } catch (e: Exception) {
                Log.w("DayEditorDialog", "Gagal mengubah centang tanggal $date", e)
            }
            HabitWidgetProvider.refresh(context)
        }
    }

    val saveAndClose = {
        DailyReflection.save(context, date, reflection)
        onClose()
    }

    val title = date.format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
    )

    AlertDialog(
        onDismissRequest = saveAndClose,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (visible.isEmpty()) {
                    Text(
                        "Belum ada kebiasaan pada tanggal ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                visible.forEach { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = h.doneToday,
                                role = Role.Checkbox,
                                onValueChange = { toggle(h) }
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = h.doneToday, onCheckedChange = null)
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(h.name)
                            if (h.targetValue > 0) {
                                val shown = if (h.doneToday && h.todayAmount < h.targetValue) {
                                    h.targetValue
                                } else {
                                    h.todayAmount
                                }
                                Text(
                                    amountLabel(shown, h.targetValue, h.unit),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hari istirahat (Streak Freeze)", style = MaterialTheme.typography.bodyMedium)
                        val remaining = (StreakFreezeStore.MAX_PER_MONTH - usedFreeze).coerceAtLeast(0)
                        Text(
                            freezeMsg ?: "Sisa $remaining dari ${StreakFreezeStore.MAX_PER_MONTH} hari bulan ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = frozen,
                        onCheckedChange = {
                            if (StreakFreezeStore.toggle(context, date)) {
                                frozen = StreakFreezeStore.isFrozen(context, date)
                                freezeMsg = null
                                HabitWidgetProvider.refresh(context)
                            } else {
                                freezeMsg = "Kuota bulan ini sudah habis"
                            }
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { if (it.length <= 300) reflection = it },
                    label = { Text("Refleksi hari ini") },
                    placeholder = { Text("Catatan singkat untuk hari ini...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = saveAndClose) { Text("Selesai") }
        }
    )
}
