package com.mylittleprogress.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 7 bit hari: Sen=1, Sel=2, Rab=4, Kam=8, Jum=16, Sab=32, Min=64 */
const val ALL_DAYS = 127

/** Batas atas target dan jumlah harian, supaya angka tetap masuk akal. */
const val MAX_TARGET = 99_999

/** Banyak warna kategori, panjang nama, dan jumlah kategori yang boleh dibuat. */
const val PALETTE_SIZE = 8
const val MAX_CATEGORY_LENGTH = 16
const val MAX_CATEGORIES = 20

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "127") val daysMask: Int = ALL_DAYS,
    @ColumnInfo(defaultValue = "''") val note: String = "",
    // Jam pengingat dalam menit sejak tengah malam (0-1439). -1 = tanpa pengingat.
    @ColumnInfo(defaultValue = "-1") val remindAt: Int = -1,
    // Urutan tampil yang diatur pengguna (kecil = di atas).
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    // Target harian berupa angka (misalnya 8 gelas, 20 menit). 0 = kebiasaan ya/tidak biasa.
    @ColumnInfo(defaultValue = "0") val targetValue: Int = 0,
    // Satuan target, misalnya "gelas" atau "menit". Kosong bila tanpa target.
    @ColumnInfo(defaultValue = "''") val unit: String = "",
    // Kategori bebas, misalnya "Kesehatan". Kosong = tanpa kategori.
    @ColumnInfo(defaultValue = "''") val category: String = "",
    // true = kebiasaan yang ingin dihentikan; centang berarti berhasil menahan diri hari itu.
    @ColumnInfo(defaultValue = "0") val isQuit: Boolean = false
)

@Entity(
    tableName = "completions",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId")]
)
data class CompletionEntity(
    val habitId: Long,
    val date: String
)

/** Daftar kategori milik pengguna. Kebiasaan menyimpan nama kategorinya di kolom category. */
@Entity(tableName = "categories", indices = [Index(value = ["name"], unique = true)])
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "0") val colorIndex: Int = 0,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0
)

data class CategoryWithCount(
    val id: Long,
    val name: String,
    val colorIndex: Int,
    val sortOrder: Int,
    val habitCount: Int
)

/** Jumlah yang tercatat untuk satu kebiasaan bertarget pada satu tanggal. */
@Entity(
    tableName = "progress_logs",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId")]
)
data class ProgressEntity(
    val habitId: Long,
    val date: String,
    val amount: Int
)

data class HabitAmount(
    val habitId: Long,
    val date: String,
    val amount: Int
)

data class HabitWithToday(
    val id: Long,
    val name: String,
    val doneToday: Boolean,
    val daysMask: Int,
    val note: String,
    val remindAt: Int,
    val sortOrder: Int,
    val targetValue: Int,
    val unit: String,
    val todayAmount: Int,
    val category: String,
    val isQuit: Boolean
)

data class DayCount(
    val date: String,
    val total: Int
)

data class HabitDays(
    val name: String,
    val days: Int,
    val createdAt: Long
)

data class HabitInfo(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val daysMask: Int,
    val category: String
)

data class HabitSchedule(
    val id: Long,
    val daysMask: Int
)
