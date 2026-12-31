package com.mylittleprogress.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.HabitStat
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.data.CategoryWithCount
import com.mylittleprogress.data.MAX_CATEGORIES
import com.mylittleprogress.data.MAX_CATEGORY_LENGTH
import com.mylittleprogress.data.PALETTE_SIZE

// Delapan warna kategori. Urutannya sama dengan nomor warna yang disimpan di database.
private val categoryPalette = listOf(
    0xFF3F7D58, 0xFF2F6FA3, 0xFF8E5BA8, 0xFFC0762B,
    0xFFB5475A, 0xFF2A9D8F, 0xFF7A8B2E, 0xFF5E6B75
)

private val categoryColorNames = listOf(
    "Hijau", "Biru", "Ungu", "Jingga", "Merah muda", "Toska", "Zaitun", "Abu-abu"
)

fun categoryColor(index: Int): Color =
    Color(categoryPalette[Math.floorMod(index, categoryPalette.size)])

@Composable
fun CategoryDot(color: Color, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

/** Pilihan kategori di dialog tambah dan ubah kebiasaan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPicker(
    selected: String,
    categories: List<CategoryWithCount>,
    onSelect: (String) -> Unit,
    onAddNew: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Kategori", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selected.isEmpty(),
                onClick = { onSelect("") },
                label = { Text("Tanpa") }
            )
            categories.forEach { c ->
                FilterChip(
                    selected = c.name == selected,
                    onClick = { onSelect(c.name) },
                    label = { Text(c.name) },
                    leadingIcon = { CategoryDot(categoryColor(c.colorIndex)) }
                )
            }
            FilterChip(
                selected = false,
                onClick = onAddNew,
                label = { Text("+ Baru") }
            )
        }
    }
}

/** Baris penyaring di tab Hari Ini. [selected] kosong berarti tampilkan semua. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryChips(
    categories: List<CategoryWithCount>,
    selected: String,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selected.isEmpty(),
            onClick = { onSelect("") },
            label = { Text("Semua") }
        )
        categories.forEach { c ->
            FilterChip(
                selected = c.name == selected,
                onClick = { onSelect(if (c.name == selected) "" else c.name) },
                label = { Text(c.name) },
                leadingIcon = { CategoryDot(categoryColor(c.colorIndex)) }
            )
        }
        if (selected.isNotEmpty()) {
            TextButton(onClick = onManage) { Text("Ubah") }
        }
    }
}

@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        (0 until PALETTE_SIZE).chunked(4).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { i ->
                    val isSelected = i == selected
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(categoryColor(i))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(i) }
                            )
                            .semantics { contentDescription = "Warna ${categoryColorNames[i]}" },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) Text("\u2713", color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Dialog untuk membuat atau mengubah kategori: nama dan warna.
 * [onDelete] null berarti kategori baru (tidak ada tombol hapus).
 */
@Composable
fun CategoryEditDialog(
    title: String,
    initialName: String,
    initialColor: Int,
    habitCount: Int,
    error: String?,
    onClearError: () -> Unit,
    onSave: (name: String, colorIndex: Int) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableIntStateOf(initialColor) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            onClearError()
            onDismiss()
        },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(MAX_CATEGORY_LENGTH)
                        onClearError()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nama kategori") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { Text(error ?: "${name.length}/$MAX_CATEGORY_LENGTH") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Text("Warna", style = MaterialTheme.typography.labelLarge)
                ColorPicker(selected = color, onSelect = { color = it })
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Hapus kategori", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, color) },
                enabled = name.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = {
                onClearError()
                onDismiss()
            }) { Text("Batal") }
        }
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus kategori?") },
            text = {
                Text(
                    if (habitCount > 0) {
                        "$habitCount kebiasaan di \u201C$initialName\u201D akan menjadi tanpa kategori. Kebiasaannya tidak ikut terhapus."
                    } else {
                        "Kategori \u201C$initialName\u201D akan dihapus."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}

/** Kartu pengelola kategori di tab Pengaturan: tambah, ubah, hapus, dan atur urutan. */
@Composable
fun CategoryCard(vm: HabitViewModel, modifier: Modifier = Modifier) {
    val list by vm.categoryList.collectAsStateWithLifecycle()
    val error by vm.categoryError.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CategoryWithCount?>(null) }

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Kategori", fontWeight = FontWeight.Bold)
                    Text(
                        "Kelompokkan kebiasaan supaya lebih rapi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        vm.clearCategoryError()
                        adding = true
                    },
                    enabled = list.size < MAX_CATEGORIES
                ) { Text("+ Tambah") }
            }

            if (list.isEmpty()) {
                Text(
                    "Belum ada kategori. Ketuk Tambah untuk membuat yang pertama, misalnya Kesehatan atau Belajar.",
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(Modifier.height(4.dp))
                list.forEachIndexed { index, c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = "Ubah ${c.name}") {
                                vm.clearCategoryError()
                                editing = c
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryDot(categoryColor(c.colorIndex), size = 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                c.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (c.habitCount == 0) "Belum dipakai" else "${c.habitCount} kebiasaan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { vm.moveCategory(c.id, -1) },
                            enabled = index > 0,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(44.dp)
                                .semantics { contentDescription = "Naikkan ${c.name}" }
                        ) { Text("\u25B2") }
                        TextButton(
                            onClick = { vm.moveCategory(c.id, 1) },
                            enabled = index < list.lastIndex,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(44.dp)
                                .semantics { contentDescription = "Turunkan ${c.name}" }
                        ) { Text("\u25BC") }
                    }
                    if (index < list.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }

    if (adding) {
        CategoryEditDialog(
            title = "Kategori baru",
            initialName = "",
            initialColor = list.size % PALETTE_SIZE,
            habitCount = 0,
            error = error,
            onClearError = { vm.clearCategoryError() },
            onSave = { name, color -> vm.addCategory(name, color) { adding = false } },
            onDelete = null,
            onDismiss = { adding = false }
        )
    }

    editing?.let { c ->
        CategoryEditDialog(
            title = "Ubah kategori",
            initialName = c.name,
            initialColor = c.colorIndex,
            habitCount = c.habitCount,
            error = error,
            onClearError = { vm.clearCategoryError() },
            onSave = { name, color -> vm.updateCategory(c.id, name, color) { editing = null } },
            onDelete = { vm.deleteCategory(c.id) { editing = null } },
            onDismiss = { editing = null }
        )
    }
}

/** Ringkasan progres per kategori. Tidak tampil bila belum ada kebiasaan berkategori. */
@Composable
fun CategoryStatsCard(stats: List<HabitStat>, colors: Map<String, Int>) {
    if (stats.none { it.category.isNotBlank() }) return
    val groups = stats
        .groupBy { it.category }
        .map { (name, list) ->
            Triple(name, list.sumOf { it.days }, list.sumOf { it.daysElapsed })
        }
        .sortedByDescending { (_, days, elapsed) ->
            if (elapsed > 0) days.toFloat() / elapsed else 0f
        }

    Card(
        modifier = Modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Per kategori", fontWeight = FontWeight.Bold)
            groups.forEach { (name, days, elapsed) ->
                val ratio = if (elapsed > 0) (days.toFloat() / elapsed).coerceIn(0f, 1f) else 0f
                val colorIndex = colors[name]
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (colorIndex != null) {
                            CategoryDot(categoryColor(colorIndex))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            name.ifBlank { "Tanpa kategori" },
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
