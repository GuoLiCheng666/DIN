package com.din.fitness.data.seed

import com.din.fitness.data.local.entity.CheckInRecordEntity
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.HabitItemEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 首次安装时的温暖预置数据，帮助用户第一时间感受趋势曲线、习惯打卡与社区鼓励氛围
 */
object SeedData {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun defaultProfile(): UserProfileEntity = UserProfileEntity(
        id = 1,
        nickname = "林晓晨",
        bio = "不追求完美打卡，只和昨天的自己温柔击掌",
        avatarUri = null,
        weeklyWorkoutGoal = 4,
        dailyWaterGoal = 8,
        targetWeightKg = 62.0f,
        heightCm = 170.0f
    )

    fun defaultHabits(): List<HabitItemEntity> = listOf(
        HabitItemEntity(title = "喝满今日目标水杯", emoji = "💧", sortOrder = 1),
        HabitItemEntity(title = "轻运动或拉伸 10 分钟以上", emoji = "🏋️", sortOrder = 2),
        HabitItemEntity(title = "好好吃一顿少油营养餐", emoji = "🥗", sortOrder = 3),
        HabitItemEntity(title = "23:30 前放下手机准备入睡", emoji = "🌙", sortOrder = 4)
    )

    fun initialCheckIns(today: LocalDate = LocalDate.now()): List<CheckInRecordEntity> {
        val now = System.currentTimeMillis()
        val dayMs = 86400_000L
        return listOf(
            CheckInRecordEntity(
                date = today.minusDays(4).format(dateFmt),
                mood = "元气满满",
                note = "早起做完 15 分钟唤醒 HIIT，精神一整天",
                habitsSummary = "完成 3/4 项日常微习惯",
                completedAt = now - 4 * dayMs
            ),
            CheckInRecordEntity(
                date = today.minusDays(2).format(dateFmt),
                mood = "轻度恢复",
                note = "流瑜伽把肩颈全拉开啦",
                habitsSummary = "完成 4/4 项日常微习惯",
                completedAt = now - 2 * dayMs
            ),
            CheckInRecordEntity(
                date = today.minusDays(1).format(dateFmt),
                mood = "稳步推进",
                note = "傍晚吹着风慢跑 30 分钟，节奏很舒服",
                habitsSummary = "完成 3/4 项日常微习惯",
                completedAt = now - dayMs
            )
        )
    }

    fun initialDailyLogs(today: LocalDate = LocalDate.now()): List<DailyLogEntity> {
        return listOf(
            DailyLogEntity(
                date = today.minusDays(5).format(dateFmt),
                waterCups = 7,
                weightKg = 66.4f,
                waistCm = 79.5f,
                sleepHours = 7.2f,
                sleepStart = "23:40",
                sleepEnd = "06:52"
            ),
            DailyLogEntity(
                date = today.minusDays(4).format(dateFmt),
                waterCups = 8,
                weightKg = 66.2f,
                waistCm = 79.3f,
                sleepHours = 7.8f,
                sleepStart = "23:10",
                sleepEnd = "06:58"
            ),
            DailyLogEntity(
                date = today.minusDays(3).format(dateFmt),
                waterCups = 6,
                weightKg = 66.0f,
                waistCm = 79.2f,
                sleepHours = 6.8f,
                sleepStart = "00:10",
                sleepEnd = "06:58",
                isRestDay = true
            ),
            DailyLogEntity(
                date = today.minusDays(2).format(dateFmt),
                waterCups = 8,
                weightKg = 65.8f,
                waistCm = 79.0f,
                sleepHours = 8.0f,
                sleepStart = "23:00",
                sleepEnd = "07:00"
            ),
            DailyLogEntity(
                date = today.minusDays(1).format(dateFmt),
                waterCups = 7,
                weightKg = 65.6f,
                waistCm = 78.8f,
                sleepHours = 7.5f,
                sleepStart = "23:30",
                sleepEnd = "07:00"
            ),
            DailyLogEntity(
                date = today.format(dateFmt),
                waterCups = 4,
                weightKg = 65.4f,
                waistCm = 78.6f,
                sleepHours = 7.6f,
                sleepStart = "23:20",
                sleepEnd = "06:56"
            )
        )
    }

