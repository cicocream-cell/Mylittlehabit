package com.mylittleprogress.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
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
    val doneToday: Boolean
)

data class HabitDays(
    val name: String,
    val days: Int,
    val createdAt: Long
)

data class DayCount(
    val date: String,
    val total: Int
)
