package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 本地用户档案与弹性目标配置
 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val nickname: String = "动印新朋友",
    val bio: String = "慢慢来，保持节奏就是胜利",
    val avatarUri: String? = null,
    val weeklyWorkoutGoal: Int = 4,
    val dailyWaterGoal: Int = 8,
    val targetWeightKg: Float = 62.0f,
    val heightCm: Float = 170.0f
)
