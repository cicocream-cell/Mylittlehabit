package com.mylittleprogress.reminder

import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.HabitArchiveStore
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mylittleprogress.MainActivity
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

internal const val EXTRA_HABIT_ID = "habit_id"
internal const val EXTRA_REMIND_AT = "remind_at"

// Satu alarm per kebiasaan, dibedakan lewat requestCode = id kebiasaan.
object HabitReminderScheduler {

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendingIntent(context: Context, habitId: Long, remindAt: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            Intent(context, HabitReminderReceiver::class.java)
                .putExtra(EXTRA_HABIT_ID, habitId)
                .putExtra(EXTRA_REMIND_AT, remindAt),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    // remindAt dalam menit sejak tengah malam. Di luar 0..1439 berarti batalkan pengingat.
    fun schedule(context: Context, habitId: Long, remindAt: Int) {
        val app = context.applicationContext
        if (remindAt !in 0 until 1440) {
            cancel(app, habitId)
            return
        }
        val now = LocalDateTime.now()
        var next = now
            .withHour(remindAt / 60)
            .withMinute(remindAt % 60)
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        AlarmSupport.set(app, millis, pendingIntent(app, habitId, remindAt))
    }

    fun cancel(context: Context, habitId: Long) {
        val app = context.applicationContext
        val existing = PendingIntent.getBroadcast(
            app,
            habitId.toInt(),
            Intent(app, HabitReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager(app).cancel(existing)
        existing.cancel()
    }

    // Menjadwalkan ulang semua pengingat (setelah HP menyala lagi atau aplikasi dibuka).
    suspend fun scheduleAll(context: Context) {
        val app = context.applicationContext
        val habits = AppDatabase.get(app).habitDao()
            .observeHabits(LocalDate.now().toString())
            .first()
        for (h in habits) {
            if (h.remindAt >= 0) schedule(app, h.id, h.remindAt)
        }
    }
}

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        val remindAt = intent.getIntExtra(EXTRA_REMIND_AT, -1)
        if (habitId < 0 || remindAt < 0) return

        // Jadwalkan besok lebih dulu, supaya tetap jalan walau langkah di bawah gagal.
        HabitReminderScheduler.schedule(app, habitId, remindAt)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val habit = AppDatabase.get(app).habitDao()
                    .observeHabits(today.toString())
                    .first()
                    .firstOrNull { it.id == habitId }

                if (habit == null || habit.remindAt < 0) {
                    HabitReminderScheduler.cancel(app, habitId)
                    return@launch
                }

                val bit = 1 shl (today.dayOfWeek.value - 1)
                val scheduledToday = (habit.daysMask and bit) != 0
                if (scheduledToday && !habit.doneToday &&
                    habitId !in HabitArchiveStore.getIds(app) &&
                    !StreakFreezeStore.isFrozen(app, today)) {
                    showNotification(app, habitId.toInt(), habit.name)
                }
            } catch (_: Exception) {
                // Pengingat boleh dilewati sekali, jangan sampai crash.
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(context: Context, habitKey: Int, name: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        if (AlarmSettings.isLoud(context)) {
            AlarmSupport.show(
                context, NOTIFICATION_ID_BASE + habitKey, "Waktunya: $name", null,
                AlarmSupport.CHANNEL_HABIT
            )
            return
        }

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Pengingat kebiasaan", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = "Waktunya: $name"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(if (AlarmSettings.isAngry(context)) Pedas.TITLE else "My Little Progress")
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (AlarmSettings.isAngry(context)) text + "\n" + Pedas.line(false, habitKey) else text
                )
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID_BASE + habitKey, notification)
    }

    companion object {
        private const val CHANNEL_ID = "habit_reminder"
        const val NOTIFICATION_ID_BASE = 2000
    }
}
