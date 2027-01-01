package com.mylittleprogress.reminder

import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.StreakFreezeStore
import android.util.Log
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
import com.mylittleprogress.Motivation
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// Pengaturan pengingat: mati secara bawaan, jam awal 20.00.
object ReminderSettings {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE)

    fun isEnabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun hour(c: Context) = prefs(c).getInt("hour", 20)
    fun minute(c: Context) = prefs(c).getInt("minute", 0)

    fun setEnabled(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("enabled", value).apply()
    }

    fun setTime(c: Context, hour: Int, minute: Int) {
        prefs(c).edit().putInt("hour", hour).putInt("minute", minute).apply()
    }
}

object ReminderScheduler {
    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    // Menjadwalkan pengingat berikutnya (hari ini bila jamnya belum lewat, kalau tidak besok).
    fun schedule(context: Context) {
        val app = context.applicationContext
        val now = LocalDateTime.now()
        var next = now
            .withHour(ReminderSettings.hour(app))
            .withMinute(ReminderSettings.minute(app))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        AlarmSupport.set(app, millis, pendingIntent(app))
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        alarmManager(app).cancel(pendingIntent(app))
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (!ReminderSettings.isEnabled(app)) return

        // Jadwalkan hari berikutnya lebih dulu, supaya tetap jalan walau langkah di bawah gagal.
        ReminderScheduler.schedule(app)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habits = AppDatabase.get(app).habitDao()
                    .observeHabits(LocalDate.now().toString())
                    .first()
                val bit = 1 shl (LocalDate.now().dayOfWeek.value - 1)
                val archived = HabitArchiveStore.getIds(app)
                // Hari istirahat tidak perlu diingatkan.
                val left = if (StreakFreezeStore.isFrozen(app, LocalDate.now())) 0
                else habits.count { it.id !in archived && !it.doneToday && (it.daysMask and bit) != 0 }
                if (left > 0) showNotification(app, left)
            } catch (e: Exception) {
                Log.w("Reminder", "Gagal menampilkan pengingat harian", e)
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(context: Context, left: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        if (AlarmSettings.isLoud(context)) {
            val text = "Masih ada $left kebiasaan yang belum dicentang hari ini."
            val quote = Motivation.quote(Motivation.DayMood.REMINDER, LocalDate.now())
            AlarmSupport.show(
                context, NOTIFICATION_ID, text,
                text + System.lineSeparator() + quote, AlarmSupport.CHANNEL_DAILY
            )
            return
        }

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Pengingat harian", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mainText = "Masih ada $left kebiasaan yang belum dicentang hari ini."
        val quote = Motivation.quote(Motivation.DayMood.REMINDER, LocalDate.now())
        val fullText = mainText + System.lineSeparator() + quote

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(if (AlarmSettings.isAngry(context)) Pedas.TITLE else "My Little Progress")
            .setContentText(mainText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (AlarmSettings.isAngry(context)) mainText + "\n" + Pedas.line(false, left) else fullText
            ))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 1001
    }
}

// Menjadwalkan ulang setelah HP menyala lagi atau aplikasi diperbarui (alarm ikut terhapus).
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED && action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val app = context.applicationContext
        if (ReminderSettings.isEnabled(app)) ReminderScheduler.schedule(app)
        if (WeeklySummarySettings.isEnabled(app)) WeeklySummaryScheduler.schedule(app)

        // Pengingat per kebiasaan juga ikut dijadwalkan ulang.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HabitReminderScheduler.scheduleAll(app)
            } catch (e: Exception) {
                Log.w("Reminder", "Gagal menjadwalkan ulang pengingat setelah boot", e)
            } finally {
                pending.finish()
            }
        }
    }
}
