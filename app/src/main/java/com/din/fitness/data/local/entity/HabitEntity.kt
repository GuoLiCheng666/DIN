package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 自定义日常微习惯打卡项
 */
@Entity(tableName = "habit_items")
data class HabitItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val emoji: String = "✨",
    val sortOrder: Int = 0
)

/**
 * 每日微习惯完成状态（按 habitId + yyyy-MM-dd 联合主键）
 */
@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("date")]
)
data class HabitCompletionEntity(
    val habitId: Long,
    val date: String,
    val completedAt: Long = System.currentTimeMillis()
)
