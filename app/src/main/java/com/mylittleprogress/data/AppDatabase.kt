package com.mylittleprogress.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE habits ADD COLUMN daysMask INTEGER NOT NULL DEFAULT 127"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE habits ADD COLUMN note TEXT NOT NULL DEFAULT ''"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE habits ADD COLUMN remindAt INTEGER NOT NULL DEFAULT -1"
        )
    }
}

@Database(
    entities = [HabitEntity::class, CompletionEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val defaults = listOf(
            "Bangun pagi", "Belajar", "Membaca buku",
            "Minum air putih", "Olahraga", "Tidur tepat waktu"
        )

        // Dijalankan sekali, saat database pertama kali dibuat.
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

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "my_little_progress.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(seed)
                    .build()
                    .also { instance = it }
            }
    }
}
