package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 每日健康日志（以 yyyy-MM-dd 为主键，天然实现每日归零且永久保留历史趋势）
 */
@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val date: String,
    val waterCups: Int = 0,
    val weightKg: Float? = null,
    val waistCm: Float? = null,
    val sleepHours: Float? = null,
    val sleepStart: String? = null,
    val sleepEnd: String? = null,
    val isRestDay: Boolean = false,
    val moodNote: String = ""
)
