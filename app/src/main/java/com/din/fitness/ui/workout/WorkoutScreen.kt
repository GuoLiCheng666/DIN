package com.din.fitness.ui.workout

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.data.catalog.WorkoutCategory
import com.din.fitness.data.catalog.WorkoutCourse
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.SectionHeader
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmBorder
import com.din.fitness.ui.theme.WarmSurface

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    onOpenCourse: (String) -> Unit,
    onStartSession: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showManualSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("训练课程", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "累计 ${state.records.size} 次 · ${state.totalMinutes} 分钟 · ${state.totalCalories} 千卡",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedButton(
                    onClick = { showManualSheet = true },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = CoralPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("补录", color = CoralPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 分类筛选条
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkoutCategory.entries) { category ->
                    val selected = category == state.selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category.label) },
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

        // 课程卡片列表
        items(state.courses, key = { it.id }) { course ->
            WorkoutCourseCard(
                course = course,
                onClick = { onOpenCourse(course.id) },
                onQuickStart = { onStartSession(course.id) }
            )
        }

        // 永久保留的历史训练记录
        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(
                title = "最近训练印记",
                actionText = if (state.records.isNotEmpty()) "共 ${state.records.size} 条" else null,
                onActionClick = null
            )
        }

        if (state.records.isEmpty()) {
            item {
                WarmCard {
                    Text("还没有训练记录，选一节 8 分钟拉伸开始第一步吧 ✨", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(state.records.take(10), key = { it.id }) { record ->
                WorkoutHistoryItem(
                    record = record,
                    onDelete = { viewModel.deleteRecord(record.id) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showManualSheet) {
        ManualWorkoutSheet(
            onDismiss = { showManualSheet = false },
            onSave = { name, category, mins, note ->
                viewModel.logManualWorkout(name, category, mins, note)
                showManualSheet = false
            }
        )
    }
}

@Composable
private fun WorkoutCourseCard(
    course: WorkoutCourse,
    onClick: () -> Unit,
    onQuickStart: () -> Unit
) {
    val accent = Color(course.accentColorHex)
    WarmCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBadge(
                    text = course.category.label,
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
                PillBadge(
                    text = course.difficulty,
                    containerColor = WarmBackground,
                    contentColor = InkSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = onQuickStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "直接开始",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(course.subtitle, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, null, tint = InkMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${course.defaultMinutes} 分钟", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = CoralPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("约 ${course.estimatedCalories()} 千卡", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            }
            Text(
                text = "${course.steps.size} 个引导步骤",
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun WorkoutHistoryItem(
    record: WorkoutRecordEntity,
    onDelete: () -> Unit
) {
    WarmCard(cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(record.courseName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    PillBadge(
                        text = record.category,
                        containerColor = SageSoft,
                        contentColor = SageGreen
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${record.date} · ${record.durationMinutes} 分钟 · ${record.caloriesBurned} 千卡",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (record.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "“${record.note}”",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "删除记录", tint = InkMuted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualWorkoutSheet(
    onDismiss: () -> Unit,
    onSave: (String, WorkoutCategory, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("30") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WorkoutCategory.CARDIO) }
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
            Text("手动补录一次运动", style = MaterialTheme.typography.headlineSmall)
            Text("户外跑步、打球、骑车都能随时记下来，每一份流汗都算数", style = MaterialTheme.typography.bodyMedium)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkoutCategory.entries.filter { it != WorkoutCategory.ALL }) { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralSoft,
                            selectedLabelColor = CoralPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("运动名称（如：公园慢跑、羽毛球）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = duration,
                onValueChange = { if (it.length <= 3) duration = it.filter { ch -> ch.isDigit() } },
                label = { Text("时长（分钟）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("一句话感受（可选）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val mins = duration.toIntOrNull()?.coerceIn(1, 300) ?: 20
                    onSave(name, selectedCategory, mins, note)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("保存这次运动", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
