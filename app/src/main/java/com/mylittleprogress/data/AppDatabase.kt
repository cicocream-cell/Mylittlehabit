package com.mylittleprogress.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