    fun initialWorkouts(today: LocalDate = LocalDate.now()): List<WorkoutRecordEntity> {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        return listOf(
            WorkoutRecordEntity(
                courseId = "hiit_morning",
                courseName = "15 分钟唤醒燃脂 HIIT",
                category = "燃脂",
                durationMinutes = 15,
                caloriesBurned = 158,
                date = today.minusDays(4).format(dateFmt),
                timestamp = now - 4 * dayMs,
                note = "早起出了一身微汗，精神特别好"
            ),
            WorkoutRecordEntity(
                courseId = "yoga_stretch",
                courseName = "20 分钟舒缓流瑜伽",
                category = "舒缓拉伸",
                durationMinutes = 20,
                caloriesBurned = 76,
                date = today.minusDays(2).format(dateFmt),
                timestamp = now - 2 * dayMs,
                note = "肩颈松快多了"
            ),
            WorkoutRecordEntity(
                courseId = "easy_jog",
                courseName = "30 分钟轻松慢跑 / 超慢跑",
                category = "有氧",
                durationMinutes = 30,
                caloriesBurned = 246,
                date = today.minusDays(1).format(dateFmt),
                timestamp = now - 1 * dayMs,
                note = "晚风很舒服，全程微笑跑完"
            )
        )
    }

    fun initialPosts(): List<CommunityPostEntity> {
        val now = System.currentTimeMillis()
        val hourMs = 3600_000L
        return listOf(
            CommunityPostEntity(
                id = 1L,
                authorName = "阿柚在慢跑",
                authorTagline = "坚持第 6 周",
                authorAvatarColorHex = 0xFFF26D4BL,
                content = "以前总觉得每天不练一小时就等于白费，结果每次都坚持不到一周。换了每周 4 次的弹性节奏后，今天已经轻松跑完第 6 周啦！哪怕只拉伸 8 分钟也是爱自己的证明 ✨",
                workoutTag = "🏃 30 分钟轻松慢跑 · 246 千卡",
                createdAt = now - 2 * hourMs,
                likeCount = 28,
                isLiked = false,
                isSaved = true,
                isOwnPost = false
            ),
            CommunityPostEntity(
                id = 2L,
                authorName = "陈屿 · 居家拉伸中",
                authorTagline = "久坐上班族",
                authorAvatarColorHex = 0xFF2F9E77L,
                content = "加完班本来打算直接躺平，打开动印跟着做了 12 分钟核心 + 8 分钟肩颈舒缓，整个后背像卸下一块石头。今天也记得按时喝水早点睡呀！",
                workoutTag = "🧘 20 分钟舒缓流瑜伽 · 76 千卡",
                createdAt = now - 5 * hourMs,
                likeCount = 19,
                isLiked = true,
                isSaved = false,
                isOwnPost = false
            ),
            CommunityPostEntity(
                id = 3L,
                authorName = "小满喝水打卡",
                authorTagline = "早睡养成计划",
                authorAvatarColorHex = 0xFF3A9BDCL,
                content = "连续四天喝够 8 杯水 + 11 点半前放下手机，早上起床居然不再水肿了。昨天太累果断点了「今日休息日」，心态稳稳的，今天继续出发 💧",
                workoutTag = "💧 今日饮水 8/8 杯 · 睡眠 8.0 小时",
                createdAt = now - 14 * hourMs,
                likeCount = 34,
                isLiked = false,
                isSaved = false,
                isOwnPost = false
            ),
            CommunityPostEntity(
                id = 4L,
                authorName = "周野",
                authorTagline = "无器械燃脂党",
                authorAvatarColorHex = 0xFF7B6CF6L,
                content = "午休前挤出 10 分钟跳了三组无绳间歇跳绳，出点微汗下午写代码都不犯困了。大家今天都动起来了吗？评论区互相监督一下！",
                workoutTag = "🔥 10 分钟间歇跳绳 · 115 千卡",
                createdAt = now - 26 * hourMs,
                likeCount = 15,
                isLiked = false,
                isSaved = false,
                isOwnPost = false
            )
        )
    }

    fun initialComments(): List<CommentEntity> {
        val now = System.currentTimeMillis()
        val minMs = 60_000L
        return listOf(
            CommentEntity(
                postId = 1L,
                authorName = "小满喝水打卡",
                content = "太有共鸣了！不跟自己较劲反而坚持得最久，一起加油 💪",
                createdAt = now - 85 * minMs,
                isOwnComment = false
            ),
            CommentEntity(
                postId = 1L,
                authorName = "陈屿 · 居家拉伸中",
                content = "6 周太棒了！我也要把每周目标定得更舒服一点。",
                createdAt = now - 40 * minMs,
                isOwnComment = false
            ),
            CommentEntity(
                postId = 2L,
                authorName = "阿柚在慢跑",
                content = "睡前拉伸真的超级助眠，辛苦啦早点休息～",
                createdAt = now - 210 * minMs,
                isOwnComment = false
            ),
            CommentEntity(
                postId = 4L,
                authorName = "小满喝水打卡",
                content = "打卡报到！刚完成 15 分钟 HIIT，腿有点抖但超爽哈哈",
                createdAt = now - 1200 * minMs,
                isOwnComment = false
            )
        )
    }
}
