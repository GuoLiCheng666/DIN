package com.din.fitness.ui.checkin

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.data.local.entity.HabitItemEntity
import com.din.fitness.domain.FitnessAnalytics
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
import com.din.fitness.ui.theme.WarmSurfaceVariant
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CheckInScreen(
    viewModel: CheckInViewModel,
    onShareToCommunity: (workoutTag: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var showCheckInSheet by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var showCelebrateDialog by remember { mutableStateOf(false) }
    var lastSyncedCloud by remember { mutableStateOf(false) }

    fun sharePoster() {
        viewModel.generatePoster(context) { file ->
            try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "分享我的 DIN 打卡海报"))
            } catch (_: Exception) {
                Toast.makeText(context, "打卡海报已保存：${file.name}", Toast.LENGTH_LONG).show()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("每日打卡", style = MaterialTheme.typography.headlineMedium)
                    Text("每一次点亮日历，都是在给更好的自己投票", style = MaterialTheme.typography.bodyMedium)
                }
                if (state.cloudSession.isLoggedIn) {
                    PillBadge("云端同步中", SageSoft, SageGreen)
                }
            }
        }

        // 打卡主英雄卡（连续天数 + 立即打卡 CTA + 海报分享）
        item {
            val gradient = if (state.isCheckedInToday) {
                Brush.linearGradient(listOf(Color(0xFF36A37D), Color(0xFF238261)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFF57E5A), Color(0xFFE65A3A)))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(gradient)
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (state.isCheckedInToday) "今日已成功打卡 ✓" else "等待点亮今天",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "连续 ${state.streakDays} 天",
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "累计已打卡 ${state.totalCheckInDays} 天 · 休息日享温柔断签保护",
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Icon(
                            imageVector = if (state.isCheckedInToday) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(54.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showCheckInSheet = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = if (state.isCheckedInToday) SageGreen else CoralPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (state.isCheckedInToday) "更新今日打卡笔记" else "立即完成今日打卡",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (state.isCheckedInToday) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { sharePoster() },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("海报", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 今日微习惯勾选清单
        item {
            SectionHeader(
                title = "今日微习惯 (${state.completedHabitIdsToday.size}/${state.habits.size})",
                actionText = "+ 添加习惯",
                onActionClick = { showAddHabitDialog = true }
            )
            Spacer(Modifier.height(10.dp))

            val progress = if (state.habits.isEmpty()) 0f else {
                state.completedHabitIdsToday.size.toFloat() / state.habits.size.toFloat()
            }
            WarmCard {
                LinearProgressIndicator(
                    progress = { progress },
                    color = SageGreen,
                    trackColor = SageSoft,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(14.dp))

                if (state.habits.isEmpty()) {
                    Text("点右上角「+ 添加习惯」，给自己定 2~4 个轻松易坚持的小动作吧～", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.habits.forEach { habit ->
                            val isDone = state.completedHabitIdsToday.contains(habit.id)
                            HabitCheckRow(
                                habit = habit,
                                isDone = isDone,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleHabitToday(habit.id)
                                },
                                onDelete = { viewModel.deleteHabit(habit.id) }
                            )
                        }
                    }
                }
            }
        }

        // 月度打卡热力日历
        item {
            MonthlyCheckInCalendar(
                month = state.displayMonth,
                today = state.today,
                selectedDate = state.selectedCalendarDate,
                checkedDates = state.checkInMap.keys,
                restDates = state.restDates,
                onPrevMonth = { viewModel.shiftMonth(-1) },
                onNextMonth = { viewModel.shiftMonth(+1) },
                onSelectDate = { viewModel.selectCalendarDate(it) }
            )
        }

        // 选中日期的打卡详情卡片
        item {
            val selectedKey = FitnessAnalytics.formatDate(state.selectedCalendarDate)
            val record = state.checkInMap[selectedKey]
            val isRest = state.restDates.contains(selectedKey)

            WarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.selectedCalendarDate.monthValue}月${state.selectedCalendarDate.dayOfMonth}日 打卡详情",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    when {
                        record != null -> PillBadge(record.mood, CoralSoft, CoralPrimary)
                        isRest -> PillBadge("安心休息日", SageSoft, SageGreen)
                        else -> PillBadge("未打卡", WarmSurfaceVariant, InkMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (record != null) {
                    if (record.habitsSummary.isNotBlank()) {
                        Text(record.habitsSummary, style = MaterialTheme.typography.labelLarge, color = SageGreen)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = record.note.ifBlank { "当天默默完成了打卡，保持了很棒的节奏 ✨" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )
                    if (record.syncedToCloud) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDone, null, tint = SageGreen, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("已同步至多人云端社区", style = MaterialTheme.typography.labelSmall, color = SageGreen)
                        }
                    }
                } else if (isRest) {
                    Text("这一天你选择了好好休息，身体恢复得很好，连续记录保持不断签 🌿", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text("这一天没有打卡记录。没关系，每一天都是重新出发的好机会。", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showCheckInSheet) {
        val existingToday = state.checkInMap[FitnessAnalytics.formatDate(state.today)]
        PerformCheckInSheet(
            initialMood = existingToday?.mood ?: "元气满满",
            initialNote = existingToday?.note.orEmpty(),
            onDismiss = { showCheckInSheet = false },
            onSubmit = { mood, note ->
                viewModel.submitTodayCheckIn(mood, note) { synced ->
                    lastSyncedCloud = synced
                    showCheckInSheet = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showCelebrateDialog = true
                }
            }
        )
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onAdd = { title, emoji ->
                viewModel.addHabit(title, emoji)
                showAddHabitDialog = false
            }
        )
    }

    if (showCelebrateDialog) {
        val streakNow = state.streakDays.coerceAtLeast(1)
        val todayRec = state.checkInMap[FitnessAnalytics.formatDate(state.today)]
        val shareBadge = "✅ 连续打卡 $streakNow 天 · ${todayRec?.mood ?: "元气满满"}"

        AlertDialog(
            onDismissRequest = { showCelebrateDialog = false },
            containerColor = WarmSurface,
            shape = RoundedCornerShape(26.dp),
            icon = {
                Icon(Icons.Rounded.CheckCircle, null, tint = SageGreen, modifier = Modifier.size(46.dp))
            },
            title = {
                Text(
                    text = "第 $streakNow 天打卡点亮！",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                val cloudTip = if (lastSyncedCloud) {
                    "\n\n☁️ 已自动同步到多人云端社区排行榜！"
                } else {
                    ""
                }
                Text(
                    text = "又一次兑现了对自己的承诺，你比想象中更有毅力。$cloudTip",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCelebrateDialog = false
                        onShareToCommunity(shareBadge)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("一键发打卡到社区", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showCelebrateDialog = false
                        sharePoster()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("生成打卡海报发朋友圈 / 小红书", color = InkPrimary)
                }
            }
        )
    }
}

@Composable
private fun HabitCheckRow(
    habit: HabitItemEntity,
    isDone: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isDone) SageSoft else WarmBackground,
        label = "habitBg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (isDone) SageGreen else WarmSurface),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                Text(habit.emoji, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = habit.title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDone) SageGreen else InkPrimary,
            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Rounded.DeleteOutline, "删除习惯", tint = InkMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MonthlyCheckInCalendar(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    checkedDates: Set<String>,
    restDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOfMonth = month.atDay(1)
    val leadingEmpty = firstDayOfMonth.dayOfWeek.value - 1 // Monday=0 .. Sunday=6
    val totalDays = month.lengthOfMonth()
    val cells = List(leadingEmpty) { null } + (1..totalDays).map { month.atDay(it) }
    val rows = cells.chunked(7)

    WarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.Rounded.ChevronLeft, "上个月")
            }
            Text(
                text = "${month.year} 年 ${month.monthValue} 月打卡日历",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Rounded.ChevronRight, "下个月")
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                Text(
                    text = w,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val date = week.getOrNull(col)
                        if (date == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val key = FitnessAnalytics.formatDate(date)
                            val checked = checkedDates.contains(key)
                            val rest = restDates.contains(key)
                            val selected = date == selectedDate
                            val isToday = date == today

                            val bgColor = when {
                                checked -> CoralPrimary
                                rest -> SageSoft
                                selected -> WarmSurfaceVariant
                                else -> Color.Transparent
                            }
                            val fgColor = when {
                                checked -> Color.White
                                rest -> SageGreen
                                else -> InkPrimary
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .clickable { onSelectDate(date) },
                                shape = CircleShape,
                                color = bgColor,
                                border = when {
                                    selected -> BorderStroke(2.dp, InkPrimary)
                                    isToday -> BorderStroke(1.5.dp, CoralPrimary)
                                    else -> null
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (checked || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = fgColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(CoralPrimary))
            Spacer(Modifier.width(5.dp))
            Text("已打卡", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).background(SageSoft))
            Spacer(Modifier.width(5.dp))
            Text("安心休息日（不断签）", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PerformCheckInSheet(
    initialMood: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSubmit: (mood: String, note: String) -> Unit
) {
    val moods = listOf("元气满满", "稳步推进", "战胜懒惰", "轻度恢复")
    var selectedMood by remember { mutableStateOf(initialMood) }
    var note by remember { mutableStateOf(initialNote) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("点亮今日打卡", style = MaterialTheme.typography.headlineSmall)
            Text("选一个最符合今天状态的心情标签，给自己留一句小记录", style = MaterialTheme.typography.bodyMedium)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                moods.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        label = { Text(mood) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralSoft,
                            selectedLabelColor = CoralPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 120) note = it },
                label = { Text("今日一句话记录（可选）") },
                placeholder = { Text("比如：下班虽然很累，但还是拉伸了 10 分钟！") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSubmit(selectedMood, note) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("确认打卡 ✓", color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, emoji: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    val emojis = listOf("✨", "🏃", "💧", "🥗", "🧘", "🌙", "📖")
    var selectedEmoji by remember { mutableStateOf("✨") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("新增每日微习惯", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.forEach { e ->
                        val active = e == selectedEmoji
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { selectedEmoji = e },
                            shape = CircleShape,
                            color = if (active) CoralSoft else WarmBackground,
                            border = if (active) BorderStroke(1.5.dp, CoralPrimary) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(e)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 24) title = it },
                    placeholder = { Text("例如：饭后散步 15 分钟") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onAdd(title, selectedEmoji) },
                enabled = title.isNotBlank()
            ) {
                Text("添加", color = CoralPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = InkSecondary)
            }
        }
    )
}
