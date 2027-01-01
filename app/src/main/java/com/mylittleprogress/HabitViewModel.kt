package com.mylittleprogress

import com.mylittleprogress.reminder.WeeklySummarySettings
import com.mylittleprogress.reminder.WeeklySummaryScheduler
import androidx.compose.runtime.snapshotFlow
import com.mylittleprogress.widget.HabitWidgetProvider
import android.util.Log
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import com.mylittleprogress.data.HabitEntity
import com.mylittleprogress.data.CategoryEntity
import com.mylittleprogress.data.CategoryWithCount
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.MAX_CATEGORIES
import com.mylittleprogress.data.MAX_CATEGORY_LENGTH
import com.mylittleprogress.data.PALETTE_SIZE
import com.mylittleprogress.data.MAX_TARGET
import com.mylittleprogress.data.recordAmount
import com.mylittleprogress.reminder.HabitReminderScheduler
import com.mylittleprogress.reminder.ReminderScheduler
import com.mylittleprogress.reminder.ReminderSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

class HabitViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val dao = db.habitDao()
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    private val today = MutableStateFlow(LocalDate.now().toString())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _editError = MutableStateFlow<String?>(null)
    val editError: StateFlow<String?> = _editError

    private val addMutex = Mutex()

    init {
        HabitArchiveStore.init(app)
        // Pulihkan alarm pengingat per kebiasaan (bisa hilang setelah aplikasi dihentikan paksa).
        viewModelScope.launch(Dispatchers.IO) {
            try {
                HabitReminderScheduler.scheduleAll(app)
                // Pengingat harian juga dipasang ulang.
                if (ReminderSettings.isEnabled(app)) ReminderScheduler.schedule(app)
                if (WeeklySummarySettings.isEnabled(app)) WeeklySummaryScheduler.schedule(app)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HabitViewModel", "Gagal memulihkan jadwal pengingat", e)
            }
        }
        // Ganti hari otomatis tepat setelah tengah malam, walau app tetap terbuka.
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                delay(Duration.between(now, nextMidnight).toMillis() + 500)
                refreshDate()
            }
        }
    }

    // Menjalankan operasi database; kegagalan jadi pesan error, bukan crash.
    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                // Widget disegarkan setelah data benar-benar tersimpan.
                HabitWidgetProvider.refresh(getApplication<Application>())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HabitViewModel", "Operasi database gagal", e)
                _error.value = "Gagal menyimpan. Coba lagi."
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val habits: StateFlow<List<HabitWithToday>> = today
        .flatMapLatest { dao.observeHabits(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Kebiasaan yang jadwalnya jatuh pada hari ini. Hanya ini yang dihitung di "X dari N".
    val todayHabits: StateFlow<List<HabitWithToday>> =
        combine(habits, today) { list, t ->
            val d = LocalDate.parse(t)
            list.filter { isScheduledOn(it.daysMask, d) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Kebiasaan yang bukan jadwal hari ini: tetap tampil, tapi tidak ikut dihitung.
    val otherHabits: StateFlow<List<HabitWithToday>> =
        combine(habits, today) { list, t ->
            val d = LocalDate.parse(t)
            list.filter { !isScheduledOn(it.daysMask, d) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Kategori ----

    // Semua kategori milik pengguna (urut sesuai pengaturan), lengkap dengan warna dan jumlah kebiasaan.
    val categoryList: StateFlow<List<CategoryWithCount>> = dao.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Nama kategori -> nomor warna, untuk mewarnai label di daftar.
    val categoryColors: StateFlow<Map<String, Int>> = categoryList
        .map { list -> list.associate { it.name to it.colorIndex } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _categoryError = MutableStateFlow<String?>(null)
    val categoryError: StateFlow<String?> = _categoryError

    fun clearCategoryError() {
        _categoryError.value = null
    }

    // Nama yang sama dengan kategori yang ada (beda huruf besar kecil) memakai penulisan yang ada.
    // Nama baru otomatis dibuat sebagai kategori. Kosong berarti tanpa kategori.
    private suspend fun canonicalCategory(raw: String): String {
        val name = cleanCategory(raw)
        if (name.isEmpty()) return ""
        val all = dao.allCategories()
        all.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it.name }
        if (all.size >= MAX_CATEGORIES) return ""
        dao.insertCategory(
            CategoryEntity(
                name = name,
                colorIndex = all.size % PALETTE_SIZE,
                sortOrder = dao.nextCategoryOrder()
            )
        )
        return name
    }

    fun addCategory(raw: String, colorIndex: Int, onDone: (String) -> Unit) {
        launchSafe {
            val name = cleanCategory(raw)
            val all = dao.allCategories()
            when {
                name.isEmpty() -> _categoryError.value = "Tulis nama kategori dulu"
                all.any { it.name.equals(name, ignoreCase = true) } ->
                    _categoryError.value = "Kategori ini sudah ada"
                all.size >= MAX_CATEGORIES ->
                    _categoryError.value = "Maksimal $MAX_CATEGORIES kategori"
                else -> {
                    dao.insertCategory(
                        CategoryEntity(
                            name = name,
                            colorIndex = colorIndex.coerceIn(0, PALETTE_SIZE - 1),
                            sortOrder = dao.nextCategoryOrder()
                        )
                    )
                    _categoryError.value = null
                    onDone(name)
                }
            }
        }
    }

    // Ganti nama dan warna. Nama baru berlaku juga untuk semua kebiasaan di kategori itu.
    fun updateCategory(id: Long, raw: String, colorIndex: Int, onDone: (String) -> Unit) {
        launchSafe {
            val name = cleanCategory(raw)
            var saved: String? = null
            db.withTransaction {
                val all = dao.allCategories()
                val current = all.firstOrNull { it.id == id }
                when {
                    current == null -> _categoryError.value = "Kategori tidak ditemukan"
                    name.isEmpty() -> _categoryError.value = "Tulis nama kategori dulu"
                    all.any { it.id != id && it.name.equals(name, ignoreCase = true) } ->
                        _categoryError.value = "Kategori ini sudah ada"
                    else -> {
                        if (name != current.name) dao.renameCategory(current.name, name)
                        dao.updateCategory(id, name, colorIndex.coerceIn(0, PALETTE_SIZE - 1))
                        _categoryError.value = null
                        saved = name
                    }
                }
            }
            saved?.let(onDone)
        }
    }

    // Menghapus kategori tidak menghapus kebiasaannya: hanya menjadi tanpa kategori.
    fun deleteCategory(id: Long, onDone: () -> Unit) {
        launchSafe {
            db.withTransaction {
                val current = dao.allCategories().firstOrNull { it.id == id }
                if (current != null) {
                    dao.renameCategory(current.name, "")
                    dao.deleteCategory(id)
                }
            }
            _categoryError.value = null
            onDone()
        }
    }

    // Geser kategori satu posisi ke atas (delta -1) atau ke bawah (delta 1).
    fun moveCategory(id: Long, delta: Int) {
        launchSafe {
            db.withTransaction {
                val list = dao.allCategories().toMutableList()
                val from = list.indexOfFirst { it.id == id }
                val to = from + delta
                if (from >= 0 && to in list.indices) {
                    val item = list.removeAt(from)
                    list.add(to, item)
                    list.forEachIndexed { index, c -> dao.setCategoryOrder(c.id, index) }
                }
            }
        }
    }

    // ---- Streak ----

    // habitId -> jadwal hari (bitmask: Sen=1 ... Min=64).
    val schedules: StateFlow<Map<Long, Int>> = dao.observeSchedules()
        .map { list -> list.associate { it.id to it.daysMask } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // habitId -> jumlah hari terjadwal berturut-turut yang dicentang.
    val streaks: StateFlow<Map<Long, Int>> =
        combine(today, dao.observeAllCompletions(), schedules, StreakFreezeStore.changes) { t, all, masks, _ ->
            val now = LocalDate.parse(t)
            val frozen = StreakFreezeStore.allDates(app)
            all.groupBy { it.habitId }
                .mapValues { (id, rows) ->
                    streakOf(rows.map { it.date }.toSet(), now, masks[id] ?: ALL_DAYS, frozen)
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // Hitung mundur dari hari ini. Hari yang bukan jadwalnya dilewati (tidak memutus streak).
    // Bila hari ini terjadwal tapi belum dicentang, mulai dari kemarin.
    private fun streakOf(dates: Set<String>, today: LocalDate, mask: Int, frozen: Set<String>): Int {
        if ((mask and ALL_DAYS) == 0) return 0
        fun scheduled(d: LocalDate) = (mask and (1 shl (d.dayOfWeek.value - 1))) != 0

        var day = today
        if (scheduled(day) && day.toString() !in dates) day = day.minusDays(1)
        var count = 0
        while (true) {
            if (scheduled(day)) {
                if (day.toString() in dates) count++
                else if (day.toString() !in frozen) break
            }
            day = day.minusDays(1)
        }
        return count
    }

    // ---- Ringkasan: heatmap dan pencapaian (seluruh riwayat) ----

    val overview: StateFlow<OverviewState?> =
        combine(
            today, dao.observeHabitInfos(), dao.observeAllCompletions(),
            StreakFreezeStore.changes, snapshotFlow { HabitArchiveStore.archivedIds }
        ) { t, habits, completions, _, archived ->
            Overview.build(LocalDate.parse(t), habits, completions, ZoneId.systemDefault(), StreakFreezeStore.allDates(app), archived)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---- Progres mingguan / bulanan ----

    private val period = MutableStateFlow(Period.WEEK)

    // 0 = periode ini, -1 = periode sebelumnya, dst.
    private val offset = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val progress: StateFlow<ProgressState?> =
        combine(period, offset, today) { p, o, t -> Triple(p, o, LocalDate.parse(t)) }
            .flatMapLatest { (p, o, todayDate) ->
                val (start, end) = rangeFor(p, o, todayDate)
                combine(
                    dao.observeHabitInfos(),
                    dao.observeCompletionsBetween(start.toString(), end.toString()),
                    snapshotFlow { HabitArchiveStore.archivedIds },
                    StreakFreezeStore.changes
                ) { habits, completions, archived, _ ->
                    buildProgress(p, o, todayDate, start, end, habits.filter { it.id !in archived }, completions)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setPeriod(value: Period) {
        period.value = value
        offset.value = 0
    }

    fun previousPeriod() {
        offset.value -= 1
    }

    fun nextPeriod() {
        if (offset.value < 0) offset.value += 1
    }

    private fun rangeFor(p: Period, o: Int, t: LocalDate): Pair<LocalDate, LocalDate> = when (p) {
        Period.WEEK -> {
            val start = t.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(o.toLong())
            start to start.plusDays(6)
        }
        Period.MONTH -> {
            val month = YearMonth.from(t).plusMonths(o.toLong())
            month.atDay(1) to month.atEndOfMonth()
        }
    }

    private fun buildProgress(
        p: Period,
        o: Int,
        t: LocalDate,
        start: LocalDate,
        end: LocalDate,
        habits: List<HabitInfo>,
        completions: List<HabitDate>
    ): ProgressState {
        val zone = ZoneId.systemDefault()
        val createdOf: Map<Long, LocalDate> = habits.associate {
            it.id to Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate()
        }
        val doneDates: Map<Long, Set<String>> = completions
            .groupBy { it.habitId }
            .mapValues { entry -> entry.value.map { it.date }.toSet() }

        val last = if (end.isAfter(t)) t else end
        val frozen = StreakFreezeStore.allDates(getApplication<Application>())
        val length = (ChronoUnit.DAYS.between(start, end) + 1).toInt()

        // Per hari: hanya kebiasaan yang sudah dibuat dan terjadwal pada hari itu.
        val cells = (0 until length).map { i ->
            val d = start.plusDays(i.toLong())
            val key = d.toString()
            val due = habits.filter { h ->
                val created = createdOf[h.id] ?: d
                // Hari istirahat hanya dihitung untuk kebiasaan yang tetap dikerjakan.
                !created.isAfter(d) && isScheduledOn(h.daysMask, d) &&
                    (key !in frozen || doneDates[h.id]?.contains(key) == true)
            }
            val done = due.count { h -> doneDates[h.id]?.contains(key) == true }
            DayCell(
                date = d,
                done = done,
                total = due.size,
                isFuture = d.isAfter(t)
            )
        }

        // Per kebiasaan: hanya hari terjadwal sejak ia dibuat sampai hari ini (atau akhir periode).
        val stats = habits.mapNotNull { h ->
            val created = createdOf[h.id] ?: start
            val from = if (created.isAfter(start)) created else start
            val set = doneDates[h.id] ?: emptySet()
            var elapsed = 0
            var days = 0
            var d = from
            while (!d.isAfter(last)) {
                if (isScheduledOn(h.daysMask, d) && (d.toString() !in frozen || d.toString() in set)) {
                    elapsed++
                    if (d.toString() in set) days++
                }
                d = d.plusDays(1)
            }
            if (elapsed == 0) null else HabitStat(h.name, days, elapsed, h.category)
        }

        val title = when (p) {
            Period.WEEK -> {
                val short = DateTimeFormatter.ofPattern("d MMM", idLocale)
                val full = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
                "${start.format(short)} \u2013 ${end.format(full)}"
            }
            Period.MONTH -> start.format(DateTimeFormatter.ofPattern("MMMM yyyy", idLocale))
        }

        return ProgressState(
            period = p,
            title = title,
            canGoNext = o < 0,
            cells = cells,
            habitStats = stats,
            doneTotal = cells.filter { !it.isFuture }.sumOf { it.done },
            possibleTotal = stats.sumOf { it.daysElapsed }
        )
    }

    // ---- Hari ini ----

    // Dipanggil saat app dibuka lagi, supaya centang ikut ganti hari setelah lewat tengah malam.
    fun refreshDate() {
        today.value = LocalDate.now().toString()
    }

    fun clearError() {
        _error.value = null
    }

    fun clearEditError() {
        _editError.value = null
    }

    private fun isScheduledOn(mask: Int, date: LocalDate): Boolean =
        (mask and (1 shl (date.dayOfWeek.value - 1))) != 0

    private fun cleanMask(mask: Int): Int =
        (mask and ALL_DAYS).takeIf { it != 0 } ?: ALL_DAYS

    private fun cleanNote(note: String): String = note.trim().take(200)

    private fun cleanRemind(minutes: Int): Int = if (minutes in 0 until 1440) minutes else -1

    // Target 0 = kebiasaan ya/tidak biasa. Nilai di luar 0..MAX_TARGET dianggap salah isi.
    private fun validTarget(target: Int): Boolean = target in 0..MAX_TARGET

    private fun cleanUnit(unit: String, target: Int): String =
        if (target > 0) unit.trim().take(12) else ""

    private fun cleanCategory(category: String): String = category.trim().take(MAX_CATEGORY_LENGTH)

    private val targetError = "Isi target dengan angka 1 atau lebih"

    fun addHabit(
        raw: String,
        daysMask: Int = ALL_DAYS,
        note: String = "",
        remindAt: Int = -1,
        targetValue: Int = 0,
        unit: String = "",
        category: String = "",
        isQuit: Boolean = false,
        onAdded: () -> Unit
    ) {
        val name = raw.trim().take(40)
        val target = if (isQuit) 0 else targetValue
        launchSafe {
            // Mutex mencegah ketukan ganda lolos dari pengecekan nama kembar.
            addMutex.withLock {
                when {
                    name.isEmpty() -> _error.value = "Tulis nama kebiasaan dulu"
                    !validTarget(target) -> _error.value = targetError
                    dao.countByName(name) > 0 -> _error.value = "Kebiasaan ini sudah ada"
                    else -> {
                        val remind = cleanRemind(remindAt)
                        val categoryName = canonicalCategory(category)
                        val newId = dao.insertHabit(
                            HabitEntity(
                                name = name,
                                daysMask = cleanMask(daysMask),
                                note = cleanNote(note),
                                remindAt = remind,
                                sortOrder = dao.nextSortOrder(),
                                targetValue = target,
                                unit = cleanUnit(unit, target),
                                category = categoryName,
                                isQuit = isQuit
                            )
                        )
                        HabitReminderScheduler.schedule(getApplication<Application>(), newId, remind)
                        _error.value = null
                        onAdded()
                    }
                }
            }
        }
    }

    // Ubah nama, catatan, dan jadwal hari sekaligus.
    fun editHabit(
        habitId: Long,
        raw: String,
        note: String,
        daysMask: Int,
        remindAt: Int,
        targetValue: Int = 0,
        unit: String = "",
        category: String = "",
        isQuit: Boolean = false,
        onDone: () -> Unit
    ) {
        val name = raw.trim().take(40)
        val target = if (isQuit) 0 else targetValue
        launchSafe {
            addMutex.withLock {
                when {
                    name.isEmpty() -> _editError.value = "Nama tidak boleh kosong"
                    !validTarget(target) -> _editError.value = targetError
                    dao.countByNameExcept(name, habitId) > 0 -> _editError.value = "Kebiasaan ini sudah ada"
                    else -> {
                        val remind = cleanRemind(remindAt)
                        db.withTransaction {
                            dao.updateHabit(
                                habitId, name, cleanNote(note), cleanMask(daysMask), remind,
                                target, cleanUnit(unit, target), canonicalCategory(category), isQuit
                            )
                            // Target berubah: nilai hari ini dinilai ulang. Hari-hari lalu tidak diubah.
                            if (target > 0) {
                                val date = today.value
                                val logged = dao.amountOn(habitId, date)
                                if (logged != null) {
                                    dao.recordAmount(habitId, date, logged, target)
                                } else if (dao.isDoneOn(habitId, date)) {
                                    dao.recordAmount(habitId, date, target, target)
                                }
                            }
                        }
                        HabitReminderScheduler.schedule(getApplication<Application>(), habitId, remind)
                        _editError.value = null
                        onDone()
                    }
                }
            }
        }
    }

    fun setDone(habitId: Long, done: Boolean) {
        launchSafe {
            val date = today.value
            val target = dao.targetOf(habitId) ?: 0
            if (target > 0) {
                // Kebiasaan bertarget: centang berarti isi penuh, batal centang berarti kosongkan.
                db.withTransaction {
                    dao.recordAmount(habitId, date, if (done) target else 0, target)
                }
            } else if (done) {
                dao.insertCompletion(CompletionEntity(habitId, date))
            } else {
                dao.deleteCompletion(habitId, date)
            }
        }
    }

    // Jumlah hari ini untuk kebiasaan bertarget. Selesai otomatis saat mencapai target.
    private suspend fun changeAmount(habitId: Long, compute: (current: Int, target: Int) -> Int) {
        db.withTransaction {
            val target = dao.targetOf(habitId) ?: 0
            if (target > 0) {
                val date = today.value
                val current = dao.amountOn(habitId, date)
                    ?: if (dao.isDoneOn(habitId, date)) target else 0
                dao.recordAmount(habitId, date, compute(current, target), target)
            }
        }
    }

    fun addAmount(habitId: Long, delta: Int) {
        launchSafe { changeAmount(habitId) { current, _ -> current + delta } }
    }

    fun setAmount(habitId: Long, amount: Int) {
        launchSafe { changeAmount(habitId) { _, _ -> amount } }
    }

    // Simpan urutan baru satu bagian daftar. Nilai urutan milik bagian itu dipakai ulang
    // dan dibagikan sesuai urutan baru, jadi posisi kebiasaan di bagian lain tidak berubah.
    fun reorderSection(orderedIds: List<Long>, current: List<HabitWithToday>) {
        val slots = current.map { it.sortOrder }.sorted()
        if (orderedIds.size != slots.size) return
        if (orderedIds == current.map { it.id }) return
        launchSafe {
            db.withTransaction {
                orderedIds.forEachIndexed { i, id -> dao.setSortOrder(id, slots[i]) }
            }
        }
    }

    fun deleteHabit(habitId: Long) {
        launchSafe {
            HabitReminderScheduler.cancel(getApplication<Application>(), habitId)
            dao.deleteHabit(habitId)
        }
    }
}
