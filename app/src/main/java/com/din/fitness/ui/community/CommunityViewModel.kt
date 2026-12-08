package com.din.fitness.ui.community

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import com.din.fitness.data.preferences.AppPreferences
import com.din.fitness.data.preferences.CloudSession
import com.din.fitness.data.remote.CheckInBuddyDto
import com.din.fitness.data.remote.DinApiClient
import com.din.fitness.data.remote.RemotePostDto
import com.din.fitness.data.repository.CommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CommunityFilter(val label: String, val apiParam: String) {
    ALL("打卡广场", "all"),
    SAVED("我的收藏", "saved"),
    MINE("我的发布", "mine")
}

data class PostWithComments(
    val post: CommunityPostEntity,
    val comments: List<CommentEntity>
)

data class CommunityUiState(
    val filter: CommunityFilter = CommunityFilter.ALL,
    val posts: List<PostWithComments> = emptyList(),
    val buddies: List<CheckInBuddyDto> = emptyList(),
    val totalPostCount: Int = 0,
    val savedCount: Int = 0,
    val cloudSession: CloudSession = CloudSession(),
    val isRefreshing: Boolean = false,
    val syncError: String? = null
)

class CommunityViewModel(
    private val communityRepository: CommunityRepository,
    private val preferences: AppPreferences,
    private val apiClient: DinApiClient
) : ViewModel() {

    private val filterFlow = MutableStateFlow(CommunityFilter.ALL)
    private val remotePostsFlow = MutableStateFlow<List<PostWithComments>>(emptyList())
    private val buddiesFlow = MutableStateFlow<List<CheckInBuddyDto>>(emptyList())
    private val isRefreshingFlow = MutableStateFlow(false)
    private val syncErrorFlow = MutableStateFlow<String?>(null)

    private val localDataFlow = combine(
        communityRepository.observeAllPosts(),
        communityRepository.observeAllComments()
    ) { posts, comments -> posts to comments }

    private val remoteMetaFlow = combine(
        remotePostsFlow,
        buddiesFlow,
        isRefreshingFlow,
        syncErrorFlow
    ) { remotePosts, buddies, refreshing, error ->
        RemoteMeta(remotePosts, buddies, refreshing, error)
    }

    val uiState: StateFlow<CommunityUiState> = combine(
        filterFlow,
        preferences.cloudSession,
        localDataFlow,
        remoteMetaFlow
    ) { filter, session, (localPosts, localComments), remote ->
        if (session.isLoggedIn) {
            val filteredRemote = when (filter) {
                CommunityFilter.ALL -> remote.posts
                CommunityFilter.SAVED -> remote.posts.filter { it.post.isSaved }
                CommunityFilter.MINE -> remote.posts.filter { it.post.isOwnPost }
            }
            CommunityUiState(
                filter = filter,
                posts = filteredRemote,
                buddies = remote.buddies,
                totalPostCount = remote.posts.size,
                savedCount = remote.posts.count { it.post.isSaved },
                cloudSession = session,
                isRefreshing = remote.isRefreshing,
                syncError = remote.syncError
            )
        } else {
            val commentsByPost = localComments.groupBy { it.postId }
            val filteredPosts = when (filter) {
                CommunityFilter.ALL -> localPosts
                CommunityFilter.SAVED -> localPosts.filter { it.isSaved }
                CommunityFilter.MINE -> localPosts.filter { it.isOwnPost }
            }
            CommunityUiState(
                filter = filter,
                posts = filteredPosts.map { post ->
                    PostWithComments(post, commentsByPost[post.id].orEmpty())
                },
                buddies = emptyList(),
                totalPostCount = localPosts.size,
                savedCount = localPosts.count { it.isSaved },
                cloudSession = session,
                isRefreshing = false,
                syncError = null
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommunityUiState()
    )

    init {
        viewModelScope.launch {
            preferences.cloudSession.collect { session ->
                if (session.isLoggedIn) {
                    refreshFromCloud()
                } else {
                    remotePostsFlow.value = emptyList()
                    buddiesFlow.value = emptyList()
                    syncErrorFlow.value = null
                }
            }
        }
    }

    fun setFilter(filter: CommunityFilter) {
        filterFlow.value = filter
    }

    fun refreshFromCloud() {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            if (!session.isLoggedIn) return@launch
            isRefreshingFlow.value = true
            syncErrorFlow.value = null

            val postsRes = apiClient.fetchPosts(session.serverUrl, session.token, "all")
            val buddiesRes = apiClient.fetchLeaderboard(session.serverUrl)

            postsRes.onSuccess { list ->
                remotePostsFlow.value = list.map { it.toPostWithComments() }
            }.onFailure { err ->
                syncErrorFlow.value = err.message ?: "无法连接到多人社区服务器"
            }

            buddiesRes.onSuccess { list ->
                buddiesFlow.value = list
            }
            isRefreshingFlow.value = false
        }
    }

    fun toggleLike(postId: Long) {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                apiClient.toggleLike(session.serverUrl, token, postId).onSuccess { (liked, count) ->
                    remotePostsFlow.value = remotePostsFlow.value.map { item ->
                        if (item.post.id == postId) {
                            item.copy(post = item.post.copy(isLiked = liked, likeCount = count))
                        } else item
                    }
                }.onFailure { syncErrorFlow.value = it.message }
            } else {
                communityRepository.toggleLike(postId)
            }
        }
    }

    fun toggleSave(postId: Long) {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                apiClient.toggleSave(session.serverUrl, token, postId).onSuccess { saved ->
                    remotePostsFlow.value = remotePostsFlow.value.map { item ->
                        if (item.post.id == postId) {
                            item.copy(post = item.post.copy(isSaved = saved))
                        } else item
                    }
                }.onFailure { syncErrorFlow.value = it.message }
            } else {
                communityRepository.toggleSave(postId)
            }
        }
    }

    fun deletePost(postId: Long) {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                apiClient.deletePost(session.serverUrl, token, postId).onSuccess {
                    remotePostsFlow.value = remotePostsFlow.value.filterNot { it.post.id == postId }
                }.onFailure { syncErrorFlow.value = it.message }
            } else {
                communityRepository.deletePost(postId)
            }
        }
    }

    fun addComment(postId: Long, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                apiClient.addComment(session.serverUrl, token, postId, content.trim()).onSuccess { dto ->
                    val entity = CommentEntity(
                        id = dto.id,
                        postId = dto.postId,
                        authorName = dto.authorName,
                        content = dto.content,
                        createdAt = dto.createdAt,
                        isOwnComment = dto.isOwnComment
                    )
                    remotePostsFlow.value = remotePostsFlow.value.map { item ->
                        if (item.post.id == postId) item.copy(comments = item.comments + entity) else item
                    }
                }.onFailure { syncErrorFlow.value = it.message }
            } else {
                communityRepository.addComment(postId, content)
            }
        }
    }

    fun deleteComment(commentId: Long) {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                apiClient.deleteComment(session.serverUrl, token, commentId).onSuccess {
                    remotePostsFlow.value = remotePostsFlow.value.map { item ->
                        item.copy(comments = item.comments.filterNot { it.id == commentId })
                    }
                }.onFailure { syncErrorFlow.value = it.message }
            } else {
                communityRepository.deleteComment(commentId)
            }
        }
    }

    fun createPost(
        context: Context,
        content: String,
        imageUri: String?,
        workoutTag: String?,
        onDone: (error: String?) -> Unit
    ) {
        viewModelScope.launch {
            val session = preferences.getCloudSessionOnce()
            val token = session.token
            if (token != null) {
                val base64 = apiClient.encodeLocalImageToBase64(context, imageUri)
                val res = apiClient.createPost(session.serverUrl, token, content, base64, workoutTag)
                res.onSuccess {
                    filterFlow.value = CommunityFilter.ALL
                    refreshFromCloud()
                    onDone(null)
                }.onFailure { err ->
                    onDone(err.message ?: "发布到云端失败")
                }
            } else {
                communityRepository.createPost(content, imageUri, workoutTag)
                filterFlow.value = CommunityFilter.ALL
                onDone(null)
            }
        }
    }

    private fun RemotePostDto.toPostWithComments(): PostWithComments = PostWithComments(
        post = CommunityPostEntity(
            id = id,
            authorName = authorName,
            authorTagline = authorTagline,
            authorAvatarColorHex = authorAvatarColorHex,
            authorAvatarUri = authorAvatarUrl,
            content = content,
            imageUri = imageUrl,
            workoutTag = workoutTag,
            createdAt = createdAt,
            likeCount = likeCount,
            isLiked = isLiked,
            isSaved = isSaved,
            isOwnPost = isOwnPost
        ),
        comments = comments.map {
            CommentEntity(
                id = it.id,
                postId = it.postId,
                authorName = it.authorName,
                content = it.content,
                createdAt = it.createdAt,
                isOwnComment = it.isOwnComment
            )
        }
    )

    private data class RemoteMeta(
        val posts: List<PostWithComments>,
        val buddies: List<CheckInBuddyDto>,
        val isRefreshing: Boolean,
        val syncError: String?
    )

    companion object {
        fun factory(
            communityRepository: CommunityRepository,
            preferences: AppPreferences,
            apiClient: DinApiClient
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CommunityViewModel(communityRepository, preferences, apiClient) as T
            }
        }
    }
}
