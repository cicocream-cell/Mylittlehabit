package com.mylittleprogress.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.mylittleprogress.data.DayNoteEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NoteCard(modifier: Modifier = Modifier) {
    val vm: NoteViewModel = viewModel()
    val date = LocalDate.now().toString()
    val noteFlow = remember(date) { vm.noteFor(date) }
    val saved by noteFlow.collectAsStateWithLifecycle(initialValue = null)
    val recent by vm.recent.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    val savedText = saved ?: ""

    Card(
        modifier = modifier
            .fillMaxWidth()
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
            date = date,
            savedText = savedText,
            recent = recent,
            onSave = { vm.save(date, it) },
            onClose = { open = false }
        )
    }
}

@Composable
private fun NoteDialog(
    date: String,
    savedText: String,
    recent: List<DayNoteEntity>,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    var draft by rememberSaveable(savedText) { mutableStateOf(savedText) }
    val format = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"))
    val older = recent.filter { it.date != date }.take(5)

    AlertDialog(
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
                    older.forEach { n ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            LocalDate.parse(n.date).format(format),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(n.text)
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
