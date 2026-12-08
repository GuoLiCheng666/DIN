package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 轻量打卡社区动态（支持挂载今日运动/习惯成就标签、图文、点赞、收藏与评论）
 */
@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val authorName: String,
    val authorTagline: String = "",
    val authorAvatarColorHex: Long = 0xFFF26D4BL,
    val authorAvatarUri: String? = null,
    val content: String,
    val imageUri: String? = null,
    val workoutTag: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val isOwnPost: Boolean = false
)
