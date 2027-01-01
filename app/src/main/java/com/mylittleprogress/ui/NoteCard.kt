package com.mylittleprogress.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mylittleprogress.NoteViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NoteCard(modifier: Modifier = Modifier) {
    val vm: NoteViewModel = viewModel()
    val date = LocalDate.now().toString()
    val notes by vm.notes.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    val savedText = notes[date] ?: ""
    var showAll by rememberSaveable { mutableStateOf(false) }
    val older = notes.entries
        .filter { it.key != date && runCatching { LocalDate.parse(it.key) }.isSuccess }
        .sortedByDescending { it.key }
        .map { Pair(it.key, it.value) }

    Card(
        modifier = modifier
            .fillMaxWidth().flipIn(0)
            .clickable { open = true },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Catatan hari ini", fontWeight = FontWeight.Bold)
            Text(
                if (savedText.isEmpty()) "Ketuk untuk menulis satu-dua kalimat." else savedText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (open) {
        NoteDialog(
            savedText = savedText,
            older = older,
            onSave = { vm.save(date, it) },
            onShowAll = {
                open = false
                showAll = true
            },
            onClose = { open = false }
        )
    }

    if (showAll) {
        NoteHistoryDialog(older = older, onClose = { showAll = false })
    }
}

// Semua catatan lama, terbaru di atas. Daftar malas supaya tetap ringan walau sudah banyak.
@Composable
private fun NoteHistoryDialog(older: List<Pair<String, String>>, onClose: () -> Unit) {
    val format = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

    GlassAlert(
        onDismissRequest = onClose,
        title = { Text("Semua catatan") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(older) { item ->
                    NoteItem(LocalDate.parse(item.first).format(format), item.second)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Tutup") }
        }
    )
}

@Composable
private fun NoteDialog(
    savedText: String,
    older: List<Pair<String, String>>,
    onSave: (String) -> Unit,
    onShowAll: () -> Unit,
    onClose: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf(savedText) }
    val format = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"))

    GlassAlert(
        onDismissRequest = onClose,
        title = { Text("Catatan hari ini") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tulis di sini") },
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    )
                )
                if (older.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Catatan sebelumnya", fontWeight = FontWeight.Bold)
                    older.take(5).forEach { item ->
                        Spacer(Modifier.height(8.dp))
                        NoteItem(LocalDate.parse(item.first).format(format), item.second)
                    }
                    if (older.size > 5) {
                        TextButton(modifier = Modifier.fillMaxWidth(), onClick = {
                            // Simpan ketikan dulu, supaya tidak hilang saat pindah layar.
                            onSave(draft)
                            onShowAll()
                        }) { Text("Lihat semua (${older.size})") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(draft)
                onClose()
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Tutup") }
        }
    )
}

@Composable
private fun NoteItem(date: String, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                date,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
