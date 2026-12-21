package com.mylittleprogress.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mylittleprogress.HabitStat

private val presetCategories = listOf("Kesehatan", "Ibadah", "Belajar", "Kerja", "Keluarga")

/** Isian kategori di dialog tambah dan ubah, lengkap dengan pilihan cepat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryField(
    value: String,
    existing: List<String>,
    onChange: (String) -> Unit
) {
    val suggestions = (existing + presetCategories).distinctBy { it.lowercase() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.take(16)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Kategori (opsional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { name ->
                val selected = value.trim().equals(name, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onChange(if (selected) "" else name) },
                    label = { Text(name) }
                )
            }
        }
    }
}

/** Baris penyaring di tab Hari Ini. [selected] kosong berarti tampilkan semua. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryChips(
    categories: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected.isEmpty(),
            onClick = { onSelect("") },
            label = { Text("Semua") }
        )
        categories.forEach { name ->
            FilterChip(
                selected = name == selected,
                onClick = { onSelect(if (name == selected) "" else name) },
                label = { Text(name) }
            )
        }
    }
}

/** Ringkasan progres per kategori. Tidak tampil bila belum ada kebiasaan berkategori. */
@Composable
fun CategoryStatsCard(stats: List<HabitStat>) {
    if (stats.none { it.category.isNotBlank() }) return
    val groups = stats
        .groupBy { it.category.ifBlank { "Tanpa kategori" } }
        .map { (name, list) ->
            Triple(name, list.sumOf { it.days }, list.sumOf { it.daysElapsed })
        }
        .sortedByDescending { (_, days, elapsed) ->
            if (elapsed > 0) days.toFloat() / elapsed else 0f
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Per kategori", fontWeight = FontWeight.Bold)
            groups.forEach { (name, days, elapsed) ->
                val ratio = if (elapsed > 0) (days.toFloat() / elapsed).coerceIn(0f, 1f) else 0f
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${(ratio * 100).toInt()}% \u00B7 $days/$elapsed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    SmoothProgressBar(progress = ratio)
                }
            }
        }
    }
}
