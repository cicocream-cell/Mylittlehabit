package com.mylittleprogress.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "day_notes")
data class DayNoteEntity(
    @PrimaryKey val date: String,
    val text: String
)

@Dao
interface NoteDao {

    @Query("SELECT text FROM day_notes WHERE date = :date")
    fun observeNote(date: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(note: DayNoteEntity)

    @Query("DELETE FROM day_notes WHERE date = :date")
    suspend fun delete(date: String)

    @Query("SELECT date AS date, text AS text FROM day_notes ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<DayNoteEntity>>
}
