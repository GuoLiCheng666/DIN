package com.din.fitness.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.ui.components.ChartPoint
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.RoundedBarChart
import com.din.fitness.ui.components.SmoothLineChart
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.AmberSoft
import com.din.fitness.ui.theme.AmberWarm
import com.din.fitness.ui.theme.LavenderSleep
import com.din.fitness.ui.theme.LavenderSoft
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.SkySoft
import com.din.fitness.ui.theme.SkyWater
import com.din.fitness.ui.theme.WarmBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sortedLogs = state.recentLogs.sortedBy { it.date }

    val weightPoints = sortedLogs.filter { it.weightKg != null }.takeLast(14).map {
        ChartPoint(it.date.takeLast(5).replace("-", "/"), it.weightKg!!)
    }
    val waistPoints = sortedLogs.filter { it.waistCm != null }.takeLast(14).map {
        ChartPoint(it.date.takeLast(5).replace("-", "/"), it.waistCm!!)
    }
    val sleepPoints = sortedLogs.takeLast(7).map {
        ChartPoint(it.date.takeLast(5).replace("-", "/"), it.sleepHours ?: 0f)
    }
    val waterPoints = sortedLogs.takeLast(7).map {
        ChartPoint(it.date.takeLast(5).replace("-", "/"), it.waterCups.toFloat())
    }

    Scaffold(
        containerColor = WarmBackground,
        topBar = {
            TopAppBar(
                title = { Text("健康趋势分析", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmBackground)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("体重变化趋势", style = MaterialTheme.typography.titleMedium)
                            val gap = state.latestWeightKg?.let { it - state.profile.targetWeightKg }
                            val sub = when {
                                gap == null -> "持续记录可见更清晰走势"
                                gap > 0.1f -> "距目标 %.1f kg 还差 %.1f kg".format(state.profile.targetWeightKg, gap)
                                else -> "已到达你的理想体重区间 ✨"
                            }
                            Text(sub, style = MaterialTheme.typography.bodyMedium)
                        }
                        PillBadge("kg", SageSoft, SageGreen)
                    }
                    Spacer(Modifier.height(14.dp))
                    SmoothLineChart(weightPoints, SageGreen, "kg")
                }
            }

            item {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("近 7 天睡眠节律", style = MaterialTheme.typography.titleMedium)
                            Text("参考线为 7.5 小时推荐睡眠", style = MaterialTheme.typography.bodyMedium)
                        }
                        PillBadge("小时", LavenderSoft, LavenderSleep)
                    }
                    Spacer(Modifier.height(14.dp))
                    RoundedBarChart(sleepPoints, LavenderSleep, targetValue = 7.5f)
                }
            }

            item {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("近 7 天饮水达标", style = MaterialTheme.typography.titleMedium)
                            Text("参考线为每日 ${state.profile.dailyWaterGoal} 杯目标", style = MaterialTheme.typography.bodyMedium)
                        }
                        PillBadge("杯", SkySoft, SkyWater)
                    }
                    Spacer(Modifier.height(14.dp))
                    RoundedBarChart(waterPoints, SkyWater, targetValue = state.profile.dailyWaterGoal.toFloat())
                }
            }

            item {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("腰围变化曲线", style = MaterialTheme.typography.titleMedium)
                            Text("围度往往比体重更早反映体型变好", style = MaterialTheme.typography.bodyMedium)
                        }
                        PillBadge("cm", AmberSoft, AmberWarm)
                    }
                    Spacer(Modifier.height(14.dp))
                    SmoothLineChart(waistPoints, AmberWarm, "cm")
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
