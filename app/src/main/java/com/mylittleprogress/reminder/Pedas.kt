package com.mylittleprogress.reminder

import android.content.Context
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.R
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.flow.first
import java.time.LocalDate

// Nunas, maskot tunas: ramah dulu, makin galak kalau habit terus diabaikan.
object Pedas {
    const val MAX_LEVEL = 3

    private val titles = listOf(
        "\uD83C\uDF31 Nunas mengingatkan",
        "\uD83D\uDE10 Nunas masih menunggu",
        "\uD83D\uDE20 Nunas mulai kesal",
        "\uD83D\uDE21 Nunas MARAH!"
    )

    private val lines = listOf(
        listOf(
            "Hai! Waktunya sedikit progres. Pelan-pelan saja.",
            "Satu langkah kecil hari ini, yuk!",
            "Aku siap menemani. Mulai sekarang, ya?"
        ),
        listOf(
            "Hmm, tadi katanya mau dikerjakan?",
            "Aku masih nunggu, lho. Daunku mulai layu.",
            "Ditunda sebentar boleh, dilupakan jangan."
        ),
        listOf(
            "Scroll bisa lama, satu habit saja tidak sempat?",
            "Alasanmu sudah hafal. Sekarang giliran aksinya!",
            "Yang maju cuma jamnya, progresmu diam."
        ),
        listOf(
            "CUKUP REBAHANNYA! Bangun dan kerjakan sekarang!",
            "Alarm ini lebih konsisten daripada kamu. Buktikan sebaliknya!",
            "Nanti, nanti, nanti... tahu-tahu tahun depan. SEKARANG!"
        )
    )

    private val mascots = listOf(
        R.drawable.mascot_0, R.drawable.mascot_1, R.drawable.mascot_2, R.drawable.mascot_3
    )

    fun title(level: Int) = titles[level.coerceIn(0, MAX_LEVEL)]

    fun mascot(level: Int) = mascots[level.coerceIn(0, MAX_LEVEL)]

    fun line(level: Int, seed: Int): String {
        val list = lines[level.coerceIn(0, MAX_LEVEL)]
        return list[Math.floorMod(LocalDate.now().dayOfYear + seed, list.size)]
    }

    // Masih perlu diingatkan? Dipakai saat alarm tundaan berbunyi lagi.
    suspend fun stillPending(context: Context, notifId: Int): Boolean {
        val today = LocalDate.now()
        if (StreakFreezeStore.isFrozen(context, today)) return false
        val bit = 1 shl (today.dayOfWeek.value - 1)
        val archived = HabitArchiveStore.getIds(context)
        val pending = AppDatabase.get(context).habitDao()
            .observeHabits(today.toString())
            .first()
            .filter { it.id !in archived && !it.doneToday && (it.daysMask and bit) != 0 }
        return if (notifId == ReminderReceiver.NOTIFICATION_ID) {
            ReminderSettings.isEnabled(context) && pending.isNotEmpty()
        } else pending.any { it.remindAt >= 0 && HabitReminderReceiver.NOTIFICATION_ID_BASE + it.id.toInt() == notifId
        }
    }
}
