package com.mylittleprogress.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.widget.RemoteViews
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
import java.time.LocalDate

// Ekspresi dan warna alarm: makin sering ditunda, makin kesal.
enum class AlarmMood(val face: String, val color: Int, val background: Int) {
    HAPPY("\uD83D\uDE0A", 0xFF2E7D32.toInt(), R.drawable.notif_bg_happy),
    FLAT("\uD83D\uDE10", 0xFFB45309.toInt(), R.drawable.notif_bg_flat),
    ANGRY("\uD83D\uDE20", 0xFFC62828.toInt(), R.drawable.notif_bg_angry);

    companion object {
        fun of(level: Int) = entries[level.coerceIn(0, entries.lastIndex)]
    }
}

// Mode alarm: bunyi keras terus-menerus + layar penuh. Aktif secara bawaan.
object AlarmSettings {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE)

    fun isLoud(c: Context) = prefs(c).getBoolean("loud", true)

    fun setLoud(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("loud", value).apply()
    }
}

object AlarmSupport {
    const val ACTION_SHOW = "com.mylittleprogress.alarm.SHOW"
    const val ACTION_SNOOZE = "com.mylittleprogress.alarm.SNOOZE"
    const val EXTRA_NOTIF_ID = "notif_id"
    const val EXTRA_TEXT = "text"
    const val EXTRA_CHANNEL = "channel"
    const val EXTRA_LEVEL = "level"
    const val SNOOZE_MINUTES = 5

