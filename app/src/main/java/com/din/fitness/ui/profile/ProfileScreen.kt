package com.din.fitness.ui.profile

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.InsertChartOutlined
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.data.local.LocalImageStorage
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.domain.FitnessAnalytics
import com.din.fitness.ui.components.AvatarBadge
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.PrivacyPolicyDialog
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.DangerRed
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.SkyWater
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmBorder
import com.din.fitness.ui.theme.WarmSurface
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onOpenTrends: () -> Unit,
    onOpenSavedPosts: () -> Unit,
    onOpenCloudAccount: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val persisted = LocalImageStorage.persistImage(context, uri)
                if (persisted != null) {
                    viewModel.updateAvatar(persisted)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("我的", style = MaterialTheme.typography.headlineMedium)
        }

        // 个人档案卡
        item {
            WarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.clickable {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        AvatarBadge(
                            name = state.profile.nickname,
                            avatarUri = state.profile.avatarUri,
                            backgroundColor = CoralPrimary,
                            size = 68.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(CoralPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, "更换头像", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }

                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.profile.nickname, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(state.profile.bio, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillBadge(
                                text = "周目标 ${state.profile.weeklyWorkoutGoal} 天",
                                containerColor = CoralSoft,
                                contentColor = CoralPrimary
                            )
                            state.bmi?.let { bmi ->
                                PillBadge(
                                    text = "BMI %.1f · %s".format(bmi, FitnessAnalytics.bmiLabel(bmi)),
                                    containerColor = SageSoft,
                                    contentColor = SageGreen
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { showEditSheet = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralSoft,
                        contentColor = CoralPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("编辑资料与弹性目标", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 成长成就概览
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard("累计运动", "${state.totalWorkoutCount} 次", CoralPrimary, Modifier.weight(1f))
                StatMiniCard("累计时长", "${state.totalWorkoutMinutes} 分", SageGreen, Modifier.weight(1f))
                StatMiniCard("连续达标", "${state.consecutiveGoalWeeks} 周", SkyWater, Modifier.weight(1f))
            }
        }

        // 功能菜单列表
        item {
            WarmCard {
                ProfileMenuItem(
                    icon = Icons.Rounded.CloudDownload,
                    iconTint = CoralPrimary,
                    title = "多人云端社区账号与服务器",
                    subtitle = "登录/注册多人实时社区，同步打卡榜与图文动态",
                    onClick = onOpenCloudAccount
                )
                HorizontalDivider(color = WarmBorder, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuItem(
                    icon = Icons.Rounded.InsertChartOutlined,
                    iconTint = SageGreen,
                    title = "健康趋势分析",
                    subtitle = "体重、腰围、睡眠与饮水 30 天走势",
                    onClick = onOpenTrends
                )
                HorizontalDivider(color = WarmBorder, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuItem(
                    icon = Icons.Rounded.Bookmark,
                    iconTint = CoralPrimary,
                    title = "我收藏的打卡动态",
                    subtitle = "已珍藏 ${state.savedPostCount} 条鼓励瞬间",
                    onClick = onOpenSavedPosts
                )
                HorizontalDivider(color = WarmBorder, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuItem(
                    icon = Icons.Rounded.CloudDownload,
                    iconTint = SkyWater,
                    title = "导出本地数据备份（JSON）",
                    subtitle = "完全离线自主保存，随时迁移或归档",
                    onClick = {
                        viewModel.exportBackup(context) { file ->
                            try {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "分享或保存 DIN 动印数据备份"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "备份已保存：${file.name}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
                HorizontalDivider(color = WarmBorder, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuItem(
                    icon = Icons.Rounded.PrivacyTip,
                    iconTint = InkSecondary,
                    title = "隐私保护与本地数据说明",
                    subtitle = "无广告、无强制上云、最小权限原则",
                    onClick = { showPrivacyDialog = true }
                )
                HorizontalDivider(color = WarmBorder, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuItem(
                    icon = Icons.Rounded.RestartAlt,
                    iconTint = DangerRed,
                    title = "重置为演示数据",
                    subtitle = "清空当前改动并恢复初始示例记录",
                    onClick = { showResetConfirm = true }
                )
            }
        }

        item {
            Text(
                text = "DIN 动印 v2.1.0 · 离线优先 + 多人云端社区 · 温暖陪伴每一小步",
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            profile = state.profile,
            onDismiss = { showEditSheet = false },
            onSave = { updated ->
                viewModel.updateProfile(updated)
                showEditSheet = false
                Toast.makeText(context, "资料与目标已更新", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onAccept = { showPrivacyDialog = false }, readOnly = true)
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = WarmSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认重置本地数据？", style = MaterialTheme.typography.titleMedium) },
            text = { Text("这会恢复初始的 7 天演示记录与社区帖子，你新建的本地记录将被清空。", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetDemoData {
                        Toast.makeText(context, "已恢复初始演示数据", Toast.LENGTH_SHORT).show()
                    }
                    showResetConfirm = false
                }) {
                    Text("确认重置", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("取消", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    WarmCard(modifier = modifier, cornerRadius = 20.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = InkMuted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: UserProfileEntity,
    onDismiss: () -> Unit,
    onSave: (UserProfileEntity) -> Unit
) {
    var nickname by remember { mutableStateOf(profile.nickname) }
    var bio by remember { mutableStateOf(profile.bio) }
    var weeklyGoal by remember { mutableFloatStateOf(profile.weeklyWorkoutGoal.toFloat()) }
    var waterGoal by remember { mutableFloatStateOf(profile.dailyWaterGoal.toFloat()) }
    var targetWeight by remember { mutableStateOf("%.1f".format(profile.targetWeightKg)) }
    var heightCm by remember { mutableStateOf("%.0f".format(profile.heightCm)) }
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
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("编辑资料与目标", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = nickname,
                onValueChange = { if (it.length <= 16) nickname = it },
                label = { Text("昵称") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 40) bio = it },
                label = { Text("给自己的一句话") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = heightCm,
                    onValueChange = { if (it.length <= 5) heightCm = it },
                    label = { Text("身高 (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetWeight,
                    onValueChange = { if (it.length <= 5) targetWeight = it },
                    label = { Text("目标体重 (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Column {
                Text("每周弹性运动目标：${weeklyGoal.roundToInt()} 天（建议 3~5 天最易坚持）", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = weeklyGoal,
                    onValueChange = { weeklyGoal = it },
                    valueRange = 1f..7f,
                    steps = 5,
                    colors = SliderDefaults.colors(thumbColor = CoralPrimary, activeTrackColor = CoralPrimary)
                )
            }

            Column {
                Text("每日饮水目标：${waterGoal.roundToInt()} 杯（约 ${waterGoal.roundToInt() * 250} ml）", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = waterGoal,
                    onValueChange = { waterGoal = it },
                    valueRange = 4f..12f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = SkyWater, activeTrackColor = SkyWater)
                )
            }

            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            nickname = nickname,
                            bio = bio,
                            weeklyWorkoutGoal = weeklyGoal.roundToInt(),
                            dailyWaterGoal = waterGoal.roundToInt(),
                            targetWeightKg = targetWeight.toFloatOrNull() ?: profile.targetWeightKg,
                            heightCm = heightCm.toFloatOrNull() ?: profile.heightCm
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("保存设置", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
