package com.mylittleprogress

import com.mylittleprogress.data.HabitDate
import com.mylittleprogress.data.HabitInfo
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalRewardsTest {
    private val january = YearMonth.of(2027, 1)
    private val today = LocalDate.of(2027, 2, 1)

    private fun habit(created: LocalDate) =
        HabitInfo(1, "Baca", created.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), 127, "")

    private fun days(range: IntRange) = range.map { HabitDate(1, january.atDay(it).toString()) }

    private fun score(created: LocalDate, done: IntRange) =
        monthScore(january, today, listOf(habit(created)), days(done), ZoneOffset.UTC)

    @Test
    fun delapanPuluhPersenMembukaHadiah() {
        val s = score(january.atDay(1), 1..25)
        assertEquals(31, s.possible)
        assertTrue(s.qualifies)
    }

    @Test
    fun hariIstirahatTidakMenurunkanPersentase() {
        val rest = setOf(january.atDay(30).toString(), january.atDay(31).toString())
        val s = monthScore(january, today, listOf(habit(january.atDay(1))), days(1..29), ZoneOffset.UTC, rest)
        assertEquals(29, s.possible)
        assertEquals(100, s.percent)
    }

    @Test
    fun dibawahBatasTidakMembukaHadiah() {
        assertFalse(score(january.atDay(1), 1..24).qualifies)
    }

    @Test
    fun mulaiDiAkhirBulanTidakDihitungSebulan() {
        assertFalse(score(january.atDay(25), 25..31).qualifies)
    }
}
