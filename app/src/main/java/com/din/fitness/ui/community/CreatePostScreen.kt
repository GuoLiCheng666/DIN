package com.din.fitness.ui.community

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.din.fitness.data.local.LocalImageStorage
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmSurface
import com.din.fitness.ui.theme.WarmSurfaceVariant
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    prefilledTag: String?,
    onBack: () -> Unit,
    onPublish: (content: String, imageUri: String?, workoutTag: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var content by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf(prefilledTag?.takeIf { it.isNotBlank() }) }
    var persistedImageUri by remember { mutableStateOf<String?>(null) }
    var isSavingImage by remember { mutableStateOf(false) }

    val quickTags = remember(prefilledTag) {
        buildList {
            if (!prefilledTag.isNullOrBlank()) add(prefilledTag)
            add("🔥 今日流汗打卡")
            add("🧘 舒缓拉伸完成")
            add("💧 今日喝满目标水杯")
            add("🌿 安心休息日")
        }.distinct()
    }

    // Android 官方 Photo Picker（无需申请读写存储权限，国内合规友好）
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingImage = true
            scope.launch {
                persistedImageUri = LocalImageStorage.persistImage(context, uri)
                isSavingImage = false
            }
        }
    }

    val canSubmit = (content.isNotBlank() || persistedImageUri != null) && !isSavingImage

    Scaffold(
        containerColor = WarmBackground,
        topBar = {
            TopAppBar(
                title = { Text("发布打卡动态", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                actions = {
                    Button(
                        onClick = { onPublish(content, persistedImageUri, selectedTag) },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text("发布", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmBackground)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WarmCard {
                Text("挂载打卡标签（可选）", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTags.forEach { tag ->
                        val isSelected = selectedTag == tag
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTag = if (isSelected) null else tag },
                            label = { Text(tag) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralSoft,
                                selectedLabelColor = CoralPrimary,
                                containerColor = WarmBackground,
                                labelColor = InkSecondary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("分享今天的一小步、运动感受，或者给自己的一句鼓励…") },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmSurface, RoundedCornerShape(22.dp))
            )

            // 配图选择区
            if (persistedImageUri != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = persistedImageUri,
                        contentDescription = "已选配图",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(WarmSurfaceVariant)
                    )
                    IconButton(
                        onClick = { persistedImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Rounded.Close, "移除图片", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                WarmCard(
                    cornerRadius = 20.dp,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSavingImage) "正在处理图片…" else "添加一张打卡照片（运动鞋、晚风、健康餐）",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            Text(
                text = "小提示：图片将保存在本机安全目录，离线也可随时回顾你的成长印记。",
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted
            )
        }
    }
}
