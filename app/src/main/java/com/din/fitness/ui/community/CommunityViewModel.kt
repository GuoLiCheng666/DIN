package com.din.fitness.ui.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import com.din.fitness.data.repository.CommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CommunityFilter(val label: String) {
    ALL("打卡广场"),
    SAVED("我的收藏"),
    MINE("我的发布")
}

data class PostWithComments(
    val post: CommunityPostEntity,
    val comments: List<CommentEntity>
)

data class CommunityUiState(
    val filter: CommunityFilter = CommunityFilter.ALL,
    val posts: List<PostWithComments> = emptyList(),
    val totalPostCount: Int = 0,
    val savedCount: Int = 0
)

class CommunityViewModel(
    private val communityRepository: CommunityRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(CommunityFilter.ALL)

    val uiState: StateFlow<CommunityUiState> = combine(
        filterFlow,
        communityRepository.observeAllPosts(),
        communityRepository.observeAllComments()
    ) { filter, allPosts, allComments ->
        val commentsByPost = allComments.groupBy { it.postId }
        val filteredPosts = when (filter) {
            CommunityFilter.ALL -> allPosts
            CommunityFilter.SAVED -> allPosts.filter { it.isSaved }
            CommunityFilter.MINE -> allPosts.filter { it.isOwnPost }
        }
        CommunityUiState(
            filter = filter,
            posts = filteredPosts.map { post ->
                PostWithComments(
                    post = post,
                    comments = commentsByPost[post.id].orEmpty()
                )
            },
            totalPostCount = allPosts.size,
            savedCount = allPosts.count { it.isSaved }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommunityUiState()
    )

    fun setFilter(filter: CommunityFilter) {
        filterFlow.value = filter
    }

    fun toggleLike(postId: Long) {
        viewModelScope.launch {
            communityRepository.toggleLike(postId)
        }
    }

    fun toggleSave(postId: Long) {
        viewModelScope.launch {
            communityRepository.toggleSave(postId)
        }
    }

    fun deletePost(postId: Long) {
        viewModelScope.launch {
            communityRepository.deletePost(postId)
        }
    }

    fun addComment(postId: Long, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            communityRepository.addComment(postId, content)
        }
    }

    fun deleteComment(commentId: Long) {
        viewModelScope.launch {
            communityRepository.deleteComment(commentId)
        }
    }

    fun createPost(content: String, imageUri: String?, workoutTag: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            communityRepository.createPost(content, imageUri, workoutTag)
            filterFlow.value = CommunityFilter.ALL
            onDone()
        }
    }

    companion object {
        fun factory(communityRepository: CommunityRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CommunityViewModel(communityRepository) as T
                }
            }
    }
}
