package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.mylittleprogress.OverviewState
import java.text.NumberFormat

class RankTier(val name: String, val minPoints: Int, val color: Int)

data class RankInfo(
    val name: String,
    val division: String,
    /** Urutan gelar, 1 sampai 9. */
    val level: Int,
    val points: Int,
    val color: Int,
    val onColor: Int,
    /** Isi bar menuju tingkat berikutnya, 0f..1f. */
    val fraction: Float,
    val pointsToNext: Int,
    val nextLabel: String,
    /** Nomor tingkat keseluruhan, naik terus. Dipakai untuk mendeteksi kenaikan gelar. */
    val step: Int
) {
    val title: String get() = "$name $division"
}

object Ranks {
    val tiers = listOf(
        RankTier("Pemula", 0, 0xFF9AA6B0.toInt()),
        RankTier("Perintis", 300, 0xFFB08D57.toInt()),
        RankTier("Penekun", 1_000, 0xFFB8C2CC.toInt()),
        RankTier("Pejuang", 2_500, 0xFF4FB3A9.toInt()),
        RankTier("Pendekar", 5_000, 0xFF7DBE96.toInt()),
        RankTier("Ahli", 9_000, 0xFF5B9BD5.toInt()),
        RankTier("Sepuh", 15_000, 0xFFA78BDB.toInt()),
        RankTier("Legenda", 25_000, 0xFFE0B040.toInt()),
        RankTier("Mitos", 40_000, 0xFFE5604D.toInt())
    )

    private val roman = listOf("III", "II", "I")
    private const val STAR_SPAN = 5_000

    /** Poin dihitung dari data yang sudah ada, jadi tidak perlu tabel baru. */
    fun points(o: OverviewState): Int {
        val comebacks = o.achievements.firstOrNull { it.title == "Bangkit lagi" }?.current ?: 0
        return o.totalChecks * 10 +
            o.perfectDays * 20 +
            o.bestStreak * 15 +
            o.achievements.count { it.unlocked } * 100 +
            comebacks * 50
    }

    private fun onColorFor(color: Int): Int =
        if (Color(color).luminance() > 0.5f) 0xFF10181D.toInt() else 0xFFFFFFFF.toInt()

    fun format(n: Int): String = NumberFormat.getInstance().format(n)

    fun rankFor(points: Int): RankInfo {
        val p = points.coerceAtLeast(0)
        val idx = tiers.indexOfLast { p >= it.minPoints }.coerceAtLeast(0)
        val t = tiers[idx]
        val next = tiers.getOrNull(idx + 1)
        val on = onColorFor(t.color)

        if (next == null) {
            // Gelar tertinggi: naik bintang tiap STAR_SPAN poin, tanpa batas.
            val into = p - t.minPoints
            val stars = 1 + into / STAR_SPAN
            val inStar = into % STAR_SPAN
            return RankInfo(
                name = t.name,
                division = "Bintang $stars",
                level = idx + 1,
                points = p,
                color = t.color,
                onColor = on,
                fraction = inStar / STAR_SPAN.toFloat(),
                pointsToNext = STAR_SPAN - inStar,
                nextLabel = "${t.name} Bintang ${stars + 1}",
                step = idx * 3 + (stars - 1)
            )
        }

        val span = next.minPoints - t.minPoints
        val into = p - t.minPoints
        val sub = (into * 3 / span).coerceIn(0, 2)
        val subMin = t.minPoints + span * sub / 3
        val subMax = if (sub == 2) next.minPoints else t.minPoints + span * (sub + 1) / 3
        val frac = ((p - subMin).toFloat() / (subMax - subMin)).coerceIn(0f, 1f)
        return RankInfo(
            name = t.name,
            division = roman[sub],
            level = idx + 1,
            points = p,
            color = t.color,
            onColor = on,
            fraction = frac,
            pointsToNext = subMax - p,
            nextLabel = if (sub < 2) "${t.name} ${roman[sub + 1]}" else "${next.name} III",
            step = idx * 3 + sub
        )
    }

    fun stepTitle(step: Int): String {
        val last = tiers.size - 1
        val tier = (step / 3).coerceAtMost(last)
        return if (tier < last) "${tiers[tier].name} ${roman[step % 3]}"
        else "${tiers[last].name} Bintang ${step - last * 3 + 1}"
    }
}

/** Menyimpan gelar tertinggi yang pernah dicapai dan gelar yang sudah dirayakan. */
object RankStore {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("rank_prefs", Context.MODE_PRIVATE)

    fun peakStep(c: Context): Int = prefs(c).getInt("peak_step", -1)

    fun updatePeak(c: Context, step: Int) {
        if (step > peakStep(c)) prefs(c).edit().putInt("peak_step", step).apply()
    }

    fun celebratedStep(c: Context): Int = prefs(c).getInt("celebrated_step", -1)

    fun setCelebrated(c: Context, step: Int) {
        prefs(c).edit().putInt("celebrated_step", step).apply()
    }
}
