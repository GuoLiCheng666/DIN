package com.din.fitness.ui.community

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.remote.CheckInBuddyDto
import com.din.fitness.domain.FitnessAnalytics
import com.din.fitness.ui.components.AvatarBadge
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralDeep
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.DangerRed
import com.din.fitness.ui.theme.DangerSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmBorder
import com.din.fitness.ui.theme.WarmSurface
import com.din.fitness.ui.theme.WarmSurfaceVariant

@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel,
    onCreatePost: () -> Unit,
    onOpenCloudAccount: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var activeCommentsPostId by remember { mutableStateOf<Long?>(null) }
    var pendingDeletePostId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = WarmBackground,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreatePost,
                containerColor = CoralPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(50),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("发打卡", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("轻打卡社区", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.cloudSession.isLoggedIn) {
                                "已实时接入多人社区 · ${state.cloudSession.nickname ?: state.cloudSession.username}"
                            } else {
                                "没有焦虑内卷，只有一起慢慢坚持的同路人"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (state.cloudSession.isLoggedIn) {
                        IconButton(onClick = { viewModel.refreshFromCloud() }) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    color = CoralPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, "刷新云端动态", tint = CoralPrimary)
                            }
                        }
                    }
                }
            }

            // 多人云端连接状态引导条
            item {
                val loggedIn = state.cloudSession.isLoggedIn
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenCloudAccount),
                    shape = RoundedCornerShape(18.dp),
                    color = if (loggedIn) SageSoft else CoralSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (loggedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                tint = if (loggedIn) SageGreen else CoralPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (loggedIn) {
                                    "多人云端在线 · 点击管理账号或切换服务器"
                                } else {
                                    "当前为本地社区 · 点击登录开启多人实时互动"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (loggedIn) SageGreen else CoralDeep
                            )
                        }
                    }
                }
            }

            // 同步异常友好提示
            if (state.syncError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DangerSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.syncError!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = DangerRed,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.refreshFromCloud() }) {
                                Text("重试", color = DangerRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 云端多人本周打卡伙伴暖心条
            if (state.buddies.isNotEmpty()) {
                item {
                    WarmCard(cornerRadius = 20.dp) {
                        Text("本周一起坚持的伙伴", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(state.buddies, key = { it.userId }) { buddy ->
                                BuddyAvatarChip(buddy)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommunityFilter.entries.forEach { filter ->
                        val selected = filter == state.filter
                        val badgeLabel = when (filter) {
                            CommunityFilter.SAVED -> "${filter.label} (${state.savedCount})"
                            else -> filter.label
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setFilter(filter) },
                            label = { Text(badgeLabel) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = WarmSurface,
                                labelColor = InkSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = WarmBorder,
                                selectedBorderColor = CoralPrimary
                            )
                        )
                    }
                }
            }

            if (state.posts.isEmpty()) {
                item {
                    WarmCard {
                        val emptyText = when (state.filter) {
                            CommunityFilter.SAVED -> "还没有收藏的动态，在广场点右下角书签就能随时珍藏鼓励瞬间 ✨"
                            CommunityFilter.MINE -> "你还没有发过打卡动态，点右下角「发打卡」记录今天的一小步吧 🌱"
                            CommunityFilter.ALL -> if (state.isRefreshing) "正在拉取云端最新动态…" else "广场暂时空空的，来做第一个发打卡的人吧！"
                        }
                        Text(emptyText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(state.posts, key = { it.post.id }) { item ->
                    CommunityPostCard(
                        item = item,
                        onLike = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleLike(item.post.id)
                        },
                        onSave = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleSave(item.post.id)
                        },
                        onOpenComments = { activeCommentsPostId = item.post.id },
                        onRequestDelete = { pendingDeletePostId = item.post.id }
                    )
                }
            }
        }
    }

    val activePostItem = state.posts.firstOrNull { it.post.id == activeCommentsPostId }
    if (activePostItem != null) {
        CommentsSheet(
            postItem = activePostItem,
            onDismiss = { activeCommentsPostId = null },
            onSubmitComment = { text -> viewModel.addComment(activePostItem.post.id, text) },
            onDeleteComment = { commentId -> viewModel.deleteComment(commentId) }
        )
    }

    if (pendingDeletePostId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePostId = null },
            containerColor = WarmSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("删除这条打卡动态？", style = MaterialTheme.typography.titleMedium) },
            text = { Text("删除后将无法恢复，该动态下的评论也会一并移除。", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePost(pendingDeletePostId!!)
                    pendingDeletePostId = null
                }) {
                    Text("确认删除", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePostId = null }) {
                    Text("再想想", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun BuddyAvatarChip(buddy: CheckInBuddyDto) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp)
    ) {
        AvatarBadge(
            name = buddy.nickname,
            avatarUri = buddy.avatarUrl,
            backgroundColor = Color(buddy.avatarColorHex),
            size = 46.dp
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = buddy.nickname,
            style = MaterialTheme.typography.labelSmall,
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "连签${buddy.streakDays}天",
            style = MaterialTheme.typography.labelSmall,
            color = CoralPrimary
        )
    }
}

@Composable
private fun CommunityPostCard(
    item: PostWithComments,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onOpenComments: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val post = item.post
    val likeScale by animateFloatAsState(
        targetValue = if (post.isLiked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale"
    )

    WarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AvatarBadge(
                    name = post.authorName,
                    avatarUri = post.authorAvatarUri,
                    backgroundColor = Color(post.authorAvatarColorHex),
                    size = 42.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (post.authorTagline.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text("· ${post.authorTagline}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                    Text(
                        text = FitnessAnalytics.formatRelativeTime(post.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
            if (post.isOwnPost) {
                IconButton(onClick = onRequestDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, "删除动态", tint = InkMuted, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (!post.workoutTag.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            PillBadge(
                text = post.workoutTag,
                containerColor = if (post.workoutTag.contains("休息")) SageSoft else CoralSoft,
                contentColor = if (post.workoutTag.contains("休息")) SageGreen else CoralDeep
            )
        }

        if (post.content.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = InkPrimary
            )
        }

        if (!post.imageUri.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            AsyncImage(
                model = post.imageUri,
                contentDescription = "打卡配图",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(WarmSurfaceVariant)
            )
        }

        if (item.comments.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val latest = item.comments.last()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WarmBackground)
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "${latest.authorName}：${latest.content}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = WarmBorder)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLike)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "点赞",
                        tint = if (post.isLiked) CoralPrimary else InkSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .scale(likeScale)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (post.likeCount > 0) "${post.likeCount}" else "鼓励",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (post.isLiked) CoralPrimary else InkSecondary
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenComments)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "评论",
                        tint = InkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (item.comments.isNotEmpty()) "${item.comments.size}" else "评论",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }
            }

            IconButton(onClick = onSave, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (post.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "收藏",
                    tint = if (post.isSaved) CoralPrimary else InkSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    postItem: PostWithComments,
    onDismiss: () -> Unit,
    onSubmitComment: (String) -> Unit,
    onDeleteComment: (Long) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "暖心评论 (${postItem.comments.size})",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(12.dp))

            if (postItem.comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("还没有评论，留下一句鼓励吧 ✨", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(postItem.comments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            onDelete = { onDeleteComment(comment.id) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("写一句温柔的鼓励...") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSubmitComment(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送评论",
                        tint = if (draft.isNotBlank()) CoralPrimary else InkMuted
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CommentRow(
    comment: CommentEntity,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WarmBackground)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        AvatarBadge(
            name = comment.authorName,
            avatarUri = null,
            backgroundColor = if (comment.isOwnComment) CoralPrimary else SageGreen,
            size = 32.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(comment.authorName, style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                Text(
                    text = FitnessAnalytics.formatRelativeTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(comment.content, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
        }
        if (comment.isOwnComment) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.DeleteOutline, "删除评论", tint = InkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}
