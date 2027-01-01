package com.mylittleprogress

import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Helper perhitungan jadwal, persentase penyelesaian, dan streak
 * yang dipakai bersama oleh grafik analisis dan evaluasi periode.
 */
object HabitStats {
    fun isScheduledOn(daysMask: Int, date: LocalDate): Boolean =
        daysMask and (1 shl (date.dayOfWeek.value - 1)) != 0

    /** Persentase centang pada rentang [start]..[end]; null bila tidak ada jadwal. */
    fun rangePercent(
        start: LocalDate,
        end: LocalDate,
        habits: List<HabitInfo>,
        done: Set<HabitDate>,
        frozen: Set<String> = emptySet()
    ): Int? {
        var due = 0
        var checked = 0
        for (h in habits) {
            val created = Instant.ofEpochMilli(h.createdAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            var d = if (created.isAfter(start)) created else start
            while (!d.isAfter(end)) {
                val rest = d.toString() in frozen && HabitDate(h.id, d.toString()) !in done
                if (isScheduledOn(h.daysMask, d) && !rest) {
                    due++
                    if (HabitDate(h.id, d.toString()) in done) checked++
                }
                d = d.plusDays(1)
            }
        }
        return if (due == 0) null else checked * 100 / due
    }

    /** Centang terjadwal berturut-turut paling panjang di dalam rentang [start]..[end]. */
    fun longestStreakInRange(
        start: LocalDate,
        end: LocalDate,
        habits: List<HabitInfo>,
        done: Set<HabitDate>,
        frozen: Set<String> = emptySet()
    ): Int {
        var best = 0
        for (h in habits) {
            var run = 0
            var d = start
            while (!d.isAfter(end)) {
                val rest = d.toString() in frozen && HabitDate(h.id, d.toString()) !in done
                if (isScheduledOn(h.daysMask, d) && !rest) {
                    run = if (HabitDate(h.id, d.toString()) in done) run + 1 else 0
                    if (run > best) best = run
                }
                d = d.plusDays(1)
            }
        }
        return best
    }
}
