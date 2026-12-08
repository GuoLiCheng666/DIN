package com.din.fitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 社区动态评论（外键关联帖子，删帖自动级联删除评论）
 */
@Entity(
    tableName = "post_comments",
    foreignKeys = [
        ForeignKey(
            entity = CommunityPostEntity::class,
            parentColumns = ["id"],
            childColumns = ["postId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("postId")]
)
data class CommentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val postId: Long,
    val authorName: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isOwnComment: Boolean = false
)
