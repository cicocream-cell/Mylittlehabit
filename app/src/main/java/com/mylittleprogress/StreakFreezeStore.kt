package com.mylittleprogress

import kotlinx.coroutines.flow.MutableStateFlow
import android.content.Context
import java.time.LocalDate
import java.time.YearMonth

/** Menyimpan tanggal "Hari istirahat" (Streak Freeze) per bulan agar streak tidak putus. */
object StreakFreezeStore {
    private const val PREFS = "streak_freeze"
    private const val KEY_DATES = "frozen_dates"
    const val MAX_PER_MONTH = 2

    /** Naik setiap hari istirahat berubah, supaya streak dihitung ulang. */
    val changes = MutableStateFlow(0)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun allDates(context: Context): Set<String> =
        (prefs(context).getStringSet(KEY_DATES, emptySet()) ?: emptySet()).toSet()

    fun isFrozen(context: Context, date: LocalDate): Boolean =
        date.toString() in allDates(context)

    fun countInMonth(context: Context, month: YearMonth): Int {
        val prefix = month.toString() + "-"
        return allDates(context).count { it.startsWith(prefix) }
    }

    /**
     * Toggle hari istirahat untuk [date]. Mengembalikan true jika berhasil diubah,
     * atau false jika kuota bulan tersebut sudah habis.
     */
    fun toggle(context: Context, date: LocalDate): Boolean {
        val key = date.toString()
        val current = allDates(context).toMutableSet()
        if (key in current) {
            current.remove(key)
        } else {
            val month = YearMonth.from(date)
            if (current.count { it.startsWith("$month-") } >= MAX_PER_MONTH) {
                return false
            }
            current.add(key)
        }
        prefs(context).edit().putStringSet(KEY_DATES, HashSet(current)).apply()
        changes.value++
        return true
    }
}
