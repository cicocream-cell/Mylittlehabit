package com.mylittleprogress.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mylittleprogress.data.HabitWithToday

/**
 * Status geser-untuk-urutkan di daftar kebiasaan.
 * Urutan sementara ([order]) hanya berlaku untuk satu bagian daftar ([section]) selama
 * digeser dan sampai urutan baru tersimpan di database.
 */
class ReorderState(private val listState: LazyListState) {

    var draggingId by mutableStateOf<Long?>(null)
        private set
    var section by mutableIntStateOf(-1)
        private set
    var order by mutableStateOf<List<Long>?>(null)
        private set

    private var startOffset = 0
    private var distance by mutableFloatStateOf(0f)

    private fun info(id: Long) =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }

    /** Daftar yang ditampilkan: urutan sementara bila bagian ini sedang diurutkan. */
    fun displayed(sec: Int, list: List<HabitWithToday>): List<HabitWithToday> {
        val o = order
        if (o == null || sec != section) return list
        val byId = list.associateBy { it.id }
        return o.mapNotNull { byId[it] }
    }

    fun start(id: Long, sec: Int, ids: List<Long>) {
        val item = info(id) ?: return
        draggingId = id
        section = sec
        order = ids
        startOffset = item.offset
        distance = 0f
    }

    fun drag(dy: Float) {
        val id = draggingId ?: return
        val ids = order ?: return
        distance += dy
        val current = info(id) ?: return
        val center = startOffset + distance + current.size / 2f

        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { other ->
            val key = other.key
            key is Long && key != id && key in ids &&
                center >= other.offset && center <= other.offset + other.size
        } ?: return

        val from = ids.indexOf(id)
        val to = ids.indexOf(target.key as Long)
        if (from < 0 || to < 0 || from == to) return
        val moved = ids.toMutableList()
        moved.removeAt(from)
        moved.add(to, id)
        order = moved
    }

    /** Selisih posisi kartu yang diseret terhadap posisi tata letaknya saat ini. */
    fun translationFor(id: Long): Float {
        if (draggingId != id) return 0f
        val current = info(id) ?: return 0f
        return startOffset + distance - current.offset
    }

    /** Jari dilepas: kembalikan urutan akhir. Urutan sementara tetap sampai [clear]. */
    fun end(): List<Long>? {
        val result = order
        draggingId = null
        distance = 0f
        return result
    }

    fun cancel() {
        draggingId = null
        distance = 0f
        order = null
        section = -1
    }

    fun clear() {
        order = null
        section = -1
    }
}
