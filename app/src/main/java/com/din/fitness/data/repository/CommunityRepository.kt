package com.din.fitness.data.repository

import com.din.fitness.data.local.dao.CommunityDao
import com.din.fitness.data.local.dao.UserProfileDao
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import kotlinx.coroutines.flow.Flow

/**
 * 打卡社区仓库接口（本地闭环完整可用，后续可无缝对接自建或国内云端 REST API）
 */
interface CommunityRepository {
    fun observeAllPosts(): Flow<List<CommunityPostEntity>>
    fun observeSavedPosts(): Flow<List<CommunityPostEntity>>
    fun observeOwnPosts(): Flow<List<CommunityPostEntity>>
    fun observeAllComments(): Flow<List<CommentEntity>>
    fun observeComments(postId: Long): Flow<List<CommentEntity>>
    suspend fun createPost(content: String, imageUri: String?, workoutTag: String?): Long
    suspend fun toggleLike(postId: Long)
    suspend fun toggleSave(postId: Long)
    suspend fun deletePost(postId: Long)
    suspend fun addComment(postId: Long, content: String): Long
    suspend fun deleteComment(commentId: Long)
}

class LocalCommunityRepository(
    private val communityDao: CommunityDao,
    private val userProfileDao: UserProfileDao
) : CommunityRepository {

    override fun observeAllPosts(): Flow<List<CommunityPostEntity>> =
        communityDao.observeAllPosts()

    override fun observeSavedPosts(): Flow<List<CommunityPostEntity>> =
        communityDao.observeSavedPosts()

    override fun observeOwnPosts(): Flow<List<CommunityPostEntity>> =
        communityDao.observeOwnPosts()

    override fun observeAllComments(): Flow<List<CommentEntity>> =
        communityDao.observeAllComments()

    override fun observeComments(postId: Long): Flow<List<CommentEntity>> =
        communityDao.observeCommentsForPost(postId)

    override suspend fun createPost(content: String, imageUri: String?, workoutTag: String?): Long {
        val profile = userProfileDao.getProfileOnce()
        val nickname = profile?.nickname?.ifBlank { "动印新朋友" } ?: "动印新朋友"
        val post = CommunityPostEntity(
            authorName = nickname,
            authorTagline = "刚刚完成打卡",
            authorAvatarColorHex = 0xFFF26D4BL,
            authorAvatarUri = profile?.avatarUri,
            content = content.trim(),
            imageUri = imageUri,
            workoutTag = workoutTag?.takeIf { it.isNotBlank() },
            createdAt = System.currentTimeMillis(),
            likeCount = 0,
            isLiked = false,
            isSaved = false,
            isOwnPost = true
        )
        return communityDao.insertPost(post)
    }

    override suspend fun toggleLike(postId: Long) {
        val post = communityDao.getPostById(postId) ?: return
        val nextLiked = !post.isLiked
        val nextCount = (post.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        communityDao.updateLikeState(postId, nextLiked, nextCount)
    }

    override suspend fun toggleSave(postId: Long) {
        val post = communityDao.getPostById(postId) ?: return
        communityDao.updateSavedState(postId, !post.isSaved)
    }

    override suspend fun deletePost(postId: Long) {
        communityDao.deletePostById(postId)
    }

    override suspend fun addComment(postId: Long, content: String): Long {
        val clean = content.trim()
        if (clean.isEmpty()) return -1L
        val profile = userProfileDao.getProfileOnce()
        val nickname = profile?.nickname?.ifBlank { "动印新朋友" } ?: "动印新朋友"
        val comment = CommentEntity(
            postId = postId,
            authorName = nickname,
            content = clean,
            createdAt = System.currentTimeMillis(),
            isOwnComment = true
        )
        return communityDao.insertComment(comment)
    }

    override suspend fun deleteComment(commentId: Long) {
        communityDao.deleteCommentById(commentId)
    }
}
