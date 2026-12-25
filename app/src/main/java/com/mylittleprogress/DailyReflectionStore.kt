package com.mylittleprogress

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/** Menyimpan dan membaca catatan refleksi harian per tanggal. */
object DailyReflectionStore {
    private const val PREFS = "daily_reflections"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context, date: LocalDate): String =
        prefs(context).getString(date.toString(), "") ?: ""

    fun save(context: Context, date: LocalDate, text: String) {
        val trimmed = text.trim()
        prefs(context).edit().apply {
            if (trimmed.isEmpty()) remove(date.toString())
            else putString(date.toString(), trimmed)
        }.apply()
    }

    fun allDates(context: Context): Set<String> =
        prefs(context).all
            .filterValues { (it as? String)?.isNotBlank() == true }
            .keys
            .toSet()

    fun toJson(context: Context): JSONObject {
        val json = JSONObject()
        for (entry in prefs(context).all.entries.sortedBy { it.key }) {
            val value = entry.value
            if (value is String) json.put(entry.key, value)
        }
        return json
    }

    fun replaceAll(context: Context, entries: Map<String, String>) {
        val editor = prefs(context).edit().clear()
        for ((k, v) in entries) editor.putString(k, v)
        editor.apply()
    }
}
