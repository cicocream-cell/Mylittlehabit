package com.mylittleprogress.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Database(
    entities = [HabitEntity::class, CompletionEntity::class, DayNoteEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val defaults = listOf(
            "Bangun pagi", "Belajar", "Membaca buku",
            "Minum air putih", "Olahraga", "Tidur tepat waktu"
        )

        private val seed = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val now = System.currentTimeMillis()
                defaults.forEachIndexed { index, name ->
                    db.execSQL(
                        "INSERT INTO habits (name, createdAt) VALUES (?, ?)",
                        arrayOf<Any>(name, now + index)
                    )
                }
            }
        }

        private val migration1to2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `day_notes` " +
                        "(`date` TEXT NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`date`))"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "my_little_progress.db"
                )
                    .addCallback(seed)
                    .addMigrations(migration1to2)
                    .build()
                    .also { instance = it }
            }
    }
}
