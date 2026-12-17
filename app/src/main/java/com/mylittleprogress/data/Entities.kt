package com.mylittleprogress.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 7 bit hari: Sen=1, Sel=2, Rab=4, Kam=8, Jum=16, Sab=32, Min=64 */
const val ALL_DAYS = 127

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
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0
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

data class HabitWithToday(
    val id: Long,
    val name: String,
    val doneToday: Boolean,
    val daysMask: Int,
    val note: String,
    val remindAt: Int,
    val sortOrder: Int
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
    val daysMask: Int
)

data class HabitSchedule(
    val id: Long,
    val daysMask: Int
)
