package com.mylittleprogress.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mylittleprogress.data.MAX_TARGET

/** Langkah tombol + dan − menurut besar target, supaya tidak perlu terlalu banyak ketukan. */
fun stepFor(target: Int): Int = when {
    target <= 20 -> 1
    target <= 60 -> 5
    target <= 150 -> 10
    target <= 600 -> 50
    else -> 100
}

/** Contoh: "3 / 8 gelas". */
fun amountLabel(amount: Int, target: Int, unit: String): String {
    val base = "$amount / $target"
    return if (unit.isBlank()) base else "$base $unit"
}

/**
 * Isian target di dialog tambah dan ubah kebiasaan.
 * Melaporkan target 0 saat dimatikan, dan -1 saat dinyalakan tapi angkanya belum valid.
 */
@Composable
fun TargetField(
    key: Any,
    target: Int,
    unit: String,
    onChange: (target: Int, unit: String) -> Unit
) {
    var enabled by rememberSaveable(key) { mutableStateOf(target > 0) }
    var amountText by rememberSaveable(key) { mutableStateOf(if (target > 0) target.toString() else "") }
    var unitText by rememberSaveable(key) { mutableStateOf(unit) }

    val report = {
        val value = if (!enabled) {
            0
        } else {
            amountText.toIntOrNull()?.takeIf { it in 1..MAX_TARGET } ?: -1
        }
        onChange(value, unitText.trim())
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    role = Role.Switch,
                    onValueChange = {
                        enabled = it
                        report()
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Target angka", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Misalnya 8 gelas atau 20 menit. Selesai otomatis saat target tercapai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
        if (enabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it in '0'..'9' }.take(5)
                        report()
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Target") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = unitText,
                    onValueChange = {
                        unitText = it.take(12)
                        report()
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Satuan") },
                    singleLine = true
                )
            }
        }
    }
}

/** Bilah progres, jumlah hari ini, dan tombol tambah atau kurang untuk kebiasaan bertarget. */
@Composable
fun TargetProgress(
    name: String,
    target: Int,
    unit: String,
    amount: Int,
    done: Boolean,
    onAdd: (Int) -> Unit,
    onSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Kebiasaan yang sudah selesai sebelum diberi target dianggap penuh.
    val shown = if (done && amount < target) target else amount
    val step = stepFor(target)
    var editing by remember { mutableStateOf(false) }

    Column(modifier.padding(top = 4.dp)) {
        LinearProgressIndicator(
            progress = { (shown.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                amountLabel(shown, target, unit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClickLabel = "Isi jumlah $name") { editing = true }
                    .padding(vertical = 14.dp)
            )
            TextButton(
                onClick = { onAdd(-step) },
                enabled = shown > 0,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.semantics { contentDescription = "Kurangi $name" }
            ) { Text("\u2212$step") }
            TextButton(
                onClick = { onAdd(step) },
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.semantics { contentDescription = "Tambah $name" }
            ) { Text("+$step") }
        }
    }

    if (editing) {
        var text by remember { mutableStateOf(shown.toString()) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(name) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw -> text = raw.filter { it in '0'..'9' }.take(5) },
                    label = {
                        Text(if (unit.isBlank()) "Jumlah hari ini" else "Jumlah hari ini ($unit)")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSet(text.toIntOrNull() ?: 0)
                    editing = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Batal") } }
        )
    }
}
