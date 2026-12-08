package com.din.fitness.domain

import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class WeeklyProgressSummary(
    val activeDaysThisWeek: Int,
    val weeklyGoal: Int,
    val totalMinutesThisWeek: Int,
    val totalCaloriesThisWeek: Int,
    val consecutiveGoalWeeks: Int,
    val progressRatio: Float,
    val warmEncouragement: String
)

enum class SleepQuality(val label: String, val advice: String) {
    GREAT("精力充沛", "昨晚睡得很扎实，今天状态会非常在线！"),
    MODERATE("睡眠偏短", "稍微有点缺觉，今天可以优先选舒缓拉伸或早点休息。"),
    LONG("深度补觉", "睡得挺久，起来喝杯温水拉伸一下会更清醒。")
}

/**
 * 纯 Kotlin 业务计算与人本激励引擎（独立于 Android 框架，便于完整单元测试）
 */
object FitnessAnalytics {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatDate(date: LocalDate): String = date.format(dateFmt)

    fun parseDate(dateStr: String): LocalDate? = runCatching {
        LocalDate.parse(dateStr, dateFmt)
    }.getOrNull()

    /**
     * 计算本周弹性目标进度与连续达标周数（按“每周完成 N 天”而非苛刻日连胜，保护用户长期坚持心态）
     */
    fun computeWeeklyProgress(
        records: List<WorkoutRecordEntity>,
        weeklyGoal: Int,
        today: LocalDate = LocalDate.now(),
        isRestDayToday: Boolean = false
    ): WeeklyProgressSummary {
        val safeGoal = weeklyGoal.coerceIn(1, 7)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)

        val thisWeekRecords = records.filter { rec ->
            val d = parseDate(rec.date) ?: return@filter false
            !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }

        val activeDays = thisWeekRecords.map { it.date }.distinct().size
        val totalMinutes = thisWeekRecords.sumOf { it.durationMinutes }
        val totalCalories = thisWeekRecords.sumOf { it.caloriesBurned }
        val progress = (activeDays.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

        // 统计包含本周在内的连续达标周数（本周尚未结束时若未达标，从上周起算，避免打击心态）
        val datesByWeekStart = records.mapNotNull { rec ->
            val d = parseDate(rec.date) ?: return@mapNotNull null
            d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) to rec.date
        }.groupBy({ it.first }, { it.second })
            .mapValues { (_, dates) -> dates.distinct().size }

        var streakWeeks = 0
        var cursorWeek = if (activeDays >= safeGoal) weekStart else weekStart.minusWeeks(1)
        while ((datesByWeekStart[cursorWeek] ?: 0) >= safeGoal) {
            streakWeeks++
            cursorWeek = cursorWeek.minusWeeks(1)
        }

        val encouragement = when {
            isRestDayToday -> "今天是你的安心休息日，好好恢复也是训练的一部分 🌿"
            activeDays >= safeGoal -> "本周目标已稳稳达成！保持这份从容的节奏就好 ✨"
            activeDays == safeGoal - 1 -> "距离本周目标只差 1 次轻运动，8 分钟拉伸也算数！"
            activeDays > 0 -> "本周已经迈出 $activeDays 步，不急不躁，按自己的节奏继续～"
            else -> "新的一周，从一次 8~15 分钟的轻运动或喝满一杯水开始吧 ☀️"
        }

        return WeeklyProgressSummary(
            activeDaysThisWeek = activeDays,
            weeklyGoal = safeGoal,
            totalMinutesThisWeek = totalMinutes,
            totalCaloriesThisWeek = totalCalories,
            consecutiveGoalWeeks = streakWeeks,
            progressRatio = progress,
            warmEncouragement = encouragement
        )
    }

    /**
     * 根据入睡与起床时间自动计算跨午夜睡眠时长（小时，保留 1 位小数）
     */
    fun calculateSleepHours(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int): Float {
        val startTotalMin = startHour * 60 + startMinute
        var endTotalMin = endHour * 60 + endMinute
        if (endTotalMin <= startTotalMin) {
            endTotalMin += 24 * 60
        }
        val hours = (endTotalMin - startTotalMin) / 60f
        return (hours * 10f).roundToInt() / 10f
    }

    fun evaluateSleep(hours: Float): SleepQuality = when {
        hours in 7.0f..9.5f -> SleepQuality.GREAT
        hours < 7.0f -> SleepQuality.MODERATE
        else -> SleepQuality.LONG
    }

    fun calculateBmi(weightKg: Float?, heightCm: Float): Float? {
        if (weightKg == null || weightKg <= 0f || heightCm <= 50f) return null
        val heightM = heightCm / 100f
        val raw = weightKg / (heightM * heightM)
        return (raw * 10f).roundToInt() / 10f
    }

    fun bmiLabel(bmi: Float): String = when {
        bmi < 18.5f -> "偏轻"
        bmi < 24.0f -> "健康范围"
        bmi < 28.0f -> "略偏重"
        else -> "需关注"
    }

    /**
     * 计算最近两次有体重记录的差值（负数代表下降）
     */
    fun latestWeightDelta(logs: List<DailyLogEntity>): Float? {
        val weighted = logs.filter { it.weightKg != null }.sortedByDescending { it.date }
        if (weighted.size < 2) return null
        val delta = weighted[0].weightKg!! - weighted[1].weightKg!!
        return (delta * 10f).roundToInt() / 10f
    }

    /**
     * 根据当前小时生成柔和中文问候语
     */
    fun greetingForHour(hour: Int = LocalTime.now().hour): String = when (hour) {
        in 5..10 -> "早安"
        in 11..13 -> "午安"
        in 14..18 -> "下午好"
        in 19..22 -> "晚上好"
        else -> "夜深了，早点休息"
    }

    /**
     * 计算连续打卡天数（支持休息日温柔保护：今日未打卡时从昨天起算，且休息日不断签）
     */
    fun computeCheckInStreak(
        checkedInDates: Set<String>,
        restDates: Set<String> = emptySet(),
        today: LocalDate = LocalDate.now()
    ): Int {
        if (checkedInDates.isEmpty()) return 0
        val todayStr = formatDate(today)
        val yesterdayStr = formatDate(today.minusDays(1))

        var cursor = when {
            checkedInDates.contains(todayStr) -> today
            checkedInDates.contains(yesterdayStr) || restDates.contains(yesterdayStr) -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        while (true) {
            val str = formatDate(cursor)
            if (checkedInDates.contains(str)) {
                streak++
                cursor = cursor.minusDays(1)
            } else if (restDates.contains(str)) {
                // 安心休息日保护连续打卡心态，不计入额外天数但不断签
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    /**
     * 生成社区帖子相对时间文案
     */
    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMin = ((nowMs - timestampMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1 -> "刚刚"
            diffMin < 60 -> "${diffMin} 分钟前"
            diffMin < 24 * 60 -> "${diffMin / 60} 小时前"
            diffMin < 7 * 24 * 60 -> "${diffMin / (24 * 60)} 天前"
            else -> "一周前"
        }
    }
}
