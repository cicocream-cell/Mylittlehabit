package com.mylittleprogress.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.LinearProgressIndicator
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
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.widget.HabitWidgetProvider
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

// Tab Hari ini

@Composable
internal fun TodayTab(vm: HabitViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { HabitArchiveStore.init(context) }
    val archivedIds = HabitArchiveStore.archivedIds
    val rawToday by vm.todayHabits.collectAsStateWithLifecycle()
    val rawOther by vm.otherHabits.collectAsStateWithLifecycle()
    val allToday = remember(rawToday, archivedIds) { rawToday.filter { it.id !in archivedIds } }
    val allOther = remember(rawOther, archivedIds) { rawOther.filter { it.id !in archivedIds } }
    val archivedHabits = remember(rawToday, rawOther, archivedIds) {
        (rawToday + rawOther).filter { it.id in archivedIds }
    }
    var showArchive by remember { mutableStateOf(false) }
    val categoryList by vm.categoryList.collectAsStateWithLifecycle()
    val categoryColors by vm.categoryColors.collectAsStateWithLifecycle()
    val categoryError by vm.categoryError.collectAsStateWithLifecycle()
    // Penyaring hanya menampilkan kategori yang dipakai minimal satu kebiasaan.
    val usedCategories = remember(categoryList) { categoryList.filter { it.habitCount > 0 } }
    var filter by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Semua, 1=Belum, 2=Selesai
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var managingCategory by remember { mutableStateOf(false) }
    // Penyaring yang kategorinya sudah tidak dipakai otomatis kembali ke "Semua".
    val activeFilter = if (usedCategories.any { it.name == filter }) filter else ""
    val trimmedQuery = searchQuery.trim()
    val hasActiveFilter = activeFilter.isNotEmpty() || trimmedQuery.isNotEmpty() || statusFilter != 0
    val matchesQuery: (HabitWithToday) -> Boolean = { h ->
        trimmedQuery.isEmpty() ||
            h.name.contains(trimmedQuery, ignoreCase = true) ||
            h.note.contains(trimmedQuery, ignoreCase = true) ||
            h.category.contains(trimmedQuery, ignoreCase = true)
    }
    val habits = remember(allToday, activeFilter, trimmedQuery, statusFilter) {
        allToday.filter { h ->
            (activeFilter.isEmpty() || h.category == activeFilter) &&
                matchesQuery(h) &&
                when (statusFilter) {
                    1 -> !h.doneToday
                    2 -> h.doneToday
                    else -> true
                }
        }
    }
    val otherHabits = remember(allOther, activeFilter, trimmedQuery, statusFilter) {
        if (statusFilter != 0) emptyList()
        else allOther.filter { h ->
            (activeFilter.isEmpty() || h.category == activeFilter) && matchesQuery(h)
        }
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
    var addQuit by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<HabitWithToday?>(null) }
    var toEdit by remember { mutableStateOf<HabitWithToday?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var showQuit by rememberSaveable { mutableStateOf(true) }
    var showOther by rememberSaveable { mutableStateOf(false) }

    val closeAdd = {
        adding = false
        text = ""
        noteText = ""
        addMask = ALL_DAYS
        addRemind = -1
        addTarget = 0
        addUnit = ""
        addCategory = ""
        addQuit = false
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
            category = addCategory,
            isQuit = addQuit
        ) { closeAdd() }
    }

    val listState = rememberLazyListState()
    val reorder = remember(listState) { ReorderState(listState) }
    val haptic = LocalHapticFeedback.current
    // Kebiasaan yang dibangun dan yang ingin dihentikan tampil di bagian terpisah (0 dan 2).
    val buildHabits = remember(habits) { habits.filter { !it.isQuit } }
    val quitHabits = remember(habits) { habits.filter { it.isQuit } }
    val latestQuit by rememberUpdatedState(quitHabits)
    val groups = remember(buildHabits, categoryList) {
        val order = categoryList.map { it.name }
        buildHabits.groupBy { it.category }.toList()
            .sortedBy { (name, _) -> order.indexOf(name).let { if (it < 0) Int.MAX_VALUE else it } }
    }
    val latestGroups by rememberUpdatedState(groups)
    var collapsed by rememberSaveable { mutableStateOf(listOf<String>()) }
    val latestOther by rememberUpdatedState(otherHabits)
    val shownQuit = reorder.displayed(2, quitHabits)
    val shownOther = reorder.displayed(1, otherHabits)

    // Urutan sementara dilepas setelah urutan baru muncul dari database (atau setelah jeda singkat).
    LaunchedEffect(reorder.order, reorder.draggingId, habits, otherHabits) {
        val o = reorder.order ?: return@LaunchedEffect
        if (reorder.draggingId != null) return@LaunchedEffect
        val dbIds = when (reorder.section) {
            1 -> otherHabits
            2 -> quitHabits
            else -> groups.getOrNull(reorder.section - 10)?.second.orEmpty()
        }.map { it.id }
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
                        val shown = reorder.displayed(
                            sec,
                            when (sec) {
                                1 -> latestOther
                                2 -> latestQuit
                                else -> latestGroups.getOrNull(sec - 10)?.second.orEmpty()
                            }
                        )
                        reorder.start(id, sec, shown.map { it.id })
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        reorder.drag(amount.y)
                    },
                    onDragEnd = {
                        val ids = reorder.end()
                        if (ids != null) {
                            vm.reorderSection(
                                ids,
                                when (sec) {
                                1 -> latestOther
                                2 -> latestQuit
                                else -> latestGroups.getOrNull(sec - 10)?.second.orEmpty()
                            }
                            )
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
            contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val visible = showFilters || hasActiveFilter
                TodayHero(
                    done = allToday.count { it.doneToday },
                    total = allToday.size,
                    filterLabel = if (visible) "Tutup filter" else "Cari & filter",
                    onFilter = { showFilters = !visible }
                )
            }
            item {
                MotivationCard(
                    done = allToday.count { it.doneToday },
                    total = allToday.size,
                    modifier = Modifier
                )
            }
            if ((showFilters || hasActiveFilter) && (allToday.isNotEmpty() || allOther.isNotEmpty())) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari kebiasaan...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    TextButton(onClick = { searchQuery = "" }) {
                                        Text("×", style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Semua", "Belum", "Selesai").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = statusFilter == idx,
                                    onClick = { statusFilter = idx },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (usedCategories.isNotEmpty()) {
                            CategoryChips(
                                categories = usedCategories,
                                selected = activeFilter,
                                onSelect = { filter = it },
                                onManage = { managingCategory = true }
                            )
                        }
                    }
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
            } else if (habits.isEmpty() && otherHabits.isEmpty() && hasActiveFilter) {
                item {
                    Text(
                        "Tidak ada kebiasaan yang cocok dengan pencarian atau filter.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (allToday.isEmpty()) {
                item {
                    Text(
                        "Tidak ada kebiasaan terjadwal hari ini. Istirahat dulu.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            groups.forEachIndexed { index, (name, list) ->
                item(key = "kategori:$name") {
                    CategoryHeader(
                        name = name,
                        done = list.count { it.doneToday },
                        total = list.size,
                        open = name !in collapsed,
                        onClick = { collapsed = if (name in collapsed) collapsed - name else collapsed + name }
                    )
                }
                items(
                        if (name in collapsed && !hasActiveFilter) emptyList() else reorder.displayed(10 + index, list),
                        key = { it.id }
                    ) { habit ->
                    HabitRow(
                        habit = habit,
                        streak = streaks[habit.id] ?: 0,
                        onToggle = { vm.setDone(habit.id, it); HabitWidgetProvider.refresh(context) },
                        onAddAmount = { vm.addAmount(habit.id, it) },
                        onSetAmount = { vm.setAmount(habit.id, it) },
                        categoryTint = categoryColors[habit.category]?.let { categoryColor(it) },
                        onEdit = {
                            vm.clearEditError()
                            toEdit = habit
                        },
                        onDelete = { toDelete = habit },
                        modifier = rowModifier(habit.id, 10 + index)
                    )
                }
            }
            if (quitHabits.isNotEmpty()) {
                item {
                    TextButton(onClick = { showQuit = !showQuit }) {
                        Text(
                            "Ingin dihentikan (${quitHabits.size}) " + if (showQuit) "\u25B4" else "\u25BE",
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(if (showQuit) shownQuit else emptyList(), key = { it.id }) { habit ->
                    HabitRow(
                        habit = habit,
                        streak = streaks[habit.id] ?: 0,
                        onToggle = { vm.setDone(habit.id, it); HabitWidgetProvider.refresh(context) },
                        onAddAmount = { vm.addAmount(habit.id, it) },
                        onSetAmount = { vm.setAmount(habit.id, it) },
                        categoryTint = categoryColors[habit.category]?.let { categoryColor(it) },
                        onEdit = {
                            vm.clearEditError()
                            toEdit = habit
                        },
                        onDelete = { toDelete = habit },
                        modifier = rowModifier(habit.id, 2)
                    )
                }
            }
            if (otherHabits.isNotEmpty()) {
                item {
                    TextButton(onClick = { showOther = !showOther }) {
                        Text(
                            "Bukan jadwal hari ini (${otherHabits.size}) " + if (showOther) "\u25B4" else "\u25BE",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(if (showOther || hasActiveFilter) shownOther else emptyList(), key = { it.id }) { habit ->
                    HabitRow(
                        habit = habit,
                        streak = streaks[habit.id] ?: 0,
                        onToggle = { vm.setDone(habit.id, it); HabitWidgetProvider.refresh(context) },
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
            if (archivedHabits.isNotEmpty()) {
                item {
                    TextButton(
                        onClick = { showArchive = true },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text("Lihat arsip (${archivedHabits.size})")
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { adding = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp)
                .floating()
        ) { Text("+ Tambah") }
    }

    if (adding) {
        var creatingForAdd by remember { mutableStateOf(false) }
        GlassDialog(
            title = "Kebiasaan baru",
            onDismiss = { closeAdd() },
            onSave = { submit() },
            saveLabel = "Tambah"
        ) {
            BentoTile(Modifier.flipIn(1)) {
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
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).flipIn(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoTile(Modifier.width(124.dp).fillMaxHeight()) {
                    Text("Jenis", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = !addQuit, onClick = { addQuit = false }, label = { Text("Bangun") })
                    FilterChip(selected = addQuit, onClick = { addQuit = true }, label = { Text("Hentikan") })
                }
                Row(Modifier.weight(1f)) {
                    BentoTile {
                        Row {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(200) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Catatan") },
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                        }
                    }
                }
            }
            BentoTile(Modifier.flipIn(3)) {
                Text("Hari", style = MaterialTheme.typography.labelLarge)
                DayPicker(mask = addMask, onChange = { addMask = it })
            }
            BentoTile(Modifier.flipIn(4)) {
                    CategoryPicker(
                        selected = addCategory,
                        categories = categoryList,
                        onSelect = { addCategory = it },
                        onAddNew = {
                            vm.clearCategoryError()
                            creatingForAdd = true
                        }
                    )
            }
            if (!addQuit) BentoTile {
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
            }
            BentoTile {
                ReminderTimeField(minutes = addRemind, onChange = { addRemind = it })
            }
        }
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
        var newQuit by remember(habit.id) { mutableStateOf(habit.isQuit) }
        var creatingForEdit by remember(habit.id) { mutableStateOf(false) }
        val editError by vm.editError.collectAsStateWithLifecycle()
        val save = {
            vm.editHabit(
                habit.id, newName, newNote, newMask, newRemind,
                targetValue = newTarget, unit = newUnit, category = newCategory,
                isQuit = newQuit
            ) { toEdit = null }
        }

        GlassDialog(
            title = "Ubah kebiasaan",
            onDismiss = {
                toEdit = null
                vm.clearEditError()
            },
            onSave = { save() }
        ) {
            BentoTile {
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
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoTile(Modifier.width(124.dp).fillMaxHeight()) {
                    Text("Jenis", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = !newQuit, onClick = { newQuit = false }, label = { Text("Bangun") })
                    FilterChip(selected = newQuit, onClick = { newQuit = true }, label = { Text("Hentikan") })
                }
                Row(Modifier.weight(1f)) {
                    BentoTile {
                        Row {
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it.take(200) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Catatan") },
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                        }
                    }
                }
            }
            BentoTile {
                Text("Hari", style = MaterialTheme.typography.labelLarge)
                DayPicker(mask = newMask, onChange = { newMask = it })
            }
            BentoTile {
                    CategoryPicker(
                        selected = newCategory,
                        categories = categoryList,
                        onSelect = { newCategory = it },
                        onAddNew = {
                            vm.clearCategoryError()
                            creatingForEdit = true
                        }
                    )
            }
            if (!newQuit) BentoTile {
                TargetField(
                        key = habit.id,
                        target = newTarget,
                        unit = newUnit,
                        onChange = { t, u ->
                            newTarget = t
                            newUnit = u
                            vm.clearEditError()
                        }
                    )
            }
            BentoTile {
                ReminderTimeField(minutes = newRemind, onChange = { newRemind = it })
            }
        }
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
        GlassAlert(
            onDismissRequest = { toDelete = null },
            title = { Text("Arsipkan atau hapus?") },
            text = {
                Text("Arsipkan '${habit.name}' untuk menjeda tanpa menghapus riwayat, atau hapus permanen.")
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        HabitArchiveStore.archive(context, habit.id)
                        HabitWidgetProvider.refresh(context)
                        toDelete = null
                    }) { Text("Arsipkan") }
                    TextButton(onClick = {
                        vm.deleteHabit(habit.id)
                        HabitWidgetProvider.refresh(context)
                        toDelete = null
                    }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Batal") }
            }
        )
    }

    if (showArchive) {
        GlassAlert(
            onDismissRequest = { showArchive = false },
            title = { Text("Kebiasaan diarsipkan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (archivedHabits.isEmpty()) {
                        Text(
                            "Tidak ada kebiasaan yang diarsipkan.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        archivedHabits.forEach { h ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(h.name, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    HabitArchiveStore.restore(context, h.id)
                                    HabitWidgetProvider.refresh(context)
                                }) { Text("Pulihkan") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showArchive = false }) { Text("Tutup") }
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
    // Pantulan hanya saat baru dicentang, bukan saat daftar pertama kali tampil.
    val pop = remember { Animatable(1f) }
    var wasDone by remember { mutableStateOf(habit.doneToday) }
    LaunchedEffect(habit.doneToday) {
        if (habit.doneToday && !wasDone) {
            pop.snapTo(0.965f)
            pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        } else {
            pop.snapTo(1f)
        }
        wasDone = habit.doneToday
    }
    // Satu sapuan cahaya lembut setiap kali baru dicentang.
    val shine = remember { Animatable(0f) }
    var shineDone by remember { mutableStateOf(habit.doneToday) }
    val reduceMotion = rememberReduceMotion()
    LaunchedEffect(habit.doneToday) {
        val justDone = habit.doneToday && !shineDone
        shineDone = habit.doneToday
        shine.snapTo(0f)
        if (justDone && !reduceMotion) shine.animateTo(1f, tween(750))
    }
    val context = LocalContext.current
    val cardColor by animateColorAsState(
        targetValue = if (habit.doneToday) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                .compositeOver(MaterialTheme.colorScheme.surface)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(400),
        label = "cardColor"
    )
    val accent = categoryTint ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
                rotationX = (1f - pop.value) * 170f
                cameraDistance = 18f * density
            }
            .drawWithContent {
                drawContent()
                val p = shine.value
                if (p > 0f && p < 1f) {
                    val x = -size.width * 0.4f + 1.8f * size.width * p
                    drawRoundRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + size.width * 0.4f, 0f)
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx())
                    )
                }
            }
            .animateContentSize(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier = Modifier
                .drawBehind { drawRect(accent, size = Size(5.dp.toPx(), size.height)) }
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckDot(
                done = habit.doneToday,
                onToggle = {
                    Sfx.tick(context, !habit.doneToday)
                    onToggle(!habit.doneToday)
                },
                modifier = Modifier.padding(2.dp),
                label = habit.name
            )
            Column(
                modifier = Modifier.weight(1f)
                    .clickable(onClickLabel = "Ubah") { onEdit() }
                    .padding(start = 4.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Text(
                    habit.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (habit.doneToday) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                val info = listOfNotNull(
                    if (streak >= 2) "\uD83D\uDD25 $streak hari" else null,
                    daysLabel(habit.daysMask),
                    if (habit.remindAt >= 0) "\u23F0 ${formatMinutes(habit.remindAt)}" else null
                )
                if (info.isNotEmpty()) {
                    Text(
                        info.joinToString(" \u00B7 "),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (habit.note.isNotBlank()) {
                    Text(
                        "\uD83D\uDCDD " + habit.note.trim(),
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (habit.targetValue > 0) {
                    TargetProgress(
                        name = habit.name,
                        target = habit.targetValue,
                        unit = habit.unit,
                        amount = habit.todayAmount,
                        done = habit.doneToday,
                        onAdd = {
                            if (!habit.doneToday && habit.todayAmount + it >= habit.targetValue) {
                                Sfx.tick(context, true)
                            }
                            onAddAmount(it)
                        },
                        onSet = {
                            if (!habit.doneToday && it >= habit.targetValue) Sfx.tick(context, true)
                            onSetAmount(it)
                        }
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

// Teks jadwal, mis. "Sen · Rab · Jum". Null bila setiap hari.
internal fun daysLabel(mask: Int): String? {
    if ((mask and ALL_DAYS) == ALL_DAYS) return null
    return dayLabels
        .filterIndexed { i, _ -> (mask and (1 shl i)) != 0 }
        .joinToString(" \u00B7 ")
}

// Pemilih hari: 7 tombol, minimal satu hari harus terpilih.
@Composable
internal fun DayPicker(mask: Int, onChange: (Int) -> Unit) {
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

@Composable
private fun QuitPicker(isQuit: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !isQuit, onClick = { onChange(false) }, label = { Text("Bangun") })
        FilterChip(selected = isQuit, onClick = { onChange(true) }, label = { Text("Hentikan") })
    }
}

private fun categoryEmoji(name: String): String {
    val n = name.lowercase()
    return when {
        "ibadah" in n || "ngaji" in n -> "\uD83D\uDD4C"
        "sehat" in n || "olahraga" in n -> "\uD83D\uDCAA"
        "belajar" in n || "baca" in n -> "\uD83D\uDCDA"
        "kerja" in n || "bisnis" in n -> "\uD83D\uDCBC"
        "uang" in n -> "\uD83D\uDCB0"
        else -> "\uD83C\uDFAF"
    }
}

@Composable
private fun CategoryHeader(name: String, done: Int, total: Int, open: Boolean, onClick: () -> Unit) {
    val progress by animateFloatAsState(
        targetValue = if (total > 0) done.toFloat() / total else 0f,
        animationSpec = tween(600),
        label = "categoryProgress"
    )
    val turn by animateFloatAsState(if (open) 0f else 180f, label = "categoryArrow")
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 10.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                categoryEmoji(name) + "  " + name.ifBlank { "Tanpa kategori" },
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (total > 0 && done == total) "\u2728 $done/$total " else "$done/$total ",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "\u25B4",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.graphicsLayer { rotationZ = turn }
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        )
    }
}

@Composable
private fun ProductivityBanner(done: Int, total: Int, filterLabel: String, onFilter: () -> Unit) {
    val hour = java.time.LocalTime.now().hour
    val greeting = when {
        hour < 11 -> "Selamat pagi \u2600\uFE0F"
        hour < 15 -> "Selamat siang \uD83C\uDF24\uFE0F"
        hour < 18 -> "Selamat sore \uD83C\uDF07"
        else -> "Selamat malam \uD83C\uDF19"
    }
    MenuHeader(
        title = greeting,
        subtitle = if (total == 0) "Belum ada jadwal hari ini" else "$done dari $total selesai",
        progress = if (total == 0) 0f else done.toFloat() / total,
        action = { TextButton(onClick = onFilter) { Text(filterLabel) } }
    )
}
