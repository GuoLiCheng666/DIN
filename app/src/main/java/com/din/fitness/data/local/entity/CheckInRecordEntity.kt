package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 每日打卡记录（以 yyyy-MM-dd 为主键，支持记录心情、笔记与云端同步状态）
 */
@Entity(tableName = "checkin_records")
data class CheckInRecordEntity(
    @PrimaryKey
    val date: String,
    val mood: String = "元气满满",
    val note: String = "",
    val habitsSummary: String = "",
    val completedAt: Long = System.currentTimeMillis(),
    val syncedToCloud: Boolean = false
)
