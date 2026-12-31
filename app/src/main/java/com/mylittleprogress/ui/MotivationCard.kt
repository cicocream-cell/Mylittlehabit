package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.Motivation
import java.time.LocalDate

object QuoteStore {
    private const val FILE = "custom_quotes"
    private const val KEY = "items"

    fun load(context: Context): List<String> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        return raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun save(context: Context, items: List<String>) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, items.joinToString(System.lineSeparator()))
            .apply()
    }
}

@Composable
fun MotivationCard(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    streakBroken: Boolean = false
) {
    val context = LocalContext.current
    val habitVm: HabitViewModel = viewModel()
    val streaks by habitVm.streaks.collectAsStateWithLifecycle()
    var mine by remember { mutableStateOf(QuoteStore.load(context)) }
    var editing by remember { mutableStateOf(false) }

    val broken = streakBroken || (streaks.isNotEmpty() && streaks.values.none { it > 0 })
    val mood = Motivation.moodFor(done, total, broken)
    val day = LocalDate.now().toEpochDay()

    val text = if (mine.isNotEmpty() && day % 2L == 0L) {
        mine[(day.div(2L) % mine.size).toInt()]
    } else {
        Motivation.quote(mood, LocalDate.now())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth().flipIn(0)
                .clickable { editing = true },
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Kutipan hari ini",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                    )
                    Text(
                        text = "Ubah",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        var showNote by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        androidx.compose.material3.TextButton(onClick = { showNote = !showNote }) {
            Text(if (showNote) "Tutup catatan \u25B4" else "Catatan hari ini \u25BE")
        }
        androidx.compose.animation.AnimatedVisibility(visible = showNote) {
            NoteCard()
        }
    }

    if (editing) {
        var draft by remember { mutableStateOf(mine.joinToString(System.lineSeparator())) }

        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Kutipanku") },
            text = {
                Column {
                    Text(
                        "Satu kutipan per baris, maksimal 10 baris. Kutipanmu akan muncul selang-seling dengan kutipan bawaan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(1100) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        label = { Text("Tulis di sini") },
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleaned = draft.lines()
                        .map { it.trim().take(100) }
                        .filter { it.isNotEmpty() }
                        .take(10)
                    QuoteStore.save(context, cleaned)
                    mine = cleaned
                    editing = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Batal") }
            }
        )
    }
}
