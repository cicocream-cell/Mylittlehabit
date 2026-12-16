package com.mylittleprogress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.DayCount
import com.mylittleprogress.data.HabitDays
import com.mylittleprogress.data.HabitEntity
import com.mylittleprogress.data.HabitWithToday
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

class HabitViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).habitDao()
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    private val today = MutableStateFlow(LocalDate.now().toString())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val addMutex = Mutex()

    init {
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

    /** Menjalankan operasi database; kegagalan jadi pesan error, bukan crash. */
    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "Gagal menyimpan. Coba lagi."
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val habits: StateFlow<List<HabitWithToday>> = today
        .flatMapLatest { dao.observeHabits(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Progres mingguan / bulanan ----

    private val period = MutableStateFlow(Period.WEEK)

    /** 0 = periode ini, -1 = periode sebelumnya, dst. */
    private val offset = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val progress: StateFlow<ProgressState?> =
        combine(period, offset, today) { p, o, t -> Triple(p, o, LocalDate.parse(t)) }
            .flatMapLatest { (p, o, todayDate) ->
                val (start, end) = rangeFor(p, o, todayDate)
                combine(
                    dao.observeDayCounts(start.toString(), end.toString()),
                    dao.observeHabitDays(start.toString(), end.toString()),
                    dao.observeHabitCount()
                ) { counts, habitDays, habitCount ->
                    buildProgress(p, o, todayDate, start, end, counts, habitDays, habitCount)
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
        counts: List<DayCount>,
        habitDays: List<HabitDays>,
        habitCount: Int
    ): ProgressState {
        val doneByDate = counts.associate { it.date to it.total }
        val last = if (end.isAfter(t)) t else end
        val elapsed = (ChronoUnit.DAYS.between(start, last) + 1).toInt()
        val length = (ChronoUnit.DAYS.between(start, end) + 1).toInt()

        val cells = (0 until length).map { i ->
            val d = start.plusDays(i.toLong())
            DayCell(
                date = d,
                done = minOf(doneByDate[d.toString()] ?: 0, habitCount),
                total = habitCount,
                isFuture = d.isAfter(t)
            )
        }

        val title = when (p) {
            Period.WEEK -> {
                val short = DateTimeFormatter.ofPattern("d MMM", idLocale)
                val full = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
                "${start.format(short)} – ${end.format(full)}"
            }
            Period.MONTH -> start.format(DateTimeFormatter.ofPattern("MMMM yyyy", idLocale))
        }

        return ProgressState(
            period = p,
            title = title,
            canGoNext = o < 0,
            cells = cells,
            habitStats = habitDays.map { HabitStat(it.name, it.days, elapsed) },
            doneTotal = cells.filter { !it.isFuture }.sumOf { it.done },
            possibleTotal = habitCount * elapsed
        )
    }

    // ---- Hari ini ----

    /** Dipanggil saat app dibuka lagi, supaya centang ikut ganti hari setelah lewat tengah malam. */
    fun refreshDate() {
        today.value = LocalDate.now().toString()
    }

    fun clearError() {
        _error.value = null
    }

    fun addHabit(raw: String, onAdded: () -> Unit) {
        val name = raw.trim().take(40)
        launchSafe {
            // Mutex mencegah ketukan ganda lolos dari pengecekan nama kembar.
            addMutex.withLock {
                when {
                    name.isEmpty() -> _error.value = "Tulis nama kebiasaan dulu"
                    dao.countByName(name) > 0 -> _error.value = "Kebiasaan ini sudah ada"
                    else -> {
                        dao.insertHabit(HabitEntity(name = name))
                        _error.value = null
                        onAdded()
                    }
                }
            }
        }
    }

    fun setDone(habitId: Long, done: Boolean) {
        launchSafe {
            val date = today.value
            if (done) dao.insertCompletion(CompletionEntity(habitId, date))
            else dao.deleteCompletion(habitId, date)
        }
    }

    fun deleteHabit(habitId: Long) {
        launchSafe { dao.deleteHabit(habitId) }
    }
}
