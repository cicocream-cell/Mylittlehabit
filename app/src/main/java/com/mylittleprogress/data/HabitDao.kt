package com.mylittleprogress.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Satu centang: kebiasaan mana, tanggal berapa. Dipakai untuk menghitung streak. */
data class HabitDate(
    val habitId: Long,
    val date: String
)

@Dao
interface HabitDao {

    @Query(
        """
        SELECT h.id AS id, h.name AS name,
               h.daysMask AS daysMask, h.note AS note, h.remindAt AS remindAt, h.sortOrder AS sortOrder,
               EXISTS(SELECT 1 FROM completions c
                      WHERE c.habitId = h.id AND c.date = :today) AS doneToday
        FROM habits h
        ORDER BY h.sortOrder, h.createdAt, h.id
        """
    )
    fun observeHabits(today: String): Flow<List<HabitWithToday>>

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("SELECT COUNT(*) FROM habits WHERE name = :name COLLATE NOCASE")
    suspend fun countByName(name: String): Int

    @Query("SELECT COUNT(*) FROM habits WHERE name = :name COLLATE NOCASE AND id != :id")
    suspend fun countByNameExcept(name: String, id: Long): Int

    @Query("UPDATE habits SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("UPDATE habits SET daysMask = :mask WHERE id = :id")
    suspend fun updateDays(id: Long, mask: Int)

    @Query("UPDATE habits SET name = :name, note = :note, daysMask = :mask, remindAt = :remindAt WHERE id = :id")
    suspend fun updateHabit(id: Long, name: String, note: String, mask: Int, remindAt: Int)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: CompletionEntity)

    @Query("DELETE FROM completions WHERE habitId = :habitId AND date = :date")
    suspend fun deleteCompletion(habitId: Long, date: String)

    @Query("SELECT date AS date, COUNT(*) AS total FROM completions WHERE date BETWEEN :from AND :to GROUP BY date")
    fun observeDayCounts(from: String, to: String): Flow<List<DayCount>>

    @Query(
        """
        SELECT h.name AS name, COUNT(c.date) AS days, h.createdAt AS createdAt
        FROM habits h
        LEFT JOIN completions c ON c.habitId = h.id AND c.date BETWEEN :from AND :to
        GROUP BY h.id
        ORDER BY h.createdAt, h.id
        """
    )
    fun observeHabitDays(from: String, to: String): Flow<List<HabitDays>>

    @Query("SELECT id AS id, name AS name, createdAt AS createdAt, daysMask AS daysMask FROM habits ORDER BY sortOrder, createdAt, id")
    fun observeHabitInfos(): Flow<List<HabitInfo>>

    @Query("SELECT habitId AS habitId, date AS date FROM completions WHERE date BETWEEN :from AND :to")
    fun observeCompletionsBetween(from: String, to: String): Flow<List<HabitDate>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM habits")
    suspend fun nextSortOrder(): Int

    @Query("UPDATE habits SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: Long, order: Int)

    @Query("SELECT COUNT(*) FROM habits")
    fun observeHabitCount(): Flow<Int>

    @Query("SELECT habitId AS habitId, date AS date FROM completions")
    fun observeAllCompletions(): Flow<List<HabitDate>>

    @Query("SELECT id AS id, daysMask AS daysMask FROM habits")
    fun observeSchedules(): Flow<List<HabitSchedule>>
}
