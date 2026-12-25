package com.mylittleprogress.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mylittleprogress.ui.ThemeStore
import com.mylittleprogress.ui.AppThemePalette
import androidx.compose.ui.graphics.toArgb
import android.os.Build
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.view.View
import android.widget.RemoteViews
import androidx.room.withTransaction
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.MainActivity
import com.mylittleprogress.R
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.recordAmount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Widget layar utama interaktif: menampilkan progres & hingga 3 kebiasaan yang bisa dicentang langsung. */
class HabitWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CHECK_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val pending = goAsync()
            val app = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    checkHabit(app, habitId)
                    val mgr = AppWidgetManager.getInstance(app)
                    val ids = mgr.getAppWidgetIds(ComponentName(app, HabitWidgetProvider::class.java))
                    if (ids.isNotEmpty()) updateAll(app, mgr, ids)
                } catch (e: Exception) {
                    Log.w("HabitWidget", "Gagal mencentang kebiasaan dari widget", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }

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
        const val ACTION_CHECK_HABIT = "com.mylittleprogress.widget.ACTION_CHECK_HABIT"
        const val EXTRA_HABIT_ID = "habit_id"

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

        private suspend fun checkHabit(context: Context, habitId: Long) {
            val today = LocalDate.now().toString()
            val db = AppDatabase.get(context)
            val dao = db.habitDao()
            val habit = dao.observeHabits(today).first().firstOrNull { it.id == habitId } ?: return
            if (habit.doneToday) return
            if (habit.targetValue > 0) {
                db.withTransaction {
                    dao.recordAmount(habit.id, today, habit.targetValue, habit.targetValue)
                }
            } else {
                dao.insertCompletion(CompletionEntity(habit.id, today))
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
            val pendingHabits = if (frozen) emptyList() else due.filter { !it.doneToday }.take(3)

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
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            ThemeStore.init(context)
            val palette = AppThemePalette.fromId(ThemeStore.selectedId)
            val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDark = nightMode == Configuration.UI_MODE_NIGHT_YES
            val accentArgb = (if (isDark) palette.darkPrimary else palette.lightPrimary).toArgb()

            val rowIds = listOf(R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_habits).apply {
                    setTextViewText(R.id.widget_title, "My Little Progress")
                    setTextViewText(R.id.widget_subtitle, subtitle)
                    setTextViewText(R.id.widget_percent, badge)
                    setTextColor(R.id.widget_percent, accentArgb)
                    setProgressBar(R.id.widget_progress, 100, if (frozen) 100 else pct, false)
                    if (Build.VERSION.SDK_INT >= 31) {
                        setColorStateList(
                            R.id.widget_progress,
                            "setProgressTintList",
                            ColorStateList.valueOf(accentArgb)
                        )
                    }
                    setOnClickPendingIntent(R.id.widget_header, openPending)

                    for (i in rowIds.indices) {
                        val rowId = rowIds[i]
                        val h = pendingHabits.getOrNull(i)
                        if (h == null) {
                            setViewVisibility(rowId, View.GONE)
                        } else {
                            setViewVisibility(rowId, View.VISIBLE)
                            setTextViewText(rowId, "○  ${h.name}")
                            val checkIntent = Intent(context, HabitWidgetProvider::class.java).apply {
                                action = ACTION_CHECK_HABIT
                                putExtra(EXTRA_HABIT_ID, h.id)
                            }
                            val checkPending = PendingIntent.getBroadcast(
                                context,
                                (1000 + (h.id % 100000)).toInt(),
                                checkIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            setOnClickPendingIntent(rowId, checkPending)
                        }
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
