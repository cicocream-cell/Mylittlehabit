package com.mylittleprogress.reminder

import com.mylittleprogress.StreakFreezeStore
import java.time.Instant
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.MainActivity
import com.mylittleprogress.R
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object WeeklySummarySettings {
    private const val PREFS = "weekly_summary_prefs"
    private const val KEY_ENABLED = "enabled"

    fun isEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }
}

object WeeklySummaryScheduler {
    private const val REQUEST_CODE = 7701

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WeeklySummaryReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context) {
        val app = context.applicationContext
        val now = LocalDateTime.now()
        var target = LocalDateTime.of(
            now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)),
            LocalTime.of(20, 0)
        )
        if (!target.isAfter(now)) {
            target = target.plusWeeks(1)
        }
        val triggerAt = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val mgr = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(app))
        } catch (e: SecurityException) {
            Log.w("WeeklySummary", "Gagal menjadwalkan ringkasan mingguan", e)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        val mgr = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        mgr.cancel(pendingIntent(app))
    }
}

class WeeklySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (!WeeklySummarySettings.isEnabled(app)) return
        // Jadwalkan Minggu berikutnya lebih dulu.
        WeeklySummaryScheduler.schedule(app)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val start = today.minusDays(6)
                val dao = AppDatabase.get(app).habitDao()
                val archived = HabitArchiveStore.getIds(app)
                val habits = dao.observeHabitInfos().first().filter { it.id !in archived }
                if (habits.isEmpty()) return@launch

                val completions = dao.observeAllCompletions().first()
                    .groupBy { it.habitId }
                    .mapValues { e -> e.value.map { it.date }.toSet() }

                var totalPossible = 0
                var totalDone = 0
                var bestName: String? = null
                var bestRate = -1f

                for (h in habits) {
                    var hPossible = 0
                    var hDone = 0
                    val doneSet = completions[h.id] ?: emptySet()
                    val created = Instant.ofEpochMilli(h.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                    val frozen = StreakFreezeStore.allDates(app)
                    var d = start
                    while (!d.isAfter(today)) {
                        val bit = 1 shl (d.dayOfWeek.value - 1)
                        val rest = d.toString() in frozen && d.toString() !in doneSet
                        if (!d.isBefore(created) && !rest && (h.daysMask and bit) != 0) {
                            hPossible++
                            if (d.toString() in doneSet) hDone++
                        }
                        d = d.plusDays(1)
                    }
                    totalPossible += hPossible
                    totalDone += hDone
                    if (hPossible > 0) {
                        val rate = hDone.toFloat() / hPossible
                        if (rate > bestRate) {
                            bestRate = rate
                            bestName = h.name
                        }
                    }
                }

                if (totalPossible == 0) return@launch
                val pct = totalDone * 100 / totalPossible
                val msg = if (bestName != null && bestRate > 0f) {
                    "Minggu ini tuntas $pct%! Paling konsisten: $bestName."
                } else {
                    "Minggu ini tuntas $pct%. Siap mulai minggu baru?"
                }
                showNotification(app, msg)
            } catch (e: Exception) {
                Log.w("WeeklySummary", "Gagal menampilkan ringkasan mingguan", e)
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(context: Context, text: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            7702,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Ringkasan minggu ini")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Ringkasan mingguan",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    companion object {
        private const val CHANNEL_ID = "weekly_summary"
        private const val NOTIFICATION_ID = 7700
    }
}
