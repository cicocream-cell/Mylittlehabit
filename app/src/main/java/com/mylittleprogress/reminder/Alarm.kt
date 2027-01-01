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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mylittleprogress.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
    const val ACTION_STOP = "com.mylittleprogress.alarm.STOP"
    const val ACTION_SNOOZE = "com.mylittleprogress.alarm.SNOOZE"
    const val EXTRA_NOTIF_ID = "notif_id"
    const val EXTRA_TEXT = "text"
    const val EXTRA_CHANNEL = "channel"
    const val EXTRA_SNOOZED = "snoozed"
    const val SNOOZE_MINUTES = 10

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
        c: Context, action: String, id: Int, text: String, channel: String, slot: Int
    ): PendingIntent =
        PendingIntent.getBroadcast(
            c,
            id * 4 + slot,
            Intent(c, AlarmActionReceiver::class.java)
                .setAction(action)
                .putExtra(EXTRA_NOTIF_ID, id)
                .putExtra(EXTRA_TEXT, text)
                .putExtra(EXTRA_CHANNEL, channel),
            FLAGS
        )

    private fun channelName(id: String) =
        if (id == CHANNEL_DAILY) "Alarm harian" else "Alarm kebiasaan"

    fun show(
        context: Context, id: Int, text: String, bigText: String?, channelId: String,
        snoozed: Boolean = false
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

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
                .putExtra(EXTRA_SNOOZED, snoozed)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            FLAGS
        )

        val angry = AlarmSettings.isAngry(context)
        val pedas = if (angry) Pedas.line(snoozed, id) else null
        val title = when {
            !angry -> "My Little Progress"
            snoozed -> Pedas.TITLE_SNOOZE
            else -> Pedas.TITLE
        }

        val builder = NotificationCompat.Builder(context, effectiveChannel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60 * 1000L)
            .addAction(0, "Matikan", actionIntent(context, ACTION_STOP, id, text, channelId, 0))
            .addAction(
                0, "Tunda $SNOOZE_MINUTES mnt",
                actionIntent(context, ACTION_SNOOZE, id, text, channelId, 1)
            )
        val detail = if (pedas != null) text + "\n" + pedas else bigText
        if (detail != null) builder.setStyle(NotificationCompat.BigTextStyle().bigText(detail))
        if (angry) builder.setColor(0xFFD32F2F.toInt())

        val notification = builder.build()
        // Bunyi diulang sampai notifikasi dimatikan (Selesai, Tunda, atau digeser).
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun stop(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    fun snooze(context: Context, id: Int, text: String, channelId: String) {
        stop(context, id)
        val millis = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        val op = actionIntent(context, ACTION_SHOW, id, text, channelId, 3)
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
        when (intent.action) {
            AlarmSupport.ACTION_STOP -> AlarmSupport.stop(app, id)
            AlarmSupport.ACTION_SNOOZE -> AlarmSupport.snooze(app, id, text, channel)
            AlarmSupport.ACTION_SHOW -> {
                // Tundaan tidak perlu berbunyi kalau habitnya sudah dicentang.
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (runCatching { Pedas.stillPending(app, id) }.getOrDefault(true)) {
                            AlarmSupport.show(app, id, text, null, channel, snoozed = true)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
