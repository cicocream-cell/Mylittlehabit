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

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN targetValue INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE habits ADD COLUMN unit TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `progress_logs` (" +
                "`habitId` INTEGER NOT NULL, " +
                "`date` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, " +
                "PRIMARY KEY(`habitId`, `date`), " +
                "FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_progress_logs_habitId` " +
                "ON `progress_logs` (`habitId`)"
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN category TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categories` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`colorIndex` INTEGER NOT NULL DEFAULT 0, " +
                "`sortOrder` INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)"
        )
        // Kategori yang sudah dipakai kebiasaan dijadikan daftar kategori, lengkap dengan warna.
        val names = ArrayList<String>()
        db.query(
            "SELECT DISTINCT category FROM habits WHERE category != '' ORDER BY category COLLATE NOCASE"
        ).use { cursor ->
            while (cursor.moveToNext()) names.add(cursor.getString(0))
        }
        names.forEachIndexed { index, name ->
            db.execSQL(
                "INSERT OR IGNORE INTO categories (name, colorIndex, sortOrder) VALUES (?, ?, ?)",
                arrayOf<Any>(name, index % PALETTE_SIZE, index)
            )
        }
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN isQuit INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [
        HabitEntity::class, CompletionEntity::class, ProgressEntity::class, CategoryEntity::class
    ],
    version = 9,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .addCallback(seed)
                    .build()
                    .also { instance = it }
            }
    }
}
