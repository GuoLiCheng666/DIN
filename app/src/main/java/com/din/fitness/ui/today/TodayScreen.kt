package com.din.fitness.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.domain.FitnessAnalytics
import com.din.fitness.ui.components.AnimatedGoalRing
import com.din.fitness.ui.components.AvatarBadge
import com.din.fitness.ui.components.ChartPoint
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.SectionHeader
import com.din.fitness.ui.components.SmoothLineChart
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.AmberSoft
import com.din.fitness.ui.theme.AmberWarm
import com.din.fitness.ui.theme.CoralDeep
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.LavenderSleep
import com.din.fitness.ui.theme.LavenderSoft
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.SkySoft
import com.din.fitness.ui.theme.SkyWater
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmBorder
import com.din.fitness.ui.theme.WarmSurface
import com.din.fitness.ui.theme.WarmSurfaceVariant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class ActiveSheet { NONE, WEIGHT, SLEEP, WAIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onGoWorkout: () -> Unit,
    onGoTrends: () -> Unit,
    onGoProfile: () -> Unit,
    onShareCheckIn: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部柔和问候与头像
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${FitnessAnalytics.greetingForHour()}，${state.profile.nickname}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    val selectedDateLabel = state.selectedDate.format(DateTimeFormatter.ofPattern("M月d日"))
                    val isToday = state.selectedDate == LocalDate.now()
                    Text(
                        text = if (isToday) "$selectedDateLabel · 今天也按自己的节奏慢慢来" else "正在查看 $selectedDateLabel 的健康印记",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                AvatarBadge(
                    name = state.profile.nickname,
                    avatarUri = state.profile.avatarUri,
                    backgroundColor = CoralPrimary,
                    size = 48.dp,
                    modifier = Modifier.clickable(onClick = onGoProfile)
                )
            }
        }

        // 7 天轻柔日期条
        item {
            SevenDayStrip(
                dates = state.dateStrip,
                selectedDate = state.selectedDate,
                workoutDates = state.workoutDates,
                restDates = state.restDates,
                onSelect = { viewModel.selectDate(it) }
            )
        }

        // 本周弹性目标主卡片（防弃坑核心设计）
        item {
            WeeklyFlexibleHeroCard(
                activeDays = state.weeklySummary.activeDaysThisWeek,
                weeklyGoal = state.weeklySummary.weeklyGoal,
                progressRatio = state.weeklySummary.progressRatio,
                totalMinutes = state.weeklySummary.totalMinutesThisWeek,
                streakWeeks = state.weeklySummary.consecutiveGoalWeeks,
                encouragement = state.weeklySummary.warmEncouragement,
                isRestDay = state.selectedLog.isRestDay,
                onToggleRestDay = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleRestDay()
                }
            )
        }

        // 2x2 零摩擦健康记录卡片
        item {
            SectionHeader(title = "今日身体状态", actionText = "趋势详情", onActionClick = onGoTrends)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WaterQuickCard(
                    cups = state.selectedLog.waterCups,
                    goal = state.profile.dailyWaterGoal,
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.adjustWater(+1)
                    },
                    onDecrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.adjustWater(-1)
                    },
                    modifier = Modifier.weight(1f)
                )
                WeightQuickCard(
                    weightKg = state.latestWeightKg,
                    delta = state.latestWeightDelta,
                    onClick = { activeSheet = ActiveSheet.WEIGHT },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SleepQuickCard(
                    sleepHours = state.selectedLog.sleepHours,
                    onClick = { activeSheet = ActiveSheet.SLEEP },
                    modifier = Modifier.weight(1f)
                )
                WaistQuickCard(
                    waistCm = state.latestWaistCm,
                    onClick = { activeSheet = ActiveSheet.WAIST },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 快捷行动双入口（开始训练 + 一键晒打卡到社区）
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WarmCard(
                    modifier = Modifier.weight(1f),
                    containerColor = CoralSoft,
                    borderColor = CoralPrimary.copy(alpha = 0.25f),
                    cornerRadius = 20.dp,
                    onClick = onGoWorkout
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                        contentDescription = null,
                        tint = CoralDeep,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("开始轻运动", style = MaterialTheme.typography.titleSmall, color = CoralDeep)
                    Text("8~30分钟跟练计时", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }

                WarmCard(
                    modifier = Modifier.weight(1f),
                    containerColor = SageSoft,
                    borderColor = SageGreen.copy(alpha = 0.25f),
                    cornerRadius = 20.dp,
                    onClick = {
                        val badge = buildDailyCheckInTag(
                            water = state.selectedLog.waterCups,
                            waterGoal = state.profile.dailyWaterGoal,
                            sleep = state.selectedLog.sleepHours,
                            workouts = state.todayWorkoutRecords.size,
                            isRestDay = state.selectedLog.isRestDay
                        )
                        onShareCheckIn(badge)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = SageGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("发今日打卡", style = MaterialTheme.typography.titleSmall, color = SageGreen)
                    Text("去社区收获鼓励", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }
        }

        // 近期体重趋势预览卡
        item {
            val weightPoints = state.recentLogs
                .filter { it.weightKg != null }
                .sortedBy { it.date }
                .takeLast(7)
                .map { log ->
                    val label = log.date.takeLast(5).replace("-", "/")
                    ChartPoint(label = label, value = log.weightKg!!)
                }

            WarmCard(onClick = onGoTrends) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("近期体重走势", style = MaterialTheme.typography.titleMedium)
                        Text("目标 ${"%.1f".format(state.profile.targetWeightKg)} kg · 点击查看全部趋势", style = MaterialTheme.typography.bodyMedium)
                    }
                    PillBadge(
                        text = "7天",
                        containerColor = SageSoft,
                        contentColor = SageGreen
                    )
                }
                Spacer(Modifier.height(14.dp))
                SmoothLineChart(
                    points = weightPoints,
                    lineColor = SageGreen,
                    unit = "kg",
                    chartHeight = 132.dp
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // 底部轻弹窗：体重 / 睡眠 / 腰围
    when (activeSheet) {
        ActiveSheet.WEIGHT -> {
            NumericMetricSheet(
                title = "记录体重",
                subtitle = "不必盯着每天的小波动，看长期趋势更安心",
                initialValue = state.latestWeightKg ?: 65.0f,
                unit = "kg",
                step = 0.5f,
                minVal = 30f,
                maxVal = 200f,
                accentColor = SageGreen,
                onDismiss = { activeSheet = ActiveSheet.NONE },
                onSave = {
                    viewModel.saveWeight(it)
                    activeSheet = ActiveSheet.NONE
                }
            )
        }
        ActiveSheet.WAIST -> {
            NumericMetricSheet(
                title = "记录腰围",
                subtitle = "晨起空腹测量会更准确",
                initialValue = state.latestWaistCm ?: 78.0f,
                unit = "cm",
                step = 0.5f,
                minVal = 40f,
                maxVal = 160f,
                accentColor = AmberWarm,
                onDismiss = { activeSheet = ActiveSheet.NONE },
                onSave = {
                    viewModel.saveWaist(it)
                    activeSheet = ActiveSheet.NONE
                }
            )
        }
        ActiveSheet.SLEEP -> {
            SleepRecordSheet(
                initialStart = state.selectedLog.sleepStart ?: "23:15",
                initialEnd = state.selectedLog.sleepEnd ?: "07:00",
                onDismiss = { activeSheet = ActiveSheet.NONE },
                onSave = { sh, sm, eh, em ->
                    viewModel.saveSleep(sh, sm, eh, em)
                    activeSheet = ActiveSheet.NONE
                }
            )
        }
        ActiveSheet.NONE -> Unit
    }
}

private fun buildDailyCheckInTag(
    water: Int,
    waterGoal: Int,
    sleep: Float?,
    workouts: Int,
    isRestDay: Boolean
): String = when {
    isRestDay -> "🌿 安心休息日 · 饮水 $water/$waterGoal 杯"
    workouts > 0 -> "🏋️ 今日完成 $workouts 次训练 · 饮水 $water/$waterGoal 杯"
    sleep != null -> "💧 饮水 $water/$waterGoal 杯 · 睡眠 ${"%.1f".format(sleep)} 小时"
    else -> "💧 今日饮水 $water/$waterGoal 杯"
}

@Composable
private fun SevenDayStrip(
    dates: List<LocalDate>,
    selectedDate: LocalDate,
    workoutDates: Set<String>,
    restDates: Set<String>,
    onSelect: (LocalDate) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        dates.forEach { date ->
            val dateStr = FitnessAnalytics.formatDate(date)
            val isSelected = date == selectedDate
            val hasWorkout = workoutDates.contains(dateStr)
            val isRest = restDates.contains(dateStr)

            val bgColor by animateColorAsState(
                targetValue = if (isSelected) CoralPrimary else WarmSurface,
                label = "dayBg"
            )
            val textColor = if (isSelected) Color.White else InkPrimary
            val subTextColor = if (isSelected) Color.White.copy(alpha = 0.85f) else InkMuted

            Surface(
                modifier = Modifier
                    .width(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(date) },
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, WarmBorder)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = weekdayShort(date.dayOfWeek),
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasWorkout && isSelected -> Color.White
                                    hasWorkout -> CoralPrimary
                                    isRest && isSelected -> Color.White.copy(alpha = 0.8f)
                                    isRest -> SageGreen
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
        }
    }
}

private fun weekdayShort(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "一"
    DayOfWeek.TUESDAY -> "二"
    DayOfWeek.WEDNESDAY -> "三"
    DayOfWeek.THURSDAY -> "四"
    DayOfWeek.FRIDAY -> "五"
    DayOfWeek.SATURDAY -> "六"
    DayOfWeek.SUNDAY -> "日"
}

@Composable
private fun WeeklyFlexibleHeroCard(
    activeDays: Int,
    weeklyGoal: Int,
    progressRatio: Float,
    totalMinutes: Int,
    streakWeeks: Int,
    encouragement: String,
    isRestDay: Boolean,
    onToggleRestDay: () -> Unit
) {
    val gradient = if (isRestDay) {
        Brush.linearGradient(listOf(Color(0xFF39A37E), Color(0xFF288263)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFF47B58), Color(0xFFE75A3A)))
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (isRestDay) "🌿 安心恢复日" else "本周弹性目标",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (streakWeeks > 0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "已连续 $streakWeeks 周达标",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$activeDays / $weeklyGoal 天",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "本周累计运动 $totalMinutes 分钟",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                AnimatedGoalRing(
                    progress = progressRatio,
                    ringColor = Color.White,
                    trackColor = Color.White.copy(alpha = 0.28f),
                    size = 86.dp,
                    strokeWidth = 9.dp
                ) {
                    Text(
                        text = "${(progressRatio * 100).toInt()}%",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = encouragement,
                color = Color.White.copy(alpha = 0.95f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleRestDay),
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.2f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRestDay) "切换回正常打卡状态" else "今天有点累？设为安心休息日",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterQuickCard(
    cups: Int,
    goal: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio by animateFloatAsState(
        targetValue = (cups.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        label = "waterBar"
    )
    WarmCard(modifier = modifier, cornerRadius = 22.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(SkySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.WaterDrop, null, tint = SkyWater, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("今日饮水", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$cups",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary
            )
            Text(
                text = " / $goal 杯",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = SkyWater,
            trackColor = SkySoft,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = cups > 0,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = WarmSurfaceVariant,
                    contentColor = InkPrimary
                ),
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Remove, "减少一杯", modifier = Modifier.size(18.dp))
            }
            Button(
                onClick = onIncrement,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkyWater,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("1杯", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun WeightQuickCard(
    weightKg: Float?,
    delta: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WarmCard(modifier = modifier, cornerRadius = 22.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(SageSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MonitorWeight, null, tint = SageGreen, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("体重记录", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (weightKg != null) "%.1f kg".format(weightKg) else "-- kg",
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary
        )
        Spacer(Modifier.height(8.dp))
        val deltaText = when {
            delta == null -> "点击记录今日体重"
            delta < 0f -> "较上次 %.1f kg".format(delta)
            delta > 0f -> "较上次 +%.1f kg".format(delta)
            else -> "与上次保持稳定"
        }
        PillBadge(
            text = deltaText,
            containerColor = SageSoft,
            contentColor = SageGreen
        )
        Spacer(Modifier.height(10.dp))
        Text("轻点更新 >", style = MaterialTheme.typography.labelMedium, color = InkMuted)
    }
}

@Composable
private fun SleepQuickCard(
    sleepHours: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WarmCard(modifier = modifier, cornerRadius = 22.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(LavenderSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bedtime, null, tint = LavenderSleep, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("昨夜睡眠", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (sleepHours != null) "%.1f 小时".format(sleepHours) else "-- 小时",
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary
        )
        Spacer(Modifier.height(8.dp))
        val badgeText = sleepHours?.let { FitnessAnalytics.evaluateSleep(it).label } ?: "记录入睡与起床"
        PillBadge(
            text = badgeText,
            containerColor = LavenderSoft,
            contentColor = LavenderSleep
        )
    }
}

@Composable
private fun WaistQuickCard(
    waistCm: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WarmCard(modifier = modifier, cornerRadius = 22.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(AmberSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Straighten, null, tint = AmberWarm, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("腰围围度", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (waistCm != null) "%.1f cm".format(waistCm) else "-- cm",
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary
        )
        Spacer(Modifier.height(8.dp))
        PillBadge(
            text = if (waistCm != null) "轻点更新围度" else "开始记录围度",
            containerColor = AmberSoft,
            contentColor = AmberWarm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumericMetricSheet(
    title: String,
    subtitle: String,
    initialValue: Float,
    unit: String,
    step: Float,
    minVal: Float,
    maxVal: Float,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    var textValue by remember { mutableStateOf("%.1f".format(initialValue)) }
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
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val cur = textValue.toFloatOrNull() ?: initialValue
                        textValue = "%.1f".format((cur - step).coerceIn(minVal, maxVal))
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Remove, "减少")
                }

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        if (input.length <= 6) textValue = input
                    },
                    suffix = { Text(unit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = {
                        val cur = textValue.toFloatOrNull() ?: initialValue
                        textValue = "%.1f".format((cur + step).coerceIn(minVal, maxVal))
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, "增加")
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val parsed = textValue.toFloatOrNull()?.coerceIn(minVal, maxVal) ?: initialValue
                    onSave(parsed)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("保存记录", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepRecordSheet(
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Int) -> Unit
) {
    val startParts = initialStart.split(":").mapNotNull { it.toIntOrNull() }
    val endParts = initialEnd.split(":").mapNotNull { it.toIntOrNull() }

    var startHour by remember { mutableIntStateOf(startParts.getOrElse(0) { 23 }) }
    var startMin by remember { mutableIntStateOf(startParts.getOrElse(1) { 15 }) }
    var endHour by remember { mutableIntStateOf(endParts.getOrElse(0) { 7 }) }
    var endMin by remember { mutableIntStateOf(endParts.getOrElse(1) { 0 }) }

    val calcHours = FitnessAnalytics.calculateSleepHours(startHour, startMin, endHour, endMin)
    val quality = FitnessAnalytics.evaluateSleep(calcHours)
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
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("记录睡眠", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LavenderSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "预计睡眠 %.1f 小时 · %s".format(calcHours, quality.label),
                        style = MaterialTheme.typography.titleSmall,
                        color = LavenderSleep
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(quality.advice, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(18.dp))
            TimeStepperRow(
                label = "入睡时间",
                hour = startHour,
                minute = startMin,
                onAdjustMinutes = { delta ->
                    val total = (startHour * 60 + startMin + delta + 1440) % 1440
                    startHour = total / 60
                    startMin = total % 60
                }
            )
            Spacer(Modifier.height(12.dp))
            TimeStepperRow(
                label = "起床时间",
                hour = endHour,
                minute = endMin,
                onAdjustMinutes = { delta ->
                    val total = (endHour * 60 + endMin + delta + 1440) % 1440
                    endHour = total / 60
                    endMin = total % 60
                }
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onSave(startHour, startMin, endHour, endMin) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = LavenderSleep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("保存睡眠记录", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    hour: Int,
    minute: Int,
    onAdjustMinutes: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WarmSurfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { onAdjustMinutes(-15) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Rounded.Remove, "减15分钟", modifier = Modifier.size(18.dp))
            }
            Text(
                text = "%02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            FilledTonalIconButton(
                onClick = { onAdjustMinutes(15) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Rounded.Add, "加15分钟", modifier = Modifier.size(18.dp))
            }
        }
    }
}
