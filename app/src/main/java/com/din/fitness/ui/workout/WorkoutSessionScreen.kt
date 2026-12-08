package com.din.fitness.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.din.fitness.data.catalog.WorkoutCourse
import com.din.fitness.ui.components.AnimatedGoalRing
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmBorder
import com.din.fitness.ui.theme.WarmSurface
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionScreen(
    course: WorkoutCourse,
    onFinishSave: (actualMinutes: Int) -> Unit,
    onShareToCommunity: (workoutTag: String) -> Unit,
    onExit: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val steps = course.steps
    var currentIndex by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember(currentIndex) { mutableIntStateOf(steps[currentIndex].durationSeconds) }
    var totalElapsedSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var hasSaved by remember { mutableStateOf(false) }

    val currentStep = steps[currentIndex]
    val accent = if (currentStep.isRest) SageGreen else Color(course.accentColorHex)

    fun completeSession() {
        isRunning = false
        if (!hasSaved) {
            hasSaved = true
            val actualMins = (totalElapsedSeconds / 60f).roundToInt().coerceAtLeast(1)
            onFinishSave(actualMins)
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showCompleteDialog = true
    }

    LaunchedEffect(isRunning, currentIndex) {
        while (isRunning) {
            delay(1000L)
            totalElapsedSeconds++
            if (remainingSeconds > 1) {
                remainingSeconds--
            } else {
                if (currentIndex < steps.lastIndex) {
                    currentIndex++
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    remainingSeconds = 0
                    completeSession()
                }
            }
        }
    }

    Scaffold(
        containerColor = WarmBackground,
        topBar = {
            TopAppBar(
                title = { Text(course.name, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "退出")
                    }
                },
                actions = {
                    TextButton(onClick = { completeSession() }) {
                        Text("结束打卡", color = CoralPrimary, fontWeight = FontWeight.SemiBold)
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
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PillBadge(
                    text = "第 ${currentIndex + 1} / ${steps.size} 节 · ${if (currentStep.isRest) "呼吸放松" else "跟练进行中"}",
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = currentStep.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }

            // 中央大倒计时进度环
            val stepProgress = 1f - (remainingSeconds.toFloat() / currentStep.durationSeconds.coerceAtLeast(1).toFloat())
            AnimatedGoalRing(
                progress = stepProgress,
                ringColor = accent,
                trackColor = WarmBorder,
                size = 228.dp,
                strokeWidth = 14.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (currentStep.isRest) "休息倒计时" else "本节剩余",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    val mm = remainingSeconds / 60
                    val ss = remainingSeconds % 60
                    Text(
                        text = "%02d:%02d".format(mm, ss),
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "已坚持 ${totalElapsedSeconds / 60} 分 ${totalElapsedSeconds % 60} 秒",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }
            }

            // 温和动作引导卡片
            WarmCard(
                containerColor = if (currentStep.isRest) SageSoft else WarmSurface,
                borderColor = if (currentStep.isRest) SageGreen.copy(alpha = 0.25f) else WarmBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (currentStep.isRest) "深呼吸，保持节奏" else "动作要领",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = currentStep.guidance,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary
                )
                if (currentIndex < steps.lastIndex) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "下一节：${steps[currentIndex + 1].title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }
            }

            // 底部控制按钮栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { if (currentIndex > 0) currentIndex-- },
                    enabled = currentIndex > 0,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "上一节")
                }

                Button(
                    onClick = { isRunning = !isRunning },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "暂停" else "继续",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        if (currentIndex < steps.lastIndex) {
                            currentIndex++
                        } else {
                            completeSession()
                        }
                    },
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, "下一节")
                }
            }
        }
    }

    if (showCompleteDialog) {
        val actualMins = (totalElapsedSeconds / 60f).roundToInt().coerceAtLeast(1)
        val calories = course.estimatedCalories(actualMins)
        val badge = "🏋️ ${course.name} · ${actualMins}分钟 · ${calories}千卡"

        AlertDialog(
            onDismissRequest = {
                showCompleteDialog = false
                onExit()
            },
            containerColor = WarmSurface,
            shape = RoundedCornerShape(26.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = SageGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "太棒了，又完成一次运动！",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "已自动记入你的健康日历：本次运动 $actualMins 分钟，预计消耗约 $calories 千卡。\n\n要不要顺手发一张打卡动态到社区，记录今天的好状态？",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompleteDialog = false
                        onShareToCommunity(badge)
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
                        showCompleteDialog = false
                        onExit()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("先回到课程页", color = InkSecondary)
                }
            }
        )
    }
}
