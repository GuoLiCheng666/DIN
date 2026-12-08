package com.din.fitness.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunityDao {

    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun observeAllPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE isSaved = 1 ORDER BY createdAt DESC")
    fun observeSavedPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE isOwnPost = 1 ORDER BY createdAt DESC")
    fun observeOwnPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    suspend fun getAllPostsOnce(): List<CommunityPostEntity>

    @Query("SELECT * FROM community_posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: Long): CommunityPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPostEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<CommunityPostEntity>)

    @Query("UPDATE community_posts SET isLiked = :isLiked, likeCount = :likeCount WHERE id = :postId")
    suspend fun updateLikeState(postId: Long, isLiked: Boolean, likeCount: Int)

    @Query("UPDATE community_posts SET isSaved = :isSaved WHERE id = :postId")
    suspend fun updateSavedState(postId: Long, isSaved: Boolean)

    @Query("UPDATE community_posts SET authorName = :nickname, authorAvatarUri = :avatarUri WHERE isOwnPost = 1")
    suspend fun syncOwnAuthorProfile(nickname: String, avatarUri: String?)

    @Query("DELETE FROM community_posts WHERE id = :postId")
    suspend fun deletePostById(postId: Long)

    @Query("SELECT * FROM post_comments ORDER BY createdAt ASC")
    fun observeAllComments(): Flow<List<CommentEntity>>

    @Query("SELECT * FROM post_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeCommentsForPost(postId: Long): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(comments: List<CommentEntity>)

    @Query("DELETE FROM post_comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: Long)

    @Query("DELETE FROM community_posts")
    suspend fun clearAllPosts()
}
