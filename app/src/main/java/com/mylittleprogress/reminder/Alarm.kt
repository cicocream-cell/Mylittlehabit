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
import com.mylittleprogress.MainActivity
import com.mylittleprogress.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

// Mode alarm: bunyi keras terus-menerus + layar penuh. Aktif secara bawaan.
object AlarmSettings {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE)

    fun isLoud(c: Context) = prefs(c).getBoolean("loud", true)

    fun setLoud(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("loud", value).apply()
    }

    // Mode marah: emoji marah dan kata-kata pedas. Aktif secara bawaan.
    fun isAngry(c: Context) = prefs(c).getBoolean("angry", true)

    fun setAngry(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("angry", value).apply()
    }
}

object AlarmSupport {
    const val ACTION_SHOW = "com.mylittleprogress.alarm.SHOW"
    const val ACTION_SNOOZE = "com.mylittleprogress.alarm.SNOOZE"
    const val EXTRA_NOTIF_ID = "notif_id"
    const val EXTRA_TEXT = "text"
    const val EXTRA_CHANNEL = "channel"
    const val EXTRA_LEVEL = "level"
    const val EXTRA_DAY = "day"
    const val FOLLOW_UP_MINUTES = 30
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
                .putExtra(EXTRA_LEVEL, level)
                .putExtra(EXTRA_DAY, LocalDate.now().toString()),
            FLAGS
        )

    private fun channelName(id: String) =
        if (id == CHANNEL_DAILY) "Alarm harian" else "Alarm kebiasaan"

    fun show(
        context: Context, id: Int, text: String, bigText: String?, channelId: String,
        level: Int = 0
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (!AlarmSettings.isLoud(context)) {
            showQuiet(context, id, text, bigText, channelId, level)
            return
        }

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
        manager.createNotificationChannel(channel)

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

        val builder = NotificationCompat.Builder(context, effectiveChannel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60 * 1000L)
        decorate(context, builder, id, text, bigText, channelId, level)

        val notification = builder.build()
        // Bunyi diulang sampai notifikasi dimatikan (Tunda, diketuk, atau digeser).
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
        }
        scheduleFollowUp(context, id, text, channelId, level)
    }

    // Maskot, kata-kata, dan tombol yang sama untuk notifikasi biasa maupun alarm.
    private fun decorate(
        context: Context, builder: NotificationCompat.Builder, id: Int, text: String,
        bigText: String?, channelId: String, level: Int
    ) {
        val angry = AlarmSettings.isAngry(context)
        val shown = if (angry) level else 0
        val detail = if (angry || bigText == null) text + "\n" + Pedas.line(shown, id) else bigText
        val snooze = actionIntent(context, ACTION_SNOOZE, id, text, channelId, 1, level)

        fun views(layout: Int, body: String) = RemoteViews(context.packageName, layout).apply {
            setInt(R.id.notif_root, "setBackgroundResource", background(shown))
            setImageViewResource(R.id.notif_face, Pedas.mascot(shown))
            setTextViewText(R.id.notif_text, body)
            setTextViewText(R.id.notif_snooze, "Tunda $SNOOZE_MINUTES mnt")
            setOnClickPendingIntent(R.id.notif_snooze, snooze)
        }

        val expanded = views(R.layout.notif_alarm_big, detail)
        expanded.setInt(R.id.notif_text, "setMaxLines", 5)

        builder.setContentTitle(Pedas.title(shown))
            .setContentText(text)
            .setColor(color(shown))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views(R.layout.notif_alarm_small, text))
            .setCustomHeadsUpContentView(views(R.layout.notif_alarm_big, text))
            .setCustomBigContentView(expanded)
    }

    // Warna mengikuti ekspresi Nunas: ramah, menunggu, kesal, marah.
    private fun color(level: Int) = when (level.coerceIn(0, Pedas.MAX_LEVEL)) {
        0 -> 0xFF2E7D32.toInt()
        1 -> 0xFF8D6E00.toInt()
        2 -> 0xFFC2410C.toInt()
        else -> 0xFFC62828.toInt()
    }

    private fun background(level: Int) = when (level.coerceIn(0, Pedas.MAX_LEVEL)) {
        0 -> R.drawable.notif_bg_happy
        1 -> R.drawable.notif_bg_flat
        2 -> R.drawable.notif_bg_annoyed
        else -> R.drawable.notif_bg_angry
    }

    private fun showQuiet(
        context: Context, id: Int, text: String, bigText: String?, channelId: String, level: Int
    ) {
        val daily = channelId == CHANNEL_DAILY
        val quietChannel = if (daily) "daily_reminder" else "habit_reminder"
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(
                quietChannel, if (daily) "Pengingat harian" else "Pengingat kebiasaan",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val builder = NotificationCompat.Builder(context, quietChannel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
        decorate(context, builder, id, text, bigText, channelId, level)
        try {
            manager.notify(id, builder.build())
        } catch (_: SecurityException) {
        }
        scheduleFollowUp(context, id, text, channelId, level)
    }

    // Belum dicentang juga: datang lagi dengan tahap yang lebih galak.
    private fun scheduleFollowUp(
        context: Context, id: Int, text: String, channelId: String, level: Int
    ) {
        if (!AlarmSettings.isAngry(context) || level >= Pedas.MAX_LEVEL) return
        val millis = System.currentTimeMillis() + FOLLOW_UP_MINUTES * 60_000L
        set(context, millis, actionIntent(context, ACTION_SHOW, id, text, channelId, 3, level + 1))
    }

    fun stop(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    fun snooze(context: Context, id: Int, text: String, channelId: String, level: Int) {
        stop(context, id)
        val millis = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        val next = (level + 1).coerceAtMost(Pedas.MAX_LEVEL)
        // Menggantikan susulan otomatis, karena PendingIntent-nya sama.
        set(context, millis, actionIntent(context, ACTION_SHOW, id, text, channelId, 3, next))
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
                // Susulan hanya berlaku di hari yang sama.
                if (intent.getStringExtra(AlarmSupport.EXTRA_DAY) != LocalDate.now().toString()) return
                // Tundaan tidak perlu berbunyi kalau habitnya sudah dicentang.
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (runCatching { Pedas.stillPending(app, id) }.getOrDefault(true)) {
                            AlarmSupport.show(app, id, text, null, channel, level)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
