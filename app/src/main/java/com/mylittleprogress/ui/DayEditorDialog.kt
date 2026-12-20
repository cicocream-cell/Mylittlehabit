package com.mylittleprogress.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.HabitWithToday
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DayEditorDialog(date: LocalDate, onClose: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).habitDao() }
    val scope = rememberCoroutineScope()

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
                if (h.doneToday) {
                    dao.deleteCompletion(h.id, date.toString())
                } else {
                    dao.insertCompletion(CompletionEntity(h.id, date.toString()))
                }
            } catch (e: Exception) {
                // Gagal menyimpan, abaikan agar tidak crash.
            }
        }
    }

    val title = date.format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
    )

    AlertDialog(
        onDismissRequest = onClose,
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
                        Text(h.name, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Selesai") }
        }
    )
}
