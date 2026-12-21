package com.mylittleprogress

import java.time.LocalDate

enum class Period { WEEK, MONTH }

/** Satu hari dalam grafik: berapa kebiasaan selesai dari total kebiasaan. */
data class DayCell(
    val date: LocalDate,
    val done: Int,
    val total: Int,
    val isFuture: Boolean
) {
    val fraction: Float
        get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/** Progres satu kebiasaan: [days] hari selesai dari [daysElapsed] hari yang sudah berjalan. */
data class HabitStat(
    val name: String,
    val days: Int,
    val daysElapsed: Int,
    val category: String = ""
)

data class ProgressState(
    val period: Period,
    val title: String,
    val canGoNext: Boolean,
    val cells: List<DayCell>,
    val habitStats: List<HabitStat>,
    val doneTotal: Int,
    val possibleTotal: Int
) {
    val percent: Int
        get() = if (possibleTotal > 0) doneTotal * 100 / possibleTotal else 0
}
