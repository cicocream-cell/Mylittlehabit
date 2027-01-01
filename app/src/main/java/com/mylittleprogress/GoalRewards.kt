package com.mylittleprogress

import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

const val REWARD_PERCENT = 80

data class MonthScore(val done: Int, val possible: Int, val fullMonth: Boolean) {
    val percent: Int get() = if (possible == 0) 0 else done * 100 / possible

    /** Hadiah hanya untuk bulan yang diikuti sejak minggu pertama dan mencapai batas. */
    val qualifies: Boolean get() = fullMonth && possible > 0 && percent >= REWARD_PERCENT
}

/** Hari terjadwal yang dicentang dalam satu bulan, dihitung sampai [today]. */
fun monthScore(
    month: YearMonth,
    today: LocalDate,
    habits: List<HabitInfo>,
    completions: List<HabitDate>,
    zone: ZoneId,
    frozen: Set<String> = emptySet()
): MonthScore {
    val done = completions.map { it.habitId to it.date }.toSet()
    val last = minOf(month.atEndOfMonth(), today)
    var total = 0
    var hit = 0
    var full = false
    for (h in habits) {
        val created = Instant.ofEpochMilli(h.createdAt).atZone(zone).toLocalDate()
        if (!created.isAfter(month.atDay(7))) full = true
        var d = maxOf(created, month.atDay(1))
        while (!d.isAfter(last)) {
            val rest = d.toString() in frozen && (h.id to d.toString()) !in done
            if (!rest && h.daysMask and (1 shl (d.dayOfWeek.value - 1)) != 0) {
                total++
                if ((h.id to d.toString()) in done) hit++
            }
            d = d.plusDays(1)
        }
    }
    return MonthScore(hit, total, full)
}
