package com.mylittleprogress.ui

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.DayCell
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.PALETTE_SIZE
import java.time.LocalDate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

private val Track: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant
private val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitScreen(vm: HabitViewModel) {
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val overview by vm.overview.collectAsStateWithLifecycle()

    Scaffold(containerColor = Color.Transparent) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                "My Little Progress",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            )
            overview?.let { ov ->
                Spacer(Modifier.height(4.dp))
                RankChip(Ranks.rankFor(Ranks.points(ov))) {
                    scope.launch { pager.animateScrollToPage(1) }
                }
            }
            Spacer(Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = pager.currentPage,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf("Hari ini", "Progres", "Atur").forEachIndexed { i, label ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        text = { Text(label) }
                    )
                }
            }

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                pageSpacing = 20.dp
            ) { page ->
                when (page) {
                    0 -> TodayTab(vm, Modifier.fillMaxSize())
                    1 -> ProgressPage(vm, Modifier.fillMaxSize())
                    else -> SettingsTab(vm, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun ProgressPage(vm: HabitViewModel, modifier: Modifier = Modifier) {
    var monthly by rememberSaveable { mutableStateOf(false) }

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            listOf(false to "Minggu", true to "Bulan").forEach { (value, label) ->
                TextButton(onClick = { monthly = value }) {
                    Text(
                        label,
                        fontWeight = if (monthly == value) FontWeight.Bold else FontWeight.Normal,
                        color = if (monthly == value) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        ProgressTab(vm, if (monthly) Period.MONTH else Period.WEEK, Modifier.weight(1f))
    }
}

@Composable
private fun SettingsTab(vm: HabitViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsLabel("Kategori")
        CategoryCard(vm)
        SettingsLabel("Pengingat")
        ReminderCard()
        SettingsLabel("Keamanan")
        LockCard()
        SettingsLabel("Aksesibilitas")
        AccessibilityCard()
        SettingsLabel("Data")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Cadangan data", fontWeight = FontWeight.Bold)
                BackupCard(Modifier.padding(top = 4.dp))
            }
        }
        SettingsLabel("Tentang")
        AboutCard()
        Spacer(Modifier.height(8.dp))
    }
}

// Tab Hari ini

@Composable
private fun TodayTab(vm: HabitViewModel, modifier: Modifier = Modifier) {
    val allToday by vm.todayHabits.collectAsStateWithLifecycle()
    val allOther by vm.otherHabits.collectAsStateWithLifecycle()
    val categoryList by vm.categoryList.collectAsStateWithLifecycle()
    val categoryColors by vm.categoryColors.collectAsStateWithLifecycle()
    val categoryError by vm.categoryError.collectAsStateWithLifecycle()
    // Penyaring hanya menampilkan kategori yang dipakai minimal satu kebiasaan.
    val usedCategories = remember(categoryList) { categoryList.filter { it.habitCount > 0 } }
    var filter by rememberSaveable { mutableStateOf("") }
    var managingCategory by remember { mutableStateOf(false) }
    // Penyaring yang kategorinya sudah tidak dipakai otomatis kembali ke "Semua".
    val activeFilter = if (usedCategories.any { it.name == filter }) filter else ""
    val habits = remember(allToday, activeFilter) {
        if (activeFilter.isEmpty()) allToday else allToday.filter { it.category == activeFilter }
    }
    val otherHabits = remember(allOther, activeFilter) {
        if (activeFilter.isEmpty()) allOther else allOther.filter { it.category == activeFilter }
    }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    var addMask by rememberSaveable { mutableIntStateOf(ALL_DAYS) }
    var addRemind by rememberSaveable { mutableIntStateOf(-1) }
    var addTarget by rememberSaveable { mutableIntStateOf(0) }
    var addUnit by rememberSaveable { mutableStateOf("") }
    var addCategory by rememberSaveable { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<HabitWithToday?>(null) }
    var toEdit by remember { mutableStateOf<HabitWithToday?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }

    val closeAdd = {
        adding = false
        text = ""
        noteText = ""
        addMask = ALL_DAYS
        addRemind = -1
        addTarget = 0
        addUnit = ""
        addCategory = ""
        vm.clearError()
    }
    val submit = {
        vm.addHabit(
            text,
            daysMask = addMask,
            note = noteText,
            remindAt = addRemind,
            targetValue = addTarget,
            unit = addUnit,
            category = addCategory
        ) { closeAdd() }
    }

    val listState = rememberLazyListState()
    val reorder = remember(listState) { ReorderState(listState) }
    val haptic = LocalHapticFeedback.current
    val latestToday by rememberUpdatedState(habits)
    val latestOther by rememberUpdatedState(otherHabits)
    val shownToday = reorder.displayed(0, habits)
    val shownOther = reorder.displayed(1, otherHabits)

    // Urutan sementara dilepas setelah urutan baru muncul dari database (atau setelah jeda singkat).
    LaunchedEffect(reorder.order, reorder.draggingId, habits, otherHabits) {
        val o = reorder.order ?: return@LaunchedEffect
        if (reorder.draggingId != null) return@LaunchedEffect
        val dbIds = (if (reorder.section == 0) habits else otherHabits).map { it.id }
        if (dbIds == o) {
            reorder.clear()
        } else {
            delay(1500)
            reorder.clear()
        }
    }

    // Tekan lama lalu geser ke atas atau bawah untuk mengurutkan. sec: 0 = hari ini, 1 = bukan jadwal hari ini.
    val rowModifier: (Long, Int) -> Modifier = { id, sec ->
        val isDragging = reorder.draggingId == id
        Modifier
            .zIndex(if (isDragging) 1f else 0f)
            .pointerInput(id, sec) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val shown = if (sec == 0) {
                            reorder.displayed(0, latestToday)
                        } else {
                            reorder.displayed(1, latestOther)
                        }
                        reorder.start(id, sec, shown.map { it.id })
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        reorder.drag(amount.y)
                    },
                    onDragEnd = {
                        val ids = reorder.end()
                        if (ids != null) {
                            vm.reorderSection(ids, if (sec == 0) latestToday else latestOther)
                        }
                    },
                    onDragCancel = { reorder.cancel() }
                )
            }
            .graphicsLayer {
                translationY = reorder.translationFor(id)
                val scale = if (isDragging) 1.03f else 1f
                scaleX = scale
                scaleY = scale
            }
    }

    Box(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MotivationCard(
                    done = allToday.count { it.doneToday },
                    total = allToday.size,
                    modifier = Modifier
                )
            }
            if (usedCategories.isNotEmpty()) {
                item {
                    CategoryChips(
                        categories = usedCategories,
                        selected = activeFilter,
                        onSelect = { filter = it },
                        onManage = { managingCategory = true }
                    )
                }
            }
            if (allToday.isEmpty() && allOther.isEmpty()) {
                item {
                    EmptyState(
                        title = "Mulai dari satu langkah kecil",
                        body = "Tambahkan kebiasaan pertamamu, misalnya minum air atau jalan 10 menit.",
                        actionLabel = "Tambah kebiasaan pertama",
                        onAction = { adding = true }
                    )
                }
            } else if (habits.isEmpty()) {
                item {
                    Text(
                        "Tidak ada kebiasaan terjadwal hari ini. Istirahat dulu.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item {
                    Text(
                        "${habits.count { it.doneToday }} dari ${habits.size} selesai hari ini",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(shownToday, key = { it.id }) { habit ->
                HabitRow(
                    habit = habit,
                    streak = streaks[habit.id] ?: 0,
                    onToggle = { vm.setDone(habit.id, it) },
                    onAddAmount = { vm.addAmount(habit.id, it) },
                    onSetAmount = { vm.setAmount(habit.id, it) },
                    categoryTint = categoryColors[habit.category]?.let { categoryColor(it) },
                    onEdit = {
                        vm.clearEditError()
                        toEdit = habit
                    },
                    onDelete = { toDelete = habit },
                    modifier = rowModifier(habit.id, 0)
                )
            }
            if (otherHabits.isNotEmpty()) {
                item {
                    Text(
                        "Bukan jadwal hari ini",
                        modifier = Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(shownOther, key = { it.id }) { habit ->
                    HabitRow(
                        habit = habit,
                        streak = streaks[habit.id] ?: 0,
                        onToggle = { vm.setDone(habit.id, it) },
                        onAddAmount = { vm.addAmount(habit.id, it) },
                        onSetAmount = { vm.setAmount(habit.id, it) },
                        categoryTint = categoryColors[habit.category]?.let { categoryColor(it) },
                        onEdit = {
                            vm.clearEditError()
                            toEdit = habit
                        },
                        onDelete = { toDelete = habit },
                        modifier = rowModifier(habit.id, 1)
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { adding = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp)
        ) { Text("+ Tambah") }
    }

    if (adding) {
        var creatingForAdd by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { closeAdd() },
            title = { Text("Kebiasaan baru") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it.take(40)
                            vm.clearError()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nama kebiasaan") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        )
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(200) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Catatan (opsional)") },
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                    Text("Hari", style = MaterialTheme.typography.labelLarge)
                    DayPicker(mask = addMask, onChange = { addMask = it })
                    CategoryPicker(
                        selected = addCategory,
                        categories = categoryList,
                        onSelect = { addCategory = it },
                        onAddNew = {
                            vm.clearCategoryError()
                            creatingForAdd = true
                        }
                    )
                    TargetField(
                        key = "add",
                        target = addTarget,
                        unit = addUnit,
                        onChange = { t, u ->
                            addTarget = t
                            addUnit = u
                            vm.clearError()
                        }
                    )
                    ReminderTimeField(minutes = addRemind, onChange = { addRemind = it })
                }
            },
            confirmButton = { TextButton(onClick = { submit() }) { Text("Tambah") } },
            dismissButton = { TextButton(onClick = { closeAdd() }) { Text("Batal") } }
        )
        if (creatingForAdd) {
            CategoryEditDialog(
                title = "Kategori baru",
                initialName = "",
                initialColor = categoryList.size % PALETTE_SIZE,
                habitCount = 0,
                error = categoryError,
                onClearError = { vm.clearCategoryError() },
                onSave = { name, color ->
                    vm.addCategory(name, color) {
                        addCategory = it
                        creatingForAdd = false
                    }
                },
                onDelete = null,
                onDismiss = { creatingForAdd = false }
            )
        }
    }

    val selectedCategory = categoryList.firstOrNull { it.name == activeFilter }
    if (managingCategory && selectedCategory != null) {
        CategoryEditDialog(
            title = "Ubah kategori",
            initialName = selectedCategory.name,
            initialColor = selectedCategory.colorIndex,
            habitCount = selectedCategory.habitCount,
            error = categoryError,
            onClearError = { vm.clearCategoryError() },
            onSave = { name, color ->
                vm.updateCategory(selectedCategory.id, name, color) {
                    filter = it
                    managingCategory = false
                }
            },
            onDelete = {
                vm.deleteCategory(selectedCategory.id) {
                    filter = ""
                    managingCategory = false
                }
            },
            onDismiss = { managingCategory = false }
        )
    }

    toEdit?.let { habit ->
        var newName by remember(habit.id) { mutableStateOf(habit.name) }
        var newNote by remember(habit.id) { mutableStateOf(habit.note) }
        var newMask by remember(habit.id) { mutableIntStateOf(habit.daysMask) }
        var newRemind by remember(habit.id) { mutableIntStateOf(habit.remindAt) }
        var newTarget by remember(habit.id) { mutableIntStateOf(habit.targetValue) }
        var newUnit by remember(habit.id) { mutableStateOf(habit.unit) }
        var newCategory by remember(habit.id) { mutableStateOf(habit.category) }
        var creatingForEdit by remember(habit.id) { mutableStateOf(false) }
        val editError by vm.editError.collectAsStateWithLifecycle()
        val save = {
            vm.editHabit(
                habit.id, newName, newNote, newMask, newRemind,
                targetValue = newTarget, unit = newUnit, category = newCategory
            ) { toEdit = null }
        }

        AlertDialog(
            onDismissRequest = {
                toEdit = null
                vm.clearEditError()
            },
            title = { Text("Ubah kebiasaan") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it.take(40)
                            vm.clearEditError()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nama kebiasaan") },
                        singleLine = true,
                        isError = editError != null,
                        supportingText = editError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        )
                    )
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it.take(200) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Catatan (opsional)") },
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                    Text("Hari", style = MaterialTheme.typography.labelLarge)
                    DayPicker(mask = newMask, onChange = { newMask = it })
                    CategoryPicker(
                        selected = newCategory,
                        categories = categoryList,
                        onSelect = { newCategory = it },
                        onAddNew = {
                            vm.clearCategoryError()
                            creatingForEdit = true
                        }
                    )
                    TargetField(
                        key = habit.id,
                        target = habit.targetValue,
                        unit = habit.unit,
                        onChange = { t, u ->
                            newTarget = t
                            newUnit = u
                            vm.clearEditError()
                        }
                    )
                    ReminderTimeField(minutes = newRemind, onChange = { newRemind = it })
                }
            },
            confirmButton = {
                TextButton(onClick = { save() }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    toEdit = null
                    vm.clearEditError()
                }) { Text("Batal") }
            }
        )
        if (creatingForEdit) {
            CategoryEditDialog(
                title = "Kategori baru",
                initialName = "",
                initialColor = categoryList.size % PALETTE_SIZE,
                habitCount = 0,
                error = categoryError,
                onClearError = { vm.clearCategoryError() },
                onSave = { name, color ->
                    vm.addCategory(name, color) {
                        newCategory = it
                        creatingForEdit = false
                    }
                },
                onDelete = null,
                onDismiss = { creatingForEdit = false }
            )
        }
    }

    toDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus kebiasaan?") },
            text = { Text("'${habit.name}' dan riwayat centangnya akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteHabit(habit.id)
                    toDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun HabitRow(
    habit: HabitWithToday,
    streak: Int,
    onToggle: (Boolean) -> Unit,
    onAddAmount: (Int) -> Unit,
    onSetAmount: (Int) -> Unit,
    categoryTint: Color?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckDot(
                done = habit.doneToday,
                onToggle = { onToggle(!habit.doneToday) },
                modifier = Modifier.padding(2.dp),
                label = habit.name
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (habit.doneToday) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (habit.category.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (categoryTint != null) {
                            CategoryDot(categoryTint, size = 8.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            habit.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (streak >= 2) {
                    Text(
                        "Streak $streak hari",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                daysLabel(habit.daysMask)?.let { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (habit.remindAt >= 0) {
                    Text(
                        "Ingatkan ${formatMinutes(habit.remindAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (habit.note.isNotBlank()) {
                    Text(
                        habit.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (habit.targetValue > 0) {
                    TargetProgress(
                        name = habit.name,
                        target = habit.targetValue,
                        unit = habit.unit,
                        amount = habit.todayAmount,
                        done = habit.doneToday,
                        onAdd = onAddAmount,
                        onSet = onSetAmount
                    )
                }
            }
            var menu by remember { mutableStateOf(false) }
            Box {
                TextButton(
                    onClick = { menu = true },
                    modifier = Modifier.semantics { contentDescription = "Menu ${habit.name}" },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) { Text("\u22EE") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Ubah") },
                        onClick = {
                            menu = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

// Tab Minggu dan Bulan

@Composable
private fun ProgressTab(vm: HabitViewModel, period: Period, modifier: Modifier = Modifier) {
    LaunchedEffect(period) { vm.setPeriod(period) }
    val state by vm.progress.collectAsStateWithLifecycle()
    val s = state
    val categoryColors by vm.categoryColors.collectAsStateWithLifecycle()
    var editDate by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tunggu data periode yang benar, supaya tidak berkedip dari tab sebelumnya.
        if (s == null || s.period != period) return@Column

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { vm.previousPeriod() },
                modifier = Modifier.semantics { contentDescription = "Periode sebelumnya" }
            ) { Text("\u2039") }
            Text(
                s.title,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(
                onClick = { vm.nextPeriod() },
                enabled = s.canGoNext,
                modifier = Modifier.semantics { contentDescription = "Periode berikutnya" }
            ) { Text("\u203A") }
        }

        SummaryCard(s)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                if (period == Period.WEEK) {
                    WeekBars(s.cells, onDayClick = { editDate = it })
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Ketuk hari untuk mengubah centang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MonthGrid(s.cells, onDayClick = { editDate = it })
                }
            }
        }

        HabitStatsCard(s)
        CategoryStatsCard(s.habitStats, categoryColors)

        ReviewCard(s)

        OverviewCards(vm)
    }

    val chosenDate = editDate
    if (chosenDate != null) {
        DayEditorDialog(date = chosenDate, onClose = { editDate = null })
    }
}

@Composable
private fun SummaryCard(s: ProgressState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (s.possibleTotal == 0) {
                Text(
                    "Belum ada kebiasaan. Tambahkan di tab Hari ini, lalu kemajuanmu muncul di sini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "${s.percent}%",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${s.doneTotal} dari ${s.possibleTotal} centang terselesaikan",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Minggu: satu batang per hari, tinggi mengikuti jumlah kebiasaan selesai.
@Composable
private fun WeekBars(cells: List<DayCell>, onDayClick: (LocalDate) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        cells.forEach { c ->
            val barHeight = if (c.isFuture || c.fraction == 0f) {
                4.dp
            } else {
                c.fraction.times(92f).dp.coerceAtLeast(8.dp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        enabled = !c.isFuture,
                        role = Role.Button,
                        onClickLabel = "Ubah centang hari ini"
                    ) { onDayClick(c.date) }
                    .semantics { contentDescription = c.a11yLabel() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (!c.isFuture) {
                    Text(
                        "${c.done}",
                        modifier = Modifier.clearAndSetSemantics { },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .background(
                            if (c.fraction > 0f && !c.isFuture) MaterialTheme.colorScheme.primary else Track,
                            RoundedCornerShape(6.dp)
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    dayLabels[c.date.dayOfWeek.value - 1],
                    modifier = Modifier.clearAndSetSemantics { },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Bulan: kalender, makin pekat warnanya makin banyak kebiasaan selesai pada hari itu.
@Composable
private fun MonthGrid(cells: List<DayCell>, onDayClick: (LocalDate) -> Unit) {
    val leading = cells.first().date.dayOfWeek.value - 1
    val slots: List<DayCell?> = List(leading) { null } + cells

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        dayLabels.forEach {
            Text(
                it,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(6.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slots.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until 7) {
                    val c = week.getOrNull(i)
                    if (c == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val filled = !c.isFuture && c.fraction > 0f
                        val bg = if (filled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + c.fraction.times(0.75f))
                        } else {
                            Track.copy(alpha = if (c.isFuture) 0.45f else 1f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bg, RoundedCornerShape(8.dp))
                                .clickable(
                                    enabled = !c.isFuture,
                                    role = Role.Button,
                                    onClickLabel = "Ubah centang hari ini"
                                ) { onDayClick(c.date) }
                                .semantics { contentDescription = c.a11yLabel() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${c.date.dayOfMonth}",
                                modifier = Modifier.clearAndSetSemantics { },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (filled && c.fraction > 0.55f) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Makin pekat warnanya, makin banyak kebiasaan yang selesai. Ketuk tanggal untuk mengubah centang hari itu.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun HabitStatsCard(s: ProgressState) {
    val limit = 3
    var expanded by remember { mutableStateOf(false) }
    val total = s.habitStats.size
    val shown = if (expanded) s.habitStats else s.habitStats.take(limit)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Per kebiasaan", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (total > limit) {
                    Text(
                        "$total kebiasaan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (total == 0) {
                Text("Belum ada kebiasaan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            shown.forEach { h ->
                val ratio: Float = if (h.daysElapsed > 0) {
                    h.days.toFloat().div(h.daysElapsed.toFloat())
                } else {
                    0f
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            h.name,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${h.days}/${h.daysElapsed} hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    SmoothProgressBar(progress = ratio)
                }
            }
            if (total > limit) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (expanded) "Tampilkan lebih sedikit" else "Lihat semua ($total)")
                }
            }
        }
    }
}

// Teks jadwal, mis. "Sen · Rab · Jum". Null bila setiap hari.
private fun daysLabel(mask: Int): String? {
    if ((mask and ALL_DAYS) == ALL_DAYS) return null
    return dayLabels
        .filterIndexed { i, _ -> (mask and (1 shl i)) != 0 }
        .joinToString(" \u00B7 ")
}

// Pemilih hari: 7 tombol, minimal satu hari harus terpilih.
@Composable
private fun DayPicker(mask: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0..3) DayToggle(i, mask, onChange, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 4..6) DayToggle(i, mask, onChange, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayToggle(index: Int, mask: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    val selected = (mask and (1 shl index)) != 0
    val label = dayLabels[index]
    Box(
        modifier = modifier
            .height(48.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(10.dp)
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = {
                    val next = mask xor (1 shl index)
                    if (next != 0) onChange(next)
                }
            )
            .semantics {
                contentDescription = fullDayNames[index]
                stateDescription = if (selected) "dipilih" else "tidak dipilih"
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
