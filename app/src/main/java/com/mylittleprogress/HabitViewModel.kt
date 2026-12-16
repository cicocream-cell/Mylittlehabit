package com.mylittleprogress

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class NoteViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("day_notes", Context.MODE_PRIVATE)

    private val _notes = MutableStateFlow(load())
    val notes: StateFlow<Map<String, String>> = _notes

    private fun load(): Map<String, String> {
        val result = HashMap<String, String>()
        for (entry in prefs.all.entries) {
            val value = entry.value
            if (value is String) result[entry.key] = value
        }
        return result
    }

    fun save(date: String, text: String) {
        val clean = text.trim().take(300)
        val editor = prefs.edit()
        if (clean.isEmpty()) {
            editor.remove(date)
        } else {
            editor.putString(date, clean)
        }
        editor.apply()
        _notes.value = load()
    }
}
