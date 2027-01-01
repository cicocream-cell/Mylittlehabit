package com.mylittleprogress.reminder

import android.content.Context
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.flow.first
import java.time.LocalDate

// Kata-kata mode marah. Yang disentil perilakunya, bukan orangnya.
object Pedas {
    const val TITLE = "\uD83D\uDE21 Habit-mu belum dikerjakan!"
    const val TITLE_SNOOZE = "\uD83E\uDD2C Sudah ditunda, masih belum juga?!"

    private val first = listOf(
        "Rebahan terus, progresnya kapan? Bangun, kerjakan sekarang!",
        "Niatnya kemarin menggebu, hari ini mana buktinya?",
        "Scroll bisa berjam-jam, satu habit saja tidak sempat?",
        "Alasanmu sudah hafal. Sekarang giliran aksinya!",
        "Streak tidak jalan sendiri. Gerak!",
        "Target besar, tapi mulai saja ditunda. Ayo!",
        "Nanti, nanti, nanti... tahu-tahu tahun depan. Sekarang!"
    )

    private val snoozed = listOf(
        "Tunda lagi? Yang maju cuma jamnya, progresmu diam.",
        "10 menitmu sudah habis. Alasan baru tidak diterima.",
        "Alarm ini lebih konsisten daripada kamu. Buktikan sebaliknya!"
    )

    fun line(snooze: Boolean, seed: Int): String {
        val list = if (snooze) snoozed else first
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
        return if (notifId == ReminderReceiver.NOTIFICATION_ID) pending.isNotEmpty()
        else pending.any { HabitReminderReceiver.NOTIFICATION_ID_BASE + it.id.toInt() == notifId }
    }
}
