package com.mylittleprogress

import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Satu pencapaian: [current] sudah sampai mana dari [target]. */
data class Achievement(
    val title: String,
    val description: String,
    val current: Int,
    val target: Int
) {
    val unlocked: Boolean get() = current >= target
    val fraction: Float get() = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
}

data class OverviewState(
    /** Sel heatmap: urut per minggu (Senin..Minggu), minggu paling lama lebih dulu. */
    val heat: List<DayCell>,
    val achievements: List<Achievement>,
    val bestStreak: Int,
    val totalChecks: Int,
    val perfectDays: Int
)

object Overview {
    const val WEEKS = 16

    private fun scheduledOnDay(mask: Int, date: LocalDate): Boolean =
        (mask and (1 shl (date.dayOfWeek.value - 1))) != 0

    fun build(
        today: LocalDate,
        habits: List<HabitInfo>,
        completions: List<HabitDate>,
        zone: ZoneId,
        frozenDates: Set<String> = emptySet(),
        archived: Set<Long> = emptySet()
    ): OverviewState {
        val createdOf: Map<Long, LocalDate> = habits.associate {
            it.id to Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate()
        }
        val doneDates: Map<Long, Set<String>> = completions
            .groupBy { it.habitId }
            .mapValues { entry -> entry.value.map { it.date }.toSet() }

        // Hanya kebiasaan yang sudah dibuat dan terjadwal pada hari itu yang dihitung.
        fun cellFor(d: LocalDate, skipRest: Boolean = false): DayCell {
            val key = d.toString()
            val due = habits.filter { h ->
                val created = createdOf[h.id] ?: d
                h.id !in archived && !created.isAfter(d) && scheduledOnDay(h.daysMask, d) &&
                    !(skipRest && key in frozenDates && doneDates[h.id]?.contains(key) != true)
            }
            val done = due.count { h -> doneDates[h.id]?.contains(key) == true }
            return DayCell(date = d, done = done, total = due.size, isFuture = d.isAfter(today))
        }

        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = monday.minusWeeks((WEEKS - 1).toLong())
        val heat = (0 until WEEKS * 7).map { cellFor(start.plusDays(it.toLong()), skipRest = true) }

        // Hari sempurna: semua kebiasaan terjadwal hari itu selesai.
        var perfect = 0
        val first = createdOf.values.minOrNull()
        if (first != null) {
            var d: LocalDate = first
            while (!d.isAfter(today)) {
                val c = cellFor(d)
                if (c.total > 0 && c.done == c.total) perfect++
                d = d.plusDays(1)
            }
        }

        // Streak terpanjang satu kebiasaan: hari terjadwal berturut-turut yang dicentang.
        fun longestStreak(h: HabitInfo): Int {
            val set = doneDates[h.id] ?: return 0
            var d = createdOf[h.id] ?: return 0
            var best = 0
            var run = 0
            while (!d.isAfter(today)) {
                if (scheduledOnDay(h.daysMask, d)) {
                    val key = d.toString()
                    if (key in set) {
                        run++
                        if (run > best) best = run
                    } else if (key !in frozenDates) {
                        run = 0
                    }
                }
                d = d.plusDays(1)
            }
            return best
        }
        val bestStreak = habits.maxOfOrNull { longestStreak(it) } ?: 0

        // Bangkit lagi: setelah streak minimal 3 hari putus, kebiasaan yang sama kembali
        // mencapai 3 hari berturut-turut. Hari ini yang belum dicentang tidak dianggap putus.
        fun comebacksOf(h: HabitInfo): Int {
            val set = doneDates[h.id] ?: return 0
            var d = createdOf[h.id] ?: return 0
            var run = 0
            var broken = false
            var count = 0
            while (!d.isAfter(today)) {
                if (scheduledOnDay(h.daysMask, d)) {
                    if (d.toString() in set) {
                        run++
                        if (run == 3 && broken) {
                            count++
                            broken = false
                        }
                    } else if (d != today && d.toString() !in frozenDates) {
                        if (run >= 3) broken = true
                        run = 0
                    }
                }
                d = d.plusDays(1)
            }
            return count
        }
        val comebacks = habits.sumOf { comebacksOf(it) }
        val total = completions.size

        val achievements = listOf(
            Achievement("Langkah pertama", "Centang kebiasaan pertamamu", total, 1),
            Achievement("10 centang", "Total 10 centang", total, 10),
            Achievement("100 centang", "Total 100 centang", total, 100),
            Achievement("500 centang", "Total 500 centang", total, 500),
            Achievement("Streak 7 hari", "Satu kebiasaan, 7 hari terjadwal berturut-turut", bestStreak, 7),
            Achievement("Streak 30 hari", "Satu kebiasaan, 30 hari terjadwal berturut-turut", bestStreak, 30),
            Achievement("Streak 100 hari", "Satu kebiasaan, 100 hari terjadwal berturut-turut", bestStreak, 100),
            Achievement("7 hari sempurna", "Semua kebiasaan hari itu selesai, 7 kali", perfect, 7),
            Achievement("30 hari sempurna", "Semua kebiasaan hari itu selesai, 30 kali", perfect, 30),
            Achievement("Bangkit lagi", "Streak sempat putus, lalu kamu kembali dan membangunnya lagi hingga 3 hari", comebacks, 1),
            Achievement("Bangkit 3 kali", "Tiga kali kembali setelah streak putus. Jatuh itu wajar, kembali itu yang penting", comebacks, 3)
        )

        return OverviewState(
            heat = heat,
            achievements = achievements,
            bestStreak = bestStreak,
            totalChecks = total,
            perfectDays = perfect
        )
    }
}
