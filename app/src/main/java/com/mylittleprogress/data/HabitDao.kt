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
               h.targetValue AS targetValue, h.unit AS unit, h.category AS category, h.isQuit AS isQuit,
               COALESCE((SELECT p.amount FROM progress_logs p
                         WHERE p.habitId = h.id AND p.date = :today), 0) AS todayAmount,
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

    @Query(
        "UPDATE habits SET name = :name, note = :note, daysMask = :mask, remindAt = :remindAt, " +
            "targetValue = :targetValue, unit = :unit, category = :category, isQuit = :isQuit WHERE id = :id"
    )
    suspend fun updateHabit(
        id: Long,
        name: String,
        note: String,
        mask: Int,
        remindAt: Int,
        targetValue: Int,
        unit: String,
        category: String,
        isQuit: Boolean
    )

    @Query("UPDATE habits SET category = :newName WHERE category = :oldName")
    suspend fun renameCategory(oldName: String, newName: String)

    @Query(
        """
        SELECT c.id AS id, c.name AS name, c.colorIndex AS colorIndex, c.sortOrder AS sortOrder,
               (SELECT COUNT(*) FROM habits h WHERE h.category = c.name) AS habitCount
        FROM categories c
        ORDER BY c.sortOrder, c.id
        """
    )
    fun observeCategories(): Flow<List<CategoryWithCount>>

    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    suspend fun allCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name, colorIndex = :colorIndex WHERE id = :id")
    suspend fun updateCategory(id: Long, name: String, colorIndex: Int)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("UPDATE categories SET sortOrder = :order WHERE id = :id")
    suspend fun setCategoryOrder(id: Long, order: Int)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM categories")
    suspend fun nextCategoryOrder(): Int

    @Query("SELECT targetValue FROM habits WHERE id = :id")
    suspend fun targetOf(id: Long): Int?

    @Query("SELECT amount FROM progress_logs WHERE habitId = :habitId AND date = :date")
    suspend fun amountOn(habitId: Long, date: String): Int?

    @Query("SELECT EXISTS(SELECT 1 FROM completions WHERE habitId = :habitId AND date = :date)")
    suspend fun isDoneOn(habitId: Long, date: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("DELETE FROM progress_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteProgress(habitId: Long, date: String)

    @Query("SELECT habitId AS habitId, date AS date, amount AS amount FROM progress_logs")
    fun observeAllProgress(): Flow<List<HabitAmount>>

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

    @Query("SELECT id AS id, name AS name, createdAt AS createdAt, daysMask AS daysMask, category AS category FROM habits ORDER BY sortOrder, createdAt, id")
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

/**
 * Catat jumlah untuk kebiasaan bertarget. Kebiasaan dianggap selesai (ada di tabel completions)
 * tepat ketika jumlah mencapai target, jadi streak, heatmap, dan pencapaian ikut bekerja
 * tanpa perubahan. Panggil di dalam transaksi bila perlu.
 */
suspend fun HabitDao.recordAmount(habitId: Long, date: String, amount: Int, target: Int) {
    val value = amount.coerceIn(0, MAX_TARGET)
    if (value == 0) deleteProgress(habitId, date)
    else upsertProgress(ProgressEntity(habitId, date, value))
    if (target > 0 && value >= target) insertCompletion(CompletionEntity(habitId, date))
    else deleteCompletion(habitId, date)
}