    const val CHANNEL_DAILY = "daily_alarm"
    const val CHANNEL_HABIT = "habit_alarm"

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun alarmManager(c: Context) = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun openAppIntent(c: Context): PendingIntent =
        PendingIntent.getActivity(
            c, 0,
            Intent(c, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            FLAGS
        )

    // Dipakai oleh semua penjadwal. Mode alarm memakai setAlarmClock: tepat waktu,
    // tidak ditunda mode hemat daya, dan tidak butuh izin alarm eksak.
    fun set(context: Context, millis: Long, operation: PendingIntent) {
        val am = alarmManager(context)
        try {
            if (AlarmSettings.isLoud(context)) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(millis, openAppIntent(context)), operation)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, operation)
            }
        } catch (_: SecurityException) {
            // Sistem menolak alarm eksak: pakai alarm biasa supaya aplikasi tidak crash.
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, operation)
            } catch (_: SecurityException) {
            }
        }
    }

    private fun actionIntent(
        c: Context, action: String, id: Int, text: String, channel: String, slot: Int, level: Int
    ): PendingIntent =
        PendingIntent.getBroadcast(
            c,
            id * 4 + slot,
            Intent(c, AlarmActionReceiver::class.java)
                .setAction(action)
                .putExtra(EXTRA_NOTIF_ID, id)
                .putExtra(EXTRA_TEXT, text)
                .putExtra(EXTRA_CHANNEL, channel)
                .putExtra(EXTRA_LEVEL, level),
            FLAGS
        )

    private fun channelName(id: String) =
        if (id == CHANNEL_DAILY) "Alarm harian" else "Alarm kebiasaan"

    private fun views(
        c: Context, layout: Int, text: String, mood: AlarmMood, snooze: PendingIntent
    ) = RemoteViews(c.packageName, layout).apply {
        setInt(R.id.notif_root, "setBackgroundResource", mood.background)
        setTextViewText(R.id.notif_face, mood.face)
        setTextViewText(R.id.notif_text, text)
        setTextViewText(R.id.notif_snooze, "Tunda $SNOOZE_MINUTES mnt")
        setOnClickPendingIntent(R.id.notif_snooze, snooze)
    }

    fun show(
        context: Context, id: Int, text: String, bigText: String?, channelId: String, level: Int = 0
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val loud = AlarmSettings.isLoud(context)
        // Mode senyap memakai channel biasa: tanpa nada alarm dan tanpa layar penuh.
        val quietId = if (channelId == CHANNEL_DAILY) "daily_reminder" else "habit_reminder"

        // Tiap nada punya channel sendiri, karena bunyi channel tidak bisa diubah.
        val effectiveChannel = ToneSettings.channelFor(context, channelId)
        manager.notificationChannels
            .filter { (it.id == channelId || it.id.startsWith("${channelId}_")) && it.id != effectiveChannel }
            .forEach { manager.deleteNotificationChannel(it.id) }

        val sound = ToneSettings.soundUri(context)
        val channel = NotificationChannel(
            effectiveChannel, channelName(channelId), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(
                sound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(
            if (loud) channel else NotificationChannel(
                quietId,
                if (channelId == CHANNEL_DAILY) "Pengingat harian" else "Pengingat kebiasaan",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )

        val fullScreen = PendingIntent.getActivity(
            context, id * 4 + 2,
            Intent(context, AlarmActivity::class.java)
                .putExtra(EXTRA_NOTIF_ID, id)
                .putExtra(EXTRA_TEXT, text)
                .putExtra(EXTRA_CHANNEL, channelId)
                .putExtra(EXTRA_LEVEL, level)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            FLAGS
        )

        val mood = AlarmMood.of(level)
        val snooze = actionIntent(context, ACTION_SNOOZE, id, text, channelId, 1, level)
        val small = views(context, R.layout.notif_alarm_small, text, mood, snooze)
        val big = views(context, R.layout.notif_alarm_big, text, mood, snooze)

        // Tampilan yang diperluas ikut memuat kutipan pengingat harian, bila ada.
        val expanded = views(context, R.layout.notif_alarm_big, bigText ?: text, mood, snooze)
        if (bigText != null) expanded.setInt(R.id.notif_text, "setMaxLines", 5)

        val builder = NotificationCompat.Builder(context, if (loud) effectiveChannel else quietId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("My Little Progress")
            .setContentText(text)
            .setColor(mood.color)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomHeadsUpContentView(big)
            .setCustomBigContentView(expanded)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)

        if (loud) {
            builder.setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreen, true)
                .setTimeoutAfter(10 * 60 * 1000L)
        }

        val notification = builder.build()
        // Bunyi diulang sampai notifikasi dimatikan (Tunda, diketuk, atau digeser).
        if (loud) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun stop(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    fun snooze(context: Context, id: Int, text: String, channelId: String, level: Int) {
        stop(context, id)
        val millis = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        val op = actionIntent(context, ACTION_SHOW, id, text, channelId, 3, level + 1)
        // set() menangani izin alarm presisi yang dicabut, supaya Tunda tidak membuat crash.
        set(context, millis, op)
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getIntExtra(AlarmSupport.EXTRA_NOTIF_ID, -1)
        if (id < 0) return
        val text = intent.getStringExtra(AlarmSupport.EXTRA_TEXT) ?: ""
        val channel = intent.getStringExtra(AlarmSupport.EXTRA_CHANNEL) ?: AlarmSupport.CHANNEL_HABIT
        val level = intent.getIntExtra(AlarmSupport.EXTRA_LEVEL, 0)
        when (intent.action) {
            AlarmSupport.ACTION_SNOOZE -> AlarmSupport.snooze(app, id, text, channel, level)
            AlarmSupport.ACTION_SHOW -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Jangan bunyi lagi kalau kebiasaannya sudah dicentang selama ditunda.
                        val today = LocalDate.now()
                        val habits = AppDatabase.get(app).habitDao()
                            .observeHabits(today.toString())
                            .first()
                        val done = if (channel == AlarmSupport.CHANNEL_HABIT) {
                            // 2000 = NOTIFICATION_ID_BASE di HabitReminderReceiver.
                            habits.any { it.id.toInt() == id - 2000 && it.doneToday }
                        } else {
                            val bit = 1 shl (today.dayOfWeek.value - 1)
                            val archived = HabitArchiveStore.getIds(app)
                            habits.none { it.id !in archived && !it.doneToday && (it.daysMask and bit) != 0 }
                        }
                        if (!done) AlarmSupport.show(app, id, text, null, channel, level)
                    } catch (_: Exception) {
                        AlarmSupport.show(app, id, text, null, channel, level)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
