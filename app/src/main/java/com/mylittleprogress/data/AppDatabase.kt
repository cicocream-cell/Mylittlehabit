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

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE habits ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0"
        )
        // Urutan awal = urutan yang sekarang (dibuat lebih dulu, tampil lebih dulu).
        db.execSQL(
            """
            UPDATE habits SET sortOrder = (
                SELECT COUNT(*) FROM habits h2
                WHERE h2.createdAt < habits.createdAt
                   OR (h2.createdAt = habits.createdAt AND h2.id < habits.id)
            )
            """
        )
    }
}

@Database(
    entities = [HabitEntity::class, CompletionEntity::class],
    version = 5,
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
                        "INSERT INTO habits (name, createdAt, sortOrder) VALUES (?, ?, ?)",
                        arrayOf<Any>(name, now + index, index)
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(seed)
                    .build()
                    .also { instance = it }
            }
    }
}
