package com.mylittleprogress.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.MainActivity
import com.mylittleprogress.R
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Widget layar utama ringkas: menampilkan progres hari ini dan membuka aplikasi saat diketuk. */
class HabitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAll(context.applicationContext, appWidgetManager, appWidgetIds)
            } catch (e: Exception) {
                Log.w("HabitWidget", "Gagal memperbarui widget", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun refresh(context: Context) {
            val app = context.applicationContext
            val mgr = AppWidgetManager.getInstance(app)
            val ids = mgr.getAppWidgetIds(ComponentName(app, HabitWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateAll(app, mgr, ids)
                } catch (e: Exception) {
                    Log.w("HabitWidget", "Gagal menyegarkan widget", e)
                }
            }
        }

        private suspend fun updateAll(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val today = LocalDate.now()
            val frozen = StreakFreezeStore.isFrozen(context, today)
            val archived = HabitArchiveStore.getIds(context)
            val habits = AppDatabase.get(context).habitDao()
                .observeHabits(today.toString())
                .first()
                .filter { it.id !in archived }

            val bit = 1 shl (today.dayOfWeek.value - 1)
            val due = habits.filter { (it.daysMask and bit) != 0 }
            val done = due.count { it.doneToday }
            val total = due.size
            val pct = if (total > 0) (done * 100 / total) else 0

            val subtitle = when {
                frozen -> "Hari istirahat aktif"
                total == 0 -> "Belum ada jadwal hari ini"
                done == total -> "Semua tuntas hari ini!"
                else -> "$done dari $total selesai ($pct%)"
            }
            val badge = when {
                frozen -> "Zzz"
                total == 0 -> "-"
                else -> "$pct%"
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_habits).apply {
                    setTextViewText(R.id.widget_title, "My Little Progress")
                    setTextViewText(R.id.widget_subtitle, subtitle)
                    setTextViewText(R.id.widget_percent, badge)
                    setProgressBar(R.id.widget_progress, 100, if (frozen) 100 else pct, false)
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
