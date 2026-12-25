package com.mylittleprogress

import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class OverviewTest {

    private val zone = ZoneOffset.UTC

    private fun habit(
        id: Long,
        name: String,
        createdDate: LocalDate,
        daysMask: Int = 127,
        category: String = ""
    ) = HabitInfo(
        id = id,
        name = name,
        createdAt = createdDate.atStartOfDay(zone).toInstant().toEpochMilli(),
        daysMask = daysMask,
        category = category
    )

    @Test
    fun emptyState_returnsZeroStatsAndFullHeatmap() {
        val today = LocalDate.of(2026, 12, 24)
        val state = Overview.build(today, emptyList(), emptyList(), zone)

        assertEquals(Overview.WEEKS * 7, state.heat.size)
        assertEquals(0, state.bestStreak)
        assertEquals(0, state.totalChecks)
        assertEquals(0, state.perfectDays)
        assertTrue(state.achievements.none { it.unlocked })
        assertTrue(state.heat.any { it.isFuture })
    }

    @Test
    fun dailyHabit_calculatesStreakPerfectDaysAndAchievements() {
        val start = LocalDate.of(2026, 12, 1)
        val today = start.plusDays(6) // 7 hari berturut-turut
        val habits = listOf(habit(1L, "Membaca", start))
        val completions = (0L..6L).map { HabitDate(1L, start.plusDays(it).toString()) }

        val state = Overview.build(today, habits, completions, zone)

        assertEquals(7, state.bestStreak)
        assertEquals(7, state.totalChecks)
        assertEquals(7, state.perfectDays)

        val firstStep = state.achievements.first { it.title == "Langkah pertama" }
        val streak7 = state.achievements.first { it.title == "Streak 7 hari" }
        val perfect7 = state.achievements.first { it.title == "7 hari sempurna" }
        val checks10 = state.achievements.first { it.title == "10 centang" }

        assertTrue(firstStep.unlocked)
        assertTrue(streak7.unlocked)
        assertTrue(perfect7.unlocked)
        assertFalse(checks10.unlocked)
        assertEquals(7, checks10.current)
    }

    @Test
    fun scheduledDaysOnly_doesNotBreakStreakOnOffDays() {
        // Senin (bit 0 = 1) dan Rabu (bit 2 = 4) -> mask 5
        val monday = LocalDate.of(2026, 12, 7)
        val nextWednesday = LocalDate.of(2026, 12, 16)
        val habits = listOf(habit(1L, "Olahraga", monday, daysMask = 5))
        val completions = listOf(
            HabitDate(1L, "2026-12-07"), // Senin
            HabitDate(1L, "2026-12-09"), // Rabu
            HabitDate(1L, "2026-12-14"), // Senin
            HabitDate(1L, "2026-12-16")  // Rabu
        )

        val state = Overview.build(nextWednesday, habits, completions, zone)

        assertEquals(4, state.bestStreak)
        assertEquals(4, state.perfectDays)
    }

    @Test
    fun comeback_detectedAfterBrokenStreakOfThree() {
        val start = LocalDate.of(2026, 12, 1)
        val today = start.plusDays(6)
        val habits = listOf(habit(1L, "Belajar", start))
        // Hari 0,1,2 dicentang; hari 3 terlewat; hari 4,5,6 dicentang kembali
        val completions = listOf(0L, 1L, 2L, 4L, 5L, 6L).map {
            HabitDate(1L, start.plusDays(it).toString())
        }

        val state = Overview.build(today, habits, completions, zone)
        val comeback = state.achievements.first { it.title == "Bangkit lagi" }

        assertEquals(3, state.bestStreak)
        assertEquals(1, comeback.current)
        assertTrue(comeback.unlocked)
    }

    @Test
    fun todayUnchecked_doesNotCountAsBrokenForComeback() {
        val start = LocalDate.of(2026, 12, 1)
        val today = start.plusDays(3) // Hari 3 belum dicentang
        val habits = listOf(habit(1L, "Jurnal", start))
        val completions = listOf(0L, 1L, 2L).map {
            HabitDate(1L, start.plusDays(it).toString())
        }

        val state = Overview.build(today, habits, completions, zone)
        val comeback = state.achievements.first { it.title == "Bangkit lagi" }

        assertEquals(3, state.bestStreak)
        assertEquals(0, comeback.current)
        assertFalse(comeback.unlocked)
    }

    @Test
    fun zeroTotals_returnSafeFractionsAndPercent() {
        val cell = DayCell(LocalDate.of(2026, 12, 24), done = 0, total = 0, isFuture = false)
        val progress = ProgressState(
            period = Period.WEEK,
            title = "Minggu ini",
            canGoNext = false,
            cells = listOf(cell),
            habitStats = emptyList(),
            doneTotal = 0,
            possibleTotal = 0
        )

        assertEquals(0f, cell.fraction, 0.0001f)
        assertEquals(0, progress.percent)
    }

    @Test
    fun frozenDate_preservesStreakWithoutBreaking() {
        val start = LocalDate.of(2026, 12, 1)
        val today = start.plusDays(4)
        val habits = listOf(habit(1L, "Olahraga", start))
        // Hari 2 tidak dicentang, tetapi ditandai sebagai hari istirahat (freeze)
        val completions = listOf(0L, 1L, 3L, 4L).map {
            HabitDate(1L, start.plusDays(it).toString())
        }
        val frozen = setOf(start.plusDays(2).toString())

        val state = Overview.build(today, habits, completions, zone, frozenDates = frozen)

        assertEquals(4, state.bestStreak)
    }
}
