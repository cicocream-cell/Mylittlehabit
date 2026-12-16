package com.mylittleprogress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.data.DayNoteEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NoteViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).noteDao()

    val recent: StateFlow<List<DayNoteEntity>> = dao.observeRecent(7)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun noteFor(date: String): Flow<String?> = dao.observeNote(date)

    fun save(date: String, text: String) {
        val clean = text.trim().take(300)
        viewModelScope.launch {
            try {
                if (clean.isEmpty()) {
                    dao.delete(date)
                } else {
                    dao.save(DayNoteEntity(date, clean))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Gagal menyimpan catatan, abaikan agar tidak crash.
            }
        }
    }
}
