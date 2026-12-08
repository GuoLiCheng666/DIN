package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 训练打卡记录（永久保留历史，支持按周/月统计，不再被定时任务清空）
 */
@Entity(tableName = "workout_records")
data class WorkoutRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val courseId: String,
    val courseName: String,
    val category: String,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val date: String, // yyyy-MM-dd
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)
