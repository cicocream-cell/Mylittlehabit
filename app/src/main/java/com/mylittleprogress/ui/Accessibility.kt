package com.mylittleprogress.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.mylittleprogress.DayCell
import java.time.format.DateTimeFormatter
import java.util.Locale

object A11y {
    private const val PREFS = "a11y"
    private const val KEY_HAPTIC = "haptic"
    private const val KEY_REDUCE_MOTION = "reduce_motion"

    var haptic by mutableStateOf(true)
        private set

    var reduceMotion by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        haptic = p.getBoolean(KEY_HAPTIC, true)
        reduceMotion = p.getBoolean(KEY_REDUCE_MOTION, false)
    }

    fun setHaptic(context: Context, on: Boolean) {
        haptic = on
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAPTIC, on).apply()
    }

    fun setReduceMotion(context: Context, on: Boolean) {
        reduceMotion = on
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_REDUCE_MOTION, on).apply()
    }
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    val system = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    return system || A11y.reduceMotion
}

@Composable
fun rememberHaptic(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        if (A11y.haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

private val idLocale: Locale = Locale.forLanguageTag("id-ID")
private val dayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", idLocale)

val fullDayNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

fun DayCell.a11yLabel(): String {
    val d = date.format(dayFormat)
    return when {
        isFuture -> "$d, belum tiba"
        total == 0 -> "$d, tidak ada kebiasaan"
        else -> "$d, $done dari $total kebiasaan selesai"
    }
}
