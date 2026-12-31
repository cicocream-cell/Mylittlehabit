package com.mylittleprogress

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Menyimpan ID kebiasaan yang sedang diarsipkan (dijeda tanpa menghapus riwayat). */
object HabitArchiveStore {
    private const val PREFS = "habit_archive"
    private const val KEY_IDS = "archived_ids"

    var archivedIds by mutableStateOf<Set<Long>>(emptySet())
        private set

    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(context: Context) {
        if (loaded) return
        val raw = prefs(context).getStringSet(KEY_IDS, emptySet()) ?: emptySet()
        archivedIds = raw.mapNotNull { it.toLongOrNull() }.toSet()
        loaded = true
    }

    /** Baca ulang dari penyimpanan, misalnya setelah cadangan dipulihkan. */
    fun reload(context: Context) {
        loaded = false
        init(context)
    }

    fun getIds(context: Context): Set<Long> {
        init(context)
        return archivedIds
    }

    fun archive(context: Context, id: Long) {
        init(context)
        val updated = archivedIds + id
        save(context, updated)
    }

    fun restore(context: Context, id: Long) {
        init(context)
        val updated = archivedIds - id
        save(context, updated)
    }

    private fun save(context: Context, ids: Set<Long>) {
        archivedIds = ids
        prefs(context).edit()
            .putStringSet(KEY_IDS, HashSet(ids.map { it.toString() }))
            .apply()
    }
}
